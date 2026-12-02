package com.samuel.pantalla.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles

/**
 * Regla de todos los widgets: encabezado fijo arriba, contenido flexible en el medio
 * y botones fijos abajo. Los botones nunca se cortan; el contenido se adapta al espacio.
 */
@Composable
fun WidgetScaffold(
    label: String,
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    footer: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            WidgetLabel(label, icon, Modifier.weight(1f))
            trailing?.invoke()
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds(), content = content)
        if (footer != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = footer
            )
        }
    }
}

/**
 * Mide el contenido con todo el alto que necesite y, si no cabe, lo reduce
 * proporcionalmente para que siempre se vea completo (sin cortes).
 */
@Composable
fun FitToBox(modifier: Modifier = Modifier, bottom: Boolean = false, content: @Composable () -> Unit) {
    Layout(content, modifier.clipToBounds()) { measurables, c ->
        val p = measurables.first().measure(c.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity))
        val scale = if (c.hasBoundedHeight && p.height > c.maxHeight) c.maxHeight.toFloat() / p.height else 1f
        val w = c.maxWidth
        val h = if (c.hasBoundedHeight) c.maxHeight else p.height
        layout(w, h) {
            val y = if (bottom) (h - p.height * scale).toInt().coerceAtLeast(0) else 0
            p.placeWithLayer(0, y) {
                scaleX = scale; scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

/** Botón compacto de una línea para el pie de los widgets. */
@Composable
fun PillButton(text: String, icon: ImageVector? = null, accent: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassCard(
        modifier.heightIn(min = 38.dp),
        corner = 19.dp,
        tint = if (accent) Palette.Accent else Color.White,
        padding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
        onClick = onClick
    ) {
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Palette.AccentSoft, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                style = TextStyles.BodyStrong.copy(fontSize = 14.sp, color = if (accent) Palette.Ink else Palette.AccentSoft)
            )
        }
    }
}

/** Mensaje vacío o de estado: título y explicación, que se reduce si falta espacio. */
@Composable
fun EmptyState(title: String, body: String? = null) {
    FitToBox {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = TextStyles.BodyStrong)
            if (body != null) Text(body, style = TextStyles.Body)
        }
    }
}
