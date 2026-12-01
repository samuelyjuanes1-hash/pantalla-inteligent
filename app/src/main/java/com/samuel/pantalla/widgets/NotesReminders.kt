package com.samuel.pantalla.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.Reminder
import com.samuel.pantalla.data.ReminderScheduler
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.HintBlock
import com.samuel.pantalla.ui.components.WidgetLabel
import com.samuel.pantalla.ui.components.minutesLabel
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
private fun WidgetHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WidgetLabel(title, icon, Modifier.weight(1f))
        GlassIconButton(Icons.Rounded.Add, "Agregar", size = 34.dp, onClick = onAdd)
    }
}

@Composable
fun NotesWidget(w: Int, h: Int) {
    val store = PantallaApp.instance.store
    val notes by store.notes.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WidgetHeader("Notas", Icons.Rounded.StickyNote2) { adding = true }
        if (notes.isEmpty()) {
            HintBlock("Sin notas", if (w * h > 1) "Toca + para escribir una idea rápida." else "Toca + para anotar.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(notes, key = { it.id }) { n ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.04f))
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(n.text, style = TextStyles.BodyStrong.copy(fontSize = 14.sp), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (w * h > 1) {
                            Box(
                                Modifier.size(36.dp).clickable(remember { MutableInteractionSource() }, null) {
                                    scope.launch { store.deleteNote(n.id) }
                                },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.Close, "Borrar nota", tint = Palette.Tertiary, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }
        }
    }
    if (adding) {
        TextEntryDialog("Nueva nota", "Escribe la nota", onDismiss = { adding = false }) { text ->
            scope.launch { store.addNote(text) }
            adding = false
        }
    }
}

@Composable
fun GlassDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(28.dp))
                .background(Palette.PanelSolid)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) { content() }
    }
}

@Composable
private fun DialogActions(confirm: String, enabled: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
        GlassCard(corner = 16.dp, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 12.dp), onClick = onDismiss) {
            Text("Cancelar", style = TextStyles.BodyStrong.copy(color = Palette.Secondary))
        }
        GlassCard(
            corner = 16.dp, tint = if (enabled) Palette.Accent else Color.White,
            padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            onClick = if (enabled) onConfirm else null
        ) {
            Text(confirm, style = TextStyles.BodyStrong.copy(color = if (enabled) Palette.Ink else Palette.Tertiary))
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Palette.Accent,
    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
    focusedTextColor = Palette.Ink,
    unfocusedTextColor = Palette.Ink,
    cursorColor = Palette.Accent,
)

@Composable
fun TextEntryDialog(title: String, placeholder: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    GlassDialog(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(title, style = TextStyles.Title)
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text(placeholder, style = TextStyles.Body) },
                textStyle = TextStyles.BodyStrong,
                colors = fieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            DialogActions("Guardar", text.isNotBlank(), onDismiss) { onSave(text.trim()) }
        }
    }
}

private val hm = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun RemindersWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val store = PantallaApp.instance.store
    val all by store.reminders.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val visible = all.filter { !it.done || now - it.at < 60 * 60_000L }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WidgetHeader("Recordatorios", Icons.Rounded.Alarm) { adding = true }
        if (visible.isEmpty()) {
            HintBlock("Nada pendiente", if (w * h > 1) "Toca + y elige la hora del aviso." else "Toca + para crear uno.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visible, key = { it.id }) { r ->
                    val at = Instant.ofEpochMilli(r.at).atZone(ZoneId.systemDefault()).toLocalDateTime()
                    val isToday = at.toLocalDate() == LocalDate.now()
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.04f))
                            .clickable(remember { MutableInteractionSource() }, null) {
                                scope.launch {
                                    ReminderScheduler.cancel(ctx, r)
                                    store.updateReminder(r.id) { if (it.done) null else it.copy(done = true) }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(20.dp).clip(CircleShape)
                                .background(if (r.done) Palette.Success else Color.Transparent)
                                .border(1.5.dp, if (r.done) Palette.Success else Palette.Tertiary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { if (r.done) Icon(Icons.Rounded.Check, null, tint = Palette.Canvas, modifier = Modifier.size(14.dp)) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                r.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = TextStyles.BodyStrong.copy(
                                    fontSize = 14.sp,
                                    textDecoration = if (r.done) TextDecoration.LineThrough else null,
                                    color = if (r.done) Palette.Tertiary else Palette.Ink
                                )
                            )
                            Text(
                                (if (isToday) "Hoy " else at.format(DateTimeFormatter.ofPattern("d MMM ", com.samuel.pantalla.ui.components.Es))) + at.format(hm) +
                                    if (!r.done && r.at > now) " · " + minutesLabel((r.at - now) / 60_000) else "",
                                style = TextStyles.Body.copy(fontSize = 12.sp), maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
    if (adding) {
        ReminderDialog(onDismiss = { adding = false }) { text, at ->
            val r = Reminder(System.currentTimeMillis(), text, at)
            scope.launch {
                store.addReminder(r)
                ReminderScheduler.schedule(ctx, r)
            }
            adding = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var text by remember { mutableStateOf("") }
    val nowTime = LocalTime.now().plusMinutes(30)
    val timeState = rememberTimePickerState(initialHour = nowTime.hour, initialMinute = nowTime.minute, is24Hour = true)
    var quickMinutes by remember { mutableStateOf<Int?>(null) }
    GlassDialog(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Nuevo recordatorio", style = TextStyles.Title)
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text("¿Qué te recuerdo?", style = TextStyles.Body) },
                textStyle = TextStyles.BodyStrong, colors = fieldColors(),
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10 to "En 10 min", 30 to "En 30 min", 60 to "En 1 hora", 180 to "En 3 horas").forEach { (m, label) ->
                    val selected = quickMinutes == m
                    GlassCard(
                        corner = 14.dp, tint = if (selected) Palette.Accent else Color.White,
                        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        onClick = { quickMinutes = if (selected) null else m }
                    ) { Text(label, style = TextStyles.BodyStrong.copy(fontSize = 14.sp)) }
                }
            }
            if (quickMinutes == null) {
                Text("O elige la hora", style = TextStyles.Label)
                TimeInput(state = timeState)
            }
            DialogActions("Guardar", text.isNotBlank(), onDismiss) {
                val at = quickMinutes?.let { System.currentTimeMillis() + it * 60_000L } ?: run {
                    var dt = LocalDateTime.of(LocalDate.now(), LocalTime.of(timeState.hour, timeState.minute))
                    if (dt.isBefore(LocalDateTime.now())) dt = dt.plusDays(1)
                    dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                onSave(text.trim(), at)
            }
        }
    }
}
