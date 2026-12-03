package com.duehour.app.util

import com.duehour.app.data.model.Installment
import com.duehour.app.data.model.PaymentFrequency

object ScheduleCalculator {

    fun generateInstallments(
        totalPrice: Double,
        totalInstallments: Int,
        frequency: PaymentFrequency,
        purchaseDateMillis: Long = DateUtils.todayStartMillis()
    ): List<Installment> {
        if (totalPrice <= 0.0 || totalInstallments < 2) return emptyList()

        val totalCents = CurrencyFormatter.toCents(totalPrice)
        if (totalCents <= 0L) return emptyList()

        val baseCents = totalCents / totalInstallments
        val remainderCents = (totalCents % totalInstallments).toInt()
        val normalizedPurchase = DateUtils.startOfDayMillis(purchaseDateMillis)

        return (1..totalInstallments).map { index ->
            val extraCent = if (index > totalInstallments - remainderCents) 1L else 0L
            val amount = CurrencyFormatter.fromCents(baseCents + extraCent)
            val dueMillis = DateUtils.addInstallmentOffset(normalizedPurchase, frequency, index - 1)
            val isFirst = index == 1
            Installment(
                index = index,
                dueDateMillis = dueMillis,
                amountDue = amount,
                amountPaid = if (isFirst) amount else 0.0,
                paidAtMillis = if (isFirst) System.currentTimeMillis() else null
            )
        }
    }
}
