package com.duehour.app.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duehour.app.data.model.Installment
import com.duehour.app.data.model.PurchasePlan
import com.duehour.app.ui.components.InstallmentStatusBadge
import com.duehour.app.ui.components.ProviderPillBadge
import com.duehour.app.ui.theme.CobaltLink
import com.duehour.app.ui.theme.CrimsonDanger
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.Terracotta
import com.duehour.app.ui.theme.tabularNumbers
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanDetailSheet(
    plan: PurchasePlan,
    isLedgerMode: Boolean,
    onDismiss: () -> Unit,
    onPayInstallment: (Installment) -> Unit,
    onDeletePlan: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.itemName,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isLedgerMode) {
                            "Installment Schedule • Provider: ${plan.providerName}"
                        } else {
                            "Category: ${plan.category} • Provider: ${plan.providerName}"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                ProviderPillBadge(
                    providerName = plan.providerName,
                    colorHex = plan.providerColorHex
                )
            }

            // Summary strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryMetric(
                        label = "Total Financed",
                        value = CurrencyFormatter.formatLkr(plan.totalPrice),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isLedgerMode) {
                        SummaryMetric(
                            label = "Progress",
                            value = "${plan.settledCount} / ${plan.totalInstallments} Paid",
                            valueColor = ForestEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetric(
                            label = "Remaining",
                            value = CurrencyFormatter.formatLkr(plan.remainingDues),
                            valueColor = if (plan.isFullySettled) ForestEmerald else Terracotta,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SummaryMetric(
                            label = "Downpayment",
                            value = CurrencyFormatter.formatLkr(plan.downpaymentAmount),
                            valueColor = ForestEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetric(
                            label = "Remaining Dues",
                            value = CurrencyFormatter.formatLkr(plan.remainingDues),
                            valueColor = if (plan.isFullySettled) ForestEmerald else Terracotta,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Text(
                text = if (isLedgerMode) "SCHEDULED INSTALLMENTS" else "INSTALLMENT BREAKDOWN",
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                plan.installments.forEach { inst ->
                    val status = inst.status()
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
                                    text = "Inst #${inst.index} • Due ${DateUtils.formatShortDate(inst.dueDateMillis)}",
                                    style = MaterialTheme.typography.titleMedium.tabularNumbers()
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Due: ${CurrencyFormatter.formatLkr(inst.amountDue)} | Paid: ${CurrencyFormatter.formatLkr(inst.amountPaid)}",
                                    style = MaterialTheme.typography.bodyMedium.tabularNumbers()
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                InstallmentStatusBadge(status = status)
                                if (!inst.isPaid) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(
                                        onClick = { onPayInstallment(inst) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Pay",
                                            style = MaterialTheme.typography.labelLarge.copy(color = CobaltLink)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                            contentDescription = "Pay installment",
                                            tint = CobaltLink,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isLedgerMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = CrimsonDanger
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Plan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text("Delete Purchase Plan?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "This will permanently delete \"${plan.itemName}\" and all its associated payment transactions.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePlan()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonDanger,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabularNumbers().copy(
                fontWeight = FontWeight.Bold,
                color = valueColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
