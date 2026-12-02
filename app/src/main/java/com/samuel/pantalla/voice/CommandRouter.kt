package com.samuel.pantalla.voice

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.CalendarRepo
import com.samuel.pantalla.data.MusicRepo
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.data.Reminder
import com.samuel.pantalla.data.ReminderScheduler
import com.samuel.pantalla.data.WeatherRepo
import com.samuel.pantalla.widgets.navigateTo
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Entiende una frase con una o varias órdenes ("pon música y llévame a casa")
 * y las ejecuta en orden. Funciona sin internet con frases conocidas.
 */
object CommandRouter {
    private val hm = DateTimeFormatter.ofPattern("h:mm a", com.samuel.pantalla.ui.components.Es)

    private val triggers = listOf(
        "pon musica", "pon la musica", "reproduce", "pon ", "pausa", "pausar", "para la musica", "deten la musica", "quita la musica",
        "siguiente", "cancion anterior", "anterior", "sube el volumen", "baja el volumen",
        "llevame a", "llevame al", "navega a", "navegar a", "como llego a", "vamos a", "ir a",
        "recuerdame", "crea un recordatorio", "recordatorio",
        "anota", "toma nota", "agrega una nota", "nota ",
        "agenda", "agrega un evento", "crea un evento", "programa una reunion",
        "pon una alarma", "alarma", "despiertame",
        "pon un temporizador", "temporizador",
        "abre", "abrir",
        "que hora es", "que dia es", "como esta el clima", "como esta el tiempo", "clima", "va a llover",
        "que tengo hoy", "mi agenda", "lee mis mensajes", "lee los mensajes", "responde a", "contesta a",
        "lee mis notificaciones", "lee las notificaciones", "lee mis correos", "lee los correos",
        "modo carro", "modo trabajo", "muestra las notificaciones", "abre las notificaciones",
        "cancela", "silencio", "callate",
    )
    private val connectors = listOf(" y luego ", " y despues ", " luego ", " despues ", " y tambien ", " tambien ", " y ", ", ", " e ")

    fun split(raw: String): List<String> {
        val n = normalize(raw)
        val starts = sortedSetOf(0)
        for (t in triggers) {
            var i = n.indexOf(t)
            while (i >= 0) {
                val before = n.substring(0, i)
                if (i == 0 || connectors.any { before.endsWith(it) }) starts += i
                i = n.indexOf(t, i + 1)
            }
        }
        val list = starts.toList()
        return list.mapIndexed { k, s -> raw.substring(s, if (k + 1 < list.size) list[k + 1] else raw.length) }
            .map { seg ->
                var x = seg.trim().trimEnd(',', '.')
                for (c in listOf("y luego", "y después", "y despues", "y también", "y tambien", "luego", "después", "despues", "también", "tambien")) {
                    if (normalize(x).endsWith(" " + normalize(c))) x = x.dropLast(c.length).trim()
                }
                if (normalize(x).endsWith(" y")) x = x.dropLast(2)
                if (normalize(x).endsWith(" e")) x = x.dropLast(2)
                x.trim().trimEnd(',')
            }
            .filter { it.isNotBlank() }
    }

    suspend fun run(ctx: Context, raw: String): String {
        val parts = split(raw)
        if (parts.isEmpty()) return "No te escuché bien"
        val answers = parts.map { runCatching { one(ctx, it) }.getOrElse { "No pude hacer: $it" } }
        return answers.filter { it.isNotBlank() }.joinToString(". ")
    }

    private fun after(seg: String, vararg keys: String): String? {
        val n = normalize(seg)
        for (k in keys) if (n.startsWith(k)) return seg.substring(k.length).trim().trimStart(':', ',').trim()
        return null
    }

    private suspend fun one(ctx: Context, seg: String): String {
        val n = normalize(seg)
        val store = PantallaApp.instance.store

        // Música
        if (n.startsWith("pausa") || n.startsWith("para la musica") || n.startsWith("deten la musica") || n.startsWith("quita la musica")) {
            if (MusicRepo.state.value.playing) MusicRepo.playPause(); return "Música en pausa"
        }
        if (n.startsWith("siguiente")) { MusicRepo.next(); return "Siguiente canción" }
        if (n.startsWith("cancion anterior") || n.startsWith("anterior")) { MusicRepo.previous(); return "Canción anterior" }
        if (n.startsWith("sube el volumen") || n.startsWith("baja el volumen")) {
            val am = ctx.getSystemService(AudioManager::class.java)
            val dir = if (n.startsWith("sube")) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            repeat(2) { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI) }
            return if (dir == AudioManager.ADJUST_RAISE) "Subí el volumen" else "Bajé el volumen"
        }
        after(seg, "pon musica", "pon la musica")?.let { q ->
            return playMusic(ctx, q.removePrefix("de ").trim())
        }
        after(seg, "reproduce")?.let { q -> return playMusic(ctx, q) }

