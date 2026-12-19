package de.lilli.kalender.ink

import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.compose.createWithComposeColor
import androidx.ink.storage.decode
import androidx.ink.storage.encode
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInputBatch
import de.lilli.kalender.data.StrokeData
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

enum class Tool { TAP, PEN, MARKER, ERASER, STICKER }

object InkCodec {
    const val PEN_SIZE = 2.6f
    const val MARKER_SIZE = 16f

    fun brush(tool: Tool, color: Color): Brush = when (tool) {
        Tool.MARKER -> Brush.createWithComposeColor(StockBrushes.highlighter(), color.copy(alpha = 0.45f), MARKER_SIZE, 0.1f)
        else -> Brush.createWithComposeColor(StockBrushes.pressurePen(), color, PEN_SIZE, 0.1f)
    }

    fun encode(stroke: Stroke): StrokeData {
        val out = ByteArrayOutputStream()
        stroke.inputs.encode(out)
        val isMarker = stroke.brush.size >= MARKER_SIZE - 0.01f
        return StrokeData(
            tool = if (isMarker) "marker" else "pen",
            color = stroke.brush.colorIntArgb.toLong(),
            size = stroke.brush.size,
            inputs = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP),
        )
    }

    fun decode(d: StrokeData): Stroke {
        val batch = StrokeInputBatch.decode(ByteArrayInputStream(Base64.decode(d.inputs, Base64.NO_WRAP)))
        val color = Color(d.color.toInt())
        val brush = if (d.tool == "marker") {
            Brush.createWithComposeColor(StockBrushes.highlighter(), color, d.size, 0.1f)
        } else {
            Brush.createWithComposeColor(StockBrushes.pressurePen(), color, d.size, 0.1f)
        }
        return Stroke(brush, batch)
    }
}
