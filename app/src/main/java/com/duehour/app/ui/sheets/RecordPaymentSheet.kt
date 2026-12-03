package com.duehour.app.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duehour.app.data.model.Installment
import com.duehour.app.data.model.PaymentMethod
import com.duehour.app.data.model.PurchasePlan
import com.duehour.app.ui.components.DatePickerModal
import com.duehour.app.ui.components.EditorialChip
import com.duehour.app.ui.components.SwissTextField
import com.duehour.app.ui.components.TactilePrimaryButton
import com.duehour.app.ui.theme.CrimsonDanger
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentSheet(
    plan: PurchasePlan,
    installment: Installment,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmPayment: (amount: Double, method: String, notes: String, paidAtMillis: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fullRemaining = installment.remainingAmount
    val halfRemaining = CurrencyFormatter.roundToTwoDecimals(fullRemaining / 2.0)

    var amountText by remember(plan.id, installment.index) {
        mutableStateOf(CurrencyFormatter.formatPlainInput(fullRemaining))
    }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.ONLINE_CARD) }
    var notes by remember { mutableStateOf("") }
    var paidAtMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val isValidAmount = parsedAmount > 0.0 && parsedAmount <= fullRemaining + 0.01

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Record Payment",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Settling ${plan.itemName} (Inst #${installment.index})",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Payment Date selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Payment Date: ${DateUtils.formatShortDate(paidAtMillis)}",
                        style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Pick Date", fontSize = 12.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val now = System.currentTimeMillis()
                    val todayStart = DateUtils.todayStartMillis()
                    val yesterdayStart = todayStart - 86400000L
                    val threeDaysAgo = todayStart - 3 * 86400000L

                    EditorialChip(
                        label = "Today",
                        selected = DateUtils.startOfDayMillis(paidAtMillis) == todayStart,
                        onClick = { paidAtMillis = now }
                    )
                    EditorialChip(
                        label = "Yesterday",
                        selected = DateUtils.startOfDayMillis(paidAtMillis) == yesterdayStart,
                        onClick = { paidAtMillis = yesterdayStart + 3600000L }
                    )
                    EditorialChip(
                        label = "3 Days Ago",
                        selected = DateUtils.startOfDayMillis(paidAtMillis) == threeDaysAgo,
                        onClick = { paidAtMillis = threeDaysAgo + 3600000L }
                    )
                }
            }

            if (showDatePicker) {
                DatePickerModal(
                    initialSelectedDateMillis = paidAtMillis,
                    onDateSelected = { millis ->
                        paidAtMillis = millis
                    },
                    onDismiss = { showDatePicker = false }
                )
            }

            // Quick-fill chips
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val isFullSelected = kotlin.math.abs(parsedAmount - fullRemaining) < 0.01
                val isHalfSelected = kotlin.math.abs(parsedAmount - halfRemaining) < 0.01
                EditorialChip(
                    label = "Full: ${CurrencyFormatter.formatLkr(fullRemaining)}",
                    selected = isFullSelected,
                    onClick = { amountText = CurrencyFormatter.formatPlainInput(fullRemaining) }
                )
                EditorialChip(
                    label = "50%: ${CurrencyFormatter.formatLkr(halfRemaining)}",
                    selected = isHalfSelected,
                    onClick = { amountText = CurrencyFormatter.formatPlainInput(halfRemaining) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SwissTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountText = input
                        }
                    },
                    label = "Payment Amount (LKR)",
                    placeholder = "0.00",
                    isError = amountText.isNotEmpty() && !isValidAmount,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                if (amountText.isNotEmpty() && !isValidAmount) {
                    Text(
                        text = "Enter an amount between 0.01 and ${CurrencyFormatter.formatLkr(fullRemaining)}",
                        style = MaterialTheme.typography.labelSmall.copy(color = CrimsonDanger)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Payment Method",
                    style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentMethod.entries) { method ->
                        EditorialChip(
                            label = method.displayName,
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method }
                        )
                    }
                }
            }

            SwissTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (optional)",
                placeholder = "Reference ID or memo"
            )

            Spacer(modifier = Modifier.height(4.dp))

            TactilePrimaryButton(
                text = if (isSubmitting) "Recording..." else "Confirm Payment",
                enabled = isValidAmount && !isSubmitting,
                onClick = {
                    onConfirmPayment(parsedAmount, selectedMethod.displayName, notes, paidAtMillis)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
