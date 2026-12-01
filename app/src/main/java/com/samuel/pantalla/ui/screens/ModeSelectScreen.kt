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
import java.time.format.DateTimeFormatter

enum class Mode { WORK, CAR }

/** Pantalla de entrada: a la izquierda la hora, a la derecha los dos modos. */
@Composable
fun ModeSelectScreen(onSelect: (Mode) -> Unit) {
    val now = rememberNow()
    val greeting = when (now.hour) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    Row(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 28.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1.1f)) {
            Text(greeting + ", Samuel", style = TextStyles.Body.copy(color = Palette.Secondary))
            Text("%02d:%02d".format(now.hour, now.minute), style = TextStyles.display(112, FontWeight.Light))
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Es)).replaceFirstChar { it.titlecase(Es) },
                style = TextStyles.Body
            )
            Spacer(Modifier.height(20.dp))
            Text("¿Dónde vas a usar la pantalla?", style = TextStyles.Title.copy(fontWeight = FontWeight.Medium))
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
