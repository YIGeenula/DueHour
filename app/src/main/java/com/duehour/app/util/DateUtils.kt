package com.duehour.app.util

import com.duehour.app.data.model.PaymentFrequency
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {

    fun startOfDayMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun todayStartMillis(): Long = startOfDayMillis(System.currentTimeMillis())

    fun addInstallmentOffset(
        startMillis: Long,
        frequency: PaymentFrequency,
        stepIndex: Int
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(startMillis)
        }
        if (stepIndex > 0) {
            when (frequency) {
                PaymentFrequency.MONTHLY -> cal.add(Calendar.MONTH, stepIndex)
                PaymentFrequency.BI_WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, stepIndex * 14)
                PaymentFrequency.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, stepIndex * 7)
            }
        }
        return cal.timeInMillis
    }

    fun daysFromToday(targetMillis: Long, todayMillis: Long = todayStartMillis()): Int {
        val targetStart = startOfDayMillis(targetMillis)
        val diff = targetStart - todayMillis
        return TimeUnit.MILLISECONDS.toDays(diff).toInt()
    }

    fun formatUpperHeaderDate(timeMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("EEEE, MMM dd", Locale.US)
        return formatter.format(Date(timeMillis)).uppercase(Locale.US)
    }

    fun formatShortDate(timeMillis: Long): String {
        val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        return formatter.format(Date(timeMillis))
    }

    fun formatRelativeDueLabel(dueDateMillis: Long, todayMillis: Long = todayStartMillis()): String {
        val days = daysFromToday(dueDateMillis, todayMillis)
        return when {
            days < -1 -> "${-days} days overdue"
            days == -1 -> "1 day overdue"
            days == 0 -> "Due today"
            days == 1 -> "Due tomorrow"
            days <= 7 -> "In $days days"
            else -> formatShortDate(dueDateMillis)
        }
    }
}
