package com.colgateTotal77.tracker

import android.app.Application
import androidx.room.Room
import com.colgateTotal77.tracker.core.ProductClassifier
import com.colgateTotal77.tracker.core.dataStore
import com.colgateTotal77.tracker.core.database.AppDatabase
import com.colgateTotal77.tracker.screens.overview.OverviewPreferences
import com.colgateTotal77.tracker.screens.settings.SettingsPreferences

class TrackerApplication : Application() {
    val database by lazy {
        Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "tracker_database"
        )
            .addCallback(AppDatabase.CALLBACK)
            .addMigrations()
            .build()
    }

    val expenseDao by lazy { database.expenseDao() }
    val incomeDao by lazy { database.incomeDao() }
    val exchangeDao by lazy { database.exchangeDao() }

    val overviewPreferencesRepository by lazy { OverviewPreferences(dataStore) }
    val settingsPreferencesRepository by lazy { SettingsPreferences(dataStore) }
    val productClassifier by lazy { ProductClassifier(this) }
}