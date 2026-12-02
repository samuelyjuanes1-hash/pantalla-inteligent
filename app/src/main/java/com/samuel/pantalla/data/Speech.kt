package com.samuel.pantalla.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.samuel.pantalla.ui.components.Es
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Voz de Selah (texto a voz de Android, en español, funciona sin internet). */
object Speech {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = mutableListOf<Pair<String, (() -> Unit)?>>()
    private val callbacks = mutableMapOf<String, () -> Unit>()
    private val main = Handler(Looper.getMainLooper())
    private var counter = 0

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking

    fun init(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Es
                tts?.setSpeechRate(1.02f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { _speaking.value = true }
                    override fun onDone(utteranceId: String?) = finish(utteranceId)
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = finish(utteranceId)
                })
                pending.forEach { (t, cb) -> speak(t, onDone = cb) }
                pending.clear()
            }
        }
    }

    private fun finish(id: String?) {
        main.post {
            _speaking.value = false
            id?.let { callbacks.remove(it)?.invoke() }
        }
    }

    fun speak(text: String, flush: Boolean = true, onDone: (() -> Unit)? = null) {
        val t = tts
        if (t == null || !ready) {
            pending += text to onDone; return
        }
        val id = "u${counter++}"
        if (onDone != null) callbacks[id] = onDone
        t.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, id)
    }

    fun stop() { tts?.stop(); _speaking.value = false }
}
