package de.lilli.kalender.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.lilli.kalender.ink.Tool

fun Modifier.card(radius: Int = 24) =
    this.shadow(6.dp, RoundedCornerShape(radius.dp), ambientColor = Color(0x224A4458), spotColor = Color(0x224A4458))
        .clip(RoundedCornerShape(radius.dp))
        .background(Lilli.Card)

@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = true, color: Color = Lilli.Accent) {
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(if (filled) Modifier.background(color) else Modifier.background(Color.White).border(1.dp, Lilli.Border, RoundedCornerShape(14.dp)))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (filled) Color.White else Lilli.Ink)
    }
}

@Composable
fun IconBox(icon: ImageVector, label: String, onClick: () -> Unit, active: Boolean = false, enabled: Boolean = true) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Lilli.AccentTint else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (active) Lilli.Accent else Lilli.Ink.copy(alpha = if (enabled) 1f else 0.35f))
    }
}

/** Werkzeugleiste: Tippen, Stift, Marker, Radierer, Rückgängig, Stiftfarben. */
@Composable
fun ToolBar(
    tool: Tool,
    onTool: (Tool) -> Unit,
    penColor: Color,
    onPenColor: (Color) -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit,
    showSticker: Boolean = false,
) {
    Row(
        Modifier.card(18).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconBox(Icons.Rounded.TouchApp, "Tippen", { onTool(Tool.TAP) }, tool == Tool.TAP)
        IconBox(Icons.Rounded.Create, "Stift", { onTool(Tool.PEN) }, tool == Tool.PEN)
        IconBox(Icons.Rounded.BorderColor, "Textmarker", { onTool(Tool.MARKER) }, tool == Tool.MARKER)
        IconBox(Icons.Rounded.AutoFixNormal, "Radierer", { onTool(Tool.ERASER) }, tool == Tool.ERASER)
        if (showSticker) IconBox(Icons.Rounded.EmojiEmotions, "Sticker setzen", { onTool(Tool.STICKER) }, tool == Tool.STICKER)
        IconBox(Icons.AutoMirrored.Rounded.Undo, "Rückgängig", onUndo, enabled = canUndo)
        Spacer(Modifier.width(4.dp).height(28.dp).background(Lilli.Line))
        Lilli.pens.forEach { c ->
            val sel = c == penColor
            Box(
                Modifier
                    .size(width = 34.dp, height = 44.dp)
                    .clickable(role = Role.Button) {
                        onPenColor(c)
                        if (tool == Tool.TAP || tool == Tool.ERASER || tool == Tool.STICKER) onTool(Tool.PEN)
                    }
                    .semantics { contentDescription = "Stiftfarbe" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(if (sel) 26.dp else 22.dp)
                        .then(if (sel) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                        .clip(CircleShape)
                        .background(c)
                )
            }
        }
    }
}

/** Sticker-Auswahl mit Kategorien. */
@Composable
fun StickerPicker(onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    var cat by remember { mutableIntStateOf(0) }
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Lilli.Cream)
            .border(1.dp, Lilli.Border, RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            Stickers.forEachIndexed { i, (name, _) ->
                val on = i == cat
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) Lilli.Accent else Color.White)
                        .clickable { cat = i }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(name, fontSize = 12.sp, style = MaterialTheme.typography.labelMedium, color = if (on) Color.White else Lilli.Ink)
                }
            }
        }
        LazyVerticalGrid(GridCells.Fixed(8), modifier = Modifier.height(112.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(Stickers[cat].second) { e ->
                Box(
                    Modifier
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Lilli.tone(Stickers[cat].second.indexOf(e)).fill)
                        .clickable { onPick(e) },
                    contentAlignment = Alignment.Center,
                ) { Text(e, fontSize = 26.sp) }
            }
        }
    }
}
