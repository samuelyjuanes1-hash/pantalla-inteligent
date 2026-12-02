package com.samuel.pantalla.widgets

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.samuel.pantalla.data.PlacedWidget
import java.util.UUID

/** Cuadrícula de cada página: 4 columnas x 2 filas en horizontal. */
const val GRID_COLS = 4
const val GRID_ROWS = 2

data class WSize(val w: Int, val h: Int) {
    val label get() = "${w}×$h"
}

enum class WidgetKind(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val sizes: List<WSize>,
) {
    CLOCK("Reloj", "Hora grande con segundos y fecha", Icons.Rounded.Schedule, listOf(WSize(2, 1), WSize(2, 2), WSize(1, 1))),
    DATE("Fecha", "Día, mes y semana del año", Icons.Rounded.CalendarMonth, listOf(WSize(1, 1), WSize(1, 2))),
    WEATHER("Clima", "Temperatura actual y pronóstico según tu ubicación", Icons.Rounded.WbSunny, listOf(WSize(1, 1), WSize(2, 1), WSize(2, 2))),
    AGENDA("Agenda", "Eventos de hoy y de la semana con cuenta regresiva", Icons.Rounded.Event, listOf(WSize(2, 1), WSize(2, 2), WSize(1, 2))),
    NOTIFICATIONS("Notificaciones", "Todas las notificaciones del teléfono", Icons.Rounded.Notifications, listOf(WSize(2, 2), WSize(1, 2), WSize(2, 1))),
    MAIL("Correo (todos)", "Correos nuevos de todas tus apps de correo", Icons.Rounded.Mail, listOf(WSize(2, 1), WSize(2, 2), WSize(1, 2))),
    GMAIL("Gmail", "Correos nuevos solo de Gmail", Icons.Rounded.MarkEmailUnread, listOf(WSize(2, 1), WSize(2, 2), WSize(1, 2), WSize(1, 1))),
    OUTLOOK("Outlook", "Correos nuevos solo de Outlook", Icons.Rounded.AlternateEmail, listOf(WSize(2, 1), WSize(2, 2), WSize(1, 2), WSize(1, 1))),
    MESSAGES("Mensajes", "WhatsApp, SMS y Telegram: escuchar y responder", Icons.Rounded.Chat, listOf(WSize(2, 2), WSize(1, 2), WSize(2, 1))),
    PLACES("Destinos", "Casa, trabajo y últimos lugares para navegar", Icons.Rounded.Place, listOf(WSize(2, 1), WSize(1, 1), WSize(2, 2))),
    MUSIC("Música", "Reproductor para Spotify y otras apps", Icons.Rounded.MusicNote, listOf(WSize(2, 2), WSize(2, 1))),
    BATTERY("Batería", "Carga, temperatura y estado del cargador", Icons.Rounded.BatteryChargingFull, listOf(WSize(1, 1))),
    NOTES("Notas", "Notas rápidas guardadas en el teléfono", Icons.Rounded.StickyNote2, listOf(WSize(1, 2), WSize(2, 2), WSize(1, 1))),
    REMINDERS("Recordatorios", "Avisos a la hora que elijas", Icons.Rounded.Alarm, listOf(WSize(1, 2), WSize(2, 2), WSize(1, 1))),
    NEXT_EVENT("Próxima reunión", "Tu siguiente evento con cuenta regresiva", Icons.Rounded.Upcoming, listOf(WSize(2, 1), WSize(1, 1), WSize(2, 2))),
    MONTH("Mes", "Calendario del mes con el día de hoy", Icons.Rounded.CalendarViewMonth, listOf(WSize(1, 2), WSize(2, 2))),
    WORLD_CLOCK("Hora mundial", "Nueva York, Madrid, Londres, Tokio", Icons.Rounded.Public, listOf(WSize(1, 1), WSize(2, 1), WSize(1, 2))),
    TIMER("Temporizador", "Cuenta regresiva de 5, 10 o 25 minutos", Icons.Rounded.HourglassBottom, listOf(WSize(1, 1), WSize(2, 1))),
    STOPWATCH("Cronómetro", "Medir tiempo con pausa", Icons.Rounded.Timer, listOf(WSize(1, 1), WSize(2, 1))),
    POMODORO("Pomodoro", "25 min de enfoque y 5 de descanso, con aviso de voz", Icons.Rounded.SelfImprovement, listOf(WSize(1, 1), WSize(2, 1))),
    SELAH("Selah", "Tu asistente: toca y habla", Icons.Rounded.GraphicEq, listOf(WSize(2, 1), WSize(1, 1))),
    SHORTCUTS("Apps", "Accesos directos a tus apps", Icons.Rounded.Apps, listOf(WSize(2, 1), WSize(2, 2), WSize(1, 2))),
    CALCULATOR("Calculadora", "Cuentas rápidas", Icons.Rounded.Calculate, listOf(WSize(1, 2), WSize(2, 2))),
    CURRENCY("Dólar y euro", "Tasa del dólar, euro y peso mexicano en pesos", Icons.Rounded.CurrencyExchange, listOf(WSize(1, 1), WSize(2, 1), WSize(1, 2))),
    CRYPTO("Cripto", "Bitcoin, Ethereum y Solana en dólares", Icons.Rounded.CurrencyBitcoin, listOf(WSize(2, 1), WSize(1, 1), WSize(1, 2))),
    QUOTE("Frase del día", "Una frase para empezar", Icons.Rounded.FormatQuote, listOf(WSize(2, 1), WSize(1, 1), WSize(2, 2))),
    WATER("Agua", "Vasos de agua del día", Icons.Rounded.LocalDrink, listOf(WSize(1, 1), WSize(2, 1))),
    VOLUME("Volumen", "Sube, baja o silencia la música", Icons.Rounded.VolumeUp, listOf(WSize(1, 1), WSize(2, 1))),
    FLASHLIGHT("Linterna", "Enciende la luz del teléfono", Icons.Rounded.FlashlightOn, listOf(WSize(1, 1))),
    SYSTEM("Sistema", "Memoria, almacenamiento y tiempo encendido", Icons.Rounded.Memory, listOf(WSize(1, 1), WSize(2, 1))),
    SPEED("Velocidad", "Velocímetro por GPS", Icons.Rounded.Speed, listOf(WSize(1, 1), WSize(2, 1))),
    COMPASS("Brújula", "Rumbo actual", Icons.Rounded.Explore, listOf(WSize(1, 1), WSize(2, 1))),
    PARKING("Parqueadero", "Guarda dónde dejaste el carro y vuelve caminando", Icons.Rounded.LocalParking, listOf(WSize(1, 1), WSize(2, 1))),
    CLAUDE("Uso de Claude", "Tu página de uso de claude.ai", Icons.Rounded.AutoAwesome, listOf(WSize(2, 2), WSize(2, 1), WSize(1, 2))),
    WEB("Página web", "Cualquier página dentro de un widget", Icons.Rounded.Language, listOf(WSize(2, 2), WSize(2, 1))),
    ;

    fun create(size: WSize = sizes.first()) = PlacedWidget(UUID.randomUUID().toString(), name, size.w, size.h)

    companion object {
        fun of(name: String) = entries.firstOrNull { it.name == name }
    }
}

