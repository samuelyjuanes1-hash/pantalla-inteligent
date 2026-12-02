package com.samuel.pantalla.voice

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Normaliza sin cambiar la longitud: minúsculas y sin tildes (sirve para cortar el texto original). */
fun normalize(s: String): String = buildString(s.length) {
    s.forEach { c ->
        append(
            when (val l = c.lowercaseChar()) {
                'á', 'à', 'ä' -> 'a'; 'é', 'è', 'ë' -> 'e'; 'í', 'ì', 'ï' -> 'i'
                'ó', 'ò', 'ö' -> 'o'; 'ú', 'ù', 'ü' -> 'u'; 'ñ' -> 'n'
                else -> l
            }
        )
    }
}

private val numberWords = mapOf(
    "un" to 1, "una" to 1, "uno" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5, "seis" to 6,
    "siete" to 7, "ocho" to 8, "nueve" to 9, "diez" to 10, "once" to 11, "doce" to 12, "quince" to 15,
    "veinte" to 20, "treinta" to 30, "cuarenta" to 40, "cincuenta" to 50, "media" to 30,
)

private fun num(s: String): Int? = s.toIntOrNull() ?: numberWords[s]

private const val NUM = "(\\d{1,2}|un|una|uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce|quince|veinte|treinta|cuarenta|cincuenta|media)"

data class ParsedTime(val at: LocalDateTime?, val rest: String)

object TimeParser {
    /** Encuentra "en 10 minutos", "mañana a las 5 de la tarde", "a las 17:30"… y devuelve la fecha y el texto sin esa parte. */
    fun parse(text: String, now: LocalDateTime = LocalDateTime.now()): ParsedTime {
        var t = text
        fun cut(r: MatchResult) {
            t = (t.substring(0, r.range.first) + " " + t.substring(r.range.last + 1))
        }
        val n = { normalize(t) }

        // Relativo: en N minutos / horas
        Regex("\\ben $NUM (minutos?|horas?)\\b").find(n())?.let { m ->
            val v = num(m.groupValues[1]) ?: 0
            val unit = m.groupValues[2]
            val at = if (m.groupValues[1] == "media") now.plusMinutes(30)
            else if (unit.startsWith("hora")) now.plusHours(v.toLong()) else now.plusMinutes(v.toLong())
            cut(m); return ParsedTime(at, clean(t))
        }
        Regex("\\ben media hora\\b").find(n())?.let { m -> cut(m); return ParsedTime(now.plusMinutes(30), clean(t)) }

        var day: LocalDate? = null
        Regex("\\bpasado manana\\b").find(n())?.let { m -> day = now.toLocalDate().plusDays(2); cut(m) }
        if (day == null) Regex("\\bmanana\\b(?! a la manana)").find(n())?.let { m ->
            // "mañana" como día solo si no es "de la mañana"
            val before = n().substring(0, m.range.first)
            if (!before.endsWith("de la ")) { day = now.toLocalDate().plusDays(1); cut(m) }
        }
        Regex("\\bhoy\\b").find(n())?.let { m -> day = now.toLocalDate(); cut(m) }

        var time: LocalTime? = null
        val hourRe = Regex("\\b(?:a las|a la|para las|las) (\\d{1,2}|una|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce)(?:[:. ](\\d{2}))?( y media| y cuarto| menos cuarto)?( de la manana| de la tarde| de la noche| am| pm| a\\.? ?m\\.?| p\\.? ?m\\.?)?")
        hourRe.find(n())?.let { m ->
            var h = num(m.groupValues[1]) ?: return@let
            var min = m.groupValues[2].toIntOrNull() ?: 0
            when (m.groupValues[3].trim()) {
                "y media" -> min = 30
                "y cuarto" -> min = 15
                "menos cuarto" -> { h -= 1; min = 45 }
            }
            val mer = m.groupValues[4].trim().replace(".", "").replace(" ", "")
            val pm = mer in setOf("delatarde", "delanoche", "pm")
            val am = mer in setOf("delamanana", "am")
            if (pm && h < 12) h += 12
            if (am && h == 12) h = 0
            if (!pm && !am && h in 1..6) h += 12 // "a las 3" casi siempre es de la tarde
            time = LocalTime.of(h.coerceIn(0, 23), min.coerceIn(0, 59))
            cut(m)
        }

        val at = when {
            time != null -> {
                var dt = LocalDateTime.of(day ?: now.toLocalDate(), time)
                if (day == null && dt.isBefore(now)) dt = dt.plusDays(1)
                dt
            }
            day != null -> LocalDateTime.of(day, LocalTime.of(9, 0))
            else -> null
        }
        return ParsedTime(at, clean(t))
    }

    /** Duración para temporizadores: "10 minutos", "una hora y media", "30 segundos". */
    fun durationSeconds(text: String): Int? {
        val n = normalize(text)
        var total = 0
        Regex("$NUM (horas?|minutos?|segundos?)").findAll(n).forEach { m ->
            val v = num(m.groupValues[1]) ?: 0
            total += when {
                m.groupValues[2].startsWith("hora") -> v * 3600
                m.groupValues[2].startsWith("minuto") -> v * 60
                else -> v
            }
        }
        if (Regex("\\by media\\b").containsMatchIn(n) && total > 0) total += if (n.contains("hora")) 1800 else 30
        return total.takeIf { it > 0 }
    }

    fun clean(s: String) = s.replace(Regex("\\s+"), " ").trim()
        .removePrefix("que ").removePrefix("de ").removePrefix("a ").trim()
        .trimEnd(',', '.', ' ')
}
