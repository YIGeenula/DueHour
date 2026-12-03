package com.duehour.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.duehour.app.data.model.DueInstallmentItem
import com.duehour.app.data.model.ProviderSummary
import com.duehour.app.ui.components.AnimatedLedgerProgressBar
import com.duehour.app.ui.components.DueCalendarCard
import com.duehour.app.ui.components.FinancialArc
import com.duehour.app.ui.components.InstallmentStatusBadge
import com.duehour.app.ui.components.ProviderPillBadge
import com.duehour.app.ui.components.ProviderSegmentedBar
import com.duehour.app.ui.components.SwissCard
import com.duehour.app.ui.components.SwissTextField
import com.duehour.app.ui.theme.CobaltLink
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.ForestEmeraldSoft
import com.duehour.app.ui.theme.Terracotta
import com.duehour.app.ui.theme.TerracottaSoft
import com.duehour.app.ui.theme.parseHexColor
import com.duehour.app.ui.theme.tabularNumbers
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils
import com.duehour.app.viewmodel.DueHourUiState

@Composable
fun HomeScreen(
    uiState: DueHourUiState,
    contentPadding: PaddingValues,
    onUpdateUserName: (String) -> Unit,
    onNotificationBellClick: () -> Unit,
    onAddPlanClick: () -> Unit,
    onQuickPayClick: () -> Unit,
    onGoToLedgerClick: () -> Unit,
    onGoToSettingsClick: () -> Unit,
    onPayInstallmentClick: (DueInstallmentItem) -> Unit
) {
    var showEditNameDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showEditNameDialog = true }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = DateUtils.formatUpperHeaderDate(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Good day, ${uiState.userSettings.userName}",
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit display name",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    onClick = onNotificationBellClick,
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Due date alerts",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                        if (uiState.hasUrgentDueDot) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 10.dp, end = 10.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                    }
                }
            }
        }

        // Total Financed Card
        item {
            SwissCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOTAL FINANCED • LKR",
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${uiState.activePlansCount} Active Plans",
                                style = MaterialTheme.typography.labelSmall.tabularNumbers().copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = CurrencyFormatter.formatLkr(uiState.totalFinanced),
                    style = MaterialTheme.typography.displaySmall.tabularNumbers().copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                if (uiState.providerSummaries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    ProviderSegmentedBar(summaries = uiState.providerSummaries)
                }
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.Add,
                    label = "Add Plan",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    background = MaterialTheme.colorScheme.primary,
                    borderColor = MaterialTheme.colorScheme.primary,
                    onClick = onAddPlanClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.Bolt,
                    label = "Quick Pay",
                    tint = MaterialTheme.colorScheme.secondary,
                    background = MaterialTheme.colorScheme.secondaryContainer,
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                    onClick = onQuickPayClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    label = "Ledger",
                    tint = MaterialTheme.colorScheme.tertiary,
                    background = MaterialTheme.colorScheme.surface,
                    borderColor = MaterialTheme.colorScheme.outline,
                    onClick = onGoToLedgerClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.Settings,
                    label = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                    background = MaterialTheme.colorScheme.surface,
                    borderColor = MaterialTheme.colorScheme.outline,
                    onClick = onGoToSettingsClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Monthly Due Calendar
        item {
            DueCalendarCard(
                plans = uiState.plans,
                onPayInstallmentClick = onPayInstallmentClick
            )
        }

        // Financial Insights Card
        item {
            SwissCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FINANCIAL INSIGHTS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = "${uiState.settledPercent}% Paid",
                        style = MaterialTheme.typography.labelLarge.tabularNumbers().copy(
                            color = ForestEmerald
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FinancialArc(
                        settledFraction = uiState.settledFraction,
                        settledPercent = uiState.settledPercent,
                        size = 128.dp
                    )

                    Spacer(modifier = Modifier.width(20.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InsightMetricRow(
                            label = "Total Financed",
                            value = CurrencyFormatter.formatLkr(uiState.totalFinanced),
                            valueColor = MaterialTheme.colorScheme.onSurface
                        )
                        InsightMetricRow(
                            label = "Settled Amount",
                            value = CurrencyFormatter.formatLkr(uiState.settledAmount),
                            valueColor = ForestEmerald
                        )
                        InsightMetricRow(
                            label = "Outstanding Dues",
                            value = CurrencyFormatter.formatLkr(uiState.outstandingDues),
                            valueColor = Terracotta
                        )
                    }
                }
            }
        }

        // Providers Overview (only shown when there are active providers)
        if (uiState.providerSummaries.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Providers Overview",
                        style = MaterialTheme.typography.titleLarge
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.providerSummaries,
                            key = { it.providerName }
                        ) { summary ->
                            ProviderOverviewCard(summary = summary)
                        }
                    }
                }
            }
        }

        // Upcoming & Due Installments Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming & Due Installments",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "See All",
                    style = MaterialTheme.typography.labelLarge.copy(color = CobaltLink),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onGoToLedgerClick() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        if (uiState.upcomingInstallments.isEmpty()) {
            item {
                SwissCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = ForestEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "All installments are fully settled. No pending dues.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = ForestEmerald,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.upcomingInstallments,
                key = { "${it.plan.id}_${it.installment.index}" }
            ) { item ->
                UpcomingInstallmentCard(
                    item = item,
                    onClick = { onPayInstallmentClick(item) }
                )
            }
        }
    }

    if (showEditNameDialog) {
        EditDisplayNameDialog(
            currentName = uiState.userSettings.userName,
            onDismiss = { showEditNameDialog = false },
            onConfirm = { newName ->
                onUpdateUserName(newName)
                showEditNameDialog = false
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    background: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "quick_action_scale"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            color = background,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun InsightMetricRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabularNumbers().copy(
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        )
    }
}

@Composable
private fun ProviderOverviewCard(summary: ProviderSummary) {
    val providerColor = parseHexColor(summary.colorHex)
    SwissCard(
        modifier = Modifier.width(164.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(providerColor)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = summary.providerName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "${summary.activePlanCount} Active Plans",
            style = MaterialTheme.typography.bodyMedium.tabularNumbers()
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = CurrencyFormatter.formatLkr(summary.remainingDues, showDecimals = false),
            style = MaterialTheme.typography.titleLarge.tabularNumbers().copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        )
        Spacer(modifier = Modifier.height(10.dp))
        AnimatedLedgerProgressBar(
            progress = summary.shareRatio,
            fillColor = providerColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            height = 4.dp
        )
    }
}

@Composable
private fun UpcomingInstallmentCard(
    item: DueInstallmentItem,
    onClick: () -> Unit
) {
    SwissCard(
        onClick = onClick,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.plan.itemName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ProviderPillBadge(
                        providerName = item.plan.providerName,
                        colorHex = item.plan.providerColorHex
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Inst #${item.installment.index} • ${DateUtils.formatShortDate(item.installment.dueDateMillis)} (${DateUtils.formatRelativeDueLabel(item.installment.dueDateMillis)})",
                    style = MaterialTheme.typography.bodyMedium.tabularNumbers()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.formatLkr(item.installment.remainingAmount),
                    style = MaterialTheme.typography.titleMedium.tabularNumbers().copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InstallmentStatusBadge(status = item.status)
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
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

@Composable
private fun EditDisplayNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Edit Display Name",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            SwissTextField(
                value = text,
                onValueChange = { text = it },
                label = "Display Name",
                placeholder = "e.g. Kasun Perera"
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) {
                Text("Save", color = ForestEmerald, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
