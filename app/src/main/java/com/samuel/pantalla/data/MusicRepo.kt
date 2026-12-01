package com.samuel.pantalla.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.samuel.pantalla.service.NotificationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class MusicState(
    val available: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val art: Bitmap? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val positionUpdatedAt: Long = 0,
    val speed: Float = 1f,
    val durationMs: Long = 0,
    val pkg: String = "",
) {
    fun currentPosition(nowElapsed: Long = SystemClock.elapsedRealtime()): Long {
        if (!playing) return positionMs
        val p = positionMs + ((nowElapsed - positionUpdatedAt) * speed).toLong()
        return if (durationMs > 0) p.coerceIn(0, durationMs) else p
    }
}

/**
 * Controla la música que suene en el teléfono (Spotify, YouTube Music, etc.)
 * a través de las sesiones multimedia. Requiere el acceso a notificaciones.
 */
object MusicRepo {
    private val _state = MutableStateFlow(MusicState())
    val state: StateFlow<MusicState> = _state

    private var manager: MediaSessionManager? = null
    private var controller: MediaController? = null
    private val main = Handler(Looper.getMainLooper())

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() {
            controller = null
            refreshSessions()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        pick(list.orEmpty())
    }

    private var appContext: Context? = null

    fun start(ctx: Context) {
        appContext = ctx.applicationContext
        if (manager != null) {
            refreshSessions(); return
        }
        val m = ctx.getSystemService(MediaSessionManager::class.java)
        val cn = ComponentName(ctx, NotificationService::class.java)
        try {
            m.addOnActiveSessionsChangedListener(sessionsListener, cn, main)
            manager = m
            pick(m.getActiveSessions(cn))
        } catch (_: SecurityException) {
            // Sin acceso a notificaciones todavía
        }
    }

    private fun refreshSessions() {
        val ctx = appContext ?: return
        val m = manager ?: return
        try {
            pick(m.getActiveSessions(ComponentName(ctx, NotificationService::class.java)))
        } catch (_: SecurityException) { }
    }

    private fun pick(list: List<MediaController>) {
        val best = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
        if (best?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = best
            best?.registerCallback(callback, main)
        }
        publish()
    }

    private fun publish() {
        val c = controller
        if (c == null) {
            _state.value = MusicState(); return
        }
        val md = c.metadata
        val ps = c.playbackState
        _state.value = MusicState(
            available = true,
            title = md?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = (md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty(),
            album = md?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
            art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART),
            playing = ps?.state == PlaybackState.STATE_PLAYING,
            positionMs = ps?.position ?: 0,
            positionUpdatedAt = ps?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
            speed = ps?.playbackSpeed ?: 1f,
            durationMs = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0,
            pkg = c.packageName,
        )
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun next() { controller?.transportControls?.skipToNext() }
    fun previous() { controller?.transportControls?.skipToPrevious() }

    fun openPlayer(ctx: Context) {
        val pkg = _state.value.pkg.ifEmpty { "com.spotify.music" }
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
            ?: ctx.packageManager.getLaunchIntentForPackage("com.spotify.music")
        intent?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
