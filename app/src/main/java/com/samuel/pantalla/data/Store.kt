package com.samuel.pantalla.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.samuel.pantalla.widgets.Templates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PlacedWidget(val id: String, val kind: String, val w: Int, val h: Int)

@Serializable
data class Place(val name: String, val address: String)

@Serializable
data class Note(val id: Long, val text: String)

@Serializable
data class Reminder(val id: Long, val text: String, val at: Long, val done: Boolean = false)

private val Context.dataStore by preferencesDataStore(name = "pantalla")

/** Guarda la distribución de widgets, notas y recordatorios en el teléfono (funciona sin internet). */
class Store(private val ctx: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val kWork = stringPreferencesKey("layout_trabajo")
    private val kNotes = stringPreferencesKey("notas")
    private val kReminders = stringPreferencesKey("recordatorios")
    private val kClockFont = stringPreferencesKey("reloj_fuente")
    private val kPlaces = stringPreferencesKey("destinos")
    private val kHistory = stringPreferencesKey("historial_destinos")
    private val kVoice = stringPreferencesKey("selah_escucha")
    private val kCar = stringPreferencesKey("layout_carro")

    private inline fun <reified T> decode(raw: String?, fallback: T): T =
        raw?.let { runCatching { json.decodeFromString<T>(it) }.getOrNull() } ?: fallback

    val workLayout: Flow<List<PlacedWidget>> =
        ctx.dataStore.data.map { decode(it[kWork], Templates.all.first().widgets()) }

    val notes: Flow<List<Note>> = ctx.dataStore.data.map { decode(it[kNotes], emptyList()) }

    val reminders: Flow<List<Reminder>> = ctx.dataStore.data.map { decode(it[kReminders], emptyList()) }

    suspend fun saveWorkLayout(list: List<PlacedWidget>) {
        ctx.dataStore.edit { it[kWork] = json.encodeToString(list) }
    }

    suspend fun addNote(text: String) {
        ctx.dataStore.edit {
            val cur = decode(it[kNotes], emptyList<Note>())
            it[kNotes] = json.encodeToString(listOf(Note(System.currentTimeMillis(), text)) + cur)
        }
    }

    suspend fun deleteNote(id: Long) {
        ctx.dataStore.edit {
            val cur = decode(it[kNotes], emptyList<Note>())
            it[kNotes] = json.encodeToString(cur.filterNot { n -> n.id == id })
        }
    }

    suspend fun addReminder(r: Reminder) {
        ctx.dataStore.edit {
            val cur = decode(it[kReminders], emptyList<Reminder>())
            it[kReminders] = json.encodeToString((cur + r).sortedBy { x -> x.at })
        }
    }

    suspend fun updateReminder(id: Long, transform: (Reminder) -> Reminder?) {
        ctx.dataStore.edit {
            val cur = decode(it[kReminders], emptyList<Reminder>())
            it[kReminders] = json.encodeToString(cur.mapNotNull { r -> if (r.id == id) transform(r) else r })
        }
    }

    val clockFont: Flow<String?> = ctx.dataStore.data.map { it[kClockFont] }

    suspend fun setClockFont(id: String) {
        ctx.dataStore.edit { it[kClockFont] = id }
    }

    /** Destinos favoritos del modo Carro (nombre -> dirección). */
    val places: Flow<List<Place>> = ctx.dataStore.data.map {
        decode(it[kPlaces], listOf(Place("Casa", ""), Place("Trabajo", "")))
    }

    suspend fun savePlaces(list: List<Place>) {
        ctx.dataStore.edit { it[kPlaces] = json.encodeToString(list) }
    }

    /** Direcciones usadas en el carro, la más reciente primero. */
    val history: Flow<List<String>> = ctx.dataStore.data.map { decode(it[kHistory], emptyList()) }

    suspend fun addHistory(address: String) {
        ctx.dataStore.edit {
            val cur = decode(it[kHistory], emptyList<String>())
            it[kHistory] = json.encodeToString((listOf(address) + cur.filterNot { a -> a.equals(address, true) }).take(30))
        }
    }

    suspend fun removeHistory(address: String) {
        ctx.dataStore.edit {
            val cur = decode(it[kHistory], emptyList<String>())
            it[kHistory] = json.encodeToString(cur.filterNot { a -> a == address })
        }
    }

    /** Escucha continua de "Selah" (encendida por defecto). */
    val voiceAlwaysOn: Flow<Boolean> = ctx.dataStore.data.map { it[kVoice] != "no" }

    suspend fun setVoiceAlwaysOn(on: Boolean) {
        ctx.dataStore.edit { it[kVoice] = if (on) "si" else "no" }
    }

    /** Widgets de la barra lateral del carro. */
    val carLayout: Flow<List<PlacedWidget>> =
        ctx.dataStore.data.map { decode(it[kCar], Templates.carDefault()) }

    suspend fun saveCarLayout(list: List<PlacedWidget>) {
        ctx.dataStore.edit { it[kCar] = json.encodeToString(list) }
    }

    /** Valores sueltos de widgets (vasos de agua, parqueadero, página web...). */
    fun value(key: String): Flow<String?> = ctx.dataStore.data.map { it[stringPreferencesKey("kv_$key")] }

    suspend fun setValue(key: String, v: String?) {
        ctx.dataStore.edit { if (v == null) it.remove(stringPreferencesKey("kv_$key")) else it[stringPreferencesKey("kv_$key")] = v }
    }

    suspend fun remindersNow(): List<Reminder> = reminders.first()
}
