package com.samuel.pantalla.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.samuel.pantalla.ui.theme.Palette

/** Último toque en pantalla: el fondo lo sigue con una luz suave. */
object AmbientTouch {
    var point by mutableStateOf<Offset?>(null)
    var pressed by mutableStateOf(false)
}

/** Observa toques en toda la pantalla sin quitárselos a los botones. */
fun Modifier.ambientTouchSource(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            val c = e.changes.firstOrNull() ?: continue
            AmbientTouch.point = c.position
            AmbientTouch.pressed = c.pressed
        }
    }
}

/**
 * Fondo vivo: degradado de azul profundo a negro que se desplaza lentamente,
 * con una luz que sigue el dedo (resorte suave) y se apaga al soltar.
 */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier, warm: Boolean = false) {
    val t = rememberInfiniteTransition(label = "ambient")
    val drift by t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val sway by t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(37_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "sway"
    )
    val touch = remember { Animatable(Offset(0f, 0f), Offset.VectorConverter) }
    val glowAlpha by animateFloatAsState(
        targetValue = if (AmbientTouch.pressed) 0.42f else 0.16f,
        animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessVeryLow), label = "glow"
    )
    val target = AmbientTouch.point
    LaunchedEffect(target) {
        if (target != null) touch.animateTo(target, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessVeryLow))
    }
    val deep = if (warm) Color(0xFF3A2206) else Color(0xFF0C2A6B)
    val second = if (warm) Color(0xFFF59E0B) else Color(0xFF14B8A6)
    Canvas(modifier.fillMaxSize().background(Palette.Canvas)) {
        val w = size.width
        val h = size.height
        // Degradado base azul -> negro cuyo ángulo se mueve
        drawRect(
            Brush.linearGradient(
                colors = listOf(deep, Color(0xFF07101F), Palette.Canvas),
                start = Offset(w * (0.0f + 0.25f * drift), h * (0.0f + 0.3f * sway)),
                end = Offset(w * (0.9f + 0.1f * sway), h * (1.0f - 0.2f * drift))
            )
        )
        fun glow(color: Color, alpha: Float, cx: Float, cy: Float, r: Float) {
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = Offset(cx, cy), radius = r),
                radius = r, center = Offset(cx, cy)
            )
        }
        glow(Palette.Accent, 0.28f, w * (0.15f + 0.25f * drift), h * (0.20f + 0.35f * sway), h * 0.95f)
        glow(second, 0.12f, w * (0.88f - 0.20f * sway), h * (0.85f - 0.25f * drift), h * 0.8f)
        if (AmbientTouch.point != null) glow(Palette.AccentSoft, glowAlpha, touch.value.x, touch.value.y, h * 0.55f)
    }
}

/** Respuesta táctil inmediata: escala al presionar con resorte críticamente amortiguado. */
@Composable
fun pressScale(interaction: MutableInteractionSource): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
        label = "press"
    )
    return scale
}

/** Tarjeta de vidrio: relleno translúcido, borde con luz superior y esquinas generosas. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 26.dp,
    padding: PaddingValues = PaddingValues(14.dp),
    tint: Color = Color.White,
    fill: Float = 0.10f,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    backdrop: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val clickable = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interaction, indication = null,
            onClick = onClick ?: {}, onLongClick = onLongClick
        )
    } else Modifier
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(tint.copy(alpha = fill), tint.copy(alpha = fill * 0.35f + if (fill > 0.3f) fill * 0.5f else 0f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.04f))), shape)
            .then(clickable),
        propagateMinConstraints = true
    ) {
        backdrop?.invoke(this)
        Box(Modifier.padding(padding), content = content)
    }
}

/** Botón circular de vidrio para controles (música, edición). Mínimo 44 dp de área táctil. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (filled) Palette.Ink else Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = if (filled) 0f else 0.12f), CircleShape)
            .combinedClickableCompat(interaction, onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, contentDescription,
            tint = if (filled) Palette.Canvas else Palette.Ink,
            modifier = Modifier.padding(size * 0.24f).fillMaxSize()
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(interaction: MutableInteractionSource, onClick: () -> Unit) =
    this.combinedClickable(interactionSource = interaction, indication = null, onClick = onClick)
