package de.lilli.kalender.ink

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.ink.authoring.compose.InProgressStrokes
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInput

/**
 * Schreibfläche für den Stift.
 *
 * - Stift + Werkzeug Stift/Marker: schreibt mit niedriger Latenz (androidx.ink).
 * - Stift + Radierer (oder Radier-Ende des Stifts): löscht berührte Linien.
 * - Finger (immer) und Stift im Tipp-Modus: ein Tipp wird an [onTap] gemeldet, mit Position in dp.
 * Die aufliegende Hand (Finger-Fläche) schreibt nie.
 */
@Composable
fun InkLayer(
    strokes: List<Stroke>,
    tool: Tool,
    color: Color,
    onStrokesChange: (List<Stroke>) -> Unit,
    onTap: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val renderer = remember { CanvasStrokeRenderer.create() }
    val toWorld = remember(density) { Matrix().apply { scale(1f / density, 1f / density, 1f) } }
    val toScreen = remember(density) { android.graphics.Matrix().apply { setScale(density, density) } }
    val current by rememberUpdatedState(strokes)
    val currentTool by rememberUpdatedState(tool)
    val tapCb by rememberUpdatedState(onTap)
    val changeCb by rememberUpdatedState(onStrokesChange)
    val draws = tool == Tool.PEN || tool == Tool.MARKER
    val brush = if (draws) InkCodec.brush(tool, color) else null

    Box(
        modifier.pointerInput(density) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val stylus = down.type == PointerType.Stylus
                val eraserTip = down.type == PointerType.Eraser
                val t = currentTool
                val erasing = eraserTip || (stylus && t == Tool.ERASER)
                val drawing = stylus && (t == Tool.PEN || t == Tool.MARKER)
                if (drawing) return@awaitEachGesture // dem Ink-Layer überlassen
                down.consume()
                if (erasing) {
                    var list = current
                    fun eraseAt(p: Offset) {
                        val w = Offset(p.x / density, p.y / density)
                        val keep = list.filterNot { hits(it, w, 10f) }
                        if (keep.size != list.size) {
                            list = keep
                            changeCb(keep)
                        }
                    }
                    eraseAt(down.position)
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        c.consume()
                        eraseAt(c.position)
                        if (!c.pressed) break
                    }
                } else {
                    var moved = false
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        c.consume()
                        if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                        if (!c.pressed) break
                    }
                    if (!moved) tapCb(Offset(down.position.x / density, down.position.y / density))
                }
            }
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawIntoCanvas { c ->
                val nc = c.nativeCanvas
                nc.save()
                nc.concat(toScreen)
                for (s in strokes) renderer.draw(nc, s, toScreen)
                nc.restore()
            }
        }
        InProgressStrokes(
            defaultBrush = brush,
            pointerEventToWorldTransform = toWorld,
            onStrokesFinished = { finished -> changeCb(current + finished) },
        )
    }
}

private val scratch = StrokeInput()

private fun hits(stroke: Stroke, p: Offset, radius: Float): Boolean {
    val inputs = stroke.inputs
    val r2 = radius * radius
    for (i in 0 until inputs.size) {
        inputs.populate(i, scratch)
        val dx = scratch.x - p.x
        val dy = scratch.y - p.y
        if (dx * dx + dy * dy <= r2) return true
    }
    return false
}
