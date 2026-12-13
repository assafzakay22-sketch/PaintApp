package com.example.paintapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.paintapp.model.DrawingElement
import com.example.paintapp.model.DrawingTool
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun DrawingCanvas(
    elements: List<DrawingElement>,
    activeElement: DrawingElement?,
    backgroundColorArgb: Int,
    onStrokeStart: (Float, Float) -> Unit,
    onStrokeMove: (Float, Float) -> Unit,
    onStrokeEnd: () -> Unit,
    onCanvasSizeChanged: (IntSize) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(backgroundColorArgb))
            .onSizeChanged { onCanvasSizeChanged(it) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onStrokeStart(down.position.x, down.position.y)
                    down.consume()

                    var isPressed = true
                    while (isPressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            isPressed = false
                        } else {
                            onStrokeMove(change.position.x, change.position.y)
                            change.consume()
                        }
                    }
                    onStrokeEnd()
                }
            }
    ) {
        for (element in elements) {
            drawElement(element)
        }
        if (activeElement != null) {
            drawElement(activeElement)
        }
    }
}

private fun DrawScope.drawElement(element: DrawingElement) {
    if (element.points.isEmpty()) return
    val color = Color(element.colorArgb).copy(alpha = element.alpha)
    val stroke = Stroke(
        width = element.strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

    when (element.tool) {
        DrawingTool.BRUSH, DrawingTool.ERASER -> {
            if (element.points.size == 1) {
                val p = element.points.first()
                drawCircle(
                    color = color,
                    radius = element.strokeWidth / 2f,
                    center = Offset(p.x, p.y)
                )
            } else {
                val path = Path().apply {
                    val first = element.points.first()
                    moveTo(first.x, first.y)
                    for (i in 1 until element.points.size) {
                        val prev = element.points[i - 1]
                        val curr = element.points[i]
                        val midX = (prev.x + curr.x) / 2f
                        val midY = (prev.y + curr.y) / 2f
                        quadraticTo(prev.x, prev.y, midX, midY)
                    }
                    val last = element.points.last()
                    lineTo(last.x, last.y)
                }
                drawPath(path = path, color = color, style = stroke)
            }
        }
        DrawingTool.LINE -> {
            if (element.points.size >= 2) {
                val start = element.points.first()
                val end = element.points.last()
                drawLine(
                    color = color,
                    start = Offset(start.x, start.y),
                    end = Offset(end.x, end.y),
                    strokeWidth = element.strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
        DrawingTool.RECTANGLE -> {
            if (element.points.size >= 2) {
                val start = element.points.first()
                val end = element.points.last()
                drawRect(
                    color = color,
                    topLeft = Offset(min(start.x, end.x), min(start.y, end.y)),
                    size = Size(abs(end.x - start.x), abs(end.y - start.y)),
                    style = stroke
                )
            }
        }
        DrawingTool.CIRCLE -> {
            if (element.points.size >= 2) {
                val start = element.points.first()
                val end = element.points.last()
                val radius = hypot(end.x - start.x, end.y - start.y)
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(start.x, start.y),
                    style = stroke
                )
            }
        }
    }
}
