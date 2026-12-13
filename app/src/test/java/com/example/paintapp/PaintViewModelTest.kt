package com.example.paintapp

import com.example.paintapp.model.DrawingTool
import com.example.paintapp.ui.PaintViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintViewModelTest {

    @Test
    fun freehandBrushStroke_recordsPointsAndSupportsUndoRedo() {
        val vm = PaintViewModel()

        vm.onStrokeStart(10f, 20f)
        vm.onStrokeMove(30f, 40f)
        vm.onStrokeMove(50f, 60f)
        vm.onStrokeEnd()

        val stateAfterStroke = vm.uiState.value
        assertNull(stateAfterStroke.activeElement)
        assertEquals(1, stateAfterStroke.elements.size)
        assertEquals(3, stateAfterStroke.elements.first().points.size)
        assertTrue(stateAfterStroke.canUndo)
        assertFalse(stateAfterStroke.canRedo)

        vm.undo()
        assertEquals(0, vm.uiState.value.elements.size)
        assertFalse(vm.uiState.value.canUndo)
        assertTrue(vm.uiState.value.canRedo)

        vm.redo()
        assertEquals(1, vm.uiState.value.elements.size)
        assertTrue(vm.uiState.value.canUndo)
        assertFalse(vm.uiState.value.canRedo)
    }

    @Test
    fun shapeTool_keepsOnlyStartAndEndPoints() {
        val vm = PaintViewModel()
        vm.selectTool(DrawingTool.RECTANGLE)

        vm.onStrokeStart(0f, 0f)
        vm.onStrokeMove(50f, 50f)
        vm.onStrokeMove(120f, 80f)
        vm.onStrokeEnd()

        val element = vm.uiState.value.elements.single()
        assertEquals(DrawingTool.RECTANGLE, element.tool)
        assertEquals(2, element.points.size)
        assertEquals(0f, element.points.first().x)
        assertEquals(120f, element.points.last().x)
        assertEquals(80f, element.points.last().y)
    }

    @Test
    fun eraserUsesCanvasBackgroundAndFullAlpha_andSelectingColorSwitchesToBrush() {
        val vm = PaintViewModel()
        vm.setStrokeAlpha(0.5f)
        vm.selectTool(DrawingTool.ERASER)

        vm.onStrokeStart(15f, 15f)
        vm.onStrokeEnd()

        val erased = vm.uiState.value.elements.single()
        assertEquals(vm.uiState.value.canvasBackgroundArgb, erased.colorArgb)
        assertEquals(1f, erased.alpha)

        vm.selectColor(0xFFEF4444.toInt())
        assertEquals(DrawingTool.BRUSH, vm.uiState.value.selectedTool)
    }

    @Test
    fun newStrokeClearsRedoStack_andClearCanvasResetsAll() {
        val vm = PaintViewModel()

        vm.onStrokeStart(1f, 1f)
        vm.onStrokeEnd()
        vm.undo()
        assertTrue(vm.uiState.value.canRedo)

        vm.onStrokeStart(2f, 2f)
        vm.onStrokeEnd()
        assertFalse(vm.uiState.value.canRedo)

        vm.clearCanvas()
        assertTrue(vm.uiState.value.elements.isEmpty())
        assertTrue(vm.uiState.value.redoStack.isEmpty())
        assertNull(vm.uiState.value.activeElement)
    }
}
