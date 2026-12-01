package com.samuel.pantalla.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles

/** El modo Carro completo llega en el paso 3 del plan. */
@Composable
fun CarScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(48.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Modo Carro", style = TextStyles.display(48, FontWeight.SemiBold))
        Text(
            "Llega en el paso 3: Google Maps en casi toda la pantalla, música, y mensajes leídos y respondidos por voz. " +
                "Se activará solo al conectarse al Bluetooth My Radio.",
            style = TextStyles.Body, modifier = Modifier.widthIn(max = 560.dp).padding(top = 12.dp, bottom = 24.dp)
        )
        GlassCard(corner = 18.dp, padding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), onClick = onBack) {
            Text("Volver", style = TextStyles.BodyStrong.copy(color = Palette.AccentSoft))
        }
    }
}
