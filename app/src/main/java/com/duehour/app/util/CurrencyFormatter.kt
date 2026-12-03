package com.duehour.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

object CurrencyFormatter {
    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    private val twoDecimalFormat = DecimalFormat("#,##0.00", symbols)
    private val wholeFormat = DecimalFormat("#,##0", symbols)

    fun roundToTwoDecimals(amount: Double): Double {
        return (amount * 100.0).roundToLong() / 100.0
    }

    fun toCents(amount: Double): Long {
        return (amount * 100.0).roundToLong()
    }

    fun fromCents(cents: Long): Double {
        return cents / 100.0
    }

    fun formatLkr(
        amount: Double,
        showPrefix: Boolean = true,
        showDecimals: Boolean = true
    ): String {
        val safeAmount = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val formattedNumber = if (showDecimals) {
            twoDecimalFormat.format(safeAmount)
        } else {
            wholeFormat.format(safeAmount)
        }
        return if (showPrefix) "LKR $formattedNumber" else formattedNumber
    }

    fun formatPlainInput(amount: Double): String {
        return String.format(Locale.US, "%.2f", roundToTwoDecimals(amount))
    }
}
