package com.samuel.pantalla.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.R

/** Paleta oscura de vidrio: un solo acento (azul) y grises zinc cálidos. */
object Palette {
    val Canvas = Color(0xFF0B0B0F)
    val Ink = Color(0xFFF4F4F5)
    val Secondary = Color(0xFFA1A1AA)
    val Tertiary = Color(0xFF71717A)
    val Accent = Color(0xFF3B82F6)
    val AccentSoft = Color(0xFF93C5FD)
    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFE11D48)
    val PanelSolid = Color(0xF018181B)
}

val Outfit = FontFamily(
    Font(R.font.outfit_light, FontWeight.Light),
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

/** Estilos propios: números tabulares y tracking negativo en tamaños grandes. */
object TextStyles {
    val Label = TextStyle(
        fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 12.sp,
        letterSpacing = 0.08.em, color = Palette.Tertiary
    )
    val Body = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Normal, fontSize = 15.sp, color = Palette.Secondary, lineHeight = 21.sp)
    val BodyStrong = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = Palette.Ink, lineHeight = 20.sp)
    val Title = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = Palette.Ink, letterSpacing = (-0.01).em)
    fun display(size: Int, weight: FontWeight = FontWeight.Light) = TextStyle(
        fontFamily = Outfit, fontWeight = weight, fontSize = size.sp, color = Palette.Ink,
        letterSpacing = (-0.03).em, lineHeight = (size * 1.02).sp, fontFeatureSettings = "tnum"
    )
}

@Composable
fun PantallaTheme(content: @Composable () -> Unit) {
    val base = Typography()
    fun TextStyle.o() = copy(fontFamily = Outfit)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Accent,
            onPrimary = Color.White,
            background = Palette.Canvas,
            surface = Color(0xFF18181B),
            onSurface = Palette.Ink,
            onSurfaceVariant = Palette.Secondary,
            surfaceContainerHigh = Color(0xFF232329),
            surfaceContainerHighest = Color(0xFF2A2A31),
        ),
        typography = Typography(
            displayLarge = base.displayLarge.o(), displayMedium = base.displayMedium.o(), displaySmall = base.displaySmall.o(),
            headlineLarge = base.headlineLarge.o(), headlineMedium = base.headlineMedium.o(), headlineSmall = base.headlineSmall.o(),
            titleLarge = base.titleLarge.o(), titleMedium = base.titleMedium.o(), titleSmall = base.titleSmall.o(),
            bodyLarge = base.bodyLarge.o(), bodyMedium = base.bodyMedium.o(), bodySmall = base.bodySmall.o(),
            labelLarge = base.labelLarge.o(), labelMedium = base.labelMedium.o(), labelSmall = base.labelSmall.o(),
        ),
        content = content
    )
}

/** Tipografías elegantes para el reloj (se eligen manteniendo presionado el reloj). */
data class ClockFont(val id: String, val name: String, val family: FontFamily, val weight: FontWeight, val tracking: Float)

val ClockFonts = listOf(
    ClockFont("outfit", "Outfit", Outfit, FontWeight.Light, -0.03f),
    ClockFont("instrument", "Instrument Serif", FontFamily(Font(R.font.instrument_serif)), FontWeight.Normal, -0.02f),
    ClockFont("fraunces", "Fraunces", FontFamily(Font(R.font.fraunces_light, FontWeight.Light)), FontWeight.Light, -0.03f),
    ClockFont("bodoni", "Bodoni Moda", FontFamily(Font(R.font.bodoni_moda)), FontWeight.Normal, -0.02f),
    ClockFont("grotesk", "Space Grotesk", FontFamily(Font(R.font.space_grotesk_light, FontWeight.Light)), FontWeight.Light, -0.04f),
    ClockFont("syne", "Syne", FontFamily(Font(R.font.syne_medium, FontWeight.Medium)), FontWeight.Medium, -0.03f),
    ClockFont("mono", "JetBrains Mono", FontFamily(Font(R.font.jetbrains_mono_light, FontWeight.Light)), FontWeight.Light, -0.06f),
)

fun clockFont(id: String?) = ClockFonts.firstOrNull { it.id == id } ?: ClockFonts.first()

fun ClockFont.style(size: Float, color: Color = Palette.Ink) = TextStyle(
    fontFamily = family, fontWeight = weight, fontSize = size.sp, color = color,
    letterSpacing = tracking.em, lineHeight = (size * 1.0f).sp, fontFeatureSettings = "tnum",
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both
    )
)
