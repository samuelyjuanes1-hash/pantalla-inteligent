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
import com.samuel.pantalla.data.MusicRepo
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
                        )
                    )
                }
                var mode by rememberSaveable { mutableStateOf<Mode?>(null) }
                Box(Modifier.fillMaxSize()) {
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

    override fun onResume() {
        super.onResume()
        if (NotificationsRepo.isAccessGranted(this)) MusicRepo.start(this)
    }
}
