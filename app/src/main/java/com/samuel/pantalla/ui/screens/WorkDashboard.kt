package com.samuel.pantalla.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.PlacedWidget
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.SelahMicButton
import com.samuel.pantalla.data.NotificationsRepo
import com.samuel.pantalla.voice.AppNav
import androidx.compose.material.icons.rounded.Notifications
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import com.samuel.pantalla.widgets.GRID_COLS
import com.samuel.pantalla.widgets.GRID_ROWS
import com.samuel.pantalla.widgets.GlassDialog
import com.samuel.pantalla.widgets.MusicBackdrop
import com.samuel.pantalla.widgets.Slot
import com.samuel.pantalla.widgets.Templates
import com.samuel.pantalla.widgets.WSize
import com.samuel.pantalla.widgets.WidgetContent
import com.samuel.pantalla.widgets.WidgetKind
import com.samuel.pantalla.widgets.pack
import kotlinx.coroutines.launch

private val GAP = 12.dp

@Composable
fun WorkDashboard(onExit: () -> Unit) {
    val store = PantallaApp.instance.store
    val layout by store.workLayout.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }

    val list = layout ?: return
    val (slots, pageCount) = remember(list) { pack(list) }
    val pager = rememberPagerState(pageCount = { pageCount })

    fun save(newList: List<PlacedWidget>) = scope.launch { store.saveWorkLayout(newList) }

    BackHandler {
        if (editing) editing = false else onExit()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)) {
        TopBar(
            editing = editing, page = pager.currentPage, pageCount = pageCount,
            onExit = onExit,
            onEdit = { editing = true },
            onDone = { editing = false },
            onAdd = { showAdd = true },
            onTemplates = { showTemplates = true },
        )
        Spacer(Modifier.height(12.dp))
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), pageSpacing = 24.dp) { page ->
            PageGrid(
                slots = slots.filter { it.page == page },
                editing = editing,
                onLongPress = { editing = true },
                onMove = { id, delta ->
                    val i = list.indexOfFirst { it.id == id }
                    val j = (i + delta).coerceIn(0, list.lastIndex)
                    if (i >= 0 && i != j) save(list.toMutableList().apply { add(j, removeAt(i)) })
                },
                onResize = { id ->
                    save(list.map { pw ->
                        if (pw.id != id) pw else {
                            val kind = WidgetKind.of(pw.kind) ?: return@map pw
                            val idx = kind.sizes.indexOfFirst { it.w == pw.w && it.h == pw.h }
                            val next = kind.sizes[(idx + 1) % kind.sizes.size]
                            pw.copy(w = next.w, h = next.h)
                        }
                    })
                },
                onRemove = { id -> save(list.filterNot { it.id == id }) },
            )
        }
    }

    if (showAdd) {
        AddWidgetDialog(onDismiss = { showAdd = false }) { kind, size ->
            save(list + kind.create(size))
            showAdd = false
            scope.launch { pager.animateScrollToPage(pageCount) }
        }
    }
    if (showTemplates) {
        TemplatesDialog(onDismiss = { showTemplates = false }) { t ->
            save(t.widgets())
            showTemplates = false
            scope.launch { pager.animateScrollToPage(0) }
        }
    }
}

@Composable
private fun TopBar(
    editing: Boolean, page: Int, pageCount: Int,
    onExit: () -> Unit, onEdit: () -> Unit, onDone: () -> Unit, onAdd: () -> Unit, onTemplates: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassCard(corner = 22.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), onClick = onExit) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WorkOutline, null, tint = Palette.AccentSoft, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Trabajo", style = TextStyles.BodyStrong.copy(fontSize = 14.sp))
            }
        }
        Spacer(Modifier.weight(1f))
        PageDots(page, pageCount)
        Spacer(Modifier.weight(1f))
        if (editing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BarButton(Icons.Rounded.Dashboard, "Plantillas", onClick = onTemplates)
                BarButton(Icons.Rounded.Add, "Añadir", onClick = onAdd)
                BarButton(Icons.Rounded.Check, "Listo", accent = true, onClick = onDone)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NotificationsButton()
                SelahMicButton()
                GlassIconButton(Icons.Rounded.Tune, "Editar widgets", size = 44.dp, onClick = onEdit)
            }
        }
    }
}

@Composable
private fun BarButton(icon: ImageVector, label: String, accent: Boolean = false, onClick: () -> Unit) {
    GlassCard(
        corner = 22.dp, tint = if (accent) Palette.Accent else Color.White,
        padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Palette.Ink, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = TextStyles.BodyStrong.copy(fontSize = 14.sp))
        }
    }
}

@Composable
private fun PageDots(page: Int, count: Int) {
    if (count <= 1) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == page) 18.dp else 6.dp, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow), label = "dot")
            Box(
                Modifier.height(6.dp).width(width).clip(CircleShape)
                    .background(if (i == page) Palette.Ink else Color.White.copy(alpha = 0.25f))
            )
        }
    }
}

