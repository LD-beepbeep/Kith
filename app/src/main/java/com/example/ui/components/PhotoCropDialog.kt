package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    SQUARE("1:1", 1f),
    PORTRAIT("4:5", 4f / 5f),
    LANDSCAPE("4:3", 4f / 3f),
    WIDE("16:9", 16f / 9f)
}

data class CroppedPhotoResult(
    val cacheUri: Uri,
    val jpegBase64: String,
    val width: Int,
    val height: Int
)

/**
 * Full-screen interactive image cropper with pinch-to-zoom, pan, 90-degree rotation,
 * reset, and aspect-ratio presets (or locked circular mask for avatars).
 */
@Composable
fun PhotoCropDialog(
    sourceUri: Uri,
    title: String = "Crop photo",
    isCircularMask: Boolean = false,
    allowAspectChange: Boolean = !isCircularMask,
    initialAspect: CropAspectPreset = if (isCircularMask) CropAspectPreset.SQUARE else CropAspectPreset.LANDSCAPE,
    availableAspects: List<CropAspectPreset> = CropAspectPreset.entries,
    maxOutputDim: Int = if (isCircularMask) 512 else 1080,
    jpegQuality: Int = 84,
    onDismiss: () -> Unit,
    onCropped: (CroppedPhotoResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var baseBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(sourceUri) { mutableStateOf<String?>(null) }
    var rotationDegrees by remember(sourceUri) { mutableIntStateOf(0) }
    var selectedAspect by remember(sourceUri, initialAspect) { mutableStateOf(initialAspect) }
    var zoom by remember(sourceUri) { mutableFloatStateOf(1f) }
    var panOffset by remember(sourceUri) { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(sourceUri) {
        withContext(Dispatchers.IO) {
            runCatching { decodeScaledBitmap(context, sourceUri, 1600) }
                .onSuccess { bmp ->
                    if (bmp != null) baseBitmap = bmp
                    else loadError = "Could not load photo"
                }
                .onFailure { loadError = it.localizedMessage ?: "Could not load photo" }
        }
    }

    val rotatedBitmap = remember(baseBitmap, rotationDegrees) {
        val src = baseBitmap ?: return@remember null
        val norm = ((rotationDegrees % 360) + 360) % 360
        if (norm == 0) src
        else {
            val matrix = Matrix().apply { postRotate(norm.toFloat()) }
            runCatching { Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true) }.getOrDefault(src)
        }
    }

    val imageBitmap = remember(rotatedBitmap) { rotatedBitmap?.asImageBitmap() }

    fun computeCropRect(viewW: Float, viewH: Float, aspectRatio: Float): Rect {
        val marginX = viewW * 0.08f
        val marginY = viewH * 0.08f
        val maxW = (viewW - marginX * 2f).coerceAtLeast(1f)
        val maxH = (viewH - marginY * 2f).coerceAtLeast(1f)
        var cropW = maxW
        var cropH = cropW / aspectRatio
        if (cropH > maxH) {
            cropH = maxH
            cropW = cropH * aspectRatio
        }
        val left = (viewW - cropW) / 2f
        val top = (viewH - cropH) / 2f
        return Rect(left, top, left + cropW, top + cropH)
    }

    fun clampPan(rawPan: Offset, bmpW: Int, bmpH: Int, cropRect: Rect, currentZoom: Float): Offset {
        val baseScale = max(cropRect.width / bmpW.toFloat(), cropRect.height / bmpH.toFloat())
        val drawW = bmpW * baseScale * currentZoom
        val drawH = bmpH * baseScale * currentZoom
        val maxDx = ((drawW - cropRect.width) / 2f).coerceAtLeast(0f)
        val maxDy = ((drawH - cropRect.height) / 2f).coerceAtLeast(0f)
        return Offset(rawPan.x.coerceIn(-maxDx, maxDx), rawPan.y.coerceIn(-maxDy, maxDy))
    }

    val aspectRatio = selectedAspect.ratio ?: 1f

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0E0E10)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (!isSaving) onDismiss() },
                        modifier = Modifier.testTag("crop_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cancel crop",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.Crop,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            rotationDegrees = (rotationDegrees + 90) % 360
                            zoom = 1f
                            panOffset = Offset.Zero
                        },
                        enabled = !isSaving && rotatedBitmap != null,
                        modifier = Modifier.testTag("crop_rotate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RotateRight,
                            contentDescription = "Rotate 90 degrees",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            zoom = 1f
                            panOffset = Offset.Zero
                            rotationDegrees = 0
                        },
                        enabled = !isSaving && rotatedBitmap != null,
                        modifier = Modifier.testTag("crop_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reset crop",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Crop canvas area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(rotatedBitmap, selectedAspect) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val bmp = rotatedBitmap ?: return@detectTransformGestures
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                if (w <= 0f || h <= 0f) return@detectTransformGestures
                                val cropRect = computeCropRect(w, h, aspectRatio)
                                val newZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                val clamped = clampPan(panOffset + pan, bmp.width, bmp.height, cropRect, newZoom)
                                zoom = newZoom
                                panOffset = clamped
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = rotatedBitmap
                    val imgBmp = imageBitmap
                    if (loadError != null) {
                        Text(
                            text = loadError.orEmpty(),
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else if (bmp == null || imgBmp == null) {
                        CircularProgressIndicator(color = Color.White)
                    } else {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cropRect = computeCropRect(size.width, size.height, aspectRatio)
                            val baseScale = max(
                                cropRect.width / bmp.width.toFloat(),
                                cropRect.height / bmp.height.toFloat()
                            )
                            val drawW = bmp.width * baseScale * zoom
                            val drawH = bmp.height * baseScale * zoom
                            val clamped = clampPan(panOffset, bmp.width, bmp.height, cropRect, zoom)
                            val drawLeft = cropRect.center.x - drawW / 2f + clamped.x
                            val drawTop = cropRect.center.y - drawH / 2f + clamped.y

                            drawImage(
                                image = imgBmp,
                                dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                            )

                            // Scrim outside crop window
                            val scrimPath = Path().apply {
                                fillType = PathFillType.EvenOdd
                                addRect(Rect(Offset.Zero, size))
                                if (isCircularMask) {
                                    addOval(cropRect)
                                } else {
                                    addRect(cropRect)
                                }
                            }
                            drawPath(scrimPath, color = Color.Black.copy(alpha = 0.62f))

                            // Border & subtle rule-of-thirds grid
                            if (isCircularMask) {
                                drawOval(
                                    color = Color.White.copy(alpha = 0.92f),
                                    topLeft = cropRect.topLeft,
                                    size = cropRect.size,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            } else {
                                drawRect(
                                    color = Color.White.copy(alpha = 0.92f),
                                    topLeft = cropRect.topLeft,
                                    size = cropRect.size,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                val thirdW = cropRect.width / 3f
                                val thirdH = cropRect.height / 3f
                                val gridColor = Color.White.copy(alpha = 0.28f)
                                drawLine(
                                    gridColor,
                                    Offset(cropRect.left + thirdW, cropRect.top),
                                    Offset(cropRect.left + thirdW, cropRect.bottom),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    gridColor,
                                    Offset(cropRect.left + thirdW * 2, cropRect.top),
                                    Offset(cropRect.left + thirdW * 2, cropRect.bottom),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    gridColor,
                                    Offset(cropRect.left, cropRect.top + thirdH),
                                    Offset(cropRect.right, cropRect.top + thirdH),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    gridColor,
                                    Offset(cropRect.left, cropRect.top + thirdH * 2),
                                    Offset(cropRect.right, cropRect.top + thirdH * 2),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                    }
                }

                // Bottom controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF16161A))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pinch to zoom and drag to frame",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    if (allowAspectChange && availableAspects.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableAspects) { preset ->
                                FilterChip(
                                    selected = selectedAspect == preset,
                                    onClick = {
                                        selectedAspect = preset
                                        panOffset = Offset.Zero
                                        zoom = 1f
                                    },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = !isSaving) { onDismiss() }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Cancel", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Button(
                            onClick = {
                                val bmp = rotatedBitmap ?: return@Button
                                if (canvasSize.width <= 0 || canvasSize.height <= 0 || isSaving) return@Button
                                isSaving = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        performCropAndExport(
                                            context = context,
                                            bitmap = bmp,
                                            viewWidth = canvasSize.width.toFloat(),
                                            viewHeight = canvasSize.height.toFloat(),
                                            cropRect = computeCropRect(canvasSize.width.toFloat(), canvasSize.height.toFloat(), aspectRatio),
                                            zoom = zoom,
                                            panOffset = panOffset,
                                            maxOutputDim = maxOutputDim,
                                            jpegQuality = jpegQuality
                                        )
                                    }
                                    isSaving = false
                                    if (result != null) {
                                        onCropped(result)
                                    } else {
                                        loadError = "Could not crop photo"
                                    }
                                }
                            },
                            enabled = !isSaving && rotatedBitmap != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("crop_apply_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Use crop")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun performCropAndExport(
    context: Context,
    bitmap: Bitmap,
    viewWidth: Float,
    viewHeight: Float,
    cropRect: Rect,
    zoom: Float,
    panOffset: Offset,
    maxOutputDim: Int,
    jpegQuality: Int
): CroppedPhotoResult? {
    if (viewWidth <= 0f || viewHeight <= 0f || bitmap.width <= 0 || bitmap.height <= 0) return null
    val baseScale = max(cropRect.width / bitmap.width.toFloat(), cropRect.height / bitmap.height.toFloat())
    val totalScale = baseScale * zoom
    val drawW = bitmap.width * totalScale
    val drawH = bitmap.height * totalScale
    val maxDx = ((drawW - cropRect.width) / 2f).coerceAtLeast(0f)
    val maxDy = ((drawH - cropRect.height) / 2f).coerceAtLeast(0f)
    val clampedX = panOffset.x.coerceIn(-maxDx, maxDx)
    val clampedY = panOffset.y.coerceIn(-maxDy, maxDy)
    val drawLeft = cropRect.center.x - drawW / 2f + clampedX
    val drawTop = cropRect.center.y - drawH / 2f + clampedY

    val srcLeft = ((cropRect.left - drawLeft) / totalScale).roundToInt().coerceIn(0, bitmap.width - 1)
    val srcTop = ((cropRect.top - drawTop) / totalScale).roundToInt().coerceIn(0, bitmap.height - 1)
    val srcWidth = (cropRect.width / totalScale).roundToInt().coerceIn(1, bitmap.width - srcLeft)
    val srcHeight = (cropRect.height / totalScale).roundToInt().coerceIn(1, bitmap.height - srcTop)

    val cropped = Bitmap.createBitmap(bitmap, srcLeft, srcTop, srcWidth, srcHeight)
    val largest = max(cropped.width, cropped.height)
    val finalBitmap = if (largest > maxOutputDim) {
        val ratio = maxOutputDim.toFloat() / largest.toFloat()
        val targetW = (cropped.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (cropped.height * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
    } else cropped

    val cacheDir = File(context.cacheDir, "cropped_photos").apply { mkdirs() }
    val outFile = File(cacheDir, "crop_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { fos ->
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(55, 95), fos)
    }

    // Encode a compact base64 preview suitable for Firestore avatars/covers if caller needs it directly
    val b64Quality = if (maxOutputDim <= 512) 78 else 68
    var b64Bytes = ByteArrayOutputStream().use { out ->
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, b64Quality, out)
        out.toByteArray()
    }
    if (b64Bytes.size > 165_000) {
        val thumbScale = min(1f, 520f / max(finalBitmap.width, finalBitmap.height).toFloat())
        val thumb = if (thumbScale < 1f) {
            Bitmap.createScaledBitmap(
                finalBitmap,
                (finalBitmap.width * thumbScale).roundToInt().coerceAtLeast(1),
                (finalBitmap.height * thumbScale).roundToInt().coerceAtLeast(1),
                true
            )
        } else finalBitmap
        b64Bytes = ByteArrayOutputStream().use { out ->
            thumb.compress(Bitmap.CompressFormat.JPEG, 64, out)
            out.toByteArray()
        }
    }
    val b64 = Base64.encodeToString(b64Bytes, Base64.NO_WRAP)

    return CroppedPhotoResult(
        cacheUri = Uri.fromFile(outFile),
        jpegBase64 = b64,
        width = finalBitmap.width,
        height = finalBitmap.height
    )
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    val tempFile = copyUriToTempFile(context, uri)
    try {
        val file = tempFile ?: return null
        if (!file.exists() || file.length() <= 0L) return null

        // Primary path on Android 9+: ImageDecoder handles HEIC/HEIF/AVIF/WebP, 10-bit HDR,
        // and EXIF orientation automatically in a single pass.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = android.graphics.ImageDecoder.createSource(file)
                android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val srcW = info.size.width.coerceAtLeast(1)
                    val srcH = info.size.height.coerceAtLeast(1)
                    val longest = max(srcW, srcH)
                    if (longest > maxDim) {
                        val scale = maxDim.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (srcW * scale).roundToInt().coerceAtLeast(1),
                            (srcH * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        // Fallback path: BitmapFactory decode from local file with OOM retry + EXIF rotation
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDim * 2) {
            sample *= 2
        }

        var decoded: Bitmap? = null
        var attempt = 0
        while (decoded == null && attempt < 4) {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = if (attempt == 0) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            decoded = try {
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } catch (_: OutOfMemoryError) {
                null
            }
            sample *= 2
            attempt++
        }
        val safeBitmap = decoded ?: return null

        val exifRotation = runCatching {
            when (ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        val rotated = if (exifRotation == 0f) {
            safeBitmap
        } else {
            val matrix = Matrix().apply { postRotate(exifRotation) }
            runCatching {
                Bitmap.createBitmap(safeBitmap, 0, 0, safeBitmap.width, safeBitmap.height, matrix, true)
            }.getOrDefault(safeBitmap)
        }

        val longest = max(rotated.width, rotated.height)
        return if (longest > maxDim) {
            val scale = maxDim.toFloat() / longest.toFloat()
            Bitmap.createScaledBitmap(
                rotated,
                (rotated.width * scale).roundToInt().coerceAtLeast(1),
                (rotated.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            rotated
        }
    } finally {
        runCatching { tempFile?.delete() }
    }
}

private fun copyUriToTempFile(context: Context, uri: Uri): File? {
    val dir = File(context.cacheDir, "crop_src").apply { mkdirs() }
    val outFile = File(dir, "src_${System.nanoTime()}.img")
    val copied = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
            true
        } ?: false
    }.getOrDefault(false)
    if (copied && outFile.exists() && outFile.length() > 0L) return outFile

    val fdCopied = runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            java.io.FileInputStream(pfd.fileDescriptor).use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            true
        } ?: false
    }.getOrDefault(false)
    if (fdCopied && outFile.exists() && outFile.length() > 0L) return outFile

    // Direct file path fallback for Uri.fromFile(...) sources
    if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
        val src = File(uri.path!!)
        if (src.exists() && src.length() > 0L) {
            return runCatching {
                src.copyTo(outFile, overwrite = true)
                outFile
            }.getOrNull()
        }
    }

    runCatching { outFile.delete() }
    return null
}
