package com.samuel.pantalla.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.data.PlacedWidget
import com.samuel.pantalla.ui.components.Es
import com.samuel.pantalla.ui.components.GlassCard
import com.samuel.pantalla.ui.components.GlassIconButton
import com.samuel.pantalla.ui.components.SelahMicButton
import com.samuel.pantalla.ui.components.rememberNow
import com.samuel.pantalla.ui.theme.Palette
import com.samuel.pantalla.ui.theme.TextStyles
import com.samuel.pantalla.widgets.AddressField
import com.samuel.pantalla.widgets.GlassDialog
import com.samuel.pantalla.widgets.HistoryRow
import com.samuel.pantalla.widgets.MusicBackdrop
import com.samuel.pantalla.widgets.WidgetContent
import com.samuel.pantalla.widgets.WidgetKind
import com.samuel.pantalla.widgets.goTo
import com.samuel.pantalla.widgets.placeIcon
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

private val hm = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Modo Carro al estilo CarPlay: barra lateral (hora, notificaciones, Selah),
 * buscador de destinos con historial y una columna de widgets personalizable.
 * Al elegir un destino se abre Google Maps; en pantalla dividida (Maps 2/3 a la izquierda)
 * esta app queda angosta y solo muestra la barra lateral y los widgets.
 */
@Composable
fun CarScreen(onBack: () -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    BackHandler { if (editing) editing = false else onBack() }
    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val wide = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CarSidebar(
                editing = editing, showSearch = !wide,
                onBack = onBack, onSearch = { searching = true },
                onEdit = { editing = !editing },
            )
            if (wide) DestinationsPanel(Modifier.weight(1.1f).fillMaxHeight())
            CarWidgetColumn(editing, Modifier.weight(1f).fillMaxHeight()) { editing = false }
        }
    }
    if (searching) {
        GlassDialog(onDismiss = { searching = false }) {
            DestinationsPanel(Modifier.fillMaxWidth().height(340.dp), onGo = { searching = false })
        }
    }
}

@Composable
private fun CarSidebar(editing: Boolean, showSearch: Boolean, onBack: () -> Unit, onSearch: () -> Unit, onEdit: () -> Unit) {
    val now = rememberNow()
    GlassCard(Modifier.width(76.dp).fillMaxHeight(), corner = 28.dp, padding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(now.format(hm), style = TextStyles.display(22, androidx.compose.ui.text.font.FontWeight.SemiBold), maxLines = 1)
            Text(now.format(DateTimeFormatter.ofPattern("EEE d", Es)), style = TextStyles.Label, maxLines = 1, textAlign = TextAlign.Center)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showSearch) GlassIconButton(Icons.Rounded.Search, "Buscar destino", size = 52.dp, onClick = onSearch)
                NotificationsButton(size = 52.dp)
                SelahMicButton(size = 52.dp)
                GlassIconButton(if (editing) Icons.Rounded.Check else Icons.Rounded.Tune, if (editing) "Listo" else "Editar widgets", size = 52.dp, filled = editing, onClick = onEdit)
            }
            Spacer(Modifier.weight(1f))
            GlassIconButton(Icons.Rounded.ArrowBack, "Salir del modo carro", size = 52.dp, onClick = onBack)
        }
    }
}

/** Buscador arriba (escribir o dictar), favoritos y destinos recientes. Un toque abre Google Maps. */
@Composable
fun DestinationsPanel(modifier: Modifier, onGo: () -> Unit = {}) {
    val ctx = LocalContext.current
    val store = PantallaApp.instance.store
    val places by store.places.collectAsState(initial = emptyList())
    val history by store.history.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    fun go(a: String) { goTo(ctx, a); query = ""; onGo() }
    val filtered = if (query.isBlank()) history else history.filter { it.contains(query.trim(), ignoreCase = true) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AddressField(query, { query = it }, onGo = { go(query) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            places.filter { it.address.isNotBlank() }.forEach { p ->
                GlassCard(corner = 18.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), onClick = { go(p.address) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(placeIcon(p.name), null, tint = Palette.AccentSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(p.name, style = TextStyles.BodyStrong.copy(fontSize = 15.sp), maxLines = 1)
                    }
                }
            }
        }
        Text(if (query.isBlank()) "RECIENTES" else "COINCIDENCIAS", style = TextStyles.Label)
        if (filtered.isEmpty()) {
            Text(
                if (history.isEmpty()) "Aquí aparecerán los lugares a los que vayas. Escribe o dicta una dirección arriba, o di “Selah, llévame a…”."
                else "Sin coincidencias. Toca la flecha para buscarla en Maps.",
                style = TextStyles.Body
            )
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it }) { a ->
                    HistoryRow(a, onGo = { go(a) }) {
                        GlassIconButton(Icons.Rounded.Close, "Quitar del historial", size = 34.dp) { scope.launch { store.removeHistory(a) } }
                    }
                }
            }
        }
    }
}

/** Columna de widgets del carro: se puede añadir, quitar, ordenar y cambiar el alto de cada uno. */
@Composable
private fun CarWidgetColumn(editing: Boolean, modifier: Modifier, onDone: () -> Unit) {
    val store = PantallaApp.instance.store
    val layout by store.carLayout.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    val list = layout ?: return
    fun save(l: List<PlacedWidget>) = scope.launch { store.saveCarLayout(l) }
    BoxWithConstraints(modifier) {
        val unit = ((maxHeight - 12.dp) / 2).coerceAtLeast(140.dp)
        val cols = if (maxWidth >= 340.dp) 2 else 1
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list, key = { it.id }) { pw ->
                val kind = WidgetKind.of(pw.kind) ?: return@items
                val h = pw.h.coerceIn(1, 2)
                val scale by animateFloatAsState(if (editing) 0.97f else 1f, spring(dampingRatio = 1f), label = "e")
                Box(Modifier.fillMaxWidth().height(if (h == 1) unit else unit * 2 + 12.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
                    GlassCard(Modifier.fillMaxSize(), backdrop = { if (kind == WidgetKind.MUSIC) MusicBackdrop() }) {
                        WidgetContent(kind, cols, h)
                    }
                    AnimatedVisibility(editing, enter = fadeIn(), exit = fadeOut()) {
                        EditOverlay(
                            kind.title, if (h == 1) "normal" else "alto", kind.sizes.map { it.h }.distinct().size > 1, vertical = true,
                            onPrev = {
                                val i = list.indexOf(pw)
                                if (i > 0) save(list.toMutableList().apply { add(i - 1, removeAt(i)) })
                            },
                            onNext = {
                                val i = list.indexOf(pw)
                                if (i < list.lastIndex) save(list.toMutableList().apply { add(i + 1, removeAt(i)) })
                            },
                            onResize = {
                                val next = kind.sizes.firstOrNull { it.h != h } ?: return@EditOverlay
                                save(list.map { if (it.id == pw.id) it.copy(w = next.w, h = next.h) else it })
                            },
                            onRemove = { save(list.filterNot { it.id == pw.id }) },
                        )
                    }
                }
            }
            if (editing || list.isEmpty()) item {
                GlassCard(Modifier.fillMaxWidth().height(72.dp), corner = 22.dp, onClick = { showAdd = true }) {
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.Add, null, tint = Palette.AccentSoft, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Añadir widget", style = TextStyles.BodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    if (showAdd) {
        AddWidgetDialog(onDismiss = { showAdd = false }) { kind, size ->
            save(list + kind.create(size))
            showAdd = false
        }
    }
}