@Composable
private fun PageGrid(
    slots: List<Slot>, editing: Boolean,
    onLongPress: () -> Unit,
    onMove: (String, Int) -> Unit, onResize: (String) -> Unit, onRemove: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cellW = (maxWidth - GAP * (GRID_COLS - 1)) / GRID_COLS
        val cellH = (maxHeight - GAP * (GRID_ROWS - 1)) / GRID_ROWS
        slots.forEach { s ->
            key(s.widget.id) {
                val spec = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)
                val x by animateDpAsState((cellW + GAP) * s.x, spec, label = "x")
                val y by animateDpAsState((cellH + GAP) * s.y, spec, label = "y")
                val w by animateDpAsState(cellW * s.w + GAP * (s.w - 1), spec, label = "w")
                val h by animateDpAsState(cellH * s.h + GAP * (s.h - 1), spec, label = "h")
                val editScale by animateFloatAsState(if (editing) 0.96f else 1f, spring(dampingRatio = 1f), label = "edit")
                Box(
                    Modifier.offset(x, y).size(w, h).graphicsLayer { scaleX = editScale; scaleY = editScale }
                ) {
                    GlassCard(
                        Modifier.fillMaxSize(), onLongClick = onLongPress,
                        backdrop = { if (s.kind == WidgetKind.MUSIC) MusicBackdrop() }
                    ) {
                        WidgetContent(s.kind, s.w, s.h)
                    }
                    AnimatedVisibility(editing, enter = fadeIn(), exit = fadeOut()) {
                        EditOverlay(
                            s.kind.title, "${s.w}×${s.h}", s.kind.sizes.size > 1,
                            onPrev = { onMove(s.widget.id, -1) }, onNext = { onMove(s.widget.id, 1) },
                            onResize = { onResize(s.widget.id) }, onRemove = { onRemove(s.widget.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditOverlay(
    title: String, sizeLabel: String, canResize: Boolean, vertical: Boolean = false,
    onPrev: () -> Unit, onNext: () -> Unit, onResize: () -> Unit, onRemove: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).background(Palette.Canvas.copy(alpha = 0.62f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = TextStyles.BodyStrong, maxLines = 1)
            Text("Tamaño $sizeLabel", style = TextStyles.Label)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconButton(if (vertical) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.ChevronLeft, "Mover antes", size = 40.dp, onClick = onPrev)
                if (canResize) GlassIconButton(Icons.Rounded.AspectRatio, "Cambiar tamaño", size = 40.dp, onClick = onResize)
                GlassIconButton(if (vertical) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight, "Mover después", size = 40.dp, onClick = onNext)
                GlassIconButton(Icons.Rounded.Close, "Quitar", size = 40.dp, onClick = onRemove)
            }
        }
    }
}

@Composable
fun AddWidgetDialog(onDismiss: () -> Unit, onAdd: (WidgetKind, WSize) -> Unit) {
    GlassDialog(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Añadir widget · ${WidgetKind.entries.size} disponibles", style = TextStyles.Title)
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 320.dp)
            ) {
                items(WidgetKind.entries) { k ->
                    GlassCard(corner = 18.dp, padding = PaddingValues(12.dp), onClick = { onAdd(k, k.sizes.first()) }) {
                        Column {
                            Icon(k.icon, null, tint = Palette.AccentSoft, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(k.title, style = TextStyles.BodyStrong.copy(fontSize = 14.sp))
                            Text(k.description, style = TextStyles.Body.copy(fontSize = 12.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplatesDialog(onDismiss: () -> Unit, onApply: (com.samuel.pantalla.widgets.Template) -> Unit) {
    GlassDialog(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Plantillas de trabajo", style = TextStyles.Title)
            Text("Reemplaza la distribución actual. Luego puedes ajustarla.", style = TextStyles.Body)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Templates.all.forEach { t ->
                    GlassCard(Modifier.weight(1f), corner = 18.dp, padding = PaddingValues(14.dp), onClick = { onApply(t) }) {
                        Column {
                            Text(t.name, style = TextStyles.BodyStrong)
                            Spacer(Modifier.height(4.dp))
                            Text(t.description, style = TextStyles.Body.copy(fontSize = 13.sp))
                            Spacer(Modifier.height(6.dp))
                            Text("${t.items.size} widgets", style = TextStyles.Label)
                        }
                    }
                }
            }
        }
    }
}

/** Campana con el número de notificaciones; abre la página de notificaciones. */
@Composable
fun NotificationsButton(size: androidx.compose.ui.unit.Dp = 44.dp) {
    val items by NotificationsRepo.items.collectAsState()
    Box {
        GlassIconButton(Icons.Rounded.Notifications, "Notificaciones", size = size) { AppNav.request.value = "notifications" }
        if (items.isNotEmpty()) {
            Box(
                Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(Palette.Accent),
                contentAlignment = Alignment.Center
            ) { Text(if (items.size > 9) "9+" else items.size.toString(), style = TextStyles.Label.copy(color = Palette.Ink, fontSize = 10.sp)) }
        }
    }
}
