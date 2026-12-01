package com.samuel.pantalla.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.samuel.pantalla.data.MusicRepo
import com.samuel.pantalla.data.NotificationsRepo

/** Lee las notificaciones del teléfono y da acceso a los controles de música. */
class NotificationService : NotificationListenerService() {
    override fun onListenerConnected() {
        NotificationsRepo.setConnected(true)
        refresh()
        MusicRepo.start(this)
    }

    override fun onListenerDisconnected() {
        NotificationsRepo.setConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun refresh() {
        val active = runCatching { activeNotifications }.getOrNull()
        NotificationsRepo.update(this, active)
    }
}
