package com.duehour.app.data.model

import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils

enum class PlanCategory(val displayName: String) {
    ELECTRONICS("Electronics"),
    FASHION("Fashion"),
    GROCERIES("Groceries"),
    TRAVEL("Travel"),
    OTHER("Other");

    companion object {
        fun fromString(value: String): PlanCategory =
            entries.firstOrNull { it.displayName.equals(value, ignoreCase = true) } ?: OTHER
    }
}

enum class PaymentFrequency(val displayName: String, val firestoreKey: String) {
    MONTHLY("Monthly", "MONTHLY"),
    BI_WEEKLY("Bi-weekly (14 days)", "BI_WEEKLY"),
    WEEKLY("Weekly (7 days)", "WEEKLY");

    companion object {
        fun fromKey(key: String?): PaymentFrequency =
            entries.firstOrNull { it.firestoreKey == key || it.displayName == key } ?: MONTHLY
    }
}

enum class PaymentMethod(val displayName: String) {
    ONLINE_CARD("Online / Debit Card"),
    BANK_TRANSFER("Bank Transfer"),
    CASH("Cash"),
    APP_WALLET("App Wallet")
}

enum class InstallmentStatus(val label: String) {
    PAID("Paid"),
    UPCOMING("Upcoming"),
    DUE_SOON("Due Soon"),
    DUE_TODAY("Due Today"),
    OVERDUE("Overdue")
}

enum class LedgerStatusFilter(val label: String, val statusMatch: InstallmentStatus?) {
    ALL("All", null),
    UPCOMING("Upcoming", InstallmentStatus.UPCOMING),
    DUE_SOON("DueSoon", InstallmentStatus.DUE_SOON),
    DUE_TODAY("DueToday", InstallmentStatus.DUE_TODAY),
    OVERDUE("Overdue", InstallmentStatus.OVERDUE)
}

data class BnplProvider(
    val id: String = "",
    val name: String = "",
    val colorHex: String = "#0F5132",
    val isBuiltIn: Boolean = false
) {
    companion object {
        val defaultProviders = listOf(
            BnplProvider(id = "builtin_koko", name = "Koko", colorHex = "#C85A32", isBuiltIn = true),
            BnplProvider(id = "builtin_mintpay", name = "Mintpay", colorHex = "#0F5132", isBuiltIn = true),
            BnplProvider(id = "builtin_payzy", name = "Payzy", colorHex = "#1D4ED8", isBuiltIn = true)
        )

        val customColorSwatches = listOf(
            "#0F5132", // Forest Emerald
            "#C85A32", // Terracotta
            "#1D4ED8", // Cobalt
            "#B45309", // Amber Ochre
            "#0F766E", // Deep Teal
            "#991B1B", // Editorial Crimson
            "#374151", // Slate Charcoal
            "#6D28D9"  // Muted Plum
        )
    }
}

data class Installment(
    val index: Int = 1,
    val dueDateMillis: Long = 0L,
    val amountDue: Double = 0.0,
    val amountPaid: Double = 0.0,
    val paidAtMillis: Long? = null
) {
    val remainingAmount: Double
        get() = CurrencyFormatter.roundToTwoDecimals((amountDue - amountPaid).coerceAtLeast(0.0))

    val isPaid: Boolean
        get() = remainingAmount <= 0.009

    fun status(todayMillis: Long = DateUtils.todayStartMillis()): InstallmentStatus {
        if (isPaid) return InstallmentStatus.PAID
        val daysUntilDue = DateUtils.daysFromToday(dueDateMillis, todayMillis)
        return when {
            daysUntilDue < 0 -> InstallmentStatus.OVERDUE
            daysUntilDue == 0 -> InstallmentStatus.DUE_TODAY
            daysUntilDue in 1..3 -> InstallmentStatus.DUE_SOON
            else -> InstallmentStatus.UPCOMING
        }
    }
}

data class PurchasePlan(
    val id: String = "",
    val itemName: String = "",
    val category: String = PlanCategory.OTHER.displayName,
    val providerName: String = "Koko",
    val providerColorHex: String = "#C85A32",
    val frequency: PaymentFrequency = PaymentFrequency.MONTHLY,
    val totalPrice: Double = 0.0,
    val totalInstallments: Int = 3,
    val purchaseDateMillis: Long = 0L,
    val createdAt: Long = 0L,
    val installments: List<Installment> = emptyList()
) {
    val paidAmount: Double
        get() = CurrencyFormatter.roundToTwoDecimals(installments.sumOf { it.amountPaid })

    val remainingDues: Double
        get() = CurrencyFormatter.roundToTwoDecimals(
            (totalPrice - paidAmount).coerceAtLeast(0.0)
        )

    val downpaymentAmount: Double
        get() = CurrencyFormatter.roundToTwoDecimals(
            installments.firstOrNull()?.amountPaid ?: 0.0
        )

    val settledCount: Int
        get() = installments.count { it.isPaid }

    val isFullySettled: Boolean
        get() = remainingDues <= 0.009 && installments.isNotEmpty()

    val progressFraction: Float
        get() = if (totalPrice <= 0.0) 0f else (paidAmount / totalPrice).toFloat().coerceIn(0f, 1f)

    val nextUnpaidInstallment: Installment?
        get() = installments.filter { !it.isPaid }.minByOrNull { it.dueDateMillis }

    fun hasUnpaidStatus(filter: LedgerStatusFilter, todayMillis: Long = DateUtils.todayStartMillis()): Boolean {
        val target = filter.statusMatch ?: return true
        return installments.any { !it.isPaid && it.status(todayMillis) == target }
    }
}

data class PaymentTransaction(
    val id: String = "",
    val planId: String = "",
    val planItemName: String = "",
    val providerName: String = "",
    val installmentIndex: Int = 1,
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.ONLINE_CARD.displayName,
    val notes: String = "",
    val paidAtMillis: Long = 0L,
    val isInitialPayment: Boolean = false
)

enum class AppThemeMode(val displayName: String, val description: String) {
    SWISS_LEDGER("Swiss Ledger", "Warm Editorial & Classic Green"),
    CYBER_NEON("Cyber Neon", "Obsidian Black, Neon Cyan & Electric Violet"),
    PASTEL_LUXE("Pastel Luxe", "Neo-Glass, Soft Pastels & Rounded Cards"),
    OBSIDIAN_GOLD("Obsidian Gold", "Premium Dark Luxury with Rich Gold"),
    SUNSET_CORAL("Sunset Coral", "Warm Modern Coral & Deep Indigo")
}

data class UserSettings(
    val userName: String = "Fintech User",
    val notificationsEnabled: Boolean = true,
    val notify7DaysBefore: Boolean = true,
    val notify3DaysBefore: Boolean = true,
    val notify1DayBefore: Boolean = true,
    val notifyOnDueDate: Boolean = true,
    val notifyOverdue: Boolean = true,
    val selectedTheme: String = AppThemeMode.SWISS_LEDGER.name
)

data class DueInstallmentItem(
    val plan: PurchasePlan,
    val installment: Installment,
    val status: InstallmentStatus
)

data class ProviderSummary(
    val providerName: String,
    val colorHex: String,
    val activePlanCount: Int,
    val remainingDues: Double,
    val shareRatio: Float
)

data class PlanHistoryGroup(
    val planId: String,
    val itemName: String,
    val providerName: String,
    val providerColorHex: String,
    val totalPaid: Double,
    val transactions: List<PaymentTransaction>
)
