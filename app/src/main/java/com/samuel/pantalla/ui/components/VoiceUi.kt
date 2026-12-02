package com.samuel.pantalla.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import com.samuel.pantalla.voice.VoiceEngine
import com.samuel.pantalla.voice.VoiceState
import kotlinx.coroutines.launch

/** Orbe de Selah: respira cuando piensa y crece con tu voz cuando escucha. */
@Composable
fun SelahOrb(size: Dp, level: Float, state: VoiceState) {
    val t = rememberInfiniteTransition(label = "orb")
    val breathe by t.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "b")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = androidx.compose.animation.core.LinearEasing)), label = "s")
    val voice by animateFloatAsState(1f + level * 0.35f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), label = "v")
    val scale = if (state == VoiceState.LISTENING) voice else breathe
    Canvas(Modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = spin }) {
        val r = this.size.minDimension / 2
        drawCircle(Brush.radialGradient(listOf(Palette.AccentSoft, Palette.Accent, Color(0xFF14B8A6).copy(alpha = 0.6f), Color.Transparent), center = Offset(r * 0.8f, r * 0.8f), radius = r * 1.2f), radius = r)
        drawCircle(Color.White.copy(alpha = 0.25f), radius = r * 0.35f, center = Offset(r * 0.7f, r * 0.7f))
    }
}

/** Panel flotante de Selah con lo que escuchó y su respuesta. */
@Composable
fun BoxScope.SelahOverlay() {
    val ui by VoiceEngine.ui.collectAsState()
    val visible = ui.state == VoiceState.LISTENING || ui.state == VoiceState.THINKING || ui.state == VoiceState.ANSWERING
    AnimatedVisibility(
        visible, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
        enter = fadeIn(spring(dampingRatio = 1f)) + slideInVertically(spring(dampingRatio = 1f)) { it / 2 },
        exit = fadeOut(spring(dampingRatio = 1f)) + slideOutVertically(spring(dampingRatio = 1f)) { it / 2 },
    ) {
        Row(
            Modifier.widthIn(min = 320.dp, max = 620.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Palette.PanelSolid)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(32.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelahOrb(46.dp, ui.level, ui.state)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    when (ui.state) {
                        VoiceState.LISTENING -> if (ui.dictating) "DICTANDO…" else "SELAH TE ESCUCHA"
                        VoiceState.THINKING -> "SELAH"
                        else -> "SELAH"
                    },
                    style = TextStyles.Label.copy(color = Palette.AccentSoft)
                )
                if (ui.heard.isNotBlank()) Text("“${ui.heard}”", style = TextStyles.BodyStrong.copy(fontSize = 17.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                else if (ui.state == VoiceState.LISTENING) Text("Habla ahora…", style = TextStyles.Body)
                if (ui.answer.isNotBlank()) Text(ui.answer, style = TextStyles.Body, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            GlassIconButton(Icons.Rounded.Close, "Cerrar", size = 40.dp) { VoiceEngine.cancel() }
        }
    }
}

/** Botón de micrófono: tocar = hablar con Selah; mantener = activar o apagar la escucha continua. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SelahMicButton(size: Dp = 44.dp) {
    val ui by VoiceEngine.ui.collectAsState()
    val store = PantallaApp.instance.store
    val alwaysOn by store.voiceAlwaysOn.collectAsState(initial = true)
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val active = ui.state == VoiceState.LISTENING
    Box(
        Modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (active) Palette.Accent else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (alwaysOn) Palette.AccentSoft.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f), CircleShape)
            .combinedClickable(
                interactionSource = interaction, indication = null,
                onClick = { VoiceEngine.talkNow() },
                onLongClick = {
                    val on = !alwaysOn
                    scope.launch { store.setVoiceAlwaysOn(on) }
                    VoiceEngine.setAlwaysOn(on)
                    com.samuel.pantalla.data.Speech.speak(if (on) "Te escucho cuando digas Selah" else "Dejo de escuchar. Toca el micrófono para hablarme")
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(if (alwaysOn || active) Icons.Rounded.Mic else Icons.Rounded.MicOff, "Hablar con Selah", tint = Palette.Ink, modifier = Modifier.size(size * 0.48f))
    }
}
