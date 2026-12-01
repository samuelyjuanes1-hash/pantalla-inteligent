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

    suspend fun remindersNow(): List<Reminder> = reminders.first()
}
