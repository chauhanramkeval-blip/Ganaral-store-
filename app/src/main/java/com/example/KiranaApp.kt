package com.example

import android.app.Application
import com.example.core.PreferencesManager
import com.example.data.AppDatabase
import com.example.data.KiranaRepository

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val repository: KiranaRepository by lazy { KiranaRepository(database) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(application) }
}

class KiranaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
