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
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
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
    val shuffle: Boolean = false,
    /** 0 = sin repetir, 1 = repetir canción, 2 = repetir todo */
    val repeat: Int = 0,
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
    private var compat: MediaControllerCompat? = null
    private val compatCallback = object : MediaControllerCompat.Callback() {
        override fun onShuffleModeChanged(shuffleMode: Int) = publish()
        override fun onRepeatModeChanged(repeatMode: Int) = publish()
    }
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
            compat?.unregisterCallback(compatCallback)
            controller = best
            best?.registerCallback(callback, main)
            compat = best?.let { b ->
                appContext?.let { ctx ->
                    runCatching { MediaControllerCompat(ctx, MediaSessionCompat.Token.fromToken(b.sessionToken)) }.getOrNull()
                }
            }
            compat?.registerCallback(compatCallback, main)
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
            shuffle = compat?.shuffleMode?.let { it == PlaybackStateCompat.SHUFFLE_MODE_ALL || it == PlaybackStateCompat.SHUFFLE_MODE_GROUP } ?: false,
            repeat = when (compat?.repeatMode) {
                PlaybackStateCompat.REPEAT_MODE_ONE -> 1
                PlaybackStateCompat.REPEAT_MODE_ALL, PlaybackStateCompat.REPEAT_MODE_GROUP -> 2
                else -> 0
            },
        )
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun toggleShuffle() {
        val c = compat ?: return
        val on = _state.value.shuffle
        c.transportControls.setShuffleMode(if (on) PlaybackStateCompat.SHUFFLE_MODE_NONE else PlaybackStateCompat.SHUFFLE_MODE_ALL)
    }

    fun cycleRepeat() {
        val c = compat ?: return
        val next = when (_state.value.repeat) {
            0 -> PlaybackStateCompat.REPEAT_MODE_ALL
            2 -> PlaybackStateCompat.REPEAT_MODE_ONE
            else -> PlaybackStateCompat.REPEAT_MODE_NONE
        }
        c.transportControls.setRepeatMode(next)
    }

    fun seekTo(ms: Long) { controller?.transportControls?.seekTo(ms) }

    fun next() { controller?.transportControls?.skipToNext() }
    fun previous() { controller?.transportControls?.skipToPrevious() }

    fun openPlayer(ctx: Context) {
        val pkg = _state.value.pkg.ifEmpty { "com.spotify.music" }
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
            ?: ctx.packageManager.getLaunchIntentForPackage("com.spotify.music")
        intent?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
