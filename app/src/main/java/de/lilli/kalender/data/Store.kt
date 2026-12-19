package de.lilli.kalender.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.ink.strokes.Stroke
import de.lilli.kalender.ink.InkCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Speichert alles lokal auf dem Tablet (kein Konto, keine Cloud).
 * lilli.json enthält Termine, Notizseiten und Profil; jede Stift-Fläche liegt in ink/<schlüssel>.json.
 */
class Store(context: Context) {
    private val dir = context.filesDir
    private val dataFile = File(dir, "lilli.json")
    private val inkDir = File(dir, "ink").apply { mkdirs() }
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    var data by mutableStateOf(load())
        private set

    private val ink = mutableStateMapOf<String, List<Stroke>>()
    private val loaded = HashMap<String, List<Stroke>>()

    private fun load(): AppData = try {
        if (dataFile.exists()) json.decodeFromString(AppData.serializer(), dataFile.readText()) else AppData()
    } catch (e: Exception) {
        // Defekte Datei nicht überschreiben, sondern beiseitelegen.
        dataFile.renameTo(File(dir, "lilli-defekt-${System.currentTimeMillis()}.json"))
        AppData()
    }

    fun update(f: (AppData) -> AppData) {
        data = f(data)
        val snapshot = data
        io.launch { synchronized(this@Store) { writeAtomic(dataFile, json.encodeToString(AppData.serializer(), snapshot)) } }
    }

    /** Liest ohne während der Darstellung Zustand zu schreiben; Geladenes wird zwischengespeichert. */
    fun strokes(key: String): List<Stroke> = ink[key] ?: loaded.getOrPut(key) { loadInk(key) }

    fun setStrokes(key: String, list: List<Stroke>) {
        ink[key] = list
        val encoded = list.map { InkCodec.encode(it) }
        io.launch {
            synchronized(inkDir) {
                writeAtomic(File(inkDir, "$key.json"), json.encodeToString(kotlinx.serialization.builtins.ListSerializer(StrokeData.serializer()), encoded))
            }
        }
    }

    fun deleteInk(key: String) {
        ink.remove(key)
        loaded.remove(key)
        io.launch { File(inkDir, "$key.json").delete() }
    }

    private fun loadInk(key: String): List<Stroke> {
        val f = File(inkDir, "$key.json")
        if (!f.exists()) return emptyList()
        return try {
            json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(StrokeData.serializer()), f.readText())
                .mapNotNull { runCatching { InkCodec.decode(it) }.getOrNull() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeAtomic(target: File, text: String) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(target)) {
            target.delete()
            tmp.renameTo(target)
        }
    }
}
