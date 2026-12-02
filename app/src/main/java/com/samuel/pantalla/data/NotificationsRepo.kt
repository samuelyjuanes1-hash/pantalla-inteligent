package com.samuel.pantalla.data

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.content.Context
import android.graphics.Bitmap
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class NotifItem(
    val key: String,
    val pkg: String,
    val app: String,
    val title: String,
    val text: String,
    val time: Long,
    val icon: Bitmap?,
    val contentIntent: PendingIntent?,
    val replyAction: Notification.Action? = null,
) {
    val isMail: Boolean get() = pkg in MAIL_APPS
    val isMessage: Boolean get() = pkg in MESSAGE_APPS
}

val MESSAGE_APPS = setOf(
    "com.whatsapp",
    "com.whatsapp.w4b",
    "org.telegram.messenger",
    "com.google.android.apps.messaging",
    "com.samsung.android.messaging",
    "com.facebook.orca",
)

val MAIL_APPS = setOf(
    "com.google.android.gm",
    "com.microsoft.office.outlook",
    "com.samsung.android.email.provider",
    "com.yahoo.mobile.client.android.mail",
)

/** Notificaciones activas del teléfono, alimentadas por NotificationService. */
object NotificationsRepo {
    private val _items = MutableStateFlow<List<NotifItem>>(emptyList())
    val items: StateFlow<List<NotifItem>> = _items

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    fun isAccessGranted(ctx: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun setConnected(value: Boolean) {
        _connected.value = value
        if (!value) _items.value = emptyList()
    }

    /** Responde un mensaje con la acción de respuesta rápida de la app (como Android Auto). */
    fun reply(ctx: Context, item: NotifItem, text: String): Boolean {
        val action = item.replyAction ?: return false
        val inputs = action.remoteInputs ?: return false
        val results = Bundle().apply { inputs.forEach { putCharSequence(it.resultKey, text) } }
        val intent = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        RemoteInput.addResultsToIntent(inputs, intent, results)
        return runCatching { action.actionIntent.send(ctx, 0, intent); true }.getOrDefault(false)
    }

    fun update(ctx: Context, active: Array<StatusBarNotification>?) {
        val pm = ctx.packageManager
        _items.value = (active ?: emptyArray())
            .filter { sbn ->
                val n = sbn.notification
                sbn.packageName != ctx.packageName &&
                    !sbn.isOngoing &&
                    (n.flags and Notification.FLAG_GROUP_SUMMARY) == 0 &&
                    (n.extras.getCharSequence(Notification.EXTRA_TITLE) != null ||
                        n.extras.getCharSequence(Notification.EXTRA_TEXT) != null)
            }
            .sortedByDescending { it.postTime }
            .map { sbn ->
                val e = sbn.notification.extras
                val app = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                }.getOrDefault(sbn.packageName)
                val big = e.getCharSequence(Notification.EXTRA_BIG_TEXT)
                NotifItem(
                    key = sbn.key,
                    pkg = sbn.packageName,
                    app = app,
                    title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                    text = (big ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty(),
                    time = sbn.postTime,
                    icon = runCatching {
                        pm.getApplicationIcon(sbn.packageName).let { d ->
                            val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
                            val c = android.graphics.Canvas(bmp)
                            d.setBounds(0, 0, 64, 64)
                            d.draw(c)
                            bmp
                        }
                    }.getOrNull(),
                    contentIntent = sbn.notification.contentIntent,
                    replyAction = sbn.notification.actions?.firstOrNull { a -> a.remoteInputs?.isNotEmpty() == true },
                )
            }
    }
}
