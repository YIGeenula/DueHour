package com.duehour.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.duehour.app.data.model.UserSettings
import java.util.UUID

class DeviceIdentityStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    fun hasCompletedOnboarding(): Boolean {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false)
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
    }

    fun saveCachedSettings(settings: UserSettings) {
        prefs.edit()
            .putString(KEY_USER_NAME, settings.userName)
            .putBoolean(KEY_NOTIF_ENABLED, settings.notificationsEnabled)
            .putBoolean(KEY_NOTIF_7D, settings.notify7DaysBefore)
            .putBoolean(KEY_NOTIF_3D, settings.notify3DaysBefore)
            .putBoolean(KEY_NOTIF_1D, settings.notify1DayBefore)
            .putBoolean(KEY_NOTIF_DUE, settings.notifyOnDueDate)
            .putBoolean(KEY_NOTIF_OVERDUE, settings.notifyOverdue)
            .putString(KEY_SELECTED_THEME, settings.selectedTheme)
            .apply()
    }

    fun getCachedSettings(): UserSettings {
        return UserSettings(
            userName = prefs.getString(KEY_USER_NAME, "Fintech User") ?: "Fintech User",
            notificationsEnabled = prefs.getBoolean(KEY_NOTIF_ENABLED, true),
            notify7DaysBefore = prefs.getBoolean(KEY_NOTIF_7D, true),
            notify3DaysBefore = prefs.getBoolean(KEY_NOTIF_3D, true),
            notify1DayBefore = prefs.getBoolean(KEY_NOTIF_1D, true),
            notifyOnDueDate = prefs.getBoolean(KEY_NOTIF_DUE, true),
            notifyOverdue = prefs.getBoolean(KEY_NOTIF_OVERDUE, true),
            selectedTheme = prefs.getString(KEY_SELECTED_THEME, "LIGHT") ?: "LIGHT"
        )
    }

    companion object {
        private const val PREFS_NAME = "duehour_identity_prefs"
        private const val KEY_DEVICE_ID = "device_uuid"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_NOTIF_ENABLED = "notif_enabled"
        private const val KEY_NOTIF_7D = "notif_7d"
        private const val KEY_NOTIF_3D = "notif_3d"
        private const val KEY_NOTIF_1D = "notif_1d"
        private const val KEY_NOTIF_DUE = "notif_due"
        private const val KEY_NOTIF_OVERDUE = "notif_overdue"
        private const val KEY_SELECTED_THEME = "selected_theme"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
    }
}
