package com.duehour.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duehour.app.data.model.PurchasePlan
import com.duehour.app.ui.components.AnimatedLedgerProgressBar
import com.duehour.app.ui.components.EditorialChip
import com.duehour.app.ui.components.LedgerSearchBar
import com.duehour.app.ui.components.ProviderPillBadge
import com.duehour.app.ui.components.SwissCard
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.Terracotta
import com.duehour.app.ui.theme.parseHexColor
import com.duehour.app.ui.theme.tabularNumbers
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.viewmodel.DueHourUiState

@Composable
fun PlansScreen(
    uiState: DueHourUiState,
    contentPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onProviderFilterSelect: (String) -> Unit,
    onNewPlanClick: () -> Unit,
    onPlanClick: (PurchasePlan) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding() + 16.dp,
                    bottom = contentPadding.calculateBottomPadding()
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Purchase Plans",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage BNPL commitments and schedules",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                LedgerSearchBar(
                    query = uiState.plansSearchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Search item, category, provider..."
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    EditorialChip(
                        label = "All",
                        selected = uiState.plansProviderFilter == "All",
                        onClick = { onProviderFilterSelect("All") }
                    )
                }
                items(
                    items = uiState.allProviders,
                    key = { it.id }
                ) { provider ->
                    EditorialChip(
                        label = provider.name,
                        selected = uiState.plansProviderFilter.equals(provider.name, ignoreCase = true),
                        dotColor = parseHexColor(provider.colorHex),
                        selectedColor = parseHexColor(provider.colorHex),
                        onClick = { onProviderFilterSelect(provider.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.filteredPlans.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (uiState.plans.isEmpty()) {
                                "No purchase plans found."
                            } else {
                                "No matching purchase plans."
                            },
                            style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (uiState.plans.isEmpty()) {
                                "Tap '+ New Plan' to add your first BNPL order."
                            } else {
                                "Try clearing your search or selecting 'All' providers."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.filteredPlans,
                        key = { it.id }
                    ) { plan ->
                        PurchasePlanCard(
                            plan = plan,
                            onClick = { onPlanClick(plan) }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onNewPlanClick,
            containerColor = ForestEmerald,
            contentColor = Color.White,
            shape = RoundedCornerShape(14.dp),
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 2.dp,
                pressedElevation = 4.dp
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 20.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                )
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "New Plan",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "New Plan",
                style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
            )
        }
    }
}

@Composable
private fun PurchasePlanCard(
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
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${plan.category} • ${plan.frequency.displayName}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.formatLkr(plan.remainingDues),
                    style = MaterialTheme.typography.titleMedium.tabularNumbers().copy(
                        fontWeight = FontWeight.Bold,
                        color = if (plan.isFullySettled) ForestEmerald else Terracotta
                    )
                )
                Text(
                    text = "of ${CurrencyFormatter.formatLkr(plan.totalPrice)}",
                    style = MaterialTheme.typography.labelSmall.tabularNumbers().copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${plan.settledCount} of ${plan.totalInstallments} installments paid",
                style = MaterialTheme.typography.labelSmall.tabularNumbers().copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Text(
                text = if (plan.isFullySettled) "Settled" else "Remaining",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (plan.isFullySettled) ForestEmerald else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }

        Spacer(modifier = Modifier.height(7.dp))

        AnimatedLedgerProgressBar(
            progress = plan.progressFraction,
            fillColor = if (plan.isFullySettled) ForestEmerald else providerColor
        )
    }
}
