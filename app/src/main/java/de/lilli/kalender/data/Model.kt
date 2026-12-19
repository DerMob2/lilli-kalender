package de.lilli.kalender.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Serializable
data class Task(val id: String = newId(), val text: String, val done: Boolean = false)

/** Ein Termin. Datum als epochDay, Zeiten in Minuten ab Mitternacht. */
@Serializable
data class Event(
    val id: String = newId(),
    val epochDay: Long,
    val startMin: Int,
    val endMin: Int,
    val title: String = "",
    val place: String = "",
    val color: Int = 0,
    val note: String = "",
    val stickers: List<String> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val weekly: Boolean = false,
    /** Bei wöchentlichen Terminen: an diesen Tagen erledigt (epochDay). */
    val doneDays: List<Long> = emptyList(),
    /** Bei wöchentlichen Terminen: an diesen Tagen ausgelassen (epochDay). */
    val skipDays: List<Long> = emptyList(),
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(epochDay)

    fun occursOn(day: LocalDate): Boolean {
        val d = day.toEpochDay()
        if (d == epochDay) return true
        if (!weekly || d < epochDay || d in skipDays) return false
        return (d - epochDay) % 7 == 0L
    }

    fun isDoneOn(day: LocalDate) = day.toEpochDay() in doneDays
}

@Serializable
data class PlacedSticker(val id: String = newId(), val emoji: String, val x: Float, val y: Float)

@Serializable
data class NotePage(
    val id: String = newId(),
    val title: String = "",
    val color: Int = 0,
    val createdEpochDay: Long = LocalDate.now().toEpochDay(),
    val stickers: List<PlacedSticker> = emptyList(),
)

@Serializable
data class Profile(val name: String = "", val accent: Int = 0)

@Serializable
data class AppData(
    val events: List<Event> = emptyList(),
    val pages: List<NotePage> = emptyList(),
    val profile: Profile = Profile(),
    val dayNotes: Map<Long, String> = emptyMap(),
)

/** Eine gespeicherte Stift-Linie. inputs = Base64 der Ink-Eingaben. */
@Serializable
data class StrokeData(val tool: String, val color: Long, val size: Float, val inputs: String)
