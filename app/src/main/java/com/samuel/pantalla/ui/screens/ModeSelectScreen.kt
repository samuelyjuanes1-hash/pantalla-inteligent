package com.samuel.pantalla.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuel.pantalla.ui.components.Es
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.rememberNow
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.ui.theme.ClockFonts
import com.samuel.pantalla.ui.theme.clockFont
import com.samuel.pantalla.ui.theme.style
import com.samuel.pantalla.widgets.GlassDialog
import java.time.format.DateTimeFormatter

enum class Mode { WORK, CAR }

fun greetingText(hour: Int) = when (hour) {
    in 5..11 -> "Buenos días"
    in 12..18 -> "Buenas tardes"
    else -> "Buenas noches"
}

/** Pantalla de entrada: a la izquierda la hora, a la derecha los dos modos. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModeSelectScreen(onSelect: (Mode) -> Unit) {
    val now = rememberNow()
    val greeting = greetingText(now.hour)
    val store = PantallaApp.instance.store
    val fontId by store.clockFont.collectAsState(initial = null)
    val font = clockFont(fontId)
    var picking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (picking) {
        FontPickerDialog(font.id, onDismiss = { picking = false }) { id ->
            scope.launch { store.setClockFont(id) }
            picking = false
        }
    }
    Row(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 28.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1.1f)) {
            Text(greeting + ", Samuel", style = TextStyles.Body.copy(color = Palette.Secondary))
            // Mantener presionado el reloj para cambiar la tipografía
            Text(
                "%02d:%02d".format(now.hour, now.minute),
                style = font.style(112f),
                modifier = Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                    onClick = {}, onLongClick = { picking = true }
                ).padding(vertical = 6.dp)
            )
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Es)).replaceFirstChar { it.titlecase(Es) },
                style = TextStyles.Body
            )
            Spacer(Modifier.height(20.dp))
            Text("¿Dónde vas a usar la pantalla?", style = TextStyles.Title.copy(fontWeight = FontWeight.Medium))
            Spacer(Modifier.height(6.dp))
            Text("Mantén presionada la hora para cambiar su estilo", style = TextStyles.Label)
        }
        Row(Modifier.weight(1f).fillMaxHeight(0.78f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ModeCard(
                "Trabajo", "Correo, agenda, música y notas en tu escritorio",
                Icons.Rounded.WorkOutline, Palette.Accent, index = 0, modifier = Modifier.weight(1f)
            ) { onSelect(Mode.WORK) }
            ModeCard(
                "Carro", "Mapa, música y mensajes por voz",
                Icons.Rounded.DirectionsCar, Palette.Warning, index = 1, modifier = Modifier.weight(1f)
            ) { onSelect(Mode.CAR) }
        }
    }
}

@Composable
private fun ModeCard(
    title: String, subtitle: String, icon: ImageVector, color: Color, index: Int,
    modifier: Modifier, onClick: () -> Unit,
) {
    // Entrada escalonada con resorte (sin rebote)
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(80L * index)
        appear.animateTo(1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessLow))
    }
    GlassCard(
        modifier.fillMaxHeight().graphicsLayer {
            alpha = appear.value
            translationY = (1f - appear.value) * 40f
        },
        corner = 32.dp, padding = PaddingValues(22.dp), onClick = onClick
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = color, modifier = Modifier.size(28.dp)) }
            Column {
                Text(title, style = TextStyles.display(34, FontWeight.SemiBold))
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = TextStyles.Body)
            }
        }
    }
}

@Composable
private fun FontPickerDialog(currentId: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val now = rememberNow()
    GlassDialog(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Estilo del reloj", style = TextStyles.Title)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 300.dp)
            ) {
                items(ClockFonts) { f ->
                    val selected = f.id == currentId
                    GlassCard(
                        corner = 18.dp, tint = if (selected) Palette.Accent else Color.White,
                        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { onPick(f.id) }
                    ) {
                        Column {
                            Text("%02d:%02d".format(now.hour, now.minute), style = f.style(40f), maxLines = 1, softWrap = false)
                            Spacer(Modifier.height(4.dp))
                            Text(f.name, style = TextStyles.Label)
                        }
                    }
                }
            }
        }
    }
}
