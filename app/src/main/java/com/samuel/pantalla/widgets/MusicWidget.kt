package com.samuel.pantalla.widgets

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.data.MusicRepo
import com.samuel.pantalla.data.MusicState
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.HintBlock
import com.samuel.pantalla.ui.components.WidgetLabel
import com.samuel.pantalla.ui.components.openNotificationAccess
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Tocadiscos: el disco gira mientras suena y el brazo baja con un resorte suave. */
@Composable
fun Turntable(state: MusicState, modifier: Modifier = Modifier) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(state.playing) {
        if (state.playing) {
            while (isActive) {
                rotation.snapTo(rotation.value % 360f)
                // Una vuelta cada 4 s: se nota que suena sin robar la atención.
                rotation.animateTo(rotation.value + 360f, tween(4000, easing = LinearEasing))
            }
        }
    }
    val armAngle by animateFloatAsState(
        targetValue = if (state.playing) 24f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessVeryLow),
        label = "arm"
    )
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val discSize = maxWidth * 0.86f
        // Disco con surcos
        Box(
            Modifier.size(discSize).align(Alignment.CenterStart)
                .graphicsLayer { rotationZ = rotation.value },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFF1F1F24), Color(0xFF0E0E11)), center = center, radius = r),
                    radius = r
                )
                var g = r * 0.42f
                while (g < r * 0.97f) {
                    drawCircle(Color.White.copy(alpha = 0.035f), radius = g, style = Stroke(1f))
                    g += r * 0.045f
                }
                // Reflejo de luz que gira con el disco
                rotate(35f) {
                    drawArc(
                        Color.White.copy(alpha = 0.06f), -20f, 40f, true,
                        topLeft = Offset(center.x - r, center.y - r), size = androidx.compose.ui.geometry.Size(r * 2, r * 2)
                    )
                }
            }
            val labelSize = discSize * 0.38f
            if (state.art != null) {
                Image(
                    state.art.asImageBitmap(), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(labelSize).clip(CircleShape)
                )
            } else {
                Box(Modifier.size(labelSize).clip(CircleShape).background(Palette.Accent), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(labelSize * 0.4f))
                }
            }
            Box(Modifier.size(8.dp).clip(CircleShape).background(Palette.Canvas))
        }
        // Brazo
        Canvas(Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.93f, size.height * 0.10f)
            rotate(armAngle, pivot) {
                val elbow = Offset(size.width * 0.90f, size.height * 0.58f)
                val head = Offset(size.width * 0.74f, size.height * 0.74f)
                drawLine(Color(0xFFD4D4D8), pivot, elbow, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFD4D4D8), elbow, head, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color(0xFFA1A1AA), radius = 5.dp.toPx(), center = head)
            }
            drawCircle(Color(0xFF3F3F46), radius = 9.dp.toPx(), center = pivot)
            drawCircle(Color(0xFFD4D4D8), radius = 4.dp.toPx(), center = pivot)
        }
    }
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun MusicWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val state by MusicRepo.state.collectAsState()
    val connected by NotificationsRepo.connected.collectAsState()
    var tick by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(state.playing) {
        while (state.playing) {
            tick = SystemClock.elapsedRealtime(); delay(500)
        }
    }
    LaunchedEffect(connected) { if (connected) MusicRepo.start(ctx) }

    if (!connected && !NotificationsRepo.isAccessGranted(ctx)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WidgetLabel("Música", Icons.Rounded.MusicNote)
            HintBlock("Activa el acceso a notificaciones", "Es lo que permite controlar Spotify desde aquí.", "Activar acceso", openNotificationAccess())
        }
        return
    }

    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Turntable(state, Modifier.fillMaxHeight())
        Spacer(Modifier.width(if (h >= 2) 20.dp else 14.dp))
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            WidgetLabel(if (state.playing) "Sonando" else if (state.available) "En pausa" else "Música")
            Column {
                Text(
                    state.title.ifEmpty { "Nada sonando" },
                    style = TextStyles.Title.copy(fontSize = if (h >= 2) 22.sp else 17.sp),
                    maxLines = if (h >= 2) 2 else 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    state.artist.ifEmpty { if (state.available) "" else "Toca para abrir Spotify" },
                    style = TextStyles.Body, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (h >= 2 && state.album.isNotBlank()) {
                    Text(state.album, style = TextStyles.Body.copy(color = Palette.Tertiary, fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (h >= 2 && state.durationMs > 0) {
                val pos = state.currentPosition(tick)
                Column {
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.12f))) {
                        Box(
                            Modifier.fillMaxWidth((pos.toFloat() / state.durationMs).coerceIn(0f, 1f)).height(3.dp)
                                .clip(RoundedCornerShape(2.dp)).background(Palette.Ink)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(fmt(pos), style = TextStyles.Label.copy(fontWeight = FontWeight.Normal))
                        Text(fmt(state.durationMs), style = TextStyles.Label.copy(fontWeight = FontWeight.Normal))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.SkipPrevious, "Anterior", size = 40.dp) { MusicRepo.previous() }
                GlassIconButton(
                    if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (state.playing) "Pausar" else "Reproducir",
                    size = 48.dp, filled = true
                ) {
                    if (state.available) MusicRepo.playPause() else MusicRepo.openPlayer(ctx)
                }
                GlassIconButton(Icons.Rounded.SkipNext, "Siguiente", size = 40.dp) { MusicRepo.next() }
            }
        }
    }
}
