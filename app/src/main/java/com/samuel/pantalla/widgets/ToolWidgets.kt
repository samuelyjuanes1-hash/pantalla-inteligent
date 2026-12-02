package com.samuel.pantalla.widgets

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.Speech
import com.samuel.pantalla.ui.components.FitToBox
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.PillButton
import com.samuel.pantalla.ui.components.SelahOrb
import com.samuel.pantalla.ui.components.WidgetScaffold
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import com.samuel.pantalla.voice.VoiceEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Temporizador, cronómetro y pomodoro: siguen corriendo aunque cambies de página o de modo. */
object Timers {
    val timerEnd = MutableStateFlow<Long?>(null)
    val timerTotal = MutableStateFlow(0L)
    val swStart = MutableStateFlow<Long?>(null)
    val swAcc = MutableStateFlow(0L)
    val pomoEnd = MutableStateFlow<Long?>(null)
    val pomoFocus = MutableStateFlow(true)
    val pomoRounds = MutableStateFlow(0)
    private var timerJob: Job? = null
    private var pomoJob: Job? = null

    private fun beep() = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 90).startTone(ToneGenerator.TONE_PROP_BEEP2, 900) }

    fun startTimer(ms: Long) {
        timerTotal.value = ms
        timerEnd.value = System.currentTimeMillis() + ms
        timerJob?.cancel()
        timerJob = PantallaApp.instance.appScope.launch {
            delay(ms)
            timerEnd.value = null
            beep(); Speech.speak("Se acabó el tiempo")
        }
    }

    fun stopTimer() { timerJob?.cancel(); timerEnd.value = null }

    fun toggleStopwatch() {
        val s = swStart.value
        if (s == null) swStart.value = System.currentTimeMillis()
        else { swAcc.value += System.currentTimeMillis() - s; swStart.value = null }
    }

    fun resetStopwatch() { swStart.value = null; swAcc.value = 0 }

    fun startPomodoro(focus: Boolean = true) {
        pomoFocus.value = focus
        val ms = (if (focus) 25 else 5) * 60_000L
        pomoEnd.value = System.currentTimeMillis() + ms
        pomoJob?.cancel()
        pomoJob = PantallaApp.instance.appScope.launch {
            delay(ms)
            beep()
            if (focus) { pomoRounds.value += 1; Speech.speak("Buen trabajo. Toma cinco minutos de descanso"); startPomodoro(false) }
            else { Speech.speak("Descanso terminado. A enfocarse"); startPomodoro(true) }
        }
    }

    fun stopPomodoro() { pomoJob?.cancel(); pomoEnd.value = null }
}

@Composable
fun rememberTick(ms: Long = 250L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ms) { while (true) { now = System.currentTimeMillis(); delay(ms) } }
    return now
}

fun fmtDuration(ms: Long, tenths: Boolean = false): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    val h = total / 3600; val m = (total % 3600) / 60; val s = total % 60
    val base = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    return if (tenths) base + "." + ((ms % 1000) / 100) else base
}

@Composable
private fun BigNumber(text: String, color: androidx.compose.ui.graphics.Color = Palette.Ink) {
    Text(text, style = TextStyles.display(54).copy(color = color), maxLines = 1)
}

@Composable
fun TimerWidget(w: Int, h: Int) {
    val end by Timers.timerEnd.collectAsState()
    val now = rememberTick()
    val left = end?.let { it - now }
    WidgetScaffold(
        "Temporizador", Icons.Rounded.HourglassBottom,
        footer = {
            if (end != null) PillButton("Detener", accent = true) { Timers.stopTimer() }
            else listOf(5, 10, 25).take(if (w >= 2) 3 else 2).forEach { m -> PillButton("$m min") { Timers.startTimer(m * 60_000L) } }
        }
    ) {
        FitToBox { BigNumber(fmtDuration(left ?: 0), if (end != null) Palette.Ink else Palette.Tertiary) }
    }
}

@Composable
fun StopwatchWidget(w: Int, h: Int) {
    val start by Timers.swStart.collectAsState()
    val acc by Timers.swAcc.collectAsState()
    val now = rememberTick(100)
    val elapsed = acc + (start?.let { now - it } ?: 0)
    WidgetScaffold(
        "Cronómetro", Icons.Rounded.Timer,
        footer = {
            PillButton(if (start != null) "Pausar" else "Iniciar", icon = if (start != null) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent = start == null) { Timers.toggleStopwatch() }
            if (elapsed > 0) PillButton("Reiniciar", icon = Icons.Rounded.Refresh) { Timers.resetStopwatch() }
        }
    ) {
        FitToBox { BigNumber(fmtDuration(elapsed, tenths = true)) }
    }
}

