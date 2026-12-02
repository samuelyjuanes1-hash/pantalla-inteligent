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
                val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
                LaunchedEffect(Unit) {
                    permissions.launch(
                        arrayOf(
                            Manifest.permission.READ_CALENDAR,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.POST_NOTIFICATIONS,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.BLUETOOTH_CONNECT,
                        )
                    )
                }
                var mode by rememberSaveable { mutableStateOf<Mode?>(null) }
                var greeted by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (!greeted) {
                        greeted = true
                        Speech.speak(greetingText(java.time.LocalTime.now().hour) + ", Samuel. Soy Selah. ¿Empezamos en modo trabajo o en el carro?")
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
