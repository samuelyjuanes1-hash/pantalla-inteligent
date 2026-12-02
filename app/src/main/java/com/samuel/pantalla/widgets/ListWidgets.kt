package com.samuel.pantalla.widgets

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.data.CalEvent
import com.samuel.pantalla.data.CalendarRepo
import com.samuel.pantalla.data.NotifItem
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.data.Speech
import com.samuel.pantalla.voice.AppNav
import com.samuel.pantalla.ui.components.Es
import com.samuel.pantalla.ui.components.EmptyState
import com.samuel.pantalla.ui.components.PillButton
import com.samuel.pantalla.ui.components.WidgetScaffold
import com.samuel.pantalla.ui.components.WidgetLabel
import com.samuel.pantalla.ui.components.minutesLabel
import com.samuel.pantalla.ui.components.openAppSettings
import com.samuel.pantalla.ui.components.openNotificationAccess
import com.samuel.pantalla.ui.components.rememberNow
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val hm = DateTimeFormatter.ofPattern("HH:mm")

private fun Long.toLocalTime(allDay: Boolean) =
    Instant.ofEpochMilli(this).atZone(if (allDay) ZoneOffset.UTC else ZoneId.systemDefault()).toLocalDateTime()

@Composable
fun AgendaWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val now = rememberNow()
    var events by remember { mutableStateOf<List<CalEvent>>(emptyList()) }
    var granted by remember { mutableStateOf(CalendarRepo.hasPermission(ctx)) }
    LaunchedEffect(Unit) {
        while (true) {
            granted = CalendarRepo.hasPermission(ctx)
            events = CalendarRepo.events(ctx, LocalDate.now(), 7)
            delay(60_000)
        }
    }
    val today = LocalDate.now()
    val todays = events.filter { it.begin.toLocalTime(it.allDay).toLocalDate() == today && (it.allDay || it.end > System.currentTimeMillis()) }
    val next = todays.firstOrNull { !it.allDay && it.begin > System.currentTimeMillis() }
    val openCalendar = {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setData(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    val countdownText = next?.let { minutesLabel((it.begin - System.currentTimeMillis()) / 60_000) }
    WidgetScaffold(
        "Agenda de hoy", Icons.Rounded.Event,
        trailing = if (countdownText != null) ({ Text(countdownText, style = TextStyles.Label.copy(color = Palette.AccentSoft)) }) else null,
        footer = {
            if (!granted) PillButton("Dar permiso", onClick = openAppSettings())
            else PillButton("Abrir calendario", onClick = openCalendar)
        }
    ) {
        if (!granted) {
            EmptyState("Sin acceso al calendario", "Permite leer el calendario para ver tus eventos.")
            return@WidgetScaffold
        }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (h >= 2 && w >= 2) WeekStrip(events, now.toLocalDate())
            if (todays.isEmpty()) {
                EmptyState("Día libre", "No tienes más eventos hoy.")
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(todays, key = { it.id.toString() + it.begin }) { e -> EventRow(e, onClick = openCalendar) }
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(events: List<CalEvent>, today: LocalDate) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (0 until 7).forEach { i ->
            val d = today.plusDays(i.toLong())
            val has = events.any { it.begin.toLocalTime(it.allDay).toLocalDate() == d }
            val isToday = i == 0
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(d.format(DateTimeFormatter.ofPattern("EEEEE", Es)).uppercase(Es), style = TextStyles.Label)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.size(30.dp).clip(CircleShape)
                        .background(if (isToday) Palette.Ink else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        d.dayOfMonth.toString(),
                        style = TextStyles.BodyStrong.copy(color = if (isToday) Palette.Canvas else Palette.Ink, fontSize = 14.sp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(if (has) Palette.AccentSoft else Color.Transparent))
            }
        }
    }
}

@Composable
private fun EventRow(e: CalEvent, onClick: () -> Unit) {
    val start = e.begin.toLocalTime(e.allDay)
    val end = e.end.toLocalTime(e.allDay)
    val running = !e.allDay && System.currentTimeMillis() in e.begin..e.end
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (running) Palette.Accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(3.dp).height(32.dp).clip(RoundedCornerShape(2.dp)).background(Color(e.color).copy(alpha = 1f)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = TextStyles.BodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (e.allDay) "Todo el día" else "${start.format(hm)} – ${end.format(hm)}" + if (e.location.isNotBlank()) " · ${e.location}" else "",
                style = TextStyles.Body.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (running) Text("Ahora", style = TextStyles.Label.copy(color = Palette.AccentSoft))
    }
}

@Composable
private fun NotificationList(items: List<NotifItem>, compact: Boolean) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items, key = { it.key }) { n ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .clickable(remember { MutableInteractionSource() }, null) { runCatching { n.contentIntent?.send() } }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (n.icon != null) {
                    Image(n.icon.asImageBitmap(), null, Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)))
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(n.app, style = TextStyles.Label, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            Instant.ofEpochMilli(n.time).atZone(ZoneId.systemDefault()).format(hm),
                            style = TextStyles.Label
                        )
                    }
                    Text(n.title, style = TextStyles.BodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (n.text.isNotBlank()) {
                        Text(n.text, style = TextStyles.Body.copy(fontSize = 13.sp), maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Resumen: cuántas notificaciones hay por app y las 3 últimas. La lista completa está en su propia página. */
@Composable
fun NotificationsWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val items by NotificationsRepo.items.collectAsState()
    val connected by NotificationsRepo.connected.collectAsState()
    val list = items.filterNot { it.isMail }
    val noAccess = !connected && !NotificationsRepo.isAccessGranted(ctx)
    WidgetScaffold(
        "Notificaciones", Icons.Rounded.Notifications,
        trailing = if (list.isNotEmpty()) ({ Text(list.size.toString(), style = TextStyles.Label.copy(color = Palette.AccentSoft, fontWeight = FontWeight.SemiBold)) }) else null,
        footer = {
            if (noAccess) PillButton("Activar acceso", onClick = openNotificationAccess())
            else PillButton("Ver todas", accent = list.isNotEmpty()) { AppNav.request.value = "notifications" }
        },
    ) {
        when {
            noAccess -> EmptyState("Activa el acceso a notificaciones", "Así la pantalla muestra tus avisos y controla la música.")
            list.isEmpty() -> EmptyState("Todo al día", "No hay notificaciones pendientes.")
            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val byApp = list.groupBy { it.app }.entries.sortedByDescending { it.value.size }
                Text(
                    byApp.take(3).joinToString("  ·  ") { "${it.key} ${it.value.size}" },
                    style = TextStyles.Label, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                NotificationList(list.take(if (h >= 2) 3 else 1), compact = true)
            }
        }
    }
}

enum class MailSource(val title: String, val pkg: String?, val appName: String) {
    ALL("Correo nuevo", null, "Gmail"),
    GMAIL("Gmail", "com.google.android.gm", "Gmail"),
    OUTLOOK("Outlook", "com.microsoft.office.outlook", "Outlook"),
}

@Composable
fun MailWidget(w: Int, h: Int, source: MailSource = MailSource.ALL) {
    val ctx = LocalContext.current
    val items by NotificationsRepo.items.collectAsState()
    val connected by NotificationsRepo.connected.collectAsState()
    val mails = items.filter { if (source.pkg == null) it.isMail else it.pkg == source.pkg }
    val noAccess = !connected && !NotificationsRepo.isAccessGranted(ctx)
    val openApp = {
        val pkg = source.pkg ?: mails.firstOrNull()?.pkg ?: "com.google.android.gm"
        ctx.packageManager.getLaunchIntentForPackage(pkg)
            ?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        Unit
    }
    WidgetScaffold(
        source.title, if (source == MailSource.OUTLOOK) Icons.Rounded.AlternateEmail else Icons.Rounded.Mail,
        trailing = if (mails.isNotEmpty()) ({ Text(mails.size.toString(), style = TextStyles.Label.copy(color = Palette.AccentSoft, fontWeight = FontWeight.SemiBold)) }) else null,
        footer = {
            if (noAccess) PillButton("Activar acceso", onClick = openNotificationAccess())
            else {
                PillButton("Abrir ${source.appName}", onClick = openApp)
                if (mails.isNotEmpty() && w >= 2) PillButton("Leer", icon = Icons.Rounded.VolumeUp) {
                    Speech.speak(mails.take(5).joinToString(". ") { "De ${it.title}: ${it.text.take(140)}" })
                }
            }
        },
    ) {
        when {
            noAccess -> EmptyState("Activa el acceso a notificaciones", "Los correos nuevos de ${source.appName} llegan aquí.")
            mails.isEmpty() -> EmptyState("Bandeja al día", "No hay correos nuevos sin leer.")
            else -> NotificationList(mails, compact = h < 2)
        }
    }
}