@Composable
fun PomodoroWidget(w: Int, h: Int) {
    val end by Timers.pomoEnd.collectAsState()
    val focus by Timers.pomoFocus.collectAsState()
    val rounds by Timers.pomoRounds.collectAsState()
    val now = rememberTick()
    WidgetScaffold(
        "Pomodoro", Icons.Rounded.SelfImprovement,
        trailing = { Text("$rounds hechos", style = TextStyles.Label) },
        footer = {
            if (end == null) PillButton("Enfocarme 25 min", accent = true) { Timers.startPomodoro() }
            else PillButton("Terminar") { Timers.stopPomodoro() }
        }
    ) {
        FitToBox {
            Column {
                Text(if (end == null) "LISTO" else if (focus) "ENFOQUE" else "DESCANSO", style = TextStyles.Label.copy(color = if (focus) Palette.AccentSoft else Palette.Success))
                BigNumber(fmtDuration(end?.let { it - now } ?: 25 * 60_000L))
            }
        }
    }
}

@Composable
fun CalculatorWidget(w: Int, h: Int) {
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    val keys = listOf("7", "8", "9", "÷", "4", "5", "6", "×", "1", "2", "3", "−", "C", "0", ".", "+", "⌫", "=")
    WidgetScaffold("Calculadora", Icons.Rounded.Calculate) {
        Column(Modifier.fillMaxSize()) {
            Text(expr.ifEmpty { "0" }, style = TextStyles.BodyStrong.copy(fontSize = 18.sp), maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            Text(result, style = TextStyles.Label.copy(fontSize = 14.sp, color = Palette.AccentSoft), maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            LazyVerticalGrid(GridCells.Fixed(if (w >= 2) 6 else 4), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(keys) { k ->
                    GlassCard(corner = 12.dp, padding = PaddingValues(vertical = 8.dp), fill = if (k == "=") 0.4f else 0.08f,
                        tint = if (k == "=") Palette.Accent else androidx.compose.ui.graphics.Color.White,
                        onClick = {
                            when (k) {
                                "C" -> { expr = ""; result = "" }
                                "⌫" -> expr = expr.dropLast(1)
                                "=" -> { result = evalExpr(expr)?.let { fmtNum(it) } ?: "Error"; if (result != "Error") expr = result }
                                else -> { expr += k; result = evalExpr(expr)?.let { fmtNum(it) } ?: "" }
                            }
                        }) {
                        Text(k, style = TextStyles.BodyStrong.copy(fontSize = 17.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

private fun fmtNum(d: Double): String = if (d == Math.floor(d) && kotlin.math.abs(d) < 1e15) d.toLong().toString() else "%.6f".format(d).trimEnd('0').trimEnd('.', ',')

/** Evalúa + − × ÷ con precedencia. */
fun evalExpr(raw: String): Double? = runCatching {
    val s = raw.replace('×', '*').replace('÷', '/').replace('−', '-').replace(',', '.')
    var i = 0
    fun num(): Double {
        if (i < s.length && s[i] == '-') { i++; return -num() }
        val st = i
        while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
        return s.substring(st, i).toDouble()
    }
    fun term(): Double {
        var v = num()
        while (i < s.length && (s[i] == '*' || s[i] == '/')) { val op = s[i++]; val r = num(); v = if (op == '*') v * r else v / r }
        return v
    }
    var v = term()
    while (i < s.length && (s[i] == '+' || s[i] == '-')) { val op = s[i++]; val r = term(); v = if (op == '+') v + r else v - r }
    if (i != s.length) error("x")
    v
}.getOrNull()

@Composable
fun WaterWidget(w: Int, h: Int) {
    val store = PantallaApp.instance.store
    val raw by store.value("agua").collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val today = LocalDate.now().toString()
    val count = raw?.split("|")?.takeIf { it.getOrNull(0) == today }?.getOrNull(1)?.toIntOrNull() ?: 0
    val goal = 8
    fun set(n: Int) = scope.launch { store.setValue("agua", "$today|${n.coerceIn(0, 20)}") }
    WidgetScaffold(
        "Agua", Icons.Rounded.LocalDrink,
        footer = {
            PillButton("+1 vaso", accent = true) { set(count + 1) }
            if (count > 0) PillButton("−1") { set(count - 1) }
        }
    ) {
        FitToBox {
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    BigNumber("$count")
                    Text(" / $goal", style = TextStyles.Body.copy(fontSize = 20.sp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(goal) { i ->
                        Box(Modifier.size(width = 14.dp, height = 6.dp).clip(RoundedCornerShape(3.dp))
                            .background(if (i < count) Palette.AccentSoft else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f)))
                    }
                }
            }
        }
    }
}


@Composable
fun FlashlightWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(false) }
    fun toggle() {
        val cm = ctx.getSystemService(CameraManager::class.java)
        val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return
        runCatching { cm.setTorchMode(id, !on); on = !on }
    }
    WidgetScaffold("Linterna", Icons.Rounded.FlashlightOn) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassIconButton(if (on) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, if (on) "Apagar" else "Encender", size = 64.dp, filled = on) { toggle() }
        }
    }
}

@Composable
fun VolumeWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(AudioManager::class.java) }
    val max = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableIntStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    LaunchedEffect(Unit) { while (true) { vol = am.getStreamVolume(AudioManager.STREAM_MUSIC); delay(1000) } }
    fun set(v: Int) { val n = v.coerceIn(0, max); am.setStreamVolume(AudioManager.STREAM_MUSIC, n, 0); vol = n }
    WidgetScaffold(
        "Volumen", Icons.Rounded.VolumeUp,
        footer = {
            GlassIconButton(Icons.Rounded.VolumeOff, "Silenciar", size = 40.dp) { set(0) }
            GlassIconButton(Icons.Rounded.VolumeDown, "Bajar", size = 40.dp) { set(vol - 1) }
            GlassIconButton(Icons.Rounded.VolumeUp, "Subir", size = 40.dp) { set(vol + 1) }
        }
    ) {
        FitToBox {
            Row(verticalAlignment = Alignment.Bottom) {
                BigNumber("${vol * 100 / max}")
                Text(" %", style = TextStyles.Body.copy(fontSize = 20.sp))
            }
        }
    }
}

private val SHORTCUT_APPS = listOf(
    "com.spotify.music", "com.whatsapp", "com.google.android.apps.maps", "com.waze", "com.google.android.gm",
    "com.microsoft.office.outlook", "com.google.android.calendar", "com.google.android.youtube", "com.microsoft.teams",
    "com.google.android.apps.photos", "com.google.android.apps.docs", "com.anthropic.claude", "com.android.chrome",
    "com.sec.android.app.camera", "com.samsung.android.calendar",
)

/** Accesos directos a las apps instaladas que más se usan. */
@Composable
fun ShortcutsWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val apps = remember {
        val pm = ctx.packageManager
        SHORTCUT_APPS.mapNotNull { p ->
            val launch = pm.getLaunchIntentForPackage(p) ?: return@mapNotNull null
            runCatching {
                val info = pm.getApplicationInfo(p, 0)
                Triple(pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(info).toBitmap(96, 96).asImageBitmap(), launch)
            }.getOrNull()
        }
    }
    WidgetScaffold("Apps", Icons.Rounded.Apps) {
        LazyVerticalGrid(GridCells.Adaptive(64.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(apps) { (name, icon, intent) ->
                GlassCard(corner = 16.dp, fill = 0.0f, padding = PaddingValues(4.dp), onClick = { ctx.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Image(icon, null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.height(4.dp))
                        Text(name, style = TextStyles.Label.copy(fontSize = 11.sp, letterSpacing = 0.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private val QUOTES = listOf(
    "La simplicidad es la máxima sofisticación." to "Leonardo da Vinci",
    "Hecho es mejor que perfecto." to "Sheryl Sandberg",
    "Lo que se mide, mejora." to "Peter Drucker",
    "El secreto para avanzar es empezar." to "Mark Twain",
    "Enfócate en lo que puedes controlar." to "Epicteto",
    "La calidad no es un acto, es un hábito." to "Aristóteles",
    "Menos, pero mejor." to "Dieter Rams",
    "No cuentes los días, haz que los días cuenten." to "Muhammad Ali",
    "Quien tiene un porqué puede soportar casi cualquier cómo." to "Nietzsche",
    "La disciplina es el puente entre metas y logros." to "Jim Rohn",
    "Estad quietos y conoced." to "Salmo 46:10",
    "Todo lo puedo en Cristo que me fortalece." to "Filipenses 4:13",
    "El que es fiel en lo poco, también en lo mucho es fiel." to "Lucas 16:10",
    "La mejor manera de predecir el futuro es crearlo." to "Peter Drucker",
)

@Composable
fun QuoteWidget(w: Int, h: Int) {
    var idx by remember { mutableIntStateOf(LocalDate.now().dayOfYear % QUOTES.size) }
    val (q, a) = QUOTES[idx]
    WidgetScaffold(
        "Frase del día", Icons.Rounded.FormatQuote,
        trailing = { GlassIconButton(Icons.Rounded.Refresh, "Otra frase", size = 30.dp) { idx = (idx + 1) % QUOTES.size } }
    ) {
        FitToBox {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("“$q”", style = TextStyles.display(24, FontWeight.Normal).copy(lineHeight = 30.sp, fontFeatureSettings = null))
                Text("— $a", style = TextStyles.Label)
            }
        }
    }
}

/** Selah como widget: orbe grande, toca para hablar. */
@Composable
fun SelahWidget(w: Int, h: Int) {
    val ui by VoiceEngine.ui.collectAsState()
    WidgetScaffold("Selah", Icons.Rounded.GraphicEq) {
        GlassCard(Modifier.fillMaxSize(), fill = 0f, padding = PaddingValues(0.dp), onClick = { VoiceEngine.talkNow() }) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                SelahOrb(56.dp, ui.level, ui.state)
                Spacer(Modifier.width(14.dp))
                FitToBox(Modifier.weight(1f)) {
                    Column {
                        Text(ui.answer.ifBlank { "Toca o di “Selah”" }, style = TextStyles.BodyStrong, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (ui.heard.isNotBlank()) Text("“${ui.heard}”", style = TextStyles.Label, maxLines = 2)
                    }
                }
            }
        }
    }
}
