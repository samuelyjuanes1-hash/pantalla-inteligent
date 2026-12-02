package com.samuel.pantalla.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.NotifItem
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.data.Place
import com.samuel.pantalla.data.Speech
import com.samuel.pantalla.ui.components.EmptyState
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.PillButton
import com.samuel.pantalla.ui.components.WidgetScaffold
import com.samuel.pantalla.ui.components.openNotificationAccess
import com.samuel.pantalla.ui.screens.ReplyDialog
import com.samuel.pantalla.ui.screens.readAloud
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import com.samuel.pantalla.voice.VoiceEngine
import kotlinx.coroutines.launch

/** Abre la navegación de Google Maps hacia una dirección (al lado, si la pantalla está dividida). */
fun navigateTo(ctx: Context, address: String) {
    val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(address)))
        .setPackage("com.google.android.apps.maps")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
    runCatching { ctx.startActivity(nav) }.onFailure {
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(address))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** Guarda en el historial y navega. */
fun goTo(ctx: Context, address: String) {
    val a = address.trim()
    if (a.isBlank()) return
    PantallaApp.instance.appScope.launch { PantallaApp.instance.store.addHistory(a) }
    navigateTo(ctx, a)
}

fun placeIcon(name: String) = when (name) { "Casa" -> Icons.Rounded.Home; "Trabajo" -> Icons.Rounded.Work; else -> Icons.Rounded.Place }

@Composable
fun MessagesWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val items by NotificationsRepo.items.collectAsState()
    val connected by NotificationsRepo.connected.collectAsState()
    val msgs = items.filter { it.isMessage }
    var replyingTo by remember { mutableStateOf<NotifItem?>(null) }
    val noAccess = !connected && !NotificationsRepo.isAccessGranted(ctx)
    WidgetScaffold(
        "Mensajes", Icons.Rounded.Chat,
        trailing = if (msgs.isNotEmpty()) ({ Text(msgs.size.toString(), style = TextStyles.Label.copy(color = Palette.AccentSoft)) }) else null,
        footer = when {
            noAccess -> ({ PillButton("Activar acceso", onClick = openNotificationAccess()) })
            msgs.isNotEmpty() && h >= 2 -> ({
                PillButton("Leer todos", icon = Icons.Rounded.VolumeUp) {
                    Speech.speak(msgs.take(5).joinToString(". ") { "${it.title} dice: ${it.text}" })
                }
            })
            else -> null
        }
    ) {
        when {
            noAccess -> EmptyState("Activa el acceso a notificaciones", "Para leer y responder WhatsApp y SMS.")
            msgs.isEmpty() -> EmptyState("Sin mensajes nuevos")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(msgs, key = { it.key }) { m ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.05f))
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (m.icon != null && w >= 2) {
                            Image(m.icon.asImageBitmap(), null, Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)))
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(m.title, style = TextStyles.BodyStrong.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(m.text, style = TextStyles.Body.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        GlassIconButton(Icons.Rounded.VolumeUp, "Escuchar", size = 40.dp) { readAloud(m) }
                        if (m.replyAction != null) {
                            Spacer(Modifier.width(6.dp))
                            GlassIconButton(Icons.Rounded.Reply, "Responder", size = 40.dp) { replyingTo = m }
                        }
                    }
                }
            }
        }
    }
    replyingTo?.let { m -> ReplyDialog(m) { replyingTo = null } }
}

/** Casa, Trabajo y últimos destinos: un toque abre Google Maps. */
@Composable
fun PlacesWidget(w: Int, h: Int) {
    val store = PantallaApp.instance.store
    val places by store.places.collectAsState(initial = emptyList())
    val history by store.history.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Int?>(null) }
    val ctx = LocalContext.current
    WidgetScaffold("Destinos", Icons.Rounded.Navigation) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rows = if (w >= 2) places.chunked(2) else places.map { listOf(it) }
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { p ->
                        val i = places.indexOf(p)
                        GlassCard(
                            Modifier.weight(1f), corner = 18.dp, padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            onClick = { if (p.address.isBlank()) editing = i else goTo(ctx, p.address) },
                            onLongClick = { editing = i }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(placeIcon(p.name), null, tint = Palette.AccentSoft, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, style = TextStyles.BodyStrong.copy(fontSize = 15.sp), maxLines = 1)
                                    Text(if (p.address.isBlank()) "Toca para guardar" else "Ir ahora", style = TextStyles.Label, maxLines = 1)
                                }
                                Icon(if (p.address.isBlank()) Icons.Rounded.Edit else Icons.Rounded.Navigation, null, tint = Palette.Tertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            if (h >= 2) history.take(4).forEach { a -> HistoryRow(a, onGo = { goTo(ctx, a) }) }
        }
    }
    editing?.let { i ->
        val p = places.getOrNull(i) ?: return@let
        DestinationDialog(title = "Dirección de ${p.name}", initial = p.address, onDismiss = { editing = null }) { address ->
            scope.launch { store.savePlaces(places.mapIndexed { j, x -> if (j == i) Place(x.name, address) else x }) }
            editing = null
        }
    }
}

@Composable
fun HistoryRow(address: String, onGo: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    GlassCard(Modifier.fillMaxWidth(), corner = 16.dp, fill = 0.06f, padding = PaddingValues(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), onClick = onGo) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.History, null, tint = Palette.Tertiary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(address, style = TextStyles.BodyStrong.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
    }
}

@Composable
fun AddressField(value: String, onChange: (String) -> Unit, onGo: () -> Unit, modifier: Modifier = Modifier, placeholder: String = "¿A dónde vamos?") {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        placeholder = { Text(placeholder, style = TextStyles.Body, maxLines = 1) },
        textStyle = TextStyles.BodyStrong,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.Mic, "Dictar dirección", size = 40.dp) {
                    VoiceEngine.dictate { t -> if (!t.isNullOrBlank()) { onChange(t); } }
                }
                Spacer(Modifier.width(6.dp))
                if (value.isNotBlank()) {
                    GlassIconButton(Icons.Rounded.Navigation, "Ir", size = 40.dp, filled = true, onClick = onGo)
                    Spacer(Modifier.width(6.dp))
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Palette.Accent, unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
            focusedTextColor = Palette.Ink, unfocusedTextColor = Palette.Ink, cursorColor = Palette.Accent,
            focusedContainerColor = Color.White.copy(alpha = 0.06f), unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
        ),
        shape = RoundedCornerShape(22.dp), singleLine = true, modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun DestinationDialog(title: String, initial: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    GlassDialog(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(title, style = TextStyles.Title)
            AddressField(text, { text = it }, onGo = { if (text.isNotBlank()) onDone(text.trim()) }, placeholder = "Dirección o lugar, ej: Calle 80 # 30-15")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PillButton("Cancelar", onClick = onDismiss)
                PillButton("Listo", accent = true) { if (text.isNotBlank()) onDone(text.trim()) }
            }
        }
    }
}
