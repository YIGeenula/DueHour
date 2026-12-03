package com.duehour.app

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duehour.app.ui.screens.HomeScreen
import com.duehour.app.ui.screens.LedgerScreen
import com.duehour.app.ui.screens.PlansScreen
import com.duehour.app.ui.screens.SettingsScreen
import com.duehour.app.ui.sheets.AddProviderSheet
import com.duehour.app.ui.sheets.DueAlertsSheet
import com.duehour.app.ui.sheets.NewPlanSheet
import com.duehour.app.ui.sheets.PlanDetailSheet
import com.duehour.app.ui.sheets.RecordPaymentSheet
import com.duehour.app.ui.sheets.TransactionHistorySheet
import com.duehour.app.ui.theme.DueHourTheme
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.ForestEmeraldSoft
import com.duehour.app.viewmodel.AppTab
import com.duehour.app.viewmodel.DueHourViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val viewModel: DueHourViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val themeMode = try {
                com.duehour.app.ui.theme.AppThemeMode.valueOf(uiState.userSettings.selectedTheme)
            } catch (_: Exception) {
                com.duehour.app.ui.theme.AppThemeMode.LIGHT
            }
            val isDarkTheme = themeMode == com.duehour.app.ui.theme.AppThemeMode.DARK
            LaunchedEffect(isDarkTheme) {
                val style = if (isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            DueHourTheme(themeMode = themeMode) {
                val showWelcome by viewModel.showWelcomeScreen.collectAsStateWithLifecycle()
                androidx.compose.animation.Crossfade(
                    targetState = showWelcome,
                    label = "welcome_transition"
                ) { isWelcome ->
                    if (isWelcome) {
                        com.duehour.app.ui.screens.WelcomeScreen(
                            onContinue = viewModel::completeOnboarding
                        )
                    } else {
                        DueHourApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun DueHourApp(
    viewModel: DueHourViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        bottomBar = {
            SwissLedgerBottomBar(
                selectedTab = uiState.selectedTab,
                onSelectTab = viewModel::selectTab
            )
        }
    ) { innerPadding ->
        Crossfade(
            targetState = uiState.selectedTab,
            animationSpec = tween(durationMillis = 200),
            label = "tab_crossfade"
        ) { tab ->
            when (tab) {
                AppTab.HOME -> HomeScreen(
                    uiState = uiState,
                    contentPadding = innerPadding,
                    onUpdateUserName = viewModel::updateUserName,
                    onNotificationBellClick = viewModel::openDueAlertsSheet,
                    onAddPlanClick = viewModel::openNewPlanSheet,
                    onQuickPayClick = viewModel::openQuickPay,
                    onGoToLedgerClick = { viewModel.selectTab(AppTab.LEDGER) },
                    onGoToSettingsClick = { viewModel.selectTab(AppTab.SETTINGS) },
                    onPayInstallmentClick = { item ->
                        viewModel.openRecordPayment(item.plan.id, item.installment.index)
                    }
                )

                AppTab.PLANS -> PlansScreen(
                    uiState = uiState,
                    contentPadding = innerPadding,
                    onSearchQueryChange = viewModel::updatePlansSearch,
                    onProviderFilterSelect = viewModel::selectPlansProviderFilter,
                    onNewPlanClick = viewModel::openNewPlanSheet,
                    onPlanClick = { plan -> viewModel.openPlanDetail(plan.id) }
                )

                AppTab.LEDGER -> LedgerScreen(
                    uiState = uiState,
                    contentPadding = innerPadding,
                    onSearchQueryChange = viewModel::updateLedgerSearch,
                    onSubTabSelect = viewModel::selectLedgerSubTab,
                    onStatusFilterSelect = viewModel::selectLedgerStatusFilter,
                    onLedgerPlanClick = { plan -> viewModel.openLedgerDetail(plan.id) },
                    onHistoryGroupClick = { group -> viewModel.openHistoryDetail(group.planId) }
                )

                AppTab.SETTINGS -> SettingsScreen(
                    uiState = uiState,
                    contentPadding = innerPadding,
                    onSaveDisplayName = viewModel::updateUserName,
                    onAddProviderClick = viewModel::openAddProviderSheet,
                    onDeleteProvider = viewModel::deleteCustomProvider,
                    onUpdateSettings = { updated -> viewModel.updateSettings(updated) },
                    onUpdateTheme = viewModel::updateTheme,
                    onShowMessage = viewModel::emitSnackbar
                )
            }
        }
    }

    // Bottom Sheets
    if (uiState.showNewPlanSheet) {
        NewPlanSheet(
            providers = uiState.allProviders,
            isSubmitting = uiState.isSubmitting,
            onDismiss = viewModel::closeNewPlanSheet,
            onCreatePlan = viewModel::createPlan
        )
    }

    uiState.planDetailPlan?.let { plan ->
        PlanDetailSheet(
            plan = plan,
            isLedgerMode = false,
            onDismiss = viewModel::closePlanDetail,
            onPayInstallment = { inst -> viewModel.openRecordPayment(plan.id, inst.index) },
            onDeletePlan = { viewModel.deletePlan(plan) }
        )
    }

    uiState.ledgerDetailPlan?.let { plan ->
        PlanDetailSheet(
            plan = plan,
            isLedgerMode = true,
            onDismiss = viewModel::closeLedgerDetail,
            onPayInstallment = { inst -> viewModel.openRecordPayment(plan.id, inst.index) },
            onDeletePlan = { viewModel.deletePlan(plan) }
        )
    }

    uiState.historyDetailGroup?.let { group ->
        TransactionHistorySheet(
            group = group,
            onDismiss = viewModel::closeHistoryDetail,
            onUndoTransaction = viewModel::undoPaymentTransaction
        )
    }

    val paymentPlan = uiState.paymentTargetPlan
    val paymentInst = uiState.paymentTargetInstallment
    if (paymentPlan != null && paymentInst != null) {
        RecordPaymentSheet(
            plan = paymentPlan,
            installment = paymentInst,
            isSubmitting = uiState.isSubmitting,
            onDismiss = viewModel::closeRecordPayment,
            onConfirmPayment = { amount, method, notes, paidAtMillis ->
                viewModel.recordPayment(paymentPlan, paymentInst, amount, method, notes, paidAtMillis)
            }
        )
    }

    if (uiState.showAddProviderSheet) {
        AddProviderSheet(
            isSubmitting = uiState.isSubmitting,
            onDismiss = viewModel::closeAddProviderSheet,
            onAddProvider = viewModel::addCustomProvider
        )
    }

    if (uiState.showDueAlertsSheet) {
        DueAlertsSheet(
            urgentItems = uiState.urgentAlertItems,
            onDismiss = viewModel::closeDueAlertsSheet,
            onPayItem = { item ->
                viewModel.closeDueAlertsSheet()
                viewModel.openRecordPayment(item.plan.id, item.installment.index)
            }
        )
    }
}

@Composable
private fun SwissLedgerBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val (outlinedIcon, filledIcon) = tabIcons(tab)
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                    animationSpec = tween(180),
                    label = "nav_bg_${tab.name}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "nav_fg_${tab.name}"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) filledIcon else outlinedIcon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = contentColor,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcons(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.HOME -> Icons.Outlined.Home to Icons.Filled.Home
    AppTab.PLANS -> Icons.AutoMirrored.Outlined.ReceiptLong to Icons.AutoMirrored.Filled.ReceiptLong
    AppTab.LEDGER -> Icons.Outlined.AccountBalanceWallet to Icons.Filled.AccountBalanceWallet
    AppTab.SETTINGS -> Icons.Outlined.Settings to Icons.Filled.Settings
}
