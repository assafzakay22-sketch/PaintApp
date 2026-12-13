package com.example.paintapp.ui

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.paintapp.model.DefaultColorPalette
import com.example.paintapp.model.DrawingTool
import com.example.paintapp.util.BitmapExporter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaintScreen(
    viewModel: PaintViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var canvasSize by remember { mutableStateOf(IntSize(1080, 1440)) }
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Paint",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = state.canUndo
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo"
                        )
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = state.canRedo
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo"
                        )
                    }
                    IconButton(
                        onClick = { showClearDialog = true },
                        enabled = state.canUndo
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear canvas"
                        )
                    }
                    IconButton(
                        onClick = {
                            val bitmap = BitmapExporter.renderToBitmap(
                                width = canvasSize.width,
                                height = canvasSize.height,
                                backgroundColorArgb = state.canvasBackgroundArgb,
                                elements = state.elements
                            )
                            val result = BitmapExporter.saveToGallery(context, bitmap)
                            scope.launch {
                                if (result.isSuccess) {
                                    snackbarHostState.showSnackbar("Saved to Pictures/PaintApp")
                                } else {
                                    snackbarHostState.showSnackbar(
                                        "Save failed: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Save to gallery"
                        )
                    }
                    IconButton(
                        onClick = {
                            val bitmap = BitmapExporter.renderToBitmap(
                                width = canvasSize.width,
                                height = canvasSize.height,
                                backgroundColorArgb = state.canvasBackgroundArgb,
                                elements = state.elements
                            )
                            val result = BitmapExporter.saveToShareCache(context, bitmap)
                            result.onSuccess { uri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Painting"))
                            }.onFailure { err ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Share failed: ${err.localizedMessage ?: "Unknown error"}"
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share painting"
                        )
                    }
                }
            )
        },
        bottomBar = {
            PaintControlsBar(
                state = state,
                onSelectTool = viewModel::selectTool,
                onSelectColor = viewModel::selectColor,
                onStrokeWidthChange = viewModel::setStrokeWidth,
                onStrokeAlphaChange = viewModel::setStrokeAlpha
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(10.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 4.dp
            ) {
                DrawingCanvas(
                    elements = state.elements,
                    activeElement = state.activeElement,
                    backgroundColorArgb = state.canvasBackgroundArgb,
                    onStrokeStart = viewModel::onStrokeStart,
                    onStrokeMove = viewModel::onStrokeMove,
                    onStrokeEnd = viewModel::onStrokeEnd,
                    onCanvasSizeChanged = { size ->
                        if (size.width > 0 && size.height > 0) {
                            canvasSize = size
                        }
                    }
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Canvas") },
            text = { Text("Are you sure you want to erase the entire drawing?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearCanvas()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PaintControlsBar(
    state: PaintUiState,
    onSelectTool: (DrawingTool) -> Unit,
    onSelectColor: (Int) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onStrokeAlphaChange: (Float) -> Unit
) {
    Surface(
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tool selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolButton(
                    label = "Brush",
                    selected = state.selectedTool == DrawingTool.BRUSH,
                    onClick = { onSelectTool(DrawingTool.BRUSH) }
                ) { tint ->
                    Icon(
                        imageVector = Icons.Default.Brush,
                        contentDescription = "Brush",
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                ToolButton(
                    label = "Eraser",
                    selected = state.selectedTool == DrawingTool.ERASER,
                    onClick = { onSelectTool(DrawingTool.ERASER) }
                ) { tint ->
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(3f, 5f),
                            size = Size(size.width - 6f, size.height - 10f),
                            style = Stroke(width = 3.5f)
                        )
                        drawLine(
                            color = tint,
                            start = Offset(size.width * 0.45f, 5f),
                            end = Offset(size.width * 0.45f, size.height - 5f),
                            strokeWidth = 3f
                        )
                    }
                }

                ToolButton(
                    label = "Line",
                    selected = state.selectedTool == DrawingTool.LINE,
                    onClick = { onSelectTool(DrawingTool.LINE) }
                ) { tint ->
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawLine(
                            color = tint,
                            start = Offset(4f, size.height - 4f),
                            end = Offset(size.width - 4f, 4f),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                ToolButton(
                    label = "Rect",
                    selected = state.selectedTool == DrawingTool.RECTANGLE,
                    onClick = { onSelectTool(DrawingTool.RECTANGLE) }
                ) { tint ->
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawRect(
                            color = tint,
                            topLeft = Offset(3f, 3f),
                            size = Size(size.width - 6f, size.height - 6f),
                            style = Stroke(width = 3.5f)
                        )
                    }
                }

                ToolButton(
                    label = "Circle",
                    selected = state.selectedTool == DrawingTool.CIRCLE,
                    onClick = { onSelectTool(DrawingTool.CIRCLE) }
                ) { tint ->
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawCircle(
                            color = tint,
                            radius = size.minDimension / 2f - 3f,
                            style = Stroke(width = 3.5f)
                        )
                    }
                }
            }

            // Color swatches row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (colorArgb in DefaultColorPalette) {
                    val isSelected = state.selectedColorArgb == colorArgb &&
                        state.selectedTool != DrawingTool.ERASER
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(colorArgb))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color(0xFFCBD5E1)
                                },
                                shape = CircleShape
                            )
                            .clickable { onSelectColor(colorArgb) }
                    )
                }
            }

            // Brush size and opacity sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Size ${state.strokeWidth.roundToInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(56.dp)
                )
                Slider(
                    value = state.strokeWidth,
                    onValueChange = onStrokeWidthChange,
                    valueRange = 2f..64f,
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                )
                Text(
                    text = "${(state.strokeAlpha * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(40.dp)
                )
                Slider(
                    value = state.strokeAlpha,
                    onValueChange = onStrokeAlphaChange,
                    valueRange = 0.1f..1f,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(28.dp)
                )
            }
        }
    }
}

@Composable
private fun ToolButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon(contentColor)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor
        )
    }
}
