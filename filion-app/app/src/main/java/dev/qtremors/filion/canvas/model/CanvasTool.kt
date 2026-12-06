package dev.qtremors.filion.canvas.model

/**
 * Tools available on the canvas.
 */
enum class CanvasTool {
    PEN,
    HIGHLIGHTER,
    ERASER,
    ARROW,
    SHAPE,
    TEXT,
    EYEDROPPER,
    HAND
}

/**
 * Pen rendering style options.
 */
enum class PenStyle {
    NORMAL,
    SMOOTH,
    ROUGH
}

/**
 * Geometric shape types for shape drawing.
 */
enum class CanvasShapeType {
    LINE,
    RECTANGLE,
    CIRCLE,
    TRIANGLE
}
