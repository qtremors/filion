package dev.qtremors.filion.canvas.ui

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import dev.qtremors.filion.ui.FilionTonalIconButton
import dev.qtremors.filion.ui.filionConnectedGroupItemShape
import dev.qtremors.filion.ui.filionConnectedShapes
import dev.qtremors.filion.ui.filionConnectedToggleColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.drawing.CanvasExportHelper
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.ui.showFilionToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

import dev.qtremors.filion.canvas.model.CanvasUnderlayImage

private enum class CropDragTarget {
    NONE,
    MOVE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM
}

enum class AspectRatioPreset(val ratio: Float?) {
    FREE(null),
    SQUARE(1f),
    FOUR_THREE(4f / 3f),
    SIXTEEN_NINE(16f / 9f),
    NINE_SIXTEEN(9f / 16f)
}

enum class ExportBackgroundOption {
    ORIGINAL,
    WHITE,
    BLACK,
    TRANSPARENT
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CanvasCropOverlay(
    strokes: List<CanvasStroke>,
    textItems: List<CanvasTextItem>,
    backgroundMode: CanvasBackgroundMode,
    isDarkTheme: Boolean,
    customBackgroundColor: Color? = null,
    underlayImage: CanvasUnderlayImage? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val density = LocalDensity.current
    val haptics = rememberFilionHaptics()
    val scope = rememberCoroutineScope()

    var fullBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf(AspectRatioPreset.FREE) }
    var selectedBgOption by remember { mutableStateOf(ExportBackgroundOption.ORIGINAL) }

    // Normalized crop box: [0f..1f]
    var cropLeft by remember { mutableFloatStateOf(0.05f) }
    var cropTop by remember { mutableFloatStateOf(0.05f) }
    var cropRight by remember { mutableFloatStateOf(0.95f) }
    var cropBottom by remember { mutableFloatStateOf(0.95f) }

    // Recycle superseded or dismissed preview bitmaps cleanly once Compose stops reading them
    DisposableEffect(fullBitmap) {
        val current = fullBitmap
        onDispose {
            if (current != null && !current.isRecycled) {
                current.recycle()
            }
        }
    }

    // Render bitmap on launch and when background option changes
    LaunchedEffect(selectedBgOption) {
        isRendering = true
        val isTransparent = selectedBgOption == ExportBackgroundOption.TRANSPARENT
        val effectiveBgColor = when (selectedBgOption) {
            ExportBackgroundOption.ORIGINAL -> customBackgroundColor
            ExportBackgroundOption.WHITE -> Color.White
            ExportBackgroundOption.BLACK -> Color.Black
            ExportBackgroundOption.TRANSPARENT -> null
        }
        val effectiveDark = when (selectedBgOption) {
            ExportBackgroundOption.ORIGINAL -> isDarkTheme
            ExportBackgroundOption.WHITE -> false
            ExportBackgroundOption.BLACK -> true
            ExportBackgroundOption.TRANSPARENT -> isDarkTheme
        }

        val bmp = CanvasExportHelper.renderToBitmap(
            strokes = strokes,
            textItems = textItems,
            backgroundMode = if (isTransparent) CanvasBackgroundMode.TRANSPARENT else backgroundMode,
            width = 1600,
            height = 2400,
            isDarkTheme = effectiveDark,
            customBackgroundColor = effectiveBgColor,
            isTransparent = isTransparent,
            underlayImage = underlayImage
        )
        fullBitmap = bmp
        isRendering = false
    }

