package de.lilli.kalender.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.ink.strokes.Stroke
import de.lilli.kalender.data.Event
import de.lilli.kalender.data.Store
import de.lilli.kalender.ink.InkLayer
import de.lilli.kalender.ink.Tool
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

const val START_HOUR = 7
const val END_HOUR = 21
private val TIME_COL = 52.dp
private val DE = Locale.GERMAN

fun mondayOf(d: LocalDate): LocalDate = d.with(DayOfWeek.MONDAY)
fun fmtTime(min: Int) = "%d:%02d".format(min / 60, min % 60)

/** Ein Termin an einem bestimmten Tag (wöchentliche Termine haben viele Tage). */
data class Occ(val event: Event, val day: LocalDate)

private data class Placed(val occ: Occ, val dayIndex: Int, val lane: Int, val lanes: Int)

@Composable
fun WeekScreen(store: Store, tool: Tool, onTool: (Tool) -> Unit, penColor: Color, onPenColor: (Color) -> Unit) {
    var weekEpoch by rememberSaveable { mutableStateOf(mondayOf(LocalDate.now()).toEpochDay()) }
    val weekStart = LocalDate.ofEpochDay(weekEpoch)
    var selId by rememberSaveable { mutableStateOf<String?>(null) }
    var selDay by rememberSaveable { mutableStateOf(0L) }
    val inkKey = "week-$weekEpoch"
    val undo = remember(inkKey) { mutableStateListOf<List<Stroke>>() }
    val strokes = store.strokes(inkKey)
    val today = LocalDate.now()

    val days = (0..6).map { weekStart.plusDays(it.toLong()) }
    val occs = days.flatMap { d -> store.data.events.filter { it.occursOn(d) }.map { Occ(it, d) } }
    val selected = occs.firstOrNull { it.event.id == selId && it.day.toEpochDay() == selDay }
        ?: store.data.events.firstOrNull { it.id == selId }?.let { e -> Occ(e, LocalDate.ofEpochDay(selDay)) }

    fun select(o: Occ?) {
        selId = o?.event?.id
        selDay = o?.day?.toEpochDay() ?: 0L
    }

    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                val month = weekStart.plusDays(3)
                Text(
                    month.month.getDisplayName(TextStyle.FULL_STANDALONE, DE) + " " + month.year,
                    style = MaterialTheme.typography.headlineLarge,
                )
                val end = weekStart.plusDays(6)
                Text(
                    "Kalenderwoche ${weekStart.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)} · ${weekStart.dayOfMonth}. ${shortMonth(weekStart)} – ${end.dayOfMonth}. ${shortMonth(end)}",
                    style = MaterialTheme.typography.bodyMedium, color = Lilli.Muted,
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(Modifier.card(14)) { IconBox(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Vorige Woche", { weekEpoch -= 7; select(null) }) }
            PillButton("Heute", { weekEpoch = mondayOf(LocalDate.now()).toEpochDay(); select(null) })
            Box(Modifier.card(14)) { IconBox(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Nächste Woche", { weekEpoch += 7; select(null) }) }
            Spacer(Modifier.weight(1f))
            ToolBar(
                tool = tool, onTool = onTool, penColor = penColor, onPenColor = onPenColor,
                canUndo = undo.isNotEmpty(),
                onUndo = { if (undo.isNotEmpty()) store.setStrokes(inkKey, undo.removeAt(undo.lastIndex)) },
            )
        }

        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            WeekGrid(
                days = days, today = today, occs = occs, selected = selected,
                strokes = strokes, tool = tool, penColor = penColor,
                onStrokes = { new -> undo.add(strokes); if (undo.size > 50) undo.removeAt(0); store.setStrokes(inkKey, new) },
                onPick = { select(it) },
                onCreate = { day, startMin ->
                    val e = Event(epochDay = day.toEpochDay(), startMin = startMin, endMin = minOf(startMin + 60, END_HOUR * 60), color = store.data.events.lastOrNull()?.color ?: 0)
                    store.update { it.copy(events = it.events + e) }
                    select(Occ(e, day))
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            if (selected != null) {
                EventPanel(store, selected, onClose = { select(null) }, onDeleted = { select(null) }, modifier = Modifier.width(400.dp).fillMaxHeight())
            } else {
                TodayPanel(store, today, occs.filter { it.day == today }.sortedBy { it.event.startMin }, tool, onPick = { select(it) }, modifier = Modifier.width(270.dp).fillMaxHeight())
            }
        }
    }
}

private fun shortMonth(d: LocalDate) = d.month.getDisplayName(TextStyle.SHORT, DE).trimEnd('.') + "."

private fun layoutDay(list: List<Occ>, dayIndex: Int): List<Placed> {
    val sorted = list.sortedWith(compareBy({ it.event.startMin }, { -it.event.endMin }))
    val laneEnds = mutableListOf<Int>()
    val lanesOf = sorted.map { o ->
        val lane = laneEnds.indexOfFirst { it <= o.event.startMin }.let { if (it == -1) { laneEnds.add(0); laneEnds.lastIndex } else it }
        laneEnds[lane] = o.event.endMin
        lane
    }
    val total = laneEnds.size.coerceAtLeast(1)
    return sorted.mapIndexed { i, o -> Placed(o, dayIndex, lanesOf[i], total) }
}

@Composable
private fun WeekGrid(
    days: List<LocalDate>,
    today: LocalDate,
    occs: List<Occ>,
    selected: Occ?,
    strokes: List<Stroke>,
    tool: Tool,
    penColor: Color,
    onStrokes: (List<Stroke>) -> Unit,
    onPick: (Occ) -> Unit,
    onCreate: (LocalDate, Int) -> Unit,
    modifier: Modifier,
) {
    val todayIndex = days.indexOf(today)
    Column(modifier.card(24).padding(start = 4.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)) {
        Row(Modifier.padding(start = TIME_COL).height(54.dp)) {
            days.forEachIndexed { i, d ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, DE).trimEnd('.'), style = MaterialTheme.typography.labelMedium, color = Lilli.Muted)
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(if (i == todayIndex) Lilli.Accent else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${d.dayOfMonth}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = if (i == todayIndex) Color.White else Lilli.Ink)
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val hours = END_HOUR - START_HOUR
            val hourH: Dp = maxHeight / hours
            val colW: Dp = (maxWidth - TIME_COL) / 7
            // Uhrzeiten
            for (h in START_HOUR until END_HOUR) {
                Text(
                    "$h:00", fontSize = 12.sp, color = Color(0xFF857C94),
                    modifier = Modifier.offset(x = 6.dp, y = hourH * (h - START_HOUR) - if (h == START_HOUR) 0.dp else 8.dp),
                )
            }
            val placed = days.indices.flatMap { i -> layoutDay(occs.filter { it.day == days[i] }, i) }
            Box(Modifier.padding(start = TIME_COL).fillMaxSize()) {
                Canvas(Modifier.fillMaxSize()) {
                    val cw = size.width / 7
                    val hh = size.height / hours
                    if (todayIndex >= 0) drawRect(Lilli.AccentTint.copy(alpha = 0.5f), Offset(cw * todayIndex, 0f), Size(cw, size.height))
                    for (h in 0..hours) drawLine(Lilli.Line, Offset(0f, hh * h), Offset(size.width, hh * h), 1.5f)
                    for (i in 0..7) drawLine(Lilli.Line, Offset(cw * i, 0f), Offset(cw * i, size.height), 1.5f)
                }
                placed.forEach { p ->
                    val e = p.occ.event
                    val top = hourH * ((e.startMin - START_HOUR * 60) / 60f)
                    val h = hourH * ((e.endMin - e.startMin) / 60f)
                    val w = colW / p.lanes
                    EventCard(
                        p.occ, isSelected = selected?.event?.id == e.id && selected.day == p.occ.day,
                        modifier = Modifier
                            .offset(x = colW * p.dayIndex + w * p.lane + 3.dp, y = top + 2.dp)
                            .size((w - 6.dp).coerceAtLeast(8.dp), (h - 4.dp).coerceAtLeast(22.dp)),
                    )
                }
                InkLayer(
                    strokes = strokes, tool = tool, color = penColor,
                    onStrokesChange = onStrokes,
                    onTap = { pos ->
                        val di = (pos.x / colW.value).toInt().coerceIn(0, 6)
                        val minute = START_HOUR * 60 + (pos.y / hourH.value * 60).toInt()
                        val hit = placed.filter { it.dayIndex == di }.firstOrNull { p ->
                            val e = p.occ.event
                            val w = colW.value / p.lanes
                            val x0 = colW.value * di + w * p.lane
                            minute >= e.startMin && minute < maxOf(e.endMin, e.startMin + 25) && pos.x >= x0 && pos.x < x0 + w
                        }
                        if (hit != null) onPick(hit.occ)
                        else if (tool == Tool.TAP) {
                            val start = (minute / 30) * 30
                            if (start < END_HOUR * 60) onCreate(days[di], start)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun EventCard(o: Occ, isSelected: Boolean, modifier: Modifier) {
    val e = o.event
    val tone = Lilli.tone(e.color)
    val done = e.isDoneOn(o.day)
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tone.fill.copy(alpha = if (done) 0.6f else 1f))
            .then(if (isSelected) Modifier.border(3.dp, Lilli.Accent, RoundedCornerShape(12.dp)) else Modifier)
            .padding(horizontal = 7.dp, vertical = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(tone.dot))
            Spacer(Modifier.width(4.dp))
            Text(fmtTime(e.startMin), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 1)
            if (done) Text("✓", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = tone.dot)
            if (e.weekly) Text("↻", fontSize = 11.sp, color = Lilli.Muted)
        }
        Text(
            e.title.ifBlank { "Neuer Termin" }, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 15.sp,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
        if (e.place.isNotBlank()) Text(e.place, fontSize = 11.sp, color = Color(0xFF5C5470), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (e.stickers.isNotEmpty()) Text(e.stickers.take(4).joinToString(""), fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun TodayPanel(store: Store, today: LocalDate, list: List<Occ>, tool: Tool, onPick: (Occ) -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth().card(24).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Heute, " + today.format(DateTimeFormatter.ofPattern("EE d. MMM", DE)), style = MaterialTheme.typography.titleMedium)
            if (list.isEmpty()) Text("Heute ist nichts eingetragen.", style = MaterialTheme.typography.bodyMedium, color = Lilli.Muted)
            list.forEach { o ->
                val tone = Lilli.tone(o.event.color)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tone.fill).clickable { onPick(o) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${fmtTime(o.event.startMin)} – ${fmtTime(o.event.endMin)}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text(o.event.title.ifBlank { "Neuer Termin" }, fontSize = 13.sp, maxLines = 2)
                    }
                    if (o.event.isDoneOn(o.day)) Text("✓", color = tone.dot, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        val key = today.toEpochDay()
        var text by remember(key) { mutableStateOf(store.data.dayNotes[key] ?: "") }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Lilli.Paper).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Tagesnotiz", style = MaterialTheme.typography.labelLarge, color = Lilli.Muted)
            BasicTextField(
                value = text,
                onValueChange = { v -> text = v; store.update { d -> d.copy(dayNotes = d.dayNotes + (key to v)) } },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Lilli.Accent),
                modifier = Modifier.fillMaxWidth().height(110.dp),
                decorationBox = { inner ->
                    Box { if (text.isEmpty()) Text("Was ist heute wichtig?", color = Lilli.Muted, style = MaterialTheme.typography.bodyLarge); inner() }
                },
            )
        }
        Text(
            when (tool) {
                Tool.TAP -> "Tipp auf einen Termin öffnet ihn. Tipp auf eine freie Stelle legt einen neuen Termin an. Zum Schreiben oben den Stift wählen."
                Tool.ERASER -> "Radierer: mit dem Stift über eine Linie fahren."
                else -> "Stift aktiv: direkt in die Woche schreiben. Mit dem Finger tippen öffnet trotzdem einen Termin."
            },
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
