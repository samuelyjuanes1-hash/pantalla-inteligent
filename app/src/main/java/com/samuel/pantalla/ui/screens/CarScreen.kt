package com.samuel.pantalla.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.MusicRepo
import com.samuel.pantalla.data.NotifItem
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.data.Place
import com.samuel.pantalla.data.Speech
import com.samuel.pantalla.ui.components.EmptyState
import com.samuel.pantalla.ui.components.FitToBox
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.PillButton
import com.samuel.pantalla.ui.components.WidgetScaffold
import com.samuel.pantalla.ui.components.openNotificationAccess
import com.samuel.pantalla.ui.components.rememberNow
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import com.samuel.pantalla.widgets.AlbumArt
import com.samuel.pantalla.widgets.Controls
import com.samuel.pantalla.widgets.GlassDialog
import com.samuel.pantalla.widgets.MusicBackdrop
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File
import kotlin.math.roundToInt

private val QUICK_REPLIES = listOf("Voy manejando, te escribo al llegar", "Llego en 10 minutos", "Ya voy en camino", "Ahora no puedo, te llamo luego")

/** Abre la navegación de Google Maps hacia una dirección. */
fun navigateTo(ctx: Context, address: String) {
    val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(address)))
        .setPackage("com.google.android.apps.maps")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
    runCatching { ctx.startActivity(nav) }.onFailure {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(address))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/**
 * Modo Carro: el mapa ocupa casi dos tercios de la pantalla; a la derecha música,
 * mensajes con respuesta rápida y destinos favoritos. Todo con botones grandes.
 */
@Composable
fun CarScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val now = rememberNow()
    var speedKmh by remember { mutableFloatStateOf(0f) }
    var asking by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Mapa principal
        Box(Modifier.weight(1.75f).fillMaxHeight().clip(RoundedCornerShape(28.dp))) {
            CarMap(onSpeed = { speedKmh = it })
            // Velocidad
            GlassCard(Modifier.align(Alignment.TopStart).padding(12.dp), corner = 20.dp, tint = Palette.Canvas, fill = 0.78f, padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(speedKmh.roundToInt().toString(), style = TextStyles.display(40, FontWeight.Medium))
                    Text("km/h", style = TextStyles.Label)
                }
            }
            // Buscar destino
            GlassCard(
                Modifier.align(Alignment.BottomStart).padding(12.dp).fillMaxWidth(0.6f),
                corner = 24.dp, tint = Palette.Canvas, fill = 0.78f, padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                onClick = { asking = true }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, null, tint = Palette.AccentSoft, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("¿A dónde vamos?", style = TextStyles.BodyStrong.copy(fontSize = 17.sp))
                }
            }
        }
        // Columna lateral
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassCard(corner = 22.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), onClick = onBack) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DirectionsCar, null, tint = Palette.Warning, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Carro", style = TextStyles.BodyStrong.copy(fontSize = 14.sp))
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("%02d:%02d".format(now.hour, now.minute), style = TextStyles.display(30, FontWeight.Normal))
            }
            GlassCard(Modifier.fillMaxWidth().weight(1f), backdrop = { MusicBackdrop() }) { CarMusic() }
            GlassCard(Modifier.fillMaxWidth().weight(1.15f)) { CarMessages() }
            CarPlaces()
        }
    }
    if (asking) {
        DestinationDialog(title = "¿A dónde vamos?", initial = "", onDismiss = { asking = false }) { address ->
            asking = false
            navigateTo(PantallaApp.instance, address)
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun CarMap(onSpeed: (Float) -> Unit) {
    val ctx = LocalContext.current
    val hasFine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = ctx.packageName
            osmdroidBasePath = File(ctx.filesDir, "osmdroid")
            osmdroidTileCache = File(ctx.cacheDir, "osmdroid-tiles")
        }
        MapView(ctx).apply {
            // Mapa oscuro (CARTO) para no deslumbrar de noche
            setTileSource(
                XYTileSource(
                    "CartoOscuro", 1, 19, 256, ".png",
                    arrayOf(
                        "https://a.basemaps.cartocdn.com/dark_all/",
                        "https://b.basemaps.cartocdn.com/dark_all/",
                        "https://c.basemaps.cartocdn.com/dark_all/",
                    ),
                    "© OpenStreetMap, © CARTO"
                )
            )
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(16.5)
            controller.setCenter(GeoPoint(4.7110, -74.0721))
            if (hasFine) {
                val overlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), this)
                overlay.enableMyLocation()
                overlay.enableFollowLocation()
                overlays.add(overlay)
            }
        }
    }
    DisposableEffect(Unit) {
        mapView.onResume()
        val lm = ctx.getSystemService(LocationManager::class.java)
        val listener = LocationListener { loc: Location -> onSpeed(if (loc.hasSpeed()) loc.speed * 3.6f else 0f) }
        if (hasFine) runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper()) }
        onDispose {
            runCatching { lm.removeUpdates(listener) }
            mapView.onPause()
            mapView.onDetach()
        }
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        if (hasFine) {
            GlassIconButton(
                Icons.Rounded.MyLocation, "Centrar", size = 48.dp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
            ) {
                (mapView.overlays.firstOrNull { it is MyLocationNewOverlay } as? MyLocationNewOverlay)?.enableFollowLocation()
            }
        }
    }
}

