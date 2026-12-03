package com.duehour.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.duehour.app.data.local.DeviceIdentityStore
import com.duehour.app.data.model.BnplProvider
import com.duehour.app.data.model.DueInstallmentItem
import com.duehour.app.data.model.Installment
import com.duehour.app.data.model.InstallmentStatus
import com.duehour.app.data.model.LedgerStatusFilter
import com.duehour.app.data.model.PaymentFrequency
import com.duehour.app.data.model.PaymentTransaction
import com.duehour.app.data.model.PlanCategory
import com.duehour.app.data.model.PlanHistoryGroup
import com.duehour.app.data.model.ProviderSummary
import com.duehour.app.data.model.PurchasePlan
import com.duehour.app.data.model.UserSettings
import com.duehour.app.data.remote.FirestoreRepository
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils
import com.duehour.app.util.ScheduleCalculator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("Home"),
    PLANS("Plans"),
    LEDGER("Ledger"),
    SETTINGS("Settings")
}

enum class LedgerSubTab(val label: String) {
    INSTALLMENT_LEDGER("Installment Ledger"),
    PAYMENT_HISTORY("Payment History")
}

data class DueHourUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val userSettings: UserSettings = UserSettings(),
    val customProviders: List<BnplProvider> = emptyList(),
    val allProviders: List<BnplProvider> = BnplProvider.defaultProviders,
    val plans: List<PurchasePlan> = emptyList(),
    val transactions: List<PaymentTransaction> = emptyList(),
    val totalFinanced: Double = 0.0,
    val settledAmount: Double = 0.0,
    val outstandingDues: Double = 0.0,
    val settledFraction: Float = 0f,
    val settledPercent: Int = 0,
    val activePlansCount: Int = 0,
    val providerSummaries: List<ProviderSummary> = emptyList(),
    val upcomingInstallments: List<DueInstallmentItem> = emptyList(),
    val urgentAlertItems: List<DueInstallmentItem> = emptyList(),
    val hasUrgentDueDot: Boolean = false,
    val plansSearchQuery: String = "",
    val plansProviderFilter: String = "All",
    val filteredPlans: List<PurchasePlan> = emptyList(),
    val ledgerSearchQuery: String = "",
    val ledgerSubTab: LedgerSubTab = LedgerSubTab.INSTALLMENT_LEDGER,
    val ledgerStatusFilter: LedgerStatusFilter = LedgerStatusFilter.ALL,
    val filteredLedgerPlans: List<PurchasePlan> = emptyList(),
    val filteredHistoryGroups: List<PlanHistoryGroup> = emptyList(),
    val showNewPlanSheet: Boolean = false,
    val planDetailPlan: PurchasePlan? = null,
    val ledgerDetailPlan: PurchasePlan? = null,
    val historyDetailGroup: PlanHistoryGroup? = null,
    val paymentTargetPlan: PurchasePlan? = null,
    val paymentTargetInstallment: Installment? = null,
    val showAddProviderSheet: Boolean = false,
    val showDueAlertsSheet: Boolean = false,
    val isSubmitting: Boolean = false
)

private data class FilterAndSheetState(
    val selectedTab: AppTab = AppTab.HOME,
    val plansSearchQuery: String = "",
    val plansProviderFilter: String = "All",
    val ledgerSearchQuery: String = "",
    val ledgerSubTab: LedgerSubTab = LedgerSubTab.INSTALLMENT_LEDGER,
    val ledgerStatusFilter: LedgerStatusFilter = LedgerStatusFilter.ALL,
    val showNewPlanSheet: Boolean = false,
    val planDetailId: String? = null,
    val ledgerDetailId: String? = null,
    val historyDetailPlanId: String? = null,
    val paymentPlanId: String? = null,
    val paymentInstallmentIndex: Int? = null,
    val showAddProviderSheet: Boolean = false,
    val showDueAlertsSheet: Boolean = false,
    val isSubmitting: Boolean = false
)

class DueHourViewModel(application: Application) : AndroidViewModel(application) {
    private val identityStore = DeviceIdentityStore(application.applicationContext)
    private val deviceId = identityStore.getOrCreateDeviceId()
    private val repository = FirestoreRepository(deviceId)

    private val localUiState = MutableStateFlow(FilterAndSheetState())
    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val settingsFlow = repository.observeSettings()
    private val customProvidersFlow = repository.observeCustomProviders()
    private val plansFlow = repository.observePlans()
    private val transactionsFlow = repository.observeTransactions()

