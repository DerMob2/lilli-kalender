package de.lilli.kalender.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke
import de.lilli.kalender.data.NotePage
import de.lilli.kalender.data.PlacedSticker
import de.lilli.kalender.data.Store
import de.lilli.kalender.ink.InkLayer
import de.lilli.kalender.ink.Tool
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun pageKey(id: String) = "page-$id"

@Composable
fun NotesScreen(store: Store, tool: Tool, onTool: (Tool) -> Unit, penColor: Color, onPenColor: (Color) -> Unit) {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val page = store.data.pages.firstOrNull { it.id == openId }
    if (page != null) {
        NotePageEditor(store, page, tool, onTool, penColor, onPenColor, onBack = { openId = null })
    } else {
        NotesOverview(store, onOpen = { openId = it }, onNew = {
            val p = NotePage(color = store.data.pages.size % Lilli.tones.size)
            store.update { d -> d.copy(pages = listOf(p) + d.pages) }
            openId = p.id
            if (tool == Tool.TAP) onTool(Tool.PEN)
        })
    }
}

@Composable
private fun NotesOverview(store: Store, onOpen: (String) -> Unit, onNew: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Mein Notizbuch", style = MaterialTheme.typography.headlineLarge)
                Text("${store.data.pages.size} Seiten", style = MaterialTheme.typography.bodyMedium, color = Lilli.Muted)
            }
            PillButton("+ Neue Seite", onNew)
        }
        if (store.data.pages.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("📒", fontSize = 64.sp)
                    Text("Noch keine Seiten. Leg die erste an und schreib los.", style = MaterialTheme.typography.bodyLarge, color = Lilli.Muted)
                    PillButton("Erste Seite anlegen", onNew)
                }
            }
        }
        LazyVerticalGrid(
            GridCells.Adaptive(240.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(store.data.pages, key = { it.id }) { p -> PageCard(store, p) { onOpen(p.id) } }
        }
    }
}

@Composable
private fun PageCard(store: Store, p: NotePage, onClick: () -> Unit) {
    val tone = Lilli.tone(p.color)
    val strokes = store.strokes(pageKey(p.id))
    Column(Modifier.card(24).clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().background(tone.fill).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(p.title.ifBlank { "Ohne Titel" }, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(LocalDate.ofEpochDay(p.createdEpochDay).format(DateTimeFormatter.ofPattern("d. MMM", Locale.GERMAN)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().aspectRatio(1.35f).background(Lilli.Paper)) {
            PaperLines()
            InkPreview(strokes, Modifier.fillMaxSize())
            if (p.stickers.isNotEmpty()) {
                Text(p.stickers.take(5).joinToString(" ") { it.emoji }, fontSize = 20.sp, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp))
            }
        }
    }
}

/** Verkleinerte Vorschau: die Seite ist in dp gespeichert und wird auf die Kachel eingepasst. */
@Composable
private fun InkPreview(strokes: List<Stroke>, modifier: Modifier) {
    val renderer = remember { CanvasStrokeRenderer.create() }
    val density = LocalDensity.current.density
    Canvas(modifier) {
        if (strokes.isEmpty()) return@Canvas
        val scale = size.width / (900f * density) * density // Seite ca. 900 dp breit
        val m = android.graphics.Matrix().apply { setScale(scale, scale) }
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save(); nc.concat(m)
            strokes.forEach { renderer.draw(nc, it, m) }
            nc.restore()
        }
    }
}

@Composable
private fun PaperLines() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 34.dp.toPx() * (size.width / 900.dp.toPx()).coerceAtMost(1f).coerceAtLeast(0.3f)
        var y = step
        while (y < size.height) { drawLine(Lilli.PaperLine, Offset(0f, y), Offset(size.width, y), 1.5f); y += step }
    }
}