@Composable
private fun CarMusic() {
    val state by MusicRepo.state.collectAsState()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        AlbumArt(state, Modifier.fillMaxHeight(), corner = 16.dp)
        Spacer(Modifier.width(12.dp))
        FitToBox(Modifier.weight(1f).fillMaxHeight()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(state.title.ifEmpty { "Nada sonando" }, style = TextStyles.BodyStrong.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.artist.ifEmpty { "Spotify" }, style = TextStyles.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Controls(state, full = false, big = 50.dp)
            }
        }
    }
}

@Composable
private fun CarMessages() {
    val ctx = LocalContext.current
    val items by NotificationsRepo.items.collectAsState()
    val connected by NotificationsRepo.connected.collectAsState()
    val msgs = items.filter { it.isMessage }
    var replyingTo by remember { mutableStateOf<NotifItem?>(null) }
    val noAccess = !connected && !NotificationsRepo.isAccessGranted(ctx)
    WidgetScaffold(
        "Mensajes", Icons.Rounded.Chat,
        footer = when {
            noAccess -> ({ PillButton("Activar acceso", onClick = openNotificationAccess()) })
            msgs.isNotEmpty() -> ({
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
                        if (m.icon != null) {
                            Image(m.icon.asImageBitmap(), null, Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)))
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(m.title, style = TextStyles.BodyStrong.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(m.text, style = TextStyles.Body.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        GlassIconButton(Icons.Rounded.VolumeUp, "Escuchar", size = 40.dp) { Speech.speak("${m.title} dice: ${m.text}") }
                        if (m.replyAction != null) {
                            Spacer(Modifier.width(6.dp))
                            GlassIconButton(Icons.Rounded.Reply, "Responder", size = 40.dp) { replyingTo = m }
                        }
                    }
                }
            }
        }
    }
    replyingTo?.let { m ->
        GlassDialog(onDismiss = { replyingTo = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Responder a ${m.title}", style = TextStyles.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(m.text, style = TextStyles.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                QUICK_REPLIES.forEach { r ->
                    GlassCard(Modifier.fillMaxWidth(), corner = 16.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), onClick = {
                        val ok = NotificationsRepo.reply(ctx, m, r)
                        Speech.speak(if (ok) "Respuesta enviada a ${m.title}" else "No pude enviar la respuesta")
                        replyingTo = null
                    }) { Text(r, style = TextStyles.BodyStrong) }
                }
                Text("Con Selah podrás dictar la respuesta en la próxima versión.", style = TextStyles.Label)
            }
        }
    }
}

@Composable
private fun CarPlaces() {
    val store = PantallaApp.instance.store
    val places by store.places.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Int?>(null) }
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        places.forEachIndexed { i, p ->
            GlassCard(
                Modifier.weight(1f), corner = 22.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                onClick = { if (p.address.isBlank()) editing = i else navigateTo(ctx, p.address) },
                onLongClick = { editing = i }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (p.name) { "Casa" -> Icons.Rounded.Home; "Trabajo" -> Icons.Rounded.Work; else -> Icons.Rounded.Place },
                        null, tint = Palette.AccentSoft, modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = TextStyles.BodyStrong.copy(fontSize = 16.sp), maxLines = 1)
                        Text(if (p.address.isBlank()) "Toca para guardar" else "Ir ahora", style = TextStyles.Label, maxLines = 1)
                    }
                    Icon(if (p.address.isBlank()) Icons.Rounded.Edit else Icons.Rounded.Navigation, null, tint = Palette.Tertiary, modifier = Modifier.size(18.dp))
                }
            }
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
private fun DestinationDialog(title: String, initial: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    GlassDialog(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(title, style = TextStyles.Title)
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text("Dirección o lugar, ej: Calle 80 # 30-15", style = TextStyles.Body) },
                textStyle = TextStyles.BodyStrong,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.Accent, unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                    focusedTextColor = Palette.Ink, unfocusedTextColor = Palette.Ink, cursorColor = Palette.Accent
                ),
                shape = RoundedCornerShape(16.dp), singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PillButton("Cancelar", onClick = onDismiss)
                PillButton("Listo", accent = true) { if (text.isNotBlank()) onDone(text.trim()) }
            }
        }
    }
}
