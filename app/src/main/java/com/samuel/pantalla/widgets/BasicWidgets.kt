package com.samuel.pantalla.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.data.WeatherRepo
import com.samuel.pantalla.ui.components.Es
import com.samuel.pantalla.ui.components.WidgetLabel
import com.samuel.pantalla.ui.components.rememberNow
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import kotlin.math.roundToInt

private val dayFmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Es)

private fun String.cap() = replaceFirstChar { it.titlecase(Es) }

@Composable
fun ClockWidget(w: Int, h: Int) {
    val now = rememberNow()
    val big = when {
        h >= 2 -> 124
        w >= 2 -> 78
        else -> 46
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        WidgetLabel(if (w >= 2) "Hora local" else "Hora")
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("%02d:%02d".format(now.hour, now.minute), style = TextStyles.display(big, FontWeight.Light))
                if (w >= 2) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "%02d".format(now.second),
                        style = TextStyles.display(big / 3, FontWeight.Normal).copy(color = Palette.Tertiary),
                        modifier = Modifier.padding(bottom = (big * 0.14f).dp)
                    )
                }
            }
            Text(now.format(dayFmt).cap(), style = TextStyles.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun DateWidget(w: Int, h: Int) {
    val now = rememberNow()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        WidgetLabel(now.format(DateTimeFormatter.ofPattern("MMMM", Es)))
        Column {
            Text(now.dayOfMonth.toString(), style = TextStyles.display(if (h >= 2) 96 else 54, FontWeight.Medium))
            Text(now.format(DateTimeFormatter.ofPattern("EEEE", Es)).cap(), style = TextStyles.BodyStrong)
            Text("Semana ${now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)} · ${now.year}", style = TextStyles.Body)
        }
    }
}

fun weatherIcon(code: Int, isDay: Boolean = true): ImageVector = when (code) {
    0, 1 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    2 -> Icons.Rounded.CloudQueue
    3, 45, 48 -> Icons.Rounded.Cloud
    in 51..67, in 80..82 -> Icons.Rounded.Grain
    in 71..77, 85, 86 -> Icons.Rounded.AcUnit
    in 95..99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

@Composable
fun WeatherWidget(w: Int, h: Int) {
    val ctx = LocalContext.current
    val weather by WeatherRepo.weather.collectAsState()
    val error by WeatherRepo.error.collectAsState()
    LaunchedEffect(Unit) {
        while (true) {
            WeatherRepo.refreshIfStale(ctx)
            delay(5 * 60_000L)
        }
    }
    val wx = weather
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocationOn, null, tint = Palette.Tertiary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text((wx?.city ?: "Clima").uppercase(Es), style = TextStyles.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (wx == null) {
            Text(error ?: "Cargando clima…", style = TextStyles.Body)
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(weatherIcon(wx.code, wx.isDay), null, tint = Palette.AccentSoft, modifier = Modifier.size(if (w >= 2) 44.dp else 30.dp))
            Spacer(Modifier.width(10.dp))
            Text("${wx.temp.roundToInt()}°", style = TextStyles.display(if (h >= 2) 72 else if (w >= 2) 56 else 40))
            if (w >= 2) {
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(WeatherRepo.describe(wx.code), style = TextStyles.BodyStrong)
                    val today = wx.days.firstOrNull()
                    if (today != null) Text("Máx ${today.max.roundToInt()}° · Mín ${today.min.roundToInt()}°", style = TextStyles.Body)
                }
            }
        }
        if (w < 2) {
            Text(WeatherRepo.describe(wx.code), style = TextStyles.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else if (h < 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Meta(Icons.Rounded.WaterDrop, "${wx.humidity}%")
                Meta(Icons.Rounded.Air, "${wx.wind.roundToInt()} km/h")
                Text("Sensación ${wx.feelsLike.roundToInt()}°", style = TextStyles.Body)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                wx.hours.filterIndexed { i, _ -> i % 3 == 0 }.take(6).forEach { hf ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%02d h".format(hf.hour), style = TextStyles.Label)
                        Spacer(Modifier.height(6.dp))
                        Icon(weatherIcon(hf.code), null, tint = Palette.Secondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("${hf.temp.roundToInt()}°", style = TextStyles.BodyStrong)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                wx.days.drop(1).take(4).forEach { d ->
                    Column {
                        Text(d.date.format(DateTimeFormatter.ofPattern("EEE", Es)).cap(), style = TextStyles.Label)
                        Text("${d.max.roundToInt()}° / ${d.min.roundToInt()}°", style = TextStyles.Body)
                        if (d.rainChance > 0) Text("Lluvia ${d.rainChance}%", style = TextStyles.Body.copy(fontSize = 12.sp, color = Palette.Tertiary))
                    }
                }
            }
        }
    }
}

@Composable
private fun Meta(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Palette.Tertiary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = TextStyles.Body)
    }
}

@Composable
fun BatteryWidget() {
    val ctx = LocalContext.current
    var level by remember { mutableStateOf(0) }
    var charging by remember { mutableStateOf(false) }
    var tempC by remember { mutableStateOf(0f) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
                val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                level = l * 100 / s
                charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                tempC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
            }
        }
        val sticky = ctx.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.let { receiver.onReceive(ctx, it) }
        onDispose { ctx.unregisterReceiver(receiver) }
    }
    val ringColor = when {
        level <= 15 && !charging -> Palette.Danger
        charging -> Palette.Success
        else -> Palette.Ink
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        WidgetLabel("Batería")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(Color.White.copy(alpha = 0.10f), -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    drawArc(ringColor, -90f, 360f * level / 100f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Icon(
                    if (charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd, null,
                    tint = Palette.Secondary, modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text("$level%", style = TextStyles.display(36, FontWeight.Normal))
        }
        Text(
            (if (charging) "Cargando" else "Con batería") + " · ${"%.0f".format(tempC)} °C",
            style = TextStyles.Body, maxLines = 1
        )
    }
}
