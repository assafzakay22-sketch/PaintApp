package com.example.paintapp.model

enum class DrawingTool {
    BRUSH,
    ERASER,
    LINE,
    RECTANGLE,
    CIRCLE
}

data class PointData(
    val x: Float,
    val y: Float
)

data class DrawingElement(
    val id: Long,
    val tool: DrawingTool,
    val colorArgb: Int,
    val strokeWidth: Float,
    val alpha: Float = 1f,
    val points: List<PointData> = emptyList()
)

val DefaultColorPalette: List<Int> = listOf(
    0xFF111827.toInt(), // Charcoal Black
    0xFF6B7280.toInt(), // Slate Gray
    0xFFFFFFFF.toInt(), // White
    0xFFEF4444.toInt(), // Red
    0xFFF97316.toInt(), // Orange
    0xFFEAB308.toInt(), // Yellow
    0xFF22C55E.toInt(), // Green
    0xFF06B6D4.toInt(), // Cyan
    0xFF3B82F6.toInt(), // Blue
    0xFF6366F1.toInt(), // Indigo
    0xFFA855F7.toInt(), // Purple
    0xFFEC4899.toInt(), // Pink
    0xFF92400E.toInt()  // Brown
)
