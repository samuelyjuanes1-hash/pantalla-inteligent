package com.samuel.pantalla.widgets

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Environment
import android.os.Looper
import android.os.StatFs
import android.os.SystemClock
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material.icons.rounded.Language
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.CalEvent
import com.samuel.pantalla.data.CalendarRepo
import com.samuel.pantalla.ui.components.EmptyState
import com.samuel.pantalla.ui.components.Es
import com.samuel.pantalla.ui.components.FitToBox
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.PillButton
import com.samuel.pantalla.ui.components.WidgetScaffold
import com.samuel.pantalla.ui.components.minutesLabel
import com.samuel.pantalla.ui.components.openAppSettings
import com.samuel.pantalla.ui.components.rememberNow
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle

private val hm = DateTimeFormatter.ofPattern("HH:mm")

suspend fun httpJson(url: String): JSONObject? = withContext(Dispatchers.IO) {
    runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "Pantalla/1.0")
        c.inputStream.bufferedReader().use { JSONObject(it.readText()) }
    }.getOrNull()
}

private val CITIES = listOf(
    "Bogotá" to "America/Bogota", "Nueva York" to "America/New_York", "Madrid" to "Europe/Madrid",
    "Londres" to "Europe/London", "Tokio" to "Asia/Tokyo", "Los Ángeles" to "America/Los_Angeles",
)

@Composable
fun WorldClockWidget(w: Int, h: Int) {
    rememberNow()
    val list = CITIES.drop(1).take(if (h >= 2) 5 else if (w >= 2) 3 else 2)
    WidgetScaffold("Hora mundial", Icons.Rounded.Public) {
        FitToBox {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                list.forEach { (name, zone) ->
                    val t = java.time.ZonedDateTime.now(ZoneId.of(zone))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = TextStyles.Body, maxLines = 1, modifier = Modifier.weight(1f))
                        Text(t.format(hm), style = TextStyles.display(22, FontWeight.Normal))
                    }
                }
            }
        }
    }
}