        // Navegación
        after(seg, "llevame al", "llevame a", "navega a", "navegar a", "como llego a", "vamos a", "ir a")?.let { dest ->
            val clean = dest.removePrefix("la ").removePrefix("el ").trim()
            val places = store.places.first()
            val match = places.firstOrNull { p ->
                val pn = normalize(p.name)
                normalize(clean) == pn || normalize(clean) == "mi $pn" || (pn == "trabajo" && normalize(clean) in setOf("oficina", "la oficina"))
            }
            val address = match?.address?.takeIf { it.isNotBlank() } ?: clean
            if (match != null && match.address.isBlank()) return "Aún no tengo guardada la dirección de ${match.name}"
            store.addHistory(address)
            navigateTo(ctx, address)
            return "Te llevo a $clean"
        }

        // Recordatorios
        after(seg, "recuerdame", "crea un recordatorio", "recordatorio")?.let { rest ->
            val p = TimeParser.parse(rest)
            val at = p.at ?: LocalDateTime.now().plusHours(1)
            val text = p.rest.ifBlank { "Recordatorio" }
            val r = Reminder(System.currentTimeMillis(), text.replaceFirstChar { it.uppercase() }, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            store.addReminder(r); ReminderScheduler.schedule(ctx, r)
            return "Te recuerdo $text " + whenText(at) + if (p.at == null) ", en una hora" else ""
        }

        // Notas
        after(seg, "toma nota", "agrega una nota", "anota", "nota")?.let { rest ->
            val text = rest.removePrefix("que ").trim()
            if (text.isBlank()) return "¿Qué quieres que anote?"
            store.addNote(text.replaceFirstChar { it.uppercase() }); return "Anotado"
        }

        // Eventos de calendario
        after(seg, "agrega un evento", "crea un evento", "programa una reunion", "agenda")?.let { rest ->
            val p = TimeParser.parse(rest)
            val at = p.at ?: return "¿A qué hora es ${p.rest}?"
            val title = p.rest.ifBlank { "Evento" }.replaceFirstChar { it.uppercase() }
            return if (insertEvent(ctx, title, at)) "Agendé $title " + whenText(at) else "No pude escribir en tu calendario; revisa el permiso de calendario"
        }

        // Alarma y temporizador
        after(seg, "pon una alarma", "alarma", "despiertame")?.let { rest ->
            val p = TimeParser.parse(rest)
            val at = p.at ?: return "¿A qué hora pongo la alarma?"
            ctx.startActivity(
                Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, at.hour).putExtra(AlarmClock.EXTRA_MINUTES, at.minute)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true).putExtra(AlarmClock.EXTRA_MESSAGE, "Selah").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return "Alarma " + whenText(at)
        }
        after(seg, "pon un temporizador", "temporizador")?.let { rest ->
            val secs = TimeParser.durationSeconds(rest) ?: return "¿De cuánto tiempo?"
            ctx.startActivity(
                Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, secs)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return "Temporizador de " + if (secs >= 60) "${secs / 60} minutos" else "$secs segundos"
        }

        // Navegación interna
        val bare = n.removePrefix("en ").removePrefix("el ").removePrefix("modo ").removePrefix("de ").trim()
        if (bare == "carro" || bare == "el carro" || bare == "manejando") { AppNav.request.value = "car"; return "Modo carro" }
        if (bare == "trabajo" || bare == "la oficina" || bare == "oficina") { AppNav.request.value = "work"; return "Modo trabajo" }
        if (n.startsWith("modo carro")) { AppNav.request.value = "car"; return "Modo carro" }
        if (n.startsWith("modo trabajo")) { AppNav.request.value = "work"; return "Modo trabajo" }
        if (n.startsWith("muestra las notificaciones") || n.startsWith("abre las notificaciones") || n.startsWith("notificaciones")) { AppNav.request.value = "notifications"; return "" }

        // Abrir apps
        after(seg, "abre", "abrir")?.let { name -> return openApp(ctx, name) }

        // Información
        if (n.startsWith("que hora es")) return "Son las " + LocalDateTime.now().format(hm)
        if (n.startsWith("que dia es")) return "Hoy es " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", com.samuel.pantalla.ui.components.Es))
        if (n.startsWith("como esta el clima") || n.startsWith("como esta el tiempo") || n.startsWith("clima") || n.startsWith("va a llover")) {
            WeatherRepo.refreshIfStale(ctx)
            val w = WeatherRepo.weather.value ?: return "No tengo el clima ahora"
            val rain = w.days.firstOrNull()?.rainChance ?: 0
            return "En ${w.city} hay ${w.temp.roundToInt()} grados, ${WeatherRepo.describe(w.code).lowercase()}. Probabilidad de lluvia $rain por ciento"
        }
        if (n.startsWith("que tengo hoy") || n.startsWith("mi agenda")) {
            val evs = CalendarRepo.events(ctx, LocalDate.now(), 1).filter { it.end > System.currentTimeMillis() }
            if (evs.isEmpty()) return "No tienes más eventos hoy"
            return "Tienes ${evs.size} " + (if (evs.size == 1) "evento" else "eventos") + ": " + evs.take(4).joinToString(", ") { e ->
                if (e.allDay) e.title else e.title + " a las " + Instant.ofEpochMilli(e.begin).atZone(ZoneId.systemDefault()).toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a", com.samuel.pantalla.ui.components.Es))
            }
        }

