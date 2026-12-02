package com.samuel.pantalla.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.samuel.pantalla.data.Speech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class VoiceState { OFF, WAITING, LISTENING, THINKING, ANSWERING }

data class VoiceUi(
    val state: VoiceState = VoiceState.OFF,
    val heard: String = "",
    val answer: String = "",
    val level: Float = 0f,
    val dictating: Boolean = false,
)

/**
 * Selah: escucha en segundo plano hasta oír su nombre, luego toma la orden,
 * la ejecuta (una o varias acciones) y responde en voz alta.
 * Usa el reconocimiento de voz del teléfono; prefiere el modo sin internet cuando existe.
 */
object VoiceEngine {
    private enum class Session { WAKE, COMMAND, DICTATE }

    private val _ui = MutableStateFlow(VoiceUi())
    val ui: StateFlow<VoiceUi> = _ui

    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var app: Context? = null
    private var recognizer: SpeechRecognizer? = null
    private var session = Session.WAKE
    private var alwaysOn = true
    private var running = false
    private var onDeviceBroken = false
    private var dictateCb: ((String?) -> Unit)? = null
    private var wakeHeard = false

    private val wakeWords = setOf("selah", "sela", "cela", "zela", "sella", "celah", "zelah", "shela", "seila", "sella", "selá")