@Composable
fun NextEventWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    var next by remember { mutableStateOf<CalEvent?>(null) }
    val granted = CalendarRepo.hasPermission(ctx)
    val now = rememberNow()
    LaunchedEffect(granted) {
        while (granted) {
            val ms = System.currentTimeMillis()
            next = CalendarRepo.events(ctx, LocalDate.now(), 7).firstOrNull { !it.allDay && it.end > ms }
            delay(60_000)
        }
    }
    WidgetScaffold(
        "Próxima reunión", Icons.Rounded.Upcoming,
        footer = if (!granted) ({ PillButton("Dar permiso", onClick = openAppSettings()) }) else null
    ) {
        val e = next
        when {
            !granted -> EmptyState("Permite el calendario", "Para ver tu siguiente reunión.")
            e == null -> EmptyState("Sin reuniones", "Nada en los próximos 7 días.")
            else -> FitToBox {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val mins = (e.begin - System.currentTimeMillis()) / 60_000
                    Text(if (mins <= 0) "AHORA" else minutesLabel(mins).uppercase(), style = TextStyles.Label.copy(color = Palette.AccentSoft))
                    Text(e.title, style = TextStyles.display(26, FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val z = ZoneId.systemDefault()
                    Text(Instant.ofEpochMilli(e.begin).atZone(z).format(DateTimeFormatter.ofPattern("EEE d · HH:mm", Es)) + " – " + Instant.ofEpochMilli(e.end).atZone(z).format(hm), style = TextStyles.Body)
                    if (e.location.isNotBlank()) Text(e.location, style = TextStyles.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        now.hashCode()
    }
}

@Composable
fun MonthWidget(w: Int, h: Int) {
    val today = rememberNow().toLocalDate()
    val first = today.withDayOfMonth(1)
    val offset = first.dayOfWeek.value - 1
    val days = today.lengthOfMonth()
    WidgetScaffold(first.month.getDisplayName(JTextStyle.FULL, Es).replaceFirstChar { it.uppercase() } + " " + today.year, Icons.Rounded.CalendarViewMonth) {
        FitToBox {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row { listOf("L", "M", "M", "J", "V", "S", "D").forEach { Text(it, style = TextStyles.Label, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp)) } }
                val cells = List(offset) { 0 } + (1..days).toList()
                cells.chunked(7).forEach { week ->
                    Row {
                        week.forEach { d ->
                            Box(Modifier.size(30.dp, 26.dp), contentAlignment = Alignment.Center) {
                                if (d == today.dayOfMonth) Box(Modifier.size(24.dp).clip(CircleShape).background(Palette.Accent))
                                if (d > 0) Text("$d", style = TextStyles.BodyStrong.copy(fontSize = 13.sp, color = if (d == today.dayOfMonth) Palette.Ink else Palette.Secondary))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CurrencyWidget(w: Int, h: Int) {
    var rates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    suspend fun load() {
        loading = true
        val j = httpJson("https://open.er-api.com/v6/latest/USD")?.optJSONObject("rates")
        if (j != null) {
            val cop = j.optDouble("COP")
            rates = mapOf("USD" to cop, "EUR" to cop / j.optDouble("EUR"), "MXN" to cop / j.optDouble("MXN"))
        }
        loading = false
    }
    LaunchedEffect(Unit) { while (true) { load(); delay(3 * 3600_000L) } }
    val nf = remember { NumberFormat.getNumberInstance(Es).apply { maximumFractionDigits = 0 } }
    WidgetScaffold("Dólar y euro", Icons.Rounded.CurrencyExchange, trailing = { GlassIconButton(Icons.Rounded.Refresh, "Actualizar", size = 30.dp) { scope.launch { load() } } }) {
        when {
            rates.isEmpty() && loading -> EmptyState("Cargando…")
            rates.isEmpty() -> EmptyState("Sin conexión", "Toca actualizar.")
            else -> FitToBox {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    rates.entries.take(if (h >= 2) 3 else 2).forEach { (k, v) ->
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("1 $k", style = TextStyles.Body, modifier = Modifier.width(64.dp))
                            Text("$" + nf.format(v), style = TextStyles.display(24, FontWeight.Normal))
                            Text(" COP", style = TextStyles.Label)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CryptoWidget(w: Int, h: Int) {
    var prices by remember { mutableStateOf<List<Triple<String, Double, Double>>>(emptyList()) }
    LaunchedEffect(Unit) {
        while (true) {
            httpJson("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana&vs_currencies=usd&include_24hr_change=true")?.let { j ->
                prices = listOf("bitcoin" to "BTC", "ethereum" to "ETH", "solana" to "SOL").mapNotNull { (id, sym) ->
                    j.optJSONObject(id)?.let { Triple(sym, it.optDouble("usd"), it.optDouble("usd_24h_change")) }
                }
            }
            delay(10 * 60_000L)
        }
    }
    val nf = remember { NumberFormat.getNumberInstance(Es).apply { maximumFractionDigits = 0 } }
    WidgetScaffold("Cripto", Icons.Rounded.CurrencyBitcoin) {
        if (prices.isEmpty()) EmptyState("Cargando…") else FitToBox {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                prices.take(if (h >= 2) 3 else 2).forEach { (s, p, c) ->
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(s, style = TextStyles.BodyStrong, modifier = Modifier.width(48.dp))
                        Text("$" + nf.format(p), style = TextStyles.display(22, FontWeight.Normal))
                        Spacer(Modifier.width(8.dp))
                        Text("%+.1f%%".format(c), style = TextStyles.Label.copy(color = if (c >= 0) Palette.Success else Palette.Danger))
                    }
                }
            }
        }
    }
}

@Composable
fun SystemWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    var info by remember { mutableStateOf(Triple(0f, 0f, 0L)) }
    LaunchedEffect(Unit) {
        while (true) {
            val am = ctx.getSystemService(ActivityManager::class.java)
            val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            val st = StatFs(Environment.getDataDirectory().path)
            info = Triple(1f - mi.availMem.toFloat() / mi.totalMem, 1f - st.availableBytes.toFloat() / st.totalBytes, SystemClock.elapsedRealtime())
            delay(5000)
        }
    }
    val (ram, disk, up) = info
    WidgetScaffold("Sistema", Icons.Rounded.Memory) {
        FitToBox {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Bar("Memoria", ram)
                Bar("Almacenamiento", disk)
                Text("Encendido hace " + (up / 3_600_000).let { if (it >= 24) "${it / 24} días" else "$it h" }, style = TextStyles.Label)
            }
        }
    }
}

@Composable
private fun Bar(label: String, v: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = TextStyles.Body, modifier = Modifier.weight(1f))
            Text("${(v * 100).toInt()} %", style = TextStyles.BodyStrong)
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.1f))) {
            Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (v > 0.9f) Palette.Warning else Palette.AccentSoft))
        }
    }
}

/** Escucha el GPS mientras el widget está visible. */
@SuppressLint("MissingPermission")
@Composable
fun rememberLocation(): Location? {
    val ctx = LocalContext.current
    var loc by remember { mutableStateOf<Location?>(null) }
    DisposableEffect(Unit) {
        val lm = ctx.getSystemService(LocationManager::class.java)
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val l = LocationListener { loc = it }
        if (ok) runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, l, Looper.getMainLooper()) }
        onDispose { runCatching { lm.removeUpdates(l) } }
    }
    return loc
}

@Composable
fun SpeedWidget(w: Int, h: Int) {
    val loc = rememberLocation()
    val kmh = ((loc?.speed ?: 0f) * 3.6f).toInt()
    WidgetScaffold("Velocidad", Icons.Rounded.Speed) {
        FitToBox {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$kmh", style = TextStyles.display(64, FontWeight.Light))
                Text(" km/h", style = TextStyles.Body.copy(fontSize = 18.sp))
            }
        }
    }
}

@Composable
fun CompassWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    var azimuth by remember { mutableFloatStateOf(0f) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val l = object : SensorEventListener {
            val rot = FloatArray(9); val out = FloatArray(9); val o = FloatArray(3)
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                // La pantalla está siempre en horizontal.
                SensorManager.remapCoordinateSystem(rot, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, out)
                SensorManager.getOrientation(out, o)
                azimuth = ((Math.toDegrees(o[0].toDouble()).toFloat() + 360f) % 360f)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(l) }
    }
    val dirs = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
    WidgetScaffold("Brújula", Icons.Rounded.Explore) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(84.dp).rotate(-azimuth)) {
                val r = size.minDimension / 2
                drawCircle(Color.White.copy(alpha = 0.12f), r, style = Stroke(2.dp.toPx()))
                val p = Path().apply { moveTo(r, r * 0.15f); lineTo(r * 1.18f, r); lineTo(r * 0.82f, r); close() }
                drawPath(p, Palette.Danger)
                val s = Path().apply { moveTo(r, r * 1.85f); lineTo(r * 1.18f, r); lineTo(r * 0.82f, r); close() }
                drawPath(s, Color.White.copy(alpha = 0.5f))
                drawCircle(Palette.Ink, 3.dp.toPx(), Offset(r, r))
            }
            Spacer(Modifier.width(14.dp))
            FitToBox(Modifier.weight(1f)) {
                Column {
                    Text("${azimuth.toInt()}°", style = TextStyles.display(36))
                    Text(dirs[((azimuth + 22.5f) / 45f).toInt() % 8], style = TextStyles.BodyStrong)
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun ParkingWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val store = PantallaApp.instance.store
    val saved by store.value("parqueadero").collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val parts = saved?.split("|")
    fun save() {
        val lm = ctx.getSystemService(LocationManager::class.java)
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val loc = if (!ok) null else listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (loc == null) { com.samuel.pantalla.data.Speech.speak("No tengo tu ubicación todavía"); return }
        scope.launch { store.setValue("parqueadero", "${loc.latitude}|${loc.longitude}|${System.currentTimeMillis()}") }
        com.samuel.pantalla.data.Speech.speak("Guardé dónde parqueaste")
    }
    WidgetScaffold(
        "Parqueadero", Icons.Rounded.LocalParking,
        footer = {
            PillButton(if (parts == null) "Guardar aquí" else "Actualizar", accent = parts == null) { save() }
            if (parts != null) PillButton("Ir", accent = true) {
                runCatching {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${parts[0]},${parts[1]}&mode=w")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
    ) {
        if (parts == null) EmptyState("Sin guardar", "Al parquear, toca Guardar aquí.")
        else FitToBox {
            Column {
                Text("Parqueaste", style = TextStyles.Label)
                val t = Instant.ofEpochMilli(parts.getOrNull(2)?.toLongOrNull() ?: 0).atZone(ZoneId.systemDefault())
                Text(t.format(DateTimeFormatter.ofPattern("HH:mm · EEE d", Es)), style = TextStyles.display(26, FontWeight.Normal))
            }
        }
    }
}

/** Página web dentro de un widget (sesión guardada, así que solo inicias sesión una vez). */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPanel(url: String, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { c ->
            WebView(c).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = settings.userAgentString.replace("; wv", "")
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                webViewClient = WebViewClient()
                loadUrl(url)
            }
        },
        update = { if (it.url == null) it.loadUrl(url) },
        modifier = modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
    )
}

@Composable
fun ClaudeUsageWidget(w: Int, h: Int) {
    var key by remember { mutableStateOf(0) }
    WidgetScaffold("Uso de Claude", Icons.Rounded.AutoAwesome, trailing = { GlassIconButton(Icons.Rounded.Refresh, "Recargar", size = 30.dp) { key++ } }) {
        androidx.compose.runtime.key(key) { WebPanel("https://claude.ai/settings/usage") }
    }
}

@Composable
fun WebWidget(w: Int, h: Int) {
    val store = PantallaApp.instance.store
    val url by store.value("web_url").collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    WidgetScaffold("Web", Icons.Rounded.Language, trailing = { PillButton("Cambiar") { editing = true } }) {
        val u = url
        if (u.isNullOrBlank()) EmptyState("Elige una página", "Toca Cambiar y escribe la dirección.")
        else androidx.compose.runtime.key(u) { WebPanel(u) }
    }
    if (editing) {
        TextEntryDialog(title = "Dirección de la página", placeholder = "ej: news.google.com", onDismiss = { editing = false }) { t ->
            val fixed = if (t.startsWith("http")) t else "https://$t"
            scope.launch { store.setValue("web_url", fixed) }
            editing = false
        }
    }
}
