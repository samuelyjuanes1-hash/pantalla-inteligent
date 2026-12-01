package com.samuel.pantalla.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.util.Locale

val Es: Locale = Locale.forLanguageTag("es-CO")

/** Hora actual que se actualiza justo al cambiar cada segundo. */
@Composable
fun rememberNow(): LocalDateTime {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
    return now
}

@Composable
fun WidgetLabel(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, null, tint = Palette.Tertiary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text.uppercase(Es), style = TextStyles.Label, maxLines = 1)
    }
}

/** Mensaje vacío o de permiso con una acción clara de recuperación. */
@Composable
fun HintBlock(title: String, body: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = TextStyles.BodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(body, style = TextStyles.Body, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            GlassCard(corner = 14.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), onClick = onAction) {
                Text(action, style = TextStyles.BodyStrong.copy(color = Palette.AccentSoft))
            }
        }
    }
}

@Composable
fun openNotificationAccess(): () -> Unit {
    val ctx = LocalContext.current
    return {
        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun openAppSettings(): () -> Unit {
    val ctx = LocalContext.current
    return {
        ctx.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

fun minutesLabel(minutes: Long): String = when {
    minutes < 1 -> "ahora"
    minutes < 60 -> "en $minutes min"
    else -> {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0L) "en $h h" else "en $h h $m min"
    }
}
