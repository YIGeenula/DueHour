package com.duehour.app.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duehour.app.data.model.BnplProvider
import com.duehour.app.data.model.PaymentFrequency
import com.duehour.app.data.model.PlanCategory
import com.duehour.app.ui.components.EditorialChip
import com.duehour.app.ui.components.SwissTextField
import com.duehour.app.ui.components.TactilePrimaryButton
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.parseHexColor
import com.duehour.app.ui.theme.tabularNumbers
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils
import com.duehour.app.util.ScheduleCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPlanSheet(
    providers: List<BnplProvider>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onCreatePlan: (
        itemName: String,
        category: PlanCategory,
        provider: BnplProvider,
        frequency: PaymentFrequency,
        totalPrice: Double,
        totalInstallments: Int,
        purchaseDateMillis: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var itemName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(PlanCategory.ELECTRONICS) }
    var selectedProvider by remember(providers) {
        mutableStateOf(providers.firstOrNull() ?: BnplProvider.defaultProviders.first())
    }
    var selectedFrequency by remember { mutableStateOf(PaymentFrequency.MONTHLY) }
    var priceText by remember { mutableStateOf("") }
    var installmentsText by remember { mutableStateOf("3") }
    var purchaseDateMillis by remember { mutableStateOf(DateUtils.todayStartMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
    val parsedInstallments = (installmentsText.toIntOrNull() ?: 0).coerceIn(0, 24)
    val previewSchedule = remember(parsedPrice, parsedInstallments, selectedFrequency, purchaseDateMillis) {
        if (parsedPrice > 0.0 && parsedInstallments >= 2) {
            ScheduleCalculator.generateInstallments(
                totalPrice = parsedPrice,
                totalInstallments = parsedInstallments,
                frequency = selectedFrequency,
                purchaseDateMillis = purchaseDateMillis
            )
        } else {
            emptyList()
        }
    }

    val isFormValid = itemName.trim().isNotEmpty() && parsedPrice > 0.0 && parsedInstallments >= 2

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
                    text = "New Purchase Plan",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "1st installment is paid today at purchase time. Remaining installments scheduled automatically.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            SwissTextField(
                value = itemName,
                onValueChange = { itemName = it },
                label = "Item Name *",
                placeholder = "e.g. Noise-Cancelling Headphones"
            )

            // Purchase Date selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Purchase Date: ${DateUtils.formatShortDate(purchaseDateMillis)}",
                        style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    androidx.compose.material3.OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Pick Date", fontSize = 12.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val today = DateUtils.todayStartMillis()
                    val yesterday = today - 86400000L
                    val threeDaysAgo = today - 3 * 86400000L

                    EditorialChip(
                        label = "Today",
                        selected = purchaseDateMillis == today,
                        onClick = { purchaseDateMillis = today }
                    )
                    EditorialChip(
                        label = "Yesterday",
                        selected = purchaseDateMillis == yesterday,
                        onClick = { purchaseDateMillis = yesterday }
                    )
                    EditorialChip(
                        label = "3 Days Ago",
                        selected = purchaseDateMillis == threeDaysAgo,
                        onClick = { purchaseDateMillis = threeDaysAgo }
                    )
                }
            }

            if (showDatePicker) {
                com.duehour.app.ui.components.DatePickerModal(
                    initialSelectedDateMillis = purchaseDateMillis,
                    onDateSelected = { millis ->
                        purchaseDateMillis = DateUtils.startOfDayMillis(millis)
                    },
                    onDismiss = { showDatePicker = false }
                )
            }

            // Category selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlanCategory.entries) { category ->
                        EditorialChip(
                            label = category.displayName,
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category }
                        )
                    }
                }
            }

            // Provider selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select Provider",
                    style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(providers, key = { it.id }) { provider ->
                        val color = parseHexColor(provider.colorHex)
                        EditorialChip(
                            label = provider.name,
                            selected = selectedProvider.id == provider.id,
                            dotColor = color,
                            selectedColor = color,
                            onClick = { selectedProvider = provider }
                        )
                    }
                }
            }

            // Payment Frequency selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Payment Frequency",
                    style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentFrequency.entries) { freq ->
                        EditorialChip(
                            label = freq.displayName,
                            selected = selectedFrequency == freq,
                            onClick = { selectedFrequency = freq }
                        )
                    }
                }
            }

            // Total Price & Installments
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SwissTextField(
                    value = priceText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            priceText = input
                        }
                    },
                    label = "Total Price (LKR) *",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.15f)
                )

                SwissTextField(
                    value = installmentsText,
                    onValueChange = { input ->
                        if (input.isEmpty() || (input.all { it.isDigit() } && input.length <= 2)) {
                            installmentsText = input
                        }
                    },
                    label = "Total Installments",
                    placeholder = "3",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.85f)
                )
            }

            // Live BNPL Schedule Breakdown Preview
            AnimatedVisibility(visible = previewSchedule.isNotEmpty()) {
                val payToday = previewSchedule.firstOrNull()?.amountDue ?: 0.0
                val duesLeftCount = (previewSchedule.size - 1).coerceAtLeast(0)
                val duesLeftAmount = CurrencyFormatter.roundToTwoDecimals(parsedPrice - payToday)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "BNPL Schedule Breakdown (Pay Today: ${CurrencyFormatter.formatLkr(payToday)} | $duesLeftCount Dues Left: ${CurrencyFormatter.formatLkr(duesLeftAmount)})",
                            style = MaterialTheme.typography.labelLarge.tabularNumbers().copy(
                                color = ForestEmerald,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        )

                        previewSchedule.forEach { inst ->
                            val isFirst = inst.index == 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isFirst) {
                                        "Inst #1 • Paid Today at Purchase"
                                    } else {
                                        "Inst #${inst.index} • Due ${DateUtils.formatShortDate(inst.dueDateMillis)}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (isFirst) ForestEmerald else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isFirst) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isFirst) {
                                        "${CurrencyFormatter.formatLkr(inst.amountDue)} (Paid)"
                                    } else {
                                        CurrencyFormatter.formatLkr(inst.amountDue)
                                    },
                                    style = MaterialTheme.typography.labelLarge.tabularNumbers().copy(
                                        color = if (isFirst) ForestEmerald else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            TactilePrimaryButton(
                text = if (isSubmitting) "Creating Plan..." else "Confirm & Create Plan",
                enabled = isFormValid && !isSubmitting,
                onClick = {
                    onCreatePlan(
                        itemName,
                        selectedCategory,
                        selectedProvider,
                        selectedFrequency,
                        parsedPrice,
                        parsedInstallments,
                        purchaseDateMillis
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