@Composable
private fun NotePageEditor(
    store: Store, page: NotePage, tool: Tool, onTool: (Tool) -> Unit, penColor: Color, onPenColor: (Color) -> Unit, onBack: () -> Unit,
) {
    val key = pageKey(page.id)
    val strokes = store.strokes(key)
    val undo = remember(key) { mutableStateListOf<List<Stroke>>() }
    var stickerToPlace by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun edit(f: (NotePage) -> NotePage) = store.update { d -> d.copy(pages = d.pages.map { if (it.id == page.id) f(it) else it }) }
    val tone = Lilli.tone(page.color)

    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.card(14)) { IconBox(Icons.AutoMirrored.Rounded.ArrowBack, "Zurück zum Notizbuch", onBack) }
            BasicTextField(
                value = page.title, onValueChange = { v -> edit { it.copy(title = v) } }, singleLine = true,
                textStyle = TextStyle(fontFamily = Nunito, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Lilli.Ink),
                modifier = Modifier.weight(1f),
                decorationBox = { inner -> Box { if (page.title.isEmpty()) Text("Titel der Seite", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Lilli.Ink.copy(alpha = 0.35f)); inner() } },
            )
            ToolBar(
                tool = tool, onTool = { t -> onTool(t); showPicker = t == Tool.STICKER; if (t != Tool.STICKER) stickerToPlace = null },
                penColor = penColor, onPenColor = onPenColor,
                canUndo = undo.isNotEmpty(), onUndo = { if (undo.isNotEmpty()) store.setStrokes(key, undo.removeAt(undo.lastIndex)) },
                showSticker = true,
            )
        }
        if (showPicker && tool == Tool.STICKER) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StickerPicker(onPick = { stickerToPlace = it }, modifier = Modifier.width(560.dp))
                Text(
                    if (stickerToPlace == null) "Sticker wählen, dann auf die Seite tippen. Tipp auf einen Sticker entfernt ihn."
                    else "Jetzt auf die Seite tippen, um $stickerToPlace zu setzen.",
                    style = MaterialTheme.typography.bodyMedium, color = Lilli.Muted, modifier = Modifier.weight(1f),
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().card(24).background(Lilli.Paper)) {
            // Farbiger Rand oben als Seitenfarbe
            Box(Modifier.fillMaxWidth().height(10.dp).background(tone.fill))
            PaperLinesFull()
            InkLayer(
                strokes = strokes, tool = if (tool == Tool.STICKER) Tool.TAP else tool, color = penColor,
                onStrokesChange = { new -> undo.add(strokes); if (undo.size > 50) undo.removeAt(0); store.setStrokes(key, new) },
                onTap = { pos ->
                    if (tool != Tool.STICKER) return@InkLayer
                    val hit = page.stickers.lastOrNull { kotlin.math.abs(it.x - pos.x) < 28 && kotlin.math.abs(it.y - pos.y) < 28 }
                    if (hit != null) edit { it.copy(stickers = it.stickers - hit) }
                    else stickerToPlace?.let { s -> edit { it.copy(stickers = it.stickers + PlacedSticker(emoji = s, x = pos.x, y = pos.y)) } }
                },
                modifier = Modifier.fillMaxSize(),
            )
            page.stickers.forEach { s ->
                Text(s.emoji, fontSize = 40.sp, modifier = Modifier.offset(x = (s.x - 24).dp, y = (s.y - 28).dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Seitenfarbe", style = MaterialTheme.typography.labelLarge)
            Lilli.tones.forEachIndexed { i, t ->
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(t.fill)
                        .then(if (i == page.color) Modifier.border(3.dp, t.dot, RoundedCornerShape(10.dp)) else Modifier)
                        .clickable { edit { it.copy(color = i) } }
                )
            }
            Spacer(Modifier.weight(1f))
            if (!confirmDelete) {
                Text("Seite löschen", color = Color(0xFFB0445E), style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { confirmDelete = true }.padding(10.dp))
            } else {
                Text("Wirklich löschen?", style = MaterialTheme.typography.labelLarge)
                PillButton("Löschen", {
                    store.update { d -> d.copy(pages = d.pages.filterNot { it.id == page.id }) }
                    store.deleteInk(key)
                    onBack()
                }, color = Color(0xFFB0445E))
                PillButton("Abbrechen", { confirmDelete = false }, filled = false)
            }
        }
    }
}

@Composable
private fun PaperLinesFull() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 34.dp.toPx()
        var y = step * 2
        while (y < size.height) { drawLine(Lilli.PaperLine, Offset(0f, y), Offset(size.width, y), 2f); y += step }
        drawLine(Color(0xFFF6C9D6), Offset(64.dp.toPx(), 0f), Offset(64.dp.toPx(), size.height), 2f)
    }
}
