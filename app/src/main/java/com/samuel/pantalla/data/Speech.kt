package com.samuel.pantalla.data

import android.content.Context
import android.speech.tts.TextToSpeech
import com.samuel.pantalla.ui.components.Es

/** Voz de Selah (texto a voz de Android, en español, funciona sin internet). */
object Speech {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = mutableListOf<String>()

    fun init(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Es
                tts?.setSpeechRate(1.0f)
                pending.forEach { speak(it) }
                pending.clear()
            }
        }
    }

    fun speak(text: String, flush: Boolean = true) {
        val t = tts
        if (t == null || !ready) {
            pending += text; return
        }
        t.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, text.hashCode().toString())
    }

    fun stop() { tts?.stop() }
}
