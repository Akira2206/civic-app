package com.example.civicissuesystem

import android.app.Application
import com.example.civicissuesystem.data.SettingsManager
import com.example.civicissuesystem.data.SocketManager
import com.example.civicissuesystem.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        // MOVED: Initialize SettingsManager FIRST
        SettingsManager.init(this)

        // Initialize SocketManager with Context
        SocketManager.init(this)

        // Create the notification channel when the app starts
        NotificationHelper.createNotificationChannel(this)

        startKoin {
            androidLogger()
            androidContext(this@MainApplication)
            modules(appModule)
        }
    }
}