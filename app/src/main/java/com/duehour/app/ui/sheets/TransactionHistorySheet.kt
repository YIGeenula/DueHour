package com.duehour.app.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duehour.app.data.model.PaymentTransaction
import com.duehour.app.data.model.PlanHistoryGroup
import com.duehour.app.ui.components.ProviderPillBadge
import com.duehour.app.ui.theme.CrimsonDanger
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.Terracotta
import com.duehour.app.ui.theme.tabularNumbers
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistorySheet(
    group: PlanHistoryGroup,
    onDismiss: () -> Unit,
    onUndoTransaction: (PaymentTransaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingUndoTx by remember { mutableStateOf<PaymentTransaction?>(null) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.itemName,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Payment History • Total Paid: ${CurrencyFormatter.formatLkr(group.totalPaid)}",
                        style = MaterialTheme.typography.bodyMedium.tabularNumbers()
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                ProviderPillBadge(
                    providerName = group.providerName,
                    colorHex = group.providerColorHex
                )
            }

            Text(
                text = "TRANSACTION HISTORY",
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                group.transactions.forEach { tx ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tx.paymentMethod} • ${DateUtils.formatShortDate(tx.paidAtMillis)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp)
                                )
                                if (tx.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = tx.notes,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Installment #${tx.installmentIndex}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+ ${CurrencyFormatter.formatLkr(tx.amount)}",
                                    style = MaterialTheme.typography.titleMedium.tabularNumbers().copy(
                                        fontWeight = FontWeight.Bold,
                                        color = ForestEmerald
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap to Undo",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Terracotta,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { pendingUndoTx = tx }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingUndoTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingUndoTx = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text("Undo Payment?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "Revert ${CurrencyFormatter.formatLkr(tx.amount)} for Inst #${tx.installmentIndex} and remove this transaction from Firestore?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingUndoTx = null
                        onUndoTransaction(tx)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonDanger,
                        contentColor = Color.White
                    )
                ) {
                    Text("Undo Payment", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUndoTx = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}
