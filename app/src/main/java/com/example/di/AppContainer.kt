package com.example.di

import android.content.Context
import com.example.ai.FirebaseLifeAssistantService
import com.example.ai.LifeAssistantGateway
import com.example.data.local.LifeRadarDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.LifeRadarRepository
import com.example.notifications.NotificationHelper

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: LifeRadarDatabase by lazy {
        LifeRadarDatabase.getInstance(appContext)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(appContext)
    }

    val repository: LifeRadarRepository by lazy {
        LifeRadarRepository(database, notificationHelper)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val assistantService: LifeAssistantGateway by lazy {
        FirebaseLifeAssistantService()
    }
}
