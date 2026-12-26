package com.example

import android.app.Application
import com.example.alerts.NotificationHelper
import com.example.audio.UiSoundEngine
import com.example.data.UserPreferencesRepository

class TodayApplication : Application() {
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var soundEngine: UiSoundEngine
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(this)
        soundEngine = UiSoundEngine(this)
        NotificationHelper.createNotificationChannels(this)
    }
}