    fun hasMic(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun start(ctx: Context, continuous: Boolean) {
        app = ctx.applicationContext
        alwaysOn = continuous
        running = true
        if (!hasMic(ctx)) { _ui.value = VoiceUi(VoiceState.OFF); return }
        if (alwaysOn) listenWake() else idle()
    }

    fun setAlwaysOn(on: Boolean) {
        alwaysOn = on
        if (_ui.value.state == VoiceState.WAITING || _ui.value.state == VoiceState.OFF) {
            if (on) listenWake() else { destroy(); idle() }
        }
    }

    fun stop() {
        running = false
        destroy()
        _ui.value = VoiceUi(VoiceState.OFF)
    }

    /** Botón de micrófono: escuchar una orden ya. */
    fun talkNow() {
        val ctx = app ?: com.samuel.pantalla.PantallaApp.instance.also { app = it }
        if (!hasMic(ctx)) { Speech.speak("Necesito el permiso del micrófono para escucharte"); return }
        Speech.stop()
        startSession(Session.COMMAND)
    }

    /** Dictado de un texto (dirección, respuesta, nota). Devuelve null si no se entendió. */
    fun dictate(onResult: (String?) -> Unit) {
        val ctx = app ?: com.samuel.pantalla.PantallaApp.instance.also { app = it }
        if (!hasMic(ctx)) { Speech.speak("Necesito el permiso del micrófono para escucharte"); return onResult(null) }
        Speech.stop()
        dictateCb = onResult
        startSession(Session.DICTATE)
    }

    fun cancel() {
        Speech.stop()
        dictateCb?.invoke(null); dictateCb = null
        resume()
    }

    private fun idle() { _ui.value = VoiceUi(if (alwaysOn) VoiceState.WAITING else VoiceState.OFF) }

    private fun resume() {
        if (!running) return
        if (alwaysOn) main.postDelayed({ listenWake() }, 300) else { destroy(); idle() }
    }

    private fun listenWake() {
        if (!running || !alwaysOn) return
        wakeHeard = false
        startSession(Session.WAKE)
    }

    private fun destroy() {
        main.removeCallbacksAndMessages(null)
        recognizer?.let { runCatching { it.cancel(); it.destroy() } }
        recognizer = null
    }

    private fun startSession(s: Session) {
        val ctx = app ?: return
        destroy()
        session = s
        val useOnDevice = s == Session.WAKE && !onDeviceBroken && Build.VERSION.SDK_INT >= 33 &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx)
        val r = runCatching {
            if (useOnDevice) SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx) else SpeechRecognizer.createSpeechRecognizer(ctx)
        }.getOrNull()
        if (r == null || !SpeechRecognizer.isRecognitionAvailable(ctx)) {
            _ui.value = VoiceUi(VoiceState.OFF, answer = "Este teléfono no tiene reconocimiento de voz")
            return
        }
        recognizer = r
        r.setRecognitionListener(Listener(useOnDevice))
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CO")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
            if (s == Session.WAKE) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, if (s == Session.DICTATE) 2000L else 1200L)
        }
        _ui.value = when (s) {
            Session.WAKE -> VoiceUi(VoiceState.WAITING)
            Session.COMMAND -> VoiceUi(VoiceState.LISTENING)
            Session.DICTATE -> VoiceUi(VoiceState.LISTENING, dictating = true)
        }
        runCatching { r.startListening(intent) }.onFailure { main.postDelayed({ resume() }, 1500) }
    }

    /** Si la frase empieza con "Selah" (u "oye Selah"), devuelve lo que viene después; si no, null. */
    fun afterWake(text: String): String? {
        val n = normalize(text).replace(Regex("[,.!?¿¡]"), " ").trim()
        val words = n.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return null
        var idx = 0
        if (words[0] in setOf("oye", "hola", "ok", "okay", "hey", "ey") && words.size > 1) idx = 1
        val isWake = words[idx] in wakeWords || (words[idx] == "se" && words.getOrNull(idx + 1) == "la" && idx == 0 && words.size <= 2)
        if (!isWake) return null
        val skip = if (words[idx] == "se") idx + 2 else idx + 1
        // Recortar en el texto original la misma cantidad de palabras
        val origWords = text.trim().split(Regex("\\s+"))
        return origWords.drop(skip).joinToString(" ").trim().trimStart(',', '.').trim()
    }

    private class Listener(val onDevice: Boolean) : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            if (session != Session.WAKE || wakeHeard) _ui.value = _ui.value.copy(level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (t.isBlank()) return
            when (session) {
                Session.WAKE -> afterWake(t)?.let { rest ->
                    wakeHeard = true
                    _ui.value = VoiceUi(VoiceState.LISTENING, heard = rest)
                }
                else -> _ui.value = _ui.value.copy(heard = t)
            }
        }

        override fun onResults(results: Bundle?) {
            val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            when (session) {
                Session.WAKE -> {
                    val rest = list.firstNotNullOfOrNull { afterWake(it) }
                    when {
                        rest == null -> resume()
                        rest.isBlank() -> {
                            _ui.value = VoiceUi(VoiceState.ANSWERING, answer = "¿Sí?")
                            Speech.speak("¿Sí?") { startSession(Session.COMMAND) }
                        }
                        else -> execute(rest)
                    }
                }
                Session.COMMAND -> {
                    val t = list.firstOrNull().orEmpty()
                    // Si repitió "Selah ..." en la orden, quitarlo
                    execute(afterWake(t) ?: t)
                }
                Session.DICTATE -> {
                    val t = list.firstOrNull()
                    dictateCb?.invoke(t?.takeIf { it.isNotBlank() }); dictateCb = null
                    destroy(); idle(); resume()
                }
            }
        }

        override fun onError(error: Int) {
            if (onDevice && error in setOf(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE, SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_CLIENT)) {
                onDeviceBroken = true
            }
            when (session) {
                Session.WAKE -> {
                    val delay = when (error) {
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1500L
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> { stop(); return }
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> 3000L
                        else -> 250L
                    }
                    main.postDelayed({ listenWake() }, delay)
                }
                Session.COMMAND -> {
                    _ui.value = VoiceUi(VoiceState.ANSWERING, answer = "No te escuché")
                    main.postDelayed({ resume(); if (!alwaysOn) idle() }, 1200)
                }
                Session.DICTATE -> {
                    dictateCb?.invoke(null); dictateCb = null
                    resume(); if (!alwaysOn) idle()
                }
            }
        }
    }

    private fun execute(text: String) {
        val ctx = app ?: return
        destroy()
        _ui.value = VoiceUi(VoiceState.THINKING, heard = text)
        scope.launch {
            val answer = CommandRouter.run(ctx, text)
            _ui.value = VoiceUi(VoiceState.ANSWERING, heard = text, answer = answer)
            if (answer.isBlank()) { resume(); if (!alwaysOn) idle() }
            else Speech.speak(answer) {
                main.postDelayed({ if (_ui.value.state == VoiceState.ANSWERING) { resume(); if (!alwaysOn) idle() } }, 600)
            }
        }
    }
}