data class Template(val name: String, val description: String, val items: List<Pair<WidgetKind, WSize>>) {
    fun widgets() = items.map { (k, s) -> k.create(s) }
}

object Templates {
    /** Barra de widgets del carro por defecto. */
    fun carDefault() = listOf(
        WidgetKind.MUSIC.create(WSize(2, 1)),
        WidgetKind.MESSAGES.create(WSize(2, 1)),
        WidgetKind.AGENDA.create(WSize(2, 1)),
        WidgetKind.NOTES.create(WSize(1, 1)),
    )

    val all = listOf(
        Template(
            "Completo", "Todo a mano en dos páginas",
            listOf(
                WidgetKind.CLOCK to WSize(2, 1), WidgetKind.WEATHER to WSize(1, 1), WidgetKind.BATTERY to WSize(1, 1),
                WidgetKind.MUSIC to WSize(2, 1), WidgetKind.AGENDA to WSize(2, 1),
                WidgetKind.NOTIFICATIONS to WSize(2, 2), WidgetKind.MAIL to WSize(2, 1),
                WidgetKind.NOTES to WSize(1, 1), WidgetKind.REMINDERS to WSize(1, 1),
            )
        ),
        Template(
            "Enfoque", "Reloj y música grandes, pocas distracciones",
            listOf(
                WidgetKind.CLOCK to WSize(2, 2), WidgetKind.MUSIC to WSize(2, 2),
                WidgetKind.AGENDA to WSize(2, 2), WidgetKind.NOTES to WSize(1, 2), WidgetKind.REMINDERS to WSize(1, 2),
            )
        ),
        Template(
            "Reuniones", "Agenda primero, avisos y correo al lado",
            listOf(
                WidgetKind.AGENDA to WSize(2, 2), WidgetKind.CLOCK to WSize(2, 1), WidgetKind.MAIL to WSize(2, 1),
                WidgetKind.NOTIFICATIONS to WSize(2, 2), WidgetKind.NOTES to WSize(1, 2), WidgetKind.WEATHER to WSize(1, 1), WidgetKind.BATTERY to WSize(1, 1),
            )
        ),
        Template(
            "Productivo", "Pomodoro, próxima reunión y tus apps",
            listOf(
                WidgetKind.CLOCK to WSize(2, 1), WidgetKind.NEXT_EVENT to WSize(2, 1),
                WidgetKind.POMODORO to WSize(1, 1), WidgetKind.SELAH to WSize(1, 1), WidgetKind.GMAIL to WSize(2, 1),
                WidgetKind.MUSIC to WSize(2, 2), WidgetKind.SHORTCUTS to WSize(2, 1), WidgetKind.WATER to WSize(1, 1), WidgetKind.QUOTE to WSize(1, 1),
                WidgetKind.CLAUDE to WSize(2, 2), WidgetKind.MONTH to WSize(1, 2), WidgetKind.CURRENCY to WSize(1, 2),
            )
        ),
    )
}

