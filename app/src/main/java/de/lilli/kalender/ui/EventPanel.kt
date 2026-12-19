package de.lilli.kalender.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.lilli.kalender.data.Event
import de.lilli.kalender.data.Store
import de.lilli.kalender.data.Task
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EventPanel(store: Store, occ: Occ, onClose: () -> Unit, onDeleted: () -> Unit, modifier: Modifier = Modifier) {
    val e = occ.event
    val day = occ.day
    val tone = Lilli.tone(e.color)
    fun edit(f: (Event) -> Event) = store.update { d -> d.copy(events = d.events.map { if (it.id == e.id) f(it) else it }) }
    var showStickers by remember(e.id) { mutableStateOf(false) }
    var confirmDelete by remember(e.id) { mutableStateOf(false) }
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(e.id) { if (e.title.isBlank()) runCatching { titleFocus.requestFocus() } }

    Column(modifier.card(28)) {
        // Kopf in der Terminfarbe
        Column(Modifier.fillMaxWidth().background(tone.fill).padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(day.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMAN)), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                IconBox(Icons.Rounded.Close, "Schließen", onClose)
            }
            BasicTextField(
                value = e.title,
                onValueChange = { v -> edit { it.copy(title = v) } },
                textStyle = TextStyle(fontFamily = Nunito, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Lilli.Ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
                decorationBox = { inner -> Box { if (e.title.isEmpty()) Text("Was steht an?", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Lilli.Ink.copy(alpha = 0.4f)); inner() } },
            )
            BasicTextField(
                value = e.place,
                onValueChange = { v -> edit { it.copy(place = v) } },
                textStyle = TextStyle(fontFamily = Nunito, fontSize = 15.sp, color = Lilli.Ink),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner -> Box { if (e.place.isEmpty()) Text("Ort oder Person", fontSize = 15.sp, color = Lilli.Ink.copy(alpha = 0.45f)); inner() } },
            )
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Erledigt
            val done = e.isDoneOn(day)
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp))
                    .then(if (done) Modifier.background(Lilli.Accent) else Modifier.border(2.dp, Lilli.Border, RoundedCornerShape(16.dp)))
                    .clickable(role = Role.Checkbox) {
                        val d = day.toEpochDay()
                        edit { it.copy(doneDays = if (d in it.doneDays) it.doneDays - d else it.doneDays + d) }
                    },
                contentAlignment = Alignment.Center,
            ) { Text(if (done) "✓ Erledigt" else "Als erledigt abhaken", style = MaterialTheme.typography.labelLarge, color = if (done) Color.White else Lilli.Ink) }

            // Zeit
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeStepper("Beginn", e.startMin, Modifier.weight(1f)) { m ->
                    val len = e.endMin - e.startMin
                    val s = m.coerceIn(0, 24 * 60 - 15)
                    edit { it.copy(startMin = s, endMin = (s + len).coerceAtMost(24 * 60)) }
                }
                TimeStepper("Ende", e.endMin, Modifier.weight(1f)) { m -> edit { it.copy(endMin = m.coerceIn(e.startMin + 15, 24 * 60)) } }
            }

            // Farbe
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("Farbe")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Lilli.tones.forEachIndexed { i, t ->
                        val on = i == e.color
                        Box(
                            Modifier.size(40.dp).clickable(role = Role.RadioButton) { edit { it.copy(color = i) } }.semantics { contentDescription = "Farbe ${t.name}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(if (on) 32.dp else 28.dp).clip(CircleShape).background(t.fill).then(if (on) Modifier.border(3.dp, t.dot, CircleShape) else Modifier))
                        }
                    }
                }
            }

            // Wiederholung
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Jede Woche wiederholen", style = MaterialTheme.typography.labelLarge)
                    Text("Immer am ${day.format(DateTimeFormatter.ofPattern("EEEE", Locale.GERMAN))}", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = e.weekly, onCheckedChange = { w -> edit { it.copy(weekly = w) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = Lilli.Accent),
                )
            }

            // Aufgaben
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Label("Aufgaben")
                e.tasks.forEach { t ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Checkbox) {
                            edit { ev -> ev.copy(tasks = ev.tasks.map { if (it.id == t.id) it.copy(done = !it.done) else it }) }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(26.dp).clip(RoundedCornerShape(9.dp))
                                .then(if (t.done) Modifier.background(Lilli.Accent) else Modifier.border(2.dp, Color(0xFFCFC4DA), RoundedCornerShape(9.dp))),
                            contentAlignment = Alignment.Center,
                        ) { if (t.done) Text("✓", color = Color.White, fontSize = 14.sp) }
                        Spacer(Modifier.width(12.dp))
                        Text(t.text, fontSize = 15.sp, color = if (t.done) Lilli.Muted else Lilli.Ink, modifier = Modifier.weight(1f))
                        IconBox(Icons.Rounded.Remove, "Aufgabe entfernen", { edit { ev -> ev.copy(tasks = ev.tasks.filterNot { it.id == t.id }) } })
                    }
                }
                var newTask by remember(e.id) { mutableStateOf("") }
                fun addTask() {
                    if (newTask.isNotBlank()) { val tx = newTask.trim(); edit { it.copy(tasks = it.tasks + Task(text = tx)) }; newTask = "" }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = newTask, onValueChange = { newTask = it }, singleLine = true,
                        textStyle = TextStyle(fontFamily = Nunito, fontSize = 15.sp, color = Lilli.Ink),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addTask() }),
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Lilli.Cream).padding(12.dp),
                        decorationBox = { inner -> Box { if (newTask.isEmpty()) Text("Neue Aufgabe …", color = Lilli.Muted, fontSize = 15.sp); inner() } },
                    )
                    IconBox(Icons.Rounded.Add, "Aufgabe hinzufügen", { addTask() })
                }
            }

            // Notiz + Sticker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label("Notiz", Modifier.weight(1f))
                    PillButton(if (showStickers) "Fertig" else "😊 Sticker", { showStickers = !showStickers }, filled = false)
                }
                if (showStickers) StickerPicker(onPick = { s -> edit { it.copy(stickers = it.stickers + s) } })
                if (e.stickers.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        e.stickers.forEachIndexed { i, s ->
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Lilli.tone(i).fill)
                                    .clickable { edit { ev -> ev.copy(stickers = ev.stickers.filterIndexed { j, _ -> j != i }) } }
                                    .semantics { contentDescription = "Sticker $s entfernen" },
                                contentAlignment = Alignment.Center,
                            ) { Text(s, fontSize = 26.sp) }
                        }
                    }
                }
                BasicTextField(
                    value = e.note, onValueChange = { v -> edit { it.copy(note = v) } },
                    textStyle = TextStyle(fontFamily = Nunito, fontSize = 16.sp, color = Lilli.Ink),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp).clip(RoundedCornerShape(16.dp)).background(Lilli.Paper).padding(12.dp),
                    decorationBox = { inner -> Box { if (e.note.isEmpty()) Text("Notiz schreiben …", color = Lilli.Muted, fontSize = 16.sp); inner() } },
                )
            }

            // Löschen
            if (!confirmDelete) {
                Text(
                    "Termin löschen", color = Color(0xFFB0445E), style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { confirmDelete = true }.padding(vertical = 12.dp, horizontal = 4.dp),
                )
            } else {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFBE3E3)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Wirklich löschen?", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (e.weekly) {
                            PillButton("Nur an diesem Tag", {
                                val d = day.toEpochDay()
                                edit { it.copy(skipDays = it.skipDays + d) }
                                onDeleted()
                            }, color = Color(0xFFB0445E))
                        }
                        PillButton(if (e.weekly) "Alle Wiederholungen" else "Löschen", {
                            store.update { d -> d.copy(events = d.events.filterNot { it.id == e.id }) }
                            onDeleted()
                        }, color = Color(0xFFB0445E))
                        PillButton("Abbrechen", { confirmDelete = false }, filled = false)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.titleMedium, fontSize = 16.sp, modifier = modifier)

@Composable
private fun TimeStepper(label: String, minutes: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Lilli.Cream).padding(horizontal = 6.dp, vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBox(Icons.Rounded.Remove, "$label 15 Minuten früher", { onChange(minutes - 15) })
            Text(fmtTime(minutes), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconBox(Icons.Rounded.Add, "$label 15 Minuten später", { onChange(minutes + 15) })
        }
    }
}
