package com.samuel.pantalla

import android.Manifest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.collectAsState
import com.samuel.pantalla.data.CarBluetooth
import com.samuel.pantalla.data.MusicRepo
import com.samuel.pantalla.data.Speech
import com.samuel.pantalla.ui.components.ambientTouchSource
import com.samuel.pantalla.ui.screens.greetingText
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.ui.components.AmbientBackground
import com.samuel.pantalla.ui.screens.CarScreen
import com.samuel.pantalla.ui.screens.Mode
import com.samuel.pantalla.ui.screens.ModeSelectScreen
import com.samuel.pantalla.ui.screens.WorkDashboard
import com.samuel.pantalla.ui.theme.PantallaTheme
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.components.SelahOverlay
import com.samuel.pantalla.ui.screens.NotificationsScreen
import com.samuel.pantalla.voice.AppNav
import com.samuel.pantalla.voice.VoiceService
import com.samuel.pantalla.voice.VoiceEngine
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Speech.init(this)
        CarBluetooth.register(this)
        if (intent?.getBooleanExtra(EXTRA_CAR, false) == true) CarBluetooth.markConnected()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContent {
            PantallaTheme {
                val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                    // Con el micrófono concedido, Selah empieza a escuchar su nombre.
                    VoiceService.start(this@MainActivity)
                }
                LaunchedEffect(Unit) {
                    VoiceService.start(this@MainActivity)
                    permissions.launch(
                        arrayOf(
                            Manifest.permission.RECORD_AUDIO,
                            Manifest.permission.READ_CALENDAR,
                            Manifest.permission.WRITE_CALENDAR,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.POST_NOTIFICATIONS,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.BLUETOOTH_CONNECT,
                        )
                    )
                }
                var mode by rememberSaveable { mutableStateOf<Mode?>(null) }
                var greeted by rememberSaveable { mutableStateOf(false) }
                var showNotifications by rememberSaveable { mutableStateOf(false) }
                // Órdenes de navegación de Selah y de los botones (modo carro, trabajo, notificaciones).
                val nav by AppNav.request.collectAsState()
                LaunchedEffect(nav) {
                    when (nav) {
                        "work" -> { mode = Mode.WORK; showNotifications = false }
                        "car" -> { mode = Mode.CAR; showNotifications = false }
                        "notifications" -> showNotifications = true
                        "home" -> { mode = null; showNotifications = false }
                    }
                    if (nav != null) AppNav.request.value = null
                }
                LaunchedEffect(Unit) {
                    if (!greeted) {
                        greeted = true
                        Speech.speak(greetingText(java.time.LocalTime.now().hour) + ", Samuel. Soy Selah. ¿Empezamos en modo trabajo o en el carro?") {
                            // Escucha la respuesta sin tener que decir "Selah".
                            if (mode == null) VoiceEngine.talkNow()
                        }
                    }
                }
                // Al conectarse al Bluetooth del carro, pasa solo al modo Carro.
                val carConnected by CarBluetooth.connected.collectAsState()
                LaunchedEffect(carConnected) {
                    if (carConnected && mode != Mode.CAR) {
                        mode = Mode.CAR
                        Speech.speak("Modo carro activado")
                    }
                }
                Box(Modifier.fillMaxSize().ambientTouchSource()) {
                    AmbientBackground(warm = mode == Mode.CAR)
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            (fadeIn(spring(dampingRatio = 1f)) + scaleIn(spring(dampingRatio = 1f), initialScale = 0.98f))
                                .togetherWith(fadeOut(spring(dampingRatio = 1f)))
                        },
                        label = "mode"
                    ) { m ->
                        when (m) {
                            null -> ModeSelectScreen { mode = it }
                            Mode.WORK -> WorkDashboard(onExit = { mode = null })
                            Mode.CAR -> CarScreen(onBack = { mode = null })
                        }
                    }
                    AnimatedVisibility(
                        showNotifications,
                        enter = fadeIn(spring(dampingRatio = 1f)) + slideInVertically(spring(dampingRatio = 1f, stiffness = 400f)) { it / 6 },
                        exit = fadeOut(spring(dampingRatio = 1f)) + slideOutVertically(spring(dampingRatio = 1f, stiffness = 400f)) { it / 6 },
                    ) {
                        Box(Modifier.fillMaxSize().background(Palette.Canvas.copy(alpha = 0.92f))) {
                            NotificationsScreen(onBack = { showNotifications = false })
                        }
                    }
                    SelahOverlay()
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_CAR, false)) CarBluetooth.markConnected()
    }

    companion object {
        const val EXTRA_CAR = "abrir_carro"
    }

    override fun onResume() {
        super.onResume()
        if (NotificationsRepo.isAccessGranted(this)) MusicRepo.start(this)
    }
}
