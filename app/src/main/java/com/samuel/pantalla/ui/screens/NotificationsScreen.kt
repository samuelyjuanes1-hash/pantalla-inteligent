package com.samuel.pantalla.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.data.NotifItem
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.data.Speech
import com.samuel.pantalla.service.NotificationService
import com.samuel.pantalla.ui.components.EmptyState
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.PillButton
import com.samuel.pantalla.ui.components.SelahMicButton
import com.samuel.pantalla.ui.components.openNotificationAccess
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import com.samuel.pantalla.voice.VoiceEngine
import com.samuel.pantalla.widgets.GlassDialog
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val hm = DateTimeFormatter.ofPattern("HH:mm")
val QUICK_REPLIES = listOf("Voy manejando, te escribo al llegar", "Llego en 10 minutos", "Ya voy en camino", "Ahora no puedo, te llamo luego")

fun readAloud(n: NotifItem) {
    Speech.speak(if (n.isMessage) "${n.title} dice: ${n.text}" else "${n.app}. ${n.title}. ${n.text}")
}

/** Todas las notificaciones en una página: escuchar, responder (frases rápidas o dictado), abrir y descartar. */
@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val ctx = LocalContext.current
    val items by NotificationsRepo.items.collectAsState()
    val connected by NotificationsRepo.connected.collectAsState()
    var replyingTo by remember { mutableStateOf<NotifItem?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.Rounded.ArrowBack, "Volver", size = 44.dp, onClick = onBack)
            Spacer(Modifier.width(14.dp))
            Text("Notificaciones", style = TextStyles.Title)
            Spacer(Modifier.width(10.dp))
            if (items.isNotEmpty()) Text(items.size.toString(), style = TextStyles.Label.copy(color = Palette.AccentSoft, fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.weight(1f))
            if (items.isNotEmpty()) {
                PillButton("Leer todas", icon = Icons.Rounded.VolumeUp) {
                    Speech.speak(items.take(8).joinToString(". ") { "${it.app}: ${it.title}. ${it.text.take(120)}" })
                }
                Spacer(Modifier.width(8.dp))
            }
            SelahMicButton()
        }
        Spacer(Modifier.height(12.dp))
        when {
            !connected && !NotificationsRepo.isAccessGranted(ctx) -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EmptyState("Activa el acceso a notificaciones", "Así puedo leerlas, responderlas y descartarlas.")
                PillButton("Activar acceso", onClick = openNotificationAccess())
            }
            items.isEmpty() -> EmptyState("Todo al día", "No tienes notificaciones.")
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { it.key }) { n -> NotificationCard(n, onReply = { replyingTo = n }) }
            }
        }
    }
    replyingTo?.let { n -> ReplyDialog(n) { replyingTo = null } }
}

@Composable
fun NotificationCard(n: NotifItem, onReply: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), corner = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (n.icon != null) {
                    Image(n.icon.asImageBitmap(), null, Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)))
                    Spacer(Modifier.width(8.dp))
                }
                Text(n.app.uppercase(), style = TextStyles.Label, maxLines = 1, modifier = Modifier.weight(1f))
                Text(Instant.ofEpochMilli(n.time).atZone(ZoneId.systemDefault()).format(hm), style = TextStyles.Label)
            }
            Text(n.title, style = TextStyles.BodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (n.text.isNotBlank()) Text(n.text, style = TextStyles.Body.copy(fontSize = 14.sp), maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.VolumeUp, "Escuchar", size = 40.dp) { readAloud(n) }
                if (n.replyAction != null) GlassIconButton(Icons.Rounded.Reply, "Responder", size = 40.dp, onClick = onReply)
                if (n.contentIntent != null) GlassIconButton(Icons.Rounded.OpenInNew, "Abrir", size = 40.dp) { runCatching { n.contentIntent.send() } }
                Spacer(Modifier.weight(1f))
                GlassIconButton(Icons.Rounded.Close, "Descartar", size = 40.dp) { NotificationService.dismiss(n.key) }
            }
        }
    }
}

/** Responder: frases rápidas o dictar el mensaje con Selah. */
@Composable
fun ReplyDialog(n: NotifItem, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var dictated by remember { mutableStateOf<String?>(null) }
    GlassDialog(onDismiss = onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Responder a ${n.title}", style = TextStyles.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(n.text, style = TextStyles.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val d = dictated
            if (d != null) {
                GlassCard(Modifier.fillMaxWidth(), corner = 16.dp, padding = PaddingValues(16.dp)) {
                    Text("“$d”", style = TextStyles.BodyStrong)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Enviar", accent = true) {
                        val ok = NotificationsRepo.reply(ctx, n, d)
                        Speech.speak(if (ok) "Enviado a ${n.title}" else "No pude enviarlo")
                        onClose()
                    }
                    PillButton("Dictar de nuevo", icon = Icons.Rounded.Mic) { VoiceEngine.dictate { dictated = it } }
                }
            } else {
                PillButton("Dictar respuesta", icon = Icons.Rounded.Mic, modifier = Modifier.fillMaxWidth()) {
                    VoiceEngine.dictate { dictated = it }
                }
                QUICK_REPLIES.forEach { r ->
                    GlassCard(Modifier.fillMaxWidth(), corner = 16.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), onClick = {
                        val ok = NotificationsRepo.reply(ctx, n, r)
                        Speech.speak(if (ok) "Respuesta enviada a ${n.title}" else "No pude enviar la respuesta")
                        onClose()
                    }) { Text(r, style = TextStyles.BodyStrong) }
                }
            }
        }
    }
}
