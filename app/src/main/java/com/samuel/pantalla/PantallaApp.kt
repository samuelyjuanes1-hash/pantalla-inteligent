package com.samuel.pantalla

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.samuel.pantalla.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PantallaApp : Application() {
    lateinit var store: Store
        private set

    /** Corrutinas que deben sobrevivir a una pantalla (guardar historial, etc.). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        instance = this
        store = Store(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Recordatorios", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    companion object {
        const val CHANNEL_REMINDERS = "recordatorios"
        lateinit var instance: PantallaApp
            private set
    }
}
