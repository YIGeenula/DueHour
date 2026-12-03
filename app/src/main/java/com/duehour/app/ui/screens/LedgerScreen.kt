package com.duehour.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duehour.app.data.model.LedgerStatusFilter
import com.duehour.app.data.model.PlanHistoryGroup
import com.duehour.app.data.model.PurchasePlan
import com.duehour.app.ui.components.AnimatedLedgerProgressBar
import com.duehour.app.ui.components.EditorialChip
import com.duehour.app.ui.components.LedgerSearchBar
import com.duehour.app.ui.components.ProviderPillBadge
import com.duehour.app.ui.components.SwissCard
import com.duehour.app.ui.theme.CobaltLink
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.Terracotta
import com.duehour.app.ui.theme.parseHexColor
import com.duehour.app.ui.theme.tabularNumbers
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.viewmodel.DueHourUiState
import com.duehour.app.viewmodel.LedgerSubTab

@Composable
fun LedgerScreen(
    uiState: DueHourUiState,
    contentPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onSubTabSelect: (LedgerSubTab) -> Unit,
    onStatusFilterSelect: (LedgerStatusFilter) -> Unit,
    onLedgerPlanClick: (PurchasePlan) -> Unit,
    onHistoryGroupClick: (PlanHistoryGroup) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding()
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "Payments & Ledger",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Track purchase schedules and payment transaction histories",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            LedgerSearchBar(
                query = uiState.ledgerSearchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search plan, provider, or payment method..."
            )
            Spacer(modifier = Modifier.height(14.dp))
            LedgerSegmentedToggle(
                selected = uiState.ledgerSubTab,
                onSelect = onSubTabSelect
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (uiState.ledgerSubTab) {
            LedgerSubTab.INSTALLMENT_LEDGER -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(LedgerStatusFilter.entries) { filter ->
                        EditorialChip(
                            label = filter.label,
                            selected = uiState.ledgerStatusFilter == filter,
                            onClick = { onStatusFilterSelect(filter) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.filteredLedgerPlans.isEmpty()) {
                    EmptyLedgerState(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = if (uiState.plans.isEmpty()) "No ledger schedules yet." else "No matching schedules.",
                        subtitle = if (uiState.plans.isEmpty()) {
                            "Create a purchase plan to view and settle its installment schedule."
                        } else {
                            "Try another status filter or search query."
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.filteredLedgerPlans,
                            key = { it.id }
                        ) { plan ->
                            LedgerPlanCard(
                                plan = plan,
                                onClick = { onLedgerPlanClick(plan) }
                            )
                        }
                    }
                }
            }

            LedgerSubTab.PAYMENT_HISTORY -> {
                if (uiState.filteredHistoryGroups.isEmpty()) {
                    EmptyLedgerState(
                        icon = Icons.Outlined.History,
                        title = "No payment transactions yet.",
                        subtitle = "Initial BNPL payments and installment settlements will appear here.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.filteredHistoryGroups,
                            key = { it.planId }
                        ) { group ->
                            PaymentHistoryGroupCard(
                                group = group,
                                onClick = { onHistoryGroupClick(group) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerSegmentedToggle(
    selected: LedgerSubTab,
    onSelect: (LedgerSubTab) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LedgerSubTab.entries.forEach { tab ->
                val isSelected = selected == tab
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) ForestEmerald else Color.Transparent,
                    animationSpec = tween(180),
                    label = "seg_bg_${tab.name}"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "seg_fg_${tab.name}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(9.dp))
                        .background(bgColor)
                        .clickable { onSelect(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LedgerPlanCard(
    plan: PurchasePlan,
    onClick: () -> Unit
) {
    val providerColor = parseHexColor(plan.providerColorHex)
    SwissCard(
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.itemName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ProviderPillBadge(
                    providerName = plan.providerName,
                    colorHex = plan.providerColorHex
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = CurrencyFormatter.formatLkr(plan.remainingDues),
                style = MaterialTheme.typography.titleMedium.tabularNumbers().copy(
                    fontWeight = FontWeight.Bold,
                    color = if (plan.isFullySettled) ForestEmerald else Terracotta
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${plan.settledCount} of ${plan.totalInstallments} Installments Settled",
                style = MaterialTheme.typography.bodyMedium.tabularNumbers()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Tap to View Ledger",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = CobaltLink,
                        fontSize = 12.sp
                    )
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = CobaltLink,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedLedgerProgressBar(
            progress = plan.progressFraction,
            fillColor = if (plan.isFullySettled) ForestEmerald else providerColor
        )
    }
}

@Composable
private fun PaymentHistoryGroupCard(
    group: PlanHistoryGroup,
    onClick: () -> Unit
) {
    SwissCard(
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = group.itemName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ProviderPillBadge(
                    providerName = group.providerName,
                    colorHex = group.providerColorHex
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "+ ${CurrencyFormatter.formatLkr(group.totalPaid)}",
                style = MaterialTheme.typography.titleMedium.tabularNumbers().copy(
                    fontWeight = FontWeight.Bold,
                    color = ForestEmerald
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val count = group.transactions.size
            Text(
                text = "$count Payment ${if (count == 1) "Transaction" else "Transactions"}",
                style = MaterialTheme.typography.bodyMedium.tabularNumbers()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "View History",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = CobaltLink,
                        fontSize = 12.sp
                    )
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = CobaltLink,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyLedgerState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}