        // Mensajes, notificaciones y correo
        if (n.startsWith("lee mis mensajes") || n.startsWith("lee los mensajes")) {
            val m = NotificationsRepo.items.value.filter { it.isMessage }
            if (m.isEmpty()) return "No tienes mensajes nuevos"
            return m.take(5).joinToString(". ") { "${it.title} dice: ${it.text}" }
        }
        if (n.startsWith("lee mis notificaciones") || n.startsWith("lee las notificaciones")) {
            val m = NotificationsRepo.items.value.filterNot { it.isMail }
            if (m.isEmpty()) return "No tienes notificaciones"
            return "Tienes ${m.size}. " + m.take(5).joinToString(". ") { "${it.app}: ${it.title}" }
        }
        if (n.startsWith("lee mis correos") || n.startsWith("lee los correos")) {
            val m = NotificationsRepo.items.value.filter { it.isMail }
            if (m.isEmpty()) return "No tienes correos nuevos"
            return m.take(5).joinToString(". ") { "De ${it.title}: ${it.text.lineSequence().firstOrNull().orEmpty()}" }
        }
        after(seg, "responde a", "contesta a")?.let { rest ->
            // "responde a Juan que voy en 10 minutos"
            val m = Regex("^(.+?)(?:\\s+(?:que|diciendo|diciendole|:)\\s+|:\\s*)(.+)$", RegexOption.IGNORE_CASE).find(rest)
                ?: return "¿Qué le respondo a $rest?"
            val who = m.groupValues[1].trim()
            val text = m.groupValues[2].trim()
            val item = NotificationsRepo.items.value.filter { it.isMessage }.firstOrNull { normalize(it.title).contains(normalize(who)) }
                ?: return "No encontré un mensaje de $who"
            return if (NotificationsRepo.reply(ctx, item, text.replaceFirstChar { it.uppercase() })) "Le respondí a ${item.title}" else "No pude responder a ${item.title}"
        }

        if (n.startsWith("cancela") || n.startsWith("silencio") || n.startsWith("callate")) return ""

        after(seg, "pon")?.let { q -> if (q.isNotBlank()) return playMusic(ctx, q) }
        return "No entendí: $seg"
    }

    private fun whenText(at: LocalDateTime): String {
        val today = LocalDate.now()
        val day = when (at.toLocalDate()) {
            today -> "hoy"
            today.plusDays(1) -> "mañana"
            else -> "el " + at.format(DateTimeFormatter.ofPattern("EEEE d", com.samuel.pantalla.ui.components.Es))
        }
        return "$day a las " + at.format(hm)
    }

    private fun playMusic(ctx: Context, query: String): String {
        if (query.isBlank()) {
            if (MusicRepo.state.value.available) { if (!MusicRepo.state.value.playing) MusicRepo.playPause() } else MusicRepo.openPlayer(ctx)
            return "Pongo tu música"
        }
        val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(android.app.SearchManager.QUERY, query)
            .setPackage("com.spotify.music")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { ctx.startActivity(i); "Pongo $query en Spotify" }.getOrDefault("No pude abrir Spotify")
    }

    private fun openApp(ctx: Context, name: String): String {
        val pm = ctx.packageManager
        val target = normalize(name.removePrefix("la ").removePrefix("el ").trim())
        if (target.isBlank()) return "¿Qué aplicación abro?"
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, 0)
        val best = apps.firstOrNull { normalize(it.loadLabel(pm).toString()) == target }
            ?: apps.firstOrNull { normalize(it.loadLabel(pm).toString()).contains(target) }
            ?: return "No encontré la app $name"
        val intent = pm.getLaunchIntentForPackage(best.activityInfo.packageName) ?: return "No pude abrir $name"
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Abriendo ${best.loadLabel(pm)}"
    }

    private fun insertEvent(ctx: Context, title: String, at: LocalDateTime): Boolean {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED) return false
        val cr = ctx.contentResolver
        val calId = cr.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.IS_PRIMARY, CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL),
            "${CalendarContract.Calendars.VISIBLE} = 1 AND ${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}",
            null, null
        )?.use { c ->
            var first: Long? = null
            var primary: Long? = null
            while (c.moveToNext()) {
                if (first == null) first = c.getLong(0)
                if (c.getInt(1) == 1 && primary == null) primary = c.getLong(0)
            }
            primary ?: first
        } ?: return false
        val start = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val v = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calId)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.DTEND, start + 60 * 60_000L)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }
        return cr.insert(CalendarContract.Events.CONTENT_URI, v) != null
    }
}