data class Slot(val widget: PlacedWidget, val kind: WidgetKind, val page: Int, val x: Int, val y: Int, val w: Int, val h: Int)

/** Acomoda los widgets en orden: cada uno va al primer hueco libre, creando páginas cuando hace falta. */
fun pack(list: List<PlacedWidget>): Pair<List<Slot>, Int> {
    val pages = mutableListOf<Array<BooleanArray>>()
    val out = mutableListOf<Slot>()
    for (pw in list) {
        val kind = WidgetKind.of(pw.kind) ?: continue
        val w = pw.w.coerceIn(1, GRID_COLS)
        val h = pw.h.coerceIn(1, GRID_ROWS)
        var p = 0
        var placed = false
        while (!placed) {
            if (p == pages.size) pages.add(Array(GRID_ROWS) { BooleanArray(GRID_COLS) })
            val g = pages[p]
            loop@ for (y in 0..GRID_ROWS - h) for (x in 0..GRID_COLS - w) {
                var free = true
                for (dy in 0 until h) for (dx in 0 until w) if (g[y + dy][x + dx]) free = false
                if (free) {
                    for (dy in 0 until h) for (dx in 0 until w) g[y + dy][x + dx] = true
                    out += Slot(pw, kind, p, x, y, w, h)
                    placed = true
                    break@loop
                }
            }
            p++
        }
    }
    return out to maxOf(pages.size, 1)
}
