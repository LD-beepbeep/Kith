package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream

enum class PhotoFilterPreset(val key: String, val label: String) {
    ORIGINAL("ORIGINAL", "Original"),
    WARM("WARM", "Warm"),
    FILM("FILM", "Film"),
    NOIR("NOIR", "Noir"),
    FADE("FADE", "Fade"),
    VIVID("VIVID", "Vivid");

    companion object {
        fun fromKey(key: String?): PhotoFilterPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ORIGINAL
    }
}

data class PhotoEditParams(
    val preset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val brightness: Float = 0f, // -0.35 .. +0.35
    val contrast: Float = 1f,   // 0.7 .. 1.4
    val warmth: Float = 0f,     // -0.25 .. +0.25
    val rotationDeg: Int = 0    // 0, 90, 180, 270
) {
    val isEdited: Boolean
        get() = preset != PhotoFilterPreset.ORIGINAL ||
            brightness != 0f ||
            contrast != 1f ||
            warmth != 0f ||
            rotationDeg % 360 != 0
}

private fun buildPresetMatrixValues(preset: PhotoFilterPreset): FloatArray {
    return when (preset) {
        PhotoFilterPreset.ORIGINAL -> floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilterPreset.WARM -> floatArrayOf(
            1.10f, 0f, 0f, 0f, 10f,
            0f, 1.02f, 0f, 0f, 4f,
            0f, 0f, 0.88f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilterPreset.FILM -> floatArrayOf(
            1.04f, 0.04f, 0f, 0f, 6f,
            0.02f, 0.98f, 0.02f, 0f, 6f,
            0f, 0.03f, 0.90f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilterPreset.NOIR -> floatArrayOf(
            0.33f, 0.59f, 0.11f, 0f, -6f,
            0.33f, 0.59f, 0.11f, 0f, -6f,
            0.33f, 0.59f, 0.11f, 0f, -6f,
            0f, 0f, 0f, 1.0f, 0f
        )
        PhotoFilterPreset.FADE -> floatArrayOf(
            0.88f, 0f, 0f, 0f, 18f,
            0f, 0.88f, 0f, 0f, 18f,
            0f, 0f, 0.88f, 0f, 22f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilterPreset.VIVID -> floatArrayOf(
            1.18f, -0.05f, -0.05f, 0f, 2f,
            -0.05f, 1.18f, -0.05f, 0f, 2f,
            -0.05f, -0.05f, 1.18f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f
        )
    }
}

private fun combinedAndroidColorMatrix(edits: PhotoEditParams): AndroidColorMatrix {
    val result = AndroidColorMatrix(buildPresetMatrixValues(edits.preset))

    // Contrast & brightness
    val c = edits.contrast
    val b = edits.brightness * 255f
    val translate = (-0.5f * c + 0.5f) * 255f + b
    val bcMatrix = AndroidColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    result.postConcat(bcMatrix)

    // Warmth shift
    val w = edits.warmth * 35f
    if (w != 0f) {
        val warmthMatrix = AndroidColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, w,
                0f, 1f, 0f, 0f, w * 0.25f,
                0f, 0f, 1f, 0f, -w,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(warmthMatrix)
    }
    return result
}

fun bakePhotoEditsToBase64(base64: String, edits: PhotoEditParams): String {
    if (!edits.isEdited) return base64
    return try {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return base64

        val filtered = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(filtered)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(combinedAndroidColorMatrix(edits))
        }
        canvas.drawBitmap(src, 0f, 0f, paint)

        val finalBmp = if (edits.rotationDeg % 360 != 0) {
            val matrix = Matrix().apply { postRotate(edits.rotationDeg.toFloat()) }
            Bitmap.createBitmap(filtered, 0, 0, filtered.width, filtered.height, matrix, true)
                .also { if (it !== filtered) filtered.recycle() }
        } else {
            filtered
        }
        if (src !== finalBmp) src.recycle()

        val out = ByteArrayOutputStream()
        finalBmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
        finalBmp.recycle()
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (_: Throwable) {
        base64
    }
}

@Composable
fun PhotoFilterEditor(
    base64: String,
    edits: PhotoEditParams,
    onEditsChange: (PhotoEditParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdjustments by remember { mutableStateOf(false) }
    val previewBitmap = remember(base64) {
        try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
    val composeFilter = remember(edits.preset, edits.brightness, edits.contrast, edits.warmth) {
        ColorFilter.colorMatrix(ColorMatrix(combinedAndroidColorMatrix(edits).array))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "Edited photo preview",
                    contentScale = ContentScale.Crop,
                    colorFilter = composeFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .graphicsLayer { rotationZ = edits.rotationDeg.toFloat() }
                )
            } else {
                Base64Photo(
                    base64 = base64,
                    contentDescription = "Post preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            }
        }

        // Preset strip + quick rotate / tune controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(PhotoFilterPreset.entries, key = { it.key }) { preset ->
                    KithTonalPill(
                        text = preset.label,
                        selected = edits.preset == preset,
                        onClick = { onEditsChange(edits.copy(preset = preset)) }
                    )
                }
            }
            IconButton(
                onClick = { onEditsChange(edits.copy(rotationDeg = (edits.rotationDeg + 90) % 360)) }
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.RotateRight,
                    contentDescription = "Rotate photo 90 degrees",
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = { showAdjustments = !showAdjustments }) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = "Adjust brightness, contrast and warmth",
                    tint = if (showAdjustments) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (showAdjustments) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick adjustments",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (edits.isEdited) {
                            TextButton(onClick = { onEditsChange(PhotoEditParams()) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(" Reset", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Text("Brightness", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = edits.brightness,
                        onValueChange = { onEditsChange(edits.copy(brightness = it)) },
                        valueRange = -0.35f..0.35f
                    )

                    Text("Contrast", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = edits.contrast,
                        onValueChange = { onEditsChange(edits.copy(contrast = it)) },
                        valueRange = 0.7f..1.4f
                    )

                    Text("Warmth", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = edits.warmth,
                        onValueChange = { onEditsChange(edits.copy(warmth = it)) },
                        valueRange = -0.25f..0.25f
                    )
                }
            }
        }
    }
}
