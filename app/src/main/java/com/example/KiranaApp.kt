package com.example

import android.app.Application
import com.example.core.PreferencesManager
import com.example.data.AppDatabase
import com.example.data.KiranaRepository
import com.example.data.OrderRepository
import com.google.firebase.FirebaseApp

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val repository: KiranaRepository by lazy { KiranaRepository(database) }
    val orderRepository: OrderRepository by lazy { OrderRepository(application, database) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(application) }
}

class KiranaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (_: Throwable) {
            // Safe guard if Firebase config is missing in an offline build
        }
        container = AppContainer(this)
    }
}
