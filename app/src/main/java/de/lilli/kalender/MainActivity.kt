package de.lilli.kalender

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.lilli.kalender.data.Store
import de.lilli.kalender.ink.Tool
import de.lilli.kalender.ui.Lilli
import de.lilli.kalender.ui.LilliTheme
import de.lilli.kalender.ui.NotesScreen
import de.lilli.kalender.ui.WeekScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LilliTheme { LilliApp() } }
    }
}

private enum class Screen { WEEK, NOTES }

@Composable
private fun LilliApp() {
    val context = LocalContext.current
    val store = remember { Store(context.applicationContext) }
    var screen by rememberSaveable { mutableStateOf(Screen.WEEK) }
    var tool by rememberSaveable { mutableStateOf(Tool.TAP) }
    var penIndex by rememberSaveable { mutableStateOf(0) }
    val penColor = Lilli.pens[penIndex]
    val setPen: (Color) -> Unit = { c -> penIndex = Lilli.pens.indexOf(c).coerceAtLeast(0) }

    Row(Modifier.fillMaxSize().background(Lilli.Cream).safeDrawingPadding()) {
        Column(
            Modifier.width(88.dp).fillMaxHeight().background(Color.White).padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFF9CFDD)), contentAlignment = Alignment.Center) {
                Text("🌷", fontSize = 26.sp)
            }
            Spacer(Modifier.size(8.dp))
            RailItem(Icons.Rounded.CalendarMonth, "Woche", screen == Screen.WEEK) { screen = Screen.WEEK }
            RailItem(Icons.AutoMirrored.Rounded.MenuBook, "Notizen", screen == Screen.NOTES) { screen = Screen.NOTES; if (tool == Tool.STICKER) tool = Tool.PEN }
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (screen) {
                Screen.WEEK -> WeekScreen(store, if (tool == Tool.STICKER) Tool.TAP else tool, { tool = it }, penColor, setPen)
                Screen.NOTES -> NotesScreen(store, tool, { tool = it }, penColor, setPen)
            }
        }
    }
}

@Composable
private fun RailItem(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.size(68.dp).clip(RoundedCornerShape(20.dp))
            .background(if (active) Lilli.AccentTint else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (active) Lilli.Accent else Lilli.Muted)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Lilli.Accent else Lilli.Muted)
    }
}
