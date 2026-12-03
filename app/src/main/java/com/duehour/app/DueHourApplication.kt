package com.duehour.app

import android.app.Application
import com.duehour.app.notifications.DueReminderWorker
import com.duehour.app.notifications.NotificationHelper

class DueHourApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        DueReminderWorker.schedule(this)
    }
}