    val uiState: StateFlow<DueHourUiState> = combine(
        settingsFlow,
        customProvidersFlow,
        plansFlow,
        transactionsFlow,
        localUiState
    ) { settings, customProviders, plans, transactions, local ->
        identityStore.saveCachedSettings(settings)

        val allProviders = BnplProvider.defaultProviders + customProviders
        val today = DateUtils.todayStartMillis()

        val totalFinanced = CurrencyFormatter.roundToTwoDecimals(plans.sumOf { it.totalPrice })
        val settledAmount = CurrencyFormatter.roundToTwoDecimals(plans.sumOf { it.paidAmount })
        val outstandingDues = CurrencyFormatter.roundToTwoDecimals(plans.sumOf { it.remainingDues })
        val settledFraction = if (totalFinanced <= 0.0) 0f else (settledAmount / totalFinanced).toFloat().coerceIn(0f, 1f)
        val settledPercent = ((settledFraction * 100f).toInt()).coerceIn(0, 100)

        val activePlans = plans.filter { !it.isFullySettled }
        val activePlansCount = activePlans.size

        // Provider breakdown based on remaining dues across active plans
        val totalRemainingForProviders = activePlans.sumOf { it.remainingDues }
        val providerSummaries = activePlans
            .groupBy { it.providerName }
            .map { (providerName, groupPlans) ->
                val rem = CurrencyFormatter.roundToTwoDecimals(groupPlans.sumOf { it.remainingDues })
                val colorHex = allProviders.firstOrNull {
                    it.name.equals(providerName, ignoreCase = true)
                }?.colorHex ?: groupPlans.firstOrNull()?.providerColorHex ?: "#0F5132"
                val ratio = if (totalRemainingForProviders > 0.0) {
                    (rem / totalRemainingForProviders).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                ProviderSummary(
                    providerName = providerName,
                    colorHex = colorHex,
                    activePlanCount = groupPlans.size,
                    remainingDues = rem,
                    shareRatio = ratio
                )
            }
            .sortedByDescending { it.remainingDues }

        // All unpaid installments sorted by due date
        val allUnpaidDueItems = plans.flatMap { plan ->
            plan.installments
                .filter { !it.isPaid }
                .map { inst ->
                    DueInstallmentItem(
                        plan = plan,
                        installment = inst,
                        status = inst.status(today)
                    )
                }
        }.sortedWith(compareBy<DueInstallmentItem> { it.installment.dueDateMillis }.thenBy { it.installment.index })

        val urgentItems = allUnpaidDueItems.filter {
            it.status == InstallmentStatus.OVERDUE || it.status == InstallmentStatus.DUE_TODAY
        }

        // Plans screen filtering
        val pQuery = local.plansSearchQuery.trim()
        val filteredPlans = plans.filter { plan ->
            val matchesProvider = local.plansProviderFilter == "All" ||
                plan.providerName.equals(local.plansProviderFilter, ignoreCase = true)
            val matchesQuery = pQuery.isEmpty() ||
                plan.itemName.contains(pQuery, ignoreCase = true) ||
                plan.category.contains(pQuery, ignoreCase = true) ||
                plan.providerName.contains(pQuery, ignoreCase = true)
            matchesProvider && matchesQuery
        }

        // Ledger screen filtering
        val lQuery = local.ledgerSearchQuery.trim()
        val txByPlan = transactions.groupBy { it.planId }

        val filteredLedgerPlans = plans.filter { plan ->
            val matchesStatus = plan.hasUnpaidStatus(local.ledgerStatusFilter, today)
            val planTxs = txByPlan[plan.id].orEmpty()
            val matchesQuery = lQuery.isEmpty() ||
                plan.itemName.contains(lQuery, ignoreCase = true) ||
                plan.providerName.contains(lQuery, ignoreCase = true) ||
                planTxs.any { it.paymentMethod.contains(lQuery, ignoreCase = true) }
            matchesStatus && matchesQuery
        }

        // History groups
        val historyGroups = txByPlan.map { (planId, planTxs) ->
            val matchingPlan = plans.firstOrNull { it.id == planId }
            val firstTx = planTxs.first()
            val providerName = matchingPlan?.providerName ?: firstTx.providerName
            val colorHex = allProviders.firstOrNull {
                it.name.equals(providerName, ignoreCase = true)
            }?.colorHex ?: matchingPlan?.providerColorHex ?: "#0F5132"
            PlanHistoryGroup(
                planId = planId,
                itemName = matchingPlan?.itemName ?: firstTx.planItemName,
                providerName = providerName,
                providerColorHex = colorHex,
                totalPaid = CurrencyFormatter.roundToTwoDecimals(planTxs.sumOf { it.amount }),
                transactions = planTxs.sortedByDescending { it.paidAtMillis }
            )
        }.sortedByDescending { group -> group.transactions.maxOfOrNull { it.paidAtMillis } ?: 0L }

        val filteredHistoryGroups = historyGroups.filter { group ->
            lQuery.isEmpty() ||
                group.itemName.contains(lQuery, ignoreCase = true) ||
                group.providerName.contains(lQuery, ignoreCase = true) ||
                group.transactions.any { it.paymentMethod.contains(lQuery, ignoreCase = true) }
        }

        val planDetail = local.planDetailId?.let { id -> plans.firstOrNull { it.id == id } }
        val ledgerDetail = local.ledgerDetailId?.let { id -> plans.firstOrNull { it.id == id } }
        val historyDetail = local.historyDetailPlanId?.let { id -> historyGroups.firstOrNull { it.planId == id } }
        val paymentPlan = local.paymentPlanId?.let { id -> plans.firstOrNull { it.id == id } }
        val paymentInst = if (paymentPlan != null && local.paymentInstallmentIndex != null) {
            paymentPlan.installments.firstOrNull { it.index == local.paymentInstallmentIndex && !it.isPaid }
        } else null

        DueHourUiState(
            selectedTab = local.selectedTab,
            userSettings = settings,
            customProviders = customProviders,
            allProviders = allProviders,
            plans = plans,
            transactions = transactions,
            totalFinanced = totalFinanced,
            settledAmount = settledAmount,
            outstandingDues = outstandingDues,
            settledFraction = settledFraction,
            settledPercent = settledPercent,
            activePlansCount = activePlansCount,
            providerSummaries = providerSummaries,
            upcomingInstallments = allUnpaidDueItems.take(4),
            urgentAlertItems = urgentItems,
            hasUrgentDueDot = urgentItems.isNotEmpty(),
            plansSearchQuery = local.plansSearchQuery,
            plansProviderFilter = local.plansProviderFilter,
            filteredPlans = filteredPlans,
            ledgerSearchQuery = local.ledgerSearchQuery,
            ledgerSubTab = local.ledgerSubTab,
            ledgerStatusFilter = local.ledgerStatusFilter,
            filteredLedgerPlans = filteredLedgerPlans,
            filteredHistoryGroups = filteredHistoryGroups,
            showNewPlanSheet = local.showNewPlanSheet,
            planDetailPlan = planDetail,
            ledgerDetailPlan = ledgerDetail,
            historyDetailGroup = historyDetail,
            paymentTargetPlan = paymentPlan,
            paymentTargetInstallment = paymentInst,
            showAddProviderSheet = local.showAddProviderSheet,
            showDueAlertsSheet = local.showDueAlertsSheet,
            isSubmitting = local.isSubmitting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DueHourUiState(userSettings = identityStore.getCachedSettings())
    )

    init {
        viewModelScope.launch {
            try {
                repository.ensureUserInitialized(identityStore.getCachedSettings())
            } catch (_: Exception) {
                // Offline persistence will sync when connectivity resumes
            }
        }
    }

    fun selectTab(tab: AppTab) {
        localUiState.update { it.copy(selectedTab = tab) }
    }

    fun updatePlansSearch(query: String) {
        localUiState.update { it.copy(plansSearchQuery = query) }
    }

    fun selectPlansProviderFilter(providerName: String) {
        localUiState.update { it.copy(plansProviderFilter = providerName) }
    }

    fun updateLedgerSearch(query: String) {
        localUiState.update { it.copy(ledgerSearchQuery = query) }
    }

    fun selectLedgerSubTab(subTab: LedgerSubTab) {
        localUiState.update { it.copy(ledgerSubTab = subTab) }
    }

    fun selectLedgerStatusFilter(filter: LedgerStatusFilter) {
        localUiState.update { it.copy(ledgerStatusFilter = filter) }
    }

    fun openNewPlanSheet() {
        localUiState.update { it.copy(showNewPlanSheet = true) }
    }

    fun closeNewPlanSheet() {
        localUiState.update { it.copy(showNewPlanSheet = false) }
    }

    fun openPlanDetail(planId: String) {
        localUiState.update { it.copy(planDetailId = planId) }
    }

    fun closePlanDetail() {
        localUiState.update { it.copy(planDetailId = null) }
    }

    fun openLedgerDetail(planId: String) {
        localUiState.update { it.copy(ledgerDetailId = planId) }
    }

    fun closeLedgerDetail() {
        localUiState.update { it.copy(ledgerDetailId = null) }
    }

    fun openHistoryDetail(planId: String) {
        localUiState.update { it.copy(historyDetailPlanId = planId) }
    }

    fun closeHistoryDetail() {
        localUiState.update { it.copy(historyDetailPlanId = null) }
    }

    fun openRecordPayment(planId: String, installmentIndex: Int) {
        localUiState.update {
            it.copy(
                paymentPlanId = planId,
                paymentInstallmentIndex = installmentIndex
            )
        }
    }

    fun closeRecordPayment() {
        localUiState.update {
            it.copy(paymentPlanId = null, paymentInstallmentIndex = null)
        }
    }

    fun openQuickPay() {
        val nearest = uiState.value.upcomingInstallments.firstOrNull()
        if (nearest == null) {
            _snackbarEvents.tryEmit("No pending installments to pay.")
        } else {
            openRecordPayment(nearest.plan.id, nearest.installment.index)
        }
    }

    fun openAddProviderSheet() {
        localUiState.update { it.copy(showAddProviderSheet = true) }
    }

    fun closeAddProviderSheet() {
        localUiState.update { it.copy(showAddProviderSheet = false) }
    }

    fun openDueAlertsSheet() {
        localUiState.update { it.copy(showDueAlertsSheet = true) }
    }

    fun closeDueAlertsSheet() {
        localUiState.update { it.copy(showDueAlertsSheet = false) }
    }

    fun createPlan(
        itemName: String,
        category: PlanCategory,
        provider: BnplProvider,
        frequency: PaymentFrequency,
        totalPrice: Double,
        totalInstallments: Int,
        purchaseDateMillis: Long = DateUtils.todayStartMillis()
    ) {
        val cleanName = itemName.trim()
        if (cleanName.isEmpty() || totalPrice <= 0.0 || totalInstallments < 2) {
            _snackbarEvents.tryEmit("Please enter a valid item name, price, and installments.")
            return
        }

        viewModelScope.launch {
            localUiState.update { it.copy(isSubmitting = true) }
            try {
                val normalizedPurchase = DateUtils.startOfDayMillis(purchaseDateMillis)
                val installments = ScheduleCalculator.generateInstallments(
                    totalPrice = totalPrice,
                    totalInstallments = totalInstallments,
                    frequency = frequency,
                    purchaseDateMillis = normalizedPurchase
                )
                val plan = PurchasePlan(
                    itemName = cleanName,
                    category = category.displayName,
                    providerName = provider.name,
                    providerColorHex = provider.colorHex,
                    frequency = frequency,
                    totalPrice = CurrencyFormatter.roundToTwoDecimals(totalPrice),
                    totalInstallments = totalInstallments,
                    purchaseDateMillis = normalizedPurchase,
                    installments = installments
                )
                repository.createPlan(plan)
                localUiState.update { it.copy(showNewPlanSheet = false, isSubmitting = false) }
                _snackbarEvents.tryEmit("Purchase plan \"$cleanName\" created.")
            } catch (e: Exception) {
                localUiState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.tryEmit("Failed to create plan: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun recordPayment(
        plan: PurchasePlan,
        installment: Installment,
        amount: Double,
        paymentMethod: String,
        notes: String,
        paidAtMillis: Long = System.currentTimeMillis()
    ) {
        val rounded = CurrencyFormatter.roundToTwoDecimals(amount)
        if (rounded <= 0.0 || rounded > installment.remainingAmount + 0.01) {
            _snackbarEvents.tryEmit("Enter an amount up to ${CurrencyFormatter.formatLkr(installment.remainingAmount)}.")
            return
        }

        viewModelScope.launch {
            localUiState.update { it.copy(isSubmitting = true) }
            try {
                repository.recordPayment(
                    plan = plan,
                    installmentIndex = installment.index,
                    amount = rounded.coerceAtMost(installment.remainingAmount),
                    paymentMethod = paymentMethod,
                    notes = notes,
                    paidAtMillis = paidAtMillis
                )
                localUiState.update {
                    it.copy(
                        paymentPlanId = null,
                        paymentInstallmentIndex = null,
                        isSubmitting = false
                    )
                }
                _snackbarEvents.tryEmit("Payment of ${CurrencyFormatter.formatLkr(rounded)} recorded.")
            } catch (e: Exception) {
                localUiState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.tryEmit("Failed to record payment: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun undoPaymentTransaction(transaction: PaymentTransaction) {
        viewModelScope.launch {
            localUiState.update { it.copy(isSubmitting = true) }
            try {
                val plan = uiState.value.plans.firstOrNull { it.id == transaction.planId }
                repository.undoPaymentTransaction(transaction, plan)
                localUiState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.tryEmit("Payment of ${CurrencyFormatter.formatLkr(transaction.amount)} reverted.")
            } catch (e: Exception) {
                localUiState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.tryEmit("Failed to undo payment: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun deletePlan(plan: PurchasePlan) {
        viewModelScope.launch {
            localUiState.update { it.copy(isSubmitting = true) }
            try {
                repository.deletePlan(plan.id)
                localUiState.update {
                    it.copy(
                        planDetailId = if (it.planDetailId == plan.id) null else it.planDetailId,
                        ledgerDetailId = if (it.ledgerDetailId == plan.id) null else it.ledgerDetailId,
                        historyDetailPlanId = if (it.historyDetailPlanId == plan.id) null else it.historyDetailPlanId,
                        isSubmitting = false
                    )
                }
                _snackbarEvents.tryEmit("\"${plan.itemName}\" deleted.")
            } catch (e: Exception) {
                localUiState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.tryEmit("Failed to delete plan: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    private val showWelcomeState = MutableStateFlow(!identityStore.hasCompletedOnboarding())
    val showWelcomeScreen: StateFlow<Boolean> = showWelcomeState.asStateFlow()

    fun completeOnboarding(userName: String) {
        val clean = userName.trim()
        if (clean.isEmpty()) return
        identityStore.setOnboardingCompleted(true)
        showWelcomeState.value = false
        updateUserName(clean)
    }

    fun updateUserName(newName: String) {
        val clean = newName.trim().ifEmpty { "Fintech User" }
        val updated = uiState.value.userSettings.copy(userName = clean)
        updateSettings(updated, successMessage = "Display name saved.")
    }

    fun updateTheme(themeMode: com.duehour.app.ui.theme.AppThemeMode) {
        val updated = uiState.value.userSettings.copy(selectedTheme = themeMode.name)
        updateSettings(updated, successMessage = "Theme switched to ${themeMode.displayName}.")
    }

    fun updateSettings(newSettings: UserSettings, successMessage: String? = null) {
        identityStore.saveCachedSettings(newSettings)
        viewModelScope.launch {
            try {
                repository.updateUserSettings(newSettings)
                if (successMessage != null) {
                    _snackbarEvents.tryEmit(successMessage)
                }
            } catch (e: Exception) {
                _snackbarEvents.tryEmit("Failed to save settings: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun addCustomProvider(name: String, colorHex: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            _snackbarEvents.tryEmit("Provider name is required.")
            return
        }
        val exists = uiState.value.allProviders.any { it.name.equals(clean, ignoreCase = true) }
        if (exists) {
            _snackbarEvents.tryEmit("\"$clean\" already exists.")
            return
        }
        viewModelScope.launch {
            localUiState.update { it.copy(isSubmitting = true) }
            try {
                repository.addCustomProvider(clean, colorHex)
                localUiState.update { it.copy(showAddProviderSheet = false, isSubmitting = false) }
                _snackbarEvents.tryEmit("Provider \"$clean\" added.")
            } catch (e: Exception) {
                localUiState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.tryEmit("Failed to add provider: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun deleteCustomProvider(provider: BnplProvider) {
        if (provider.isBuiltIn) return
        viewModelScope.launch {
            try {
                repository.deleteCustomProvider(provider.id)
                _snackbarEvents.tryEmit("Provider \"${provider.name}\" removed.")
            } catch (e: Exception) {
                _snackbarEvents.tryEmit("Failed to delete provider: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(message)
    }
}
