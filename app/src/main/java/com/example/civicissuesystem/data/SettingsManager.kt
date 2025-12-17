package com.example.civicissuesystem.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SettingsManager {
    private const val PREFS_NAME = "app_settings"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"

    private var prefs: SharedPreferences? = null

    // State flows for reactive updates
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Load saved preferences
        val savedDarkMode = prefs?.getBoolean(KEY_DARK_MODE, false) ?: false
        val savedNotifications = prefs?.getBoolean(KEY_NOTIFICATIONS_ENABLED, true) ?: true

        _isDarkMode.value = savedDarkMode
        _notificationsEnabled.value = savedNotifications

        Log.d("SettingsManager", "Initialized - Dark Mode: $savedDarkMode, Notifications: $savedNotifications")
    }

    fun setDarkMode(enabled: Boolean) {
        Log.d("SettingsManager", "Setting dark mode to: $enabled")
        _isDarkMode.value = enabled
        prefs?.edit()?.putBoolean(KEY_DARK_MODE, enabled)?.apply()
    }

    fun setNotifications(enabled: Boolean) {
        Log.d("SettingsManager", "Setting notifications to: $enabled")
        _notificationsEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled)?.apply()
    }

    // Keep these for backwards compatibility
    fun getDarkMode(): Boolean = _isDarkMode.value
    fun getNotificationsEnabled(): Boolean = _notificationsEnabled.value

    // Remove the toggle functions to avoid confusion - use set functions instead
}