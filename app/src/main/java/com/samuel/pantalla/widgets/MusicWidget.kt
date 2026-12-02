package com.samuel.pantalla.widgets

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.data.MusicRepo
import com.samuel.pantalla.data.MusicState
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.ui.components.EmptyState
import com.samuel.pantalla.ui.components.FitToBox
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.PillButton
import com.samuel.pantalla.ui.components.WidgetScaffold
import com.samuel.pantalla.ui.components.openNotificationAccess
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.delay

/** Fondo del widget de música: la carátula difuminada tiñe el vidrio con sus colores. */
@Composable
fun BoxScope.MusicBackdrop() {
    val state by MusicRepo.state.collectAsState()
    val art = state.art ?: return
    Image(
        art.asImageBitmap(), null, contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize().blur(48.dp),
        alpha = 0.55f
    )
    Box(
        Modifier.matchParentSize().background(
            Brush.verticalGradient(listOf(Color(0x33000000), Color(0x99000000)))
        )
    )
}

@Composable
fun AlbumArt(state: MusicState, modifier: Modifier = Modifier, corner: Dp = 18.dp) {
    Box(
        modifier.aspectRatio(1f).clip(RoundedCornerShape(corner)).background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        if (state.art != null) {
            Image(state.art.asImageBitmap(), state.album, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = Palette.Tertiary, modifier = Modifier.fillMaxSize(0.4f))
        }
    }
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressBar(state: MusicState, tick: Long) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val pos = state.currentPosition(tick)
    val fraction = if (state.durationMs > 0) (pos.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    Column {
        Slider(
            value = if (dragging) dragValue else fraction,
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = {
                MusicRepo.seekTo((dragValue * state.durationMs).toLong()); dragging = false
            },
            enabled = state.durationMs > 0,
            colors = SliderDefaults.colors(
                thumbColor = Palette.Ink, activeTrackColor = Palette.Ink,
                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                disabledThumbColor = Color.Transparent, disabledInactiveTrackColor = Color.White.copy(alpha = 0.12f)
            ),
            thumb = { Box(Modifier.size(14.dp).clip(CircleShape).background(Palette.Ink)) },
            modifier = Modifier.fillMaxWidth().height(28.dp)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmt(if (dragging) (dragValue * state.durationMs).toLong() else pos), style = TextStyles.Label.copy(fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"))
            Text(fmt(state.durationMs), style = TextStyles.Label.copy(fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"))
        }
    }
}

@Composable
fun Controls(state: MusicState, full: Boolean, big: Dp = 52.dp) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        if (full) ToggleIcon(Icons.Rounded.Shuffle, "Aleatorio", state.shuffle) { MusicRepo.toggleShuffle() }
        GlassIconButton(Icons.Rounded.SkipPrevious, "Anterior", size = 42.dp) { MusicRepo.previous() }
        GlassIconButton(
            if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            if (state.playing) "Pausar" else "Reproducir", size = big, filled = true
        ) { if (state.available) MusicRepo.playPause() else MusicRepo.openPlayer(ctx) }
        GlassIconButton(Icons.Rounded.SkipNext, "Siguiente", size = 42.dp) { MusicRepo.next() }
        if (full) ToggleIcon(if (state.repeat == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Repetir", state.repeat != 0) { MusicRepo.cycleRepeat() }
    }
}

@Composable
private fun ToggleIcon(icon: ImageVector, desc: String, active: Boolean, onClick: () -> Unit) {
    Box(contentAlignment = Alignment.BottomCenter) {
        GlassIconButton(icon, desc, size = 40.dp, onClick = onClick)
        if (active) Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(Palette.AccentSoft))
    }
}

@Composable
fun rememberMusicTick(state: MusicState): Long {
    var tick by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(state.playing) {
        while (state.playing) {
            tick = SystemClock.elapsedRealtime(); delay(500)
        }
    }
    return tick
}

/** Reproductor tipo tarjeta: carátula, canción, barra de progreso y controles completos. */
@Composable
fun MusicWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val state by MusicRepo.state.collectAsState()
    val connected by NotificationsRepo.connected.collectAsState()
    val tick = rememberMusicTick(state)
    LaunchedEffect(connected) { if (connected) MusicRepo.start(ctx) }

    if (!connected && !NotificationsRepo.isAccessGranted(ctx)) {
        WidgetScaffold("Música", Icons.Rounded.MusicNote, footer = { PillButton("Activar acceso", onClick = openNotificationAccess()) }) {
            EmptyState("Activa el acceso a notificaciones", "Es lo que permite controlar Spotify desde aquí.")
        }
        return
    }

    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        AlbumArt(state, Modifier.fillMaxHeight(), corner = if (h >= 2) 22.dp else 16.dp)
        Spacer(Modifier.width(if (h >= 2) 20.dp else 14.dp))
        FitToBox(Modifier.weight(1f).fillMaxHeight()) {
            Column(verticalArrangement = Arrangement.spacedBy(if (h >= 2) 10.dp else 4.dp)) {
                Column {
                    Text(
                        state.title.ifEmpty { "Nada sonando" },
                        style = TextStyles.Title.copy(fontSize = if (h >= 2) 22.sp else 17.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = if (h >= 2) 2 else 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        state.artist.ifEmpty { if (state.available) " " else "Toca play para abrir Spotify" },
                        style = TextStyles.Body.copy(color = Palette.Ink.copy(alpha = 0.7f)), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (h >= 2) ProgressBar(state, tick)
                Controls(state, full = h >= 2, big = if (h >= 2) 54.dp else 46.dp)
            }
        }
    }
}
