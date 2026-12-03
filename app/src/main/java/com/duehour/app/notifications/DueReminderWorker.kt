package com.duehour.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.duehour.app.data.local.DeviceIdentityStore
import com.duehour.app.data.remote.FirestoreRepository
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils
import java.util.concurrent.TimeUnit

class DueReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = DeviceIdentityStore(applicationContext)
        val deviceId = store.getOrCreateDeviceId()
        val repository = FirestoreRepository(deviceId)

        val settings = try {
            repository.fetchSettingsOnce().also { store.saveCachedSettings(it) }
        } catch (_: Exception) {
            store.getCachedSettings()
        }

        if (!settings.notificationsEnabled) return Result.success()
        if (!NotificationHelper.hasNotificationPermission(applicationContext)) return Result.success()

        val plans = try {
            repository.fetchPlansOnce()
        } catch (_: Exception) {
            return Result.retry()
        }

        val today = DateUtils.todayStartMillis()
        var notifIndex = 100

        for (plan in plans) {
            for (inst in plan.installments) {
                if (inst.isPaid) continue
                val days = DateUtils.daysFromToday(inst.dueDateMillis, today)
                val formattedAmount = CurrencyFormatter.formatLkr(inst.remainingAmount)
                val message: Pair<String, String>? = when {
                    days < 0 && settings.notifyOverdue -> {
                        "Overdue: ${plan.itemName}" to
                            "Installment #${inst.index} ($formattedAmount via ${plan.providerName}) is ${-days} day(s) past due."
                    }
                    days == 0 && settings.notifyOnDueDate -> {
                        "Due Today: ${plan.itemName}" to
                            "Installment #${inst.index} ($formattedAmount via ${plan.providerName}) is due today."
                    }
                    days == 1 && settings.notify1DayBefore -> {
                        "Due Tomorrow: ${plan.itemName}" to
                            "Installment #${inst.index} ($formattedAmount via ${plan.providerName}) is due tomorrow."
                    }
                    days == 3 && settings.notify3DaysBefore -> {
                        "Upcoming in 3 Days: ${plan.itemName}" to
                            "Installment #${inst.index} ($formattedAmount via ${plan.providerName}) is due on ${DateUtils.formatShortDate(inst.dueDateMillis)}."
                    }
                    days == 7 && settings.notify7DaysBefore -> {
                        "Upcoming in 7 Days: ${plan.itemName}" to
                            "Installment #${inst.index} ($formattedAmount via ${plan.providerName}) is due on ${DateUtils.formatShortDate(inst.dueDateMillis)}."
                    }
                    else -> null
                }

                if (message != null) {
                    NotificationHelper.showNotification(
                        context = applicationContext,
                        notificationId = notifIndex++,
                        title = message.first,
                        body = message.second
                    )
                }
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "duehour_daily_reminders"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DueReminderWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
