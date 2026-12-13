package com.example.paintapp.ui

import androidx.lifecycle.ViewModel
import com.example.paintapp.model.DefaultColorPalette
import com.example.paintapp.model.DrawingElement
import com.example.paintapp.model.DrawingTool
import com.example.paintapp.model.PointData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PaintUiState(
    val elements: List<DrawingElement> = emptyList(),
    val redoStack: List<DrawingElement> = emptyList(),
    val activeElement: DrawingElement? = null,
    val selectedTool: DrawingTool = DrawingTool.BRUSH,
    val selectedColorArgb: Int = DefaultColorPalette.first(),
    val strokeWidth: Float = 14f,
    val strokeAlpha: Float = 1f,
    val canvasBackgroundArgb: Int = 0xFFFFFFFF.toInt()
) {
    val canUndo: Boolean get() = elements.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
}

class PaintViewModel : ViewModel() {

    private var nextElementId = 1L

    private val _uiState = MutableStateFlow(PaintUiState())
    val uiState: StateFlow<PaintUiState> = _uiState.asStateFlow()

    fun selectTool(tool: DrawingTool) {
        _uiState.update { it.copy(selectedTool = tool) }
    }

    fun selectColor(colorArgb: Int) {
        _uiState.update { state ->
            val nextTool = if (state.selectedTool == DrawingTool.ERASER) {
                DrawingTool.BRUSH
            } else {
                state.selectedTool
            }
            state.copy(selectedColorArgb = colorArgb, selectedTool = nextTool)
        }
    }

    fun setStrokeWidth(width: Float) {
        _uiState.update { it.copy(strokeWidth = width.coerceIn(2f, 64f)) }
    }

    fun setStrokeAlpha(alpha: Float) {
        _uiState.update { it.copy(strokeAlpha = alpha.coerceIn(0.1f, 1f)) }
    }

    fun onStrokeStart(x: Float, y: Float) {
        _uiState.update { state ->
            val color = if (state.selectedTool == DrawingTool.ERASER) {
                state.canvasBackgroundArgb
            } else {
                state.selectedColorArgb
            }
            val alpha = if (state.selectedTool == DrawingTool.ERASER) 1f else state.strokeAlpha
            val element = DrawingElement(
                id = nextElementId++,
                tool = state.selectedTool,
                colorArgb = color,
                strokeWidth = state.strokeWidth,
                alpha = alpha,
                points = listOf(PointData(x, y))
            )
            state.copy(activeElement = element)
        }
    }

    fun onStrokeMove(x: Float, y: Float) {
        _uiState.update { state ->
            val current = state.activeElement ?: return@update state
            val updatedPoints = when (current.tool) {
                DrawingTool.BRUSH, DrawingTool.ERASER -> current.points + PointData(x, y)
                DrawingTool.LINE, DrawingTool.RECTANGLE, DrawingTool.CIRCLE -> {
                    val start = current.points.firstOrNull() ?: PointData(x, y)
                    listOf(start, PointData(x, y))
                }
            }
            state.copy(activeElement = current.copy(points = updatedPoints))
        }
    }

    fun onStrokeEnd() {
        _uiState.update { state ->
            val finished = state.activeElement ?: return@update state
            if (finished.points.isEmpty()) {
                return@update state.copy(activeElement = null)
            }
            state.copy(
                elements = state.elements + finished,
                redoStack = emptyList(),
                activeElement = null
            )
        }
    }

    fun undo() {
        _uiState.update { state ->
            if (state.elements.isEmpty()) return@update state
            val last = state.elements.last()
            state.copy(
                elements = state.elements.dropLast(1),
                redoStack = state.redoStack + last
            )
        }
    }

    fun redo() {
        _uiState.update { state ->
            if (state.redoStack.isEmpty()) return@update state
            val restored = state.redoStack.last()
            state.copy(
                elements = state.elements + restored,
                redoStack = state.redoStack.dropLast(1)
            )
        }
    }

    fun clearCanvas() {
        _uiState.update { state ->
            state.copy(
                elements = emptyList(),
                redoStack = emptyList(),
                activeElement = null
            )
        }
    }
}