    fun applyPreset(preset: AspectRatioPreset) {
        selectedPreset = preset
        val ratio = preset.ratio ?: return
        val bmp = fullBitmap
        val bmpAspect = if (bmp != null && bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else (1600f / 2400f)
        // Convert target pixel aspect ratio (W/H) into normalized [0..1] width/height ratio
        val normRatio = ratio / bmpAspect
        val centerX = (cropLeft + cropRight) / 2f
        val centerY = (cropTop + cropBottom) / 2f
        var targetW = (cropRight - cropLeft).coerceIn(0.15f, 0.92f)
        var targetH = targetW / normRatio
        if (targetH > 0.92f) {
            targetH = 0.92f
            targetW = (targetH * normRatio).coerceIn(0.1f, 0.92f)
        } else if (targetH < 0.1f) {
            targetH = 0.1f
            targetW = (targetH * normRatio).coerceIn(0.1f, 0.92f)
        }
        cropLeft = (centerX - targetW / 2f).coerceIn(0f, 1f - targetW)
        cropRight = cropLeft + targetW
        cropTop = (centerY - targetH / 2f).coerceIn(0f, 1f - targetH)
        cropBottom = cropTop + targetH
    }

    val resetCrop = {
        selectedPreset = AspectRatioPreset.FREE
        cropLeft = 0.05f
        cropTop = 0.05f
        cropRight = 0.95f
        cropBottom = 0.95f
    }

    suspend fun buildCroppedBitmap(bmp: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val pxLeft = (cropLeft * bmp.width).roundToInt().coerceIn(0, bmp.width - 1)
        val pxTop = (cropTop * bmp.height).roundToInt().coerceIn(0, bmp.height - 1)
        val pxRight = (cropRight * bmp.width).roundToInt().coerceIn(pxLeft + 1, bmp.width)
        val pxBottom = (cropBottom * bmp.height).roundToInt().coerceIn(pxTop + 1, bmp.height)
        val cropRect = Rect(pxLeft, pxTop, pxRight, pxBottom)
        Bitmap.createBitmap(
            bmp,
            cropRect.left,
            cropRect.top,
            cropRect.width(),
            cropRect.height()
        )
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { targetUri ->
        val bmp = fullBitmap ?: return@rememberLauncherForActivityResult
        if (targetUri == null || bmp.isRecycled) return@rememberLauncherForActivityResult
        scope.launch {
            isExporting = true
            try {
                val cropped = buildCroppedBitmap(bmp)
                val result = try {
                    CanvasExportHelper.exportBitmapToPdf(context, cropped, targetUri)
                } finally {
                    if (cropped !== bmp) cropped.recycle()
                }
                if (result.isSuccess) {
                    context.showFilionToast(resources.getString(R.string.canvas_pdf_saved))
                    onDismiss()
                } else {
                    context.showFilionToast(resources.getString(R.string.canvas_pdf_failed))
                }
            } finally {
                isExporting = false
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilionTonalIconButton(
                        onClick = {
                            haptics.tap()
                            onDismiss()
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceBright
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.canvas_cancel)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.canvas_crop),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val bmp = fullBitmap
                        if (bmp != null) {
                            val outW = ((cropRight - cropLeft) * bmp.width).roundToInt().coerceAtLeast(1)
                            val outH = ((cropBottom - cropTop) * bmp.height).roundToInt().coerceAtLeast(1)
                            Text(
                                text = stringResource(R.string.canvas_crop_dimensions, outW, outH),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                FilledTonalButton(
                    onClick = {
                        haptics.tap()
                        resetCrop()
                    },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(stringResource(R.string.canvas_crop_reset))
                }
            }

            // Aspect Ratio Connected Toggle Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                val presets = AspectRatioPreset.entries
                presets.forEachIndexed { index, preset ->
                    val label = when (preset) {
                        AspectRatioPreset.FREE -> stringResource(R.string.canvas_crop_free)
                        AspectRatioPreset.SQUARE -> stringResource(R.string.canvas_crop_square)
                        AspectRatioPreset.FOUR_THREE -> stringResource(R.string.canvas_crop_4_3)
                        AspectRatioPreset.SIXTEEN_NINE -> stringResource(R.string.canvas_crop_16_9)
                        AspectRatioPreset.NINE_SIXTEEN -> stringResource(R.string.canvas_crop_9_16)
                    }
                    ToggleButton(
                        checked = selectedPreset == preset,
                        onCheckedChange = {
                            haptics.tap()
                            applyPreset(preset)
                        },
                        modifier = Modifier.weight(1f),
                        shapes = filionConnectedShapes(index, presets.size),
                        colors = filionConnectedToggleColors(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(label, maxLines = 1, softWrap = false)
                    }
                }
            }

            // Background Option Connected Toggle Group
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                val bgOptions = listOf(
                    ExportBackgroundOption.ORIGINAL to stringResource(R.string.canvas_bg_preset_default),
                    ExportBackgroundOption.WHITE to stringResource(R.string.canvas_bg_preset_white),
                    ExportBackgroundOption.BLACK to stringResource(R.string.canvas_bg_preset_black),
                    ExportBackgroundOption.TRANSPARENT to stringResource(R.string.canvas_bg_transparent_export)
                )

                bgOptions.forEachIndexed { index, (option, label) ->
                    ToggleButton(
                        checked = selectedBgOption == option,
                        onCheckedChange = {
                            haptics.tap()
                            selectedBgOption = option
                        },
                        shapes = filionConnectedShapes(index, bgOptions.size),
                        colors = filionConnectedToggleColors(secondary = true),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(label, maxLines = 1, softWrap = false)
                    }
                }
            }

            // Preview & Interactive Crop Box
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = fullBitmap
                if (isRendering || bmp == null) {
                    LoadingIndicator(modifier = Modifier.size(48.dp))
                } else {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()
                        val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat()
                        val containerRatio = containerWidth / containerHeight

                        val displayWidth: Float
                        val displayHeight: Float
                        if (bmpRatio > containerRatio) {
                            displayWidth = containerWidth
                            displayHeight = containerWidth / bmpRatio
                        } else {
                            displayHeight = containerHeight
                            displayWidth = containerHeight * bmpRatio
                        }

                        val imageOffsetX = (containerWidth - displayWidth) / 2f
                        val imageOffsetY = (containerHeight - displayHeight) / 2f

                        // Image display (converted from px to dp so crop overlay aligns 1:1)
                        val displayWidthDp = with(density) { displayWidth.toDp() }
                        val displayHeightDp = with(density) { displayHeight.toDp() }
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.canvas_export_preview),
                            modifier = Modifier.size(displayWidthDp, displayHeightDp)
                        )

                        // Crop Mask & Borders Canvas with corner/edge resize handles and inside-box drag
                        val latestPreset by rememberUpdatedState(selectedPreset)
                        val minNorm = 0.10f
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(displayWidth, displayHeight, imageOffsetX, imageOffsetY, bmpRatio) {
                                    val cornerSlopPx = 28.dp.toPx()
                                    val edgeSlopPx = 20.dp.toPx()
                                    var activeTarget = CropDragTarget.NONE
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val pL = imageOffsetX + cropLeft * displayWidth
                                            val pT = imageOffsetY + cropTop * displayHeight
                                            val pR = imageOffsetX + cropRight * displayWidth
                                            val pB = imageOffsetY + cropBottom * displayHeight
                                            activeTarget = when {
                                                hypot(start.x - pL, start.y - pT) <= cornerSlopPx -> CropDragTarget.TOP_LEFT
                                                hypot(start.x - pR, start.y - pT) <= cornerSlopPx -> CropDragTarget.TOP_RIGHT
                                                hypot(start.x - pL, start.y - pB) <= cornerSlopPx -> CropDragTarget.BOTTOM_LEFT
                                                hypot(start.x - pR, start.y - pB) <= cornerSlopPx -> CropDragTarget.BOTTOM_RIGHT
                                                abs(start.x - pL) <= edgeSlopPx && start.y in pT..pB -> CropDragTarget.LEFT
                                                abs(start.x - pR) <= edgeSlopPx && start.y in pT..pB -> CropDragTarget.RIGHT
                                                abs(start.y - pT) <= edgeSlopPx && start.x in pL..pR -> CropDragTarget.TOP
                                                abs(start.y - pB) <= edgeSlopPx && start.x in pL..pR -> CropDragTarget.BOTTOM
                                                else -> CropDragTarget.MOVE
                                            }
                                        },
                                        onDragEnd = { activeTarget = CropDragTarget.NONE },
                                        onDragCancel = { activeTarget = CropDragTarget.NONE }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        val dx = dragAmount.x / displayWidth
                                        val dy = dragAmount.y / displayHeight
                                        val lockedRatio = latestPreset.ratio?.let { it / bmpRatio }

                                        when (activeTarget) {
                                            CropDragTarget.MOVE -> {
                                                val boxW = cropRight - cropLeft
                                                val boxH = cropBottom - cropTop
                                                val newLeft = (cropLeft + dx).coerceIn(0f, 1f - boxW)
                                                val newTop = (cropTop + dy).coerceIn(0f, 1f - boxH)
                                                cropLeft = newLeft
                                                cropRight = newLeft + boxW
                                                cropTop = newTop
                                                cropBottom = newTop + boxH
                                            }
                                            CropDragTarget.LEFT -> {
                                                val nl = (cropLeft + dx).coerceIn(0f, cropRight - minNorm)
                                                if (lockedRatio != null) {
                                                    val newW = cropRight - nl
                                                    val newH = newW / lockedRatio
                                                    val cy = (cropTop + cropBottom) / 2f
                                                    if (newH in minNorm..1f) {
                                                        cropLeft = nl
                                                        cropTop = (cy - newH / 2f).coerceIn(0f, 1f - newH)
                                                        cropBottom = cropTop + newH
                                                    }
                                                } else {
                                                    cropLeft = nl
                                                }
                                            }
                                            CropDragTarget.RIGHT -> {
                                                val nr = (cropRight + dx).coerceIn(cropLeft + minNorm, 1f)
                                                if (lockedRatio != null) {
                                                    val newW = nr - cropLeft
                                                    val newH = newW / lockedRatio
                                                    val cy = (cropTop + cropBottom) / 2f
                                                    if (newH in minNorm..1f) {
                                                        cropRight = nr
                                                        cropTop = (cy - newH / 2f).coerceIn(0f, 1f - newH)
                                                        cropBottom = cropTop + newH
                                                    }
                                                } else {
                                                    cropRight = nr
                                                }
                                            }
                                            CropDragTarget.TOP -> {
                                                val nt = (cropTop + dy).coerceIn(0f, cropBottom - minNorm)
                                                if (lockedRatio != null) {
                                                    val newH = cropBottom - nt
                                                    val newW = newH * lockedRatio
                                                    val cx = (cropLeft + cropRight) / 2f
                                                    if (newW in minNorm..1f) {
                                                        cropTop = nt
                                                        cropLeft = (cx - newW / 2f).coerceIn(0f, 1f - newW)
                                                        cropRight = cropLeft + newW
                                                    }
                                                } else {
                                                    cropTop = nt
                                                }
                                            }
                                            CropDragTarget.BOTTOM -> {
                                                val nb = (cropBottom + dy).coerceIn(cropTop + minNorm, 1f)
                                                if (lockedRatio != null) {
                                                    val newH = nb - cropTop
                                                    val newW = newH * lockedRatio
                                                    val cx = (cropLeft + cropRight) / 2f
                                                    if (newW in minNorm..1f) {
                                                        cropBottom = nb
                                                        cropLeft = (cx - newW / 2f).coerceIn(0f, 1f - newW)
                                                        cropRight = cropLeft + newW
                                                    }
                                                } else {
                                                    cropBottom = nb
                                                }
                                            }
                                            CropDragTarget.TOP_LEFT -> {
                                                val nl = (cropLeft + dx).coerceIn(0f, cropRight - minNorm)
                                                if (lockedRatio != null) {
                                                    val newW = cropRight - nl
                                                    val newH = newW / lockedRatio
                                                    val nt = cropBottom - newH
                                                    if (nt >= 0f && newH >= minNorm) {
                                                        cropLeft = nl
                                                        cropTop = nt
                                                    }
                                                } else {
                                                    cropLeft = nl
                                                    cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minNorm)
                                                }
                                            }
                                            CropDragTarget.TOP_RIGHT -> {
                                                val nr = (cropRight + dx).coerceIn(cropLeft + minNorm, 1f)
                                                if (lockedRatio != null) {
                                                    val newW = nr - cropLeft
                                                    val newH = newW / lockedRatio
                                                    val nt = cropBottom - newH
                                                    if (nt >= 0f && newH >= minNorm) {
                                                        cropRight = nr
                                                        cropTop = nt
                                                    }
                                                } else {
                                                    cropRight = nr
                                                    cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minNorm)
                                                }
                                            }
                                            CropDragTarget.BOTTOM_LEFT -> {
                                                val nl = (cropLeft + dx).coerceIn(0f, cropRight - minNorm)
                                                if (lockedRatio != null) {
                                                    val newW = cropRight - nl
                                                    val newH = newW / lockedRatio
                                                    val nb = cropTop + newH
                                                    if (nb <= 1f && newH >= minNorm) {
                                                        cropLeft = nl
                                                        cropBottom = nb
                                                    }
                                                } else {
                                                    cropLeft = nl
                                                    cropBottom = (cropBottom + dy).coerceIn(cropTop + minNorm, 1f)
                                                }
                                            }
                                            CropDragTarget.BOTTOM_RIGHT -> {
                                                val nr = (cropRight + dx).coerceIn(cropLeft + minNorm, 1f)
                                                if (lockedRatio != null) {
                                                    val newW = nr - cropLeft
                                                    val newH = newW / lockedRatio
                                                    val nb = cropTop + newH
                                                    if (nb <= 1f && newH >= minNorm) {
                                                        cropRight = nr
                                                        cropBottom = nb
                                                    }
                                                } else {
                                                    cropRight = nr
                                                    cropBottom = (cropBottom + dy).coerceIn(cropTop + minNorm, 1f)
                                                }
                                            }
                                            CropDragTarget.NONE -> Unit
                                        }
                                    }
                                }
                        ) {
                            val pixelLeft = imageOffsetX + cropLeft * displayWidth
                            val pixelTop = imageOffsetY + cropTop * displayHeight
                            val pixelRight = imageOffsetX + cropRight * displayWidth
                            val pixelBottom = imageOffsetY + cropBottom * displayHeight
                            val cropWidth = pixelRight - pixelLeft
                            val cropHeight = pixelBottom - pixelTop

                            // Dim outside crop rect
                            val maskColor = Color.Black.copy(alpha = 0.55f)

                            // Top mask
                            drawRect(
                                color = maskColor,
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, pixelTop)
                            )
                            // Bottom mask
                            drawRect(
                                color = maskColor,
                                topLeft = Offset(0f, pixelBottom),
                                size = Size(size.width, size.height - pixelBottom)
                            )
                            // Left mask
                            drawRect(
                                color = maskColor,
                                topLeft = Offset(0f, pixelTop),
                                size = Size(pixelLeft, cropHeight)
                            )
                            // Right mask
                            drawRect(
                                color = maskColor,
                                topLeft = Offset(pixelRight, pixelTop),
                                size = Size(size.width - pixelRight, cropHeight)
                            )

                            // Crop frame border
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(pixelLeft, pixelTop),
                                size = Size(cropWidth, cropHeight),
                                style = Stroke(width = 2.5f)
                            )

                            // Corner guides
                            val cornerLen = 20f
                            val cornerWidth = 4f
                            // Top-left
                            drawLine(Color.White, Offset(pixelLeft, pixelTop), Offset(pixelLeft + cornerLen, pixelTop), cornerWidth)
                            drawLine(Color.White, Offset(pixelLeft, pixelTop), Offset(pixelLeft, pixelTop + cornerLen), cornerWidth)
                            // Top-right
                            drawLine(Color.White, Offset(pixelRight, pixelTop), Offset(pixelRight - cornerLen, pixelTop), cornerWidth)
                            drawLine(Color.White, Offset(pixelRight, pixelTop), Offset(pixelRight, pixelTop + cornerLen), cornerWidth)
                            // Bottom-left
                            drawLine(Color.White, Offset(pixelLeft, pixelBottom), Offset(pixelLeft + cornerLen, pixelBottom), cornerWidth)
                            drawLine(Color.White, Offset(pixelLeft, pixelBottom), Offset(pixelLeft, pixelBottom - cornerLen), cornerWidth)
                            // Bottom-right
                            drawLine(Color.White, Offset(pixelRight, pixelBottom), Offset(pixelRight - cornerLen, pixelBottom), cornerWidth)
                            drawLine(Color.White, Offset(pixelRight, pixelBottom), Offset(pixelRight, pixelBottom - cornerLen), cornerWidth)
                        }
                    }
                }
            }

            // Bottom Actions: Connected Save PNG + Save PDF group beside primary Share
            val actionsEnabled = !isRendering && !isExporting && fullBitmap != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(2f),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        enabled = actionsEnabled,
                        onClick = {
                            haptics.tap()
                            val bmp = fullBitmap ?: return@FilledTonalButton
                            if (bmp.isRecycled) return@FilledTonalButton
                            scope.launch {
                                isExporting = true
                                try {
                                    val cropped = buildCroppedBitmap(bmp)
                                    val result = try {
                                        CanvasExportHelper.saveToGallery(context, cropped)
                                    } finally {
                                        if (cropped !== bmp) cropped.recycle()
                                    }
                                    if (result.isSuccess) {
                                        context.showFilionToast(resources.getString(R.string.canvas_save_success))
                                        onDismiss()
                                    } else {
                                        context.showFilionToast(resources.getString(R.string.canvas_save_failed, result.exceptionOrNull()?.message ?: ""))
                                    }
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        shapes = ButtonDefaults.shapes(shape = filionConnectedGroupItemShape(0, 2)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.save), maxLines = 1)
                    }

                    FilledTonalButton(
                        enabled = actionsEnabled,
                        onClick = {
                            haptics.tap()
                            val ts = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
                            pdfExportLauncher.launch("Filion_Sketch_$ts.pdf")
                        },
                        shapes = ButtonDefaults.shapes(shape = filionConnectedGroupItemShape(1, 2)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.canvas_save_pdf), maxLines = 1)
                    }
                }

                Button(
                    enabled = actionsEnabled,
                    onClick = {
                        haptics.tap()
                        val bmp = fullBitmap ?: return@Button
                        if (bmp.isRecycled) return@Button
                        scope.launch {
                            isExporting = true
                            try {
                                val cropped = buildCroppedBitmap(bmp)
                                val result = try {
                                    CanvasExportHelper.shareBitmap(context, cropped)
                                } finally {
                                    if (cropped !== bmp) cropped.recycle()
                                }
                                if (result.isSuccess) {
                                    onDismiss()
                                } else {
                                    context.showFilionToast(resources.getString(R.string.canvas_save_failed, result.exceptionOrNull()?.message ?: ""))
                                }
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.canvas_share), maxLines = 1)
                }
            }
        }
    }
}
