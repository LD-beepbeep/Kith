package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CompressionPreset(
    val label: String,
    val maxPhotoDimension: Int,
    val maxPhotoBytes: Int,
    val maxVideoDimension: Int,
    val videoBitrateBps: Int,
    val maxVideoDurationMs: Long
) {
    COMPACT(
        label = "Compact 480p",
        maxPhotoDimension = 720,
        maxPhotoBytes = 110_000,
        maxVideoDimension = 480,
        videoBitrateBps = 650_000,
        maxVideoDurationMs = 30_000L
    ),
    BALANCED(
        label = "Balanced 720p",
        maxPhotoDimension = 960,
        maxPhotoBytes = 185_000,
        maxVideoDimension = 720,
        videoBitrateBps = 1_150_000,
        maxVideoDurationMs = 30_000L
    )
}

data class CompressedMediaResult(
    val previewBase64: String,
    val originalBytes: Long,
    val compressedBytes: Long,
    val resolutionLabel: String,
    val durationMs: Long = 0L,
    val localVideoPath: String? = null,
    val presetLabel: String = CompressionPreset.BALANCED.label,
    val transcoded: Boolean = false
) {
    val savingsPercent: Int
        get() = MediaCompressor.computeSavingsPercent(originalBytes, compressedBytes)
}

object MediaCompressor {
    private const val MAX_POSTER_DIMENSION = 640

    suspend fun compressPhoto(
        context: Context,
        uri: Uri,
        preset: CompressionPreset = CompressionPreset.BALANCED
    ): CompressedMediaResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val originalBytes = queryFileSize(context, uri)

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOptions)
        }

        val rawW = max(1, boundsOptions.outWidth)
        val rawH = max(1, boundsOptions.outHeight)
        val sampleSize = calculateInSampleSize(rawW, rawH, preset.maxPhotoDimension)

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val sampled = resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOptions)
        } ?: error("Could not decode selected photo.")

        val rotated = applyExifOrientation(context, uri, sampled)
        val scaled = scaleDownBitmap(rotated, preset.maxPhotoDimension)
        if (rotated !== sampled) sampled.recycle()
        if (scaled !== rotated) rotated.recycle()

        val jpegBytes = compressBitmapToBudget(scaled, preset.maxPhotoBytes)
        val resolutionLabel = if (rawW != scaled.width || rawH != scaled.height) {
            "${rawW}x${rawH} → ${scaled.width}x${scaled.height}"
        } else {
            "${scaled.width}x${scaled.height}"
        }
        scaled.recycle()

        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        CompressedMediaResult(
            previewBase64 = b64,
            originalBytes = if (originalBytes > 0L) originalBytes else jpegBytes.size.toLong(),
            compressedBytes = jpegBytes.size.toLong(),
            resolutionLabel = resolutionLabel,
            presetLabel = preset.label,
            transcoded = true
        )
    }

    suspend fun compressAndResizeVideo(
        context: Context,
        uri: Uri,
        preset: CompressionPreset = CompressionPreset.BALANCED
    ): CompressedMediaResult = withContext(Dispatchers.IO) {
        val originalBytes = queryFileSize(context, uri)
        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var rawWidth = 720
        var rawHeight = 1280
        var rotation = 0
        var posterBytes = ByteArray(0)

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 720
            rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1280
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            val rawFrame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (rawFrame != null) {
                val poster = scaleDownBitmap(rawFrame, MAX_POSTER_DIMENSION)
                if (poster !== rawFrame) rawFrame.recycle()
                posterBytes = compressBitmapToBudget(poster, 120_000)
                poster.recycle()
            }
        } finally {
            retriever.release()
        }

        val (targetW, targetH) = computeTargetVideoDimensions(
            srcWidth = rawWidth,
            srcHeight = rawHeight,
            rotationDegrees = rotation,
            maxDimension = preset.maxVideoDimension
        )

        val orientedSrcW = if (rotation % 180 != 0) rawHeight else rawWidth
        val orientedSrcH = if (rotation % 180 != 0) rawWidth else rawHeight
        val videoDir = File(context.filesDir, "kith_videos").apply { mkdirs() }
        val outFile = File(videoDir, "kith_${System.currentTimeMillis()}.mp4")

        val maxDim = max(orientedSrcW, orientedSrcH)
        val withinDuration = durationMs in 1L..preset.maxVideoDurationMs
        val underSizeBudget = originalBytes in 1L..6_000_000L
        val alreadyOptimized = maxDim <= preset.maxVideoDimension + 64 && withinDuration && underSizeBudget

        var transcoded = false
        val remuxed = when {
            alreadyOptimized -> {
                copyFallbackVideo(context, uri, outFile)
                outFile.exists() && outFile.length() > 0L
            }
            underSizeBudget -> {
                remuxTrimmedMp4(
                    context = context,
                    sourceUri = uri,
                    outputFile = outFile,
                    maxDurationMs = preset.maxVideoDurationMs
                )
            }
            else -> false
        }

        if (!remuxed) {
            transcoded = VideoTranscoder.transcodeAndResize(
                context = context,
                sourceUri = uri,
                outputFile = outFile,
                targetWidth = targetW,
                targetHeight = targetH,
                targetBitrateBps = preset.videoBitrateBps,
                maxDurationMs = preset.maxVideoDurationMs
            )
        }

        val finalRemuxed = if (!remuxed && !transcoded) {
            remuxTrimmedMp4(
                context = context,
                sourceUri = uri,
                outputFile = outFile,
                maxDurationMs = preset.maxVideoDurationMs
            )
        } else remuxed

        val compressedVideoBytes = if ((transcoded || finalRemuxed) && outFile.exists() && outFile.length() > 0L) {
            outFile.length()
        } else {
            copyFallbackVideo(context, uri, outFile)
            outFile.length()
        }

        val resLabel = when {
            transcoded && (targetW < orientedSrcW || targetH < orientedSrcH) ->
                "${orientedSrcW}x${orientedSrcH} → ${targetW}x${targetH}"
            transcoded -> "${targetW}x${targetH}"
            else -> "${orientedSrcW}x${orientedSrcH}"
        }

        val effectiveDuration = if (durationMs > 0L) min(durationMs, preset.maxVideoDurationMs) else 0L
        val b64 = Base64.encodeToString(posterBytes, Base64.NO_WRAP)
        CompressedMediaResult(
            previewBase64 = b64,
            originalBytes = if (originalBytes > 0L) originalBytes else compressedVideoBytes,
            compressedBytes = compressedVideoBytes,
            resolutionLabel = resLabel,
            durationMs = effectiveDuration,
            localVideoPath = outFile.absolutePath,
            presetLabel = preset.label,
            transcoded = transcoded
        )
    }

    fun computeTargetVideoDimensions(
        srcWidth: Int,
        srcHeight: Int,
        rotationDegrees: Int = 0,
        maxDimension: Int = 720
    ): Pair<Int, Int> {
        val safeW = max(16, srcWidth)
        val safeH = max(16, srcHeight)
        val orientedW = if (rotationDegrees % 180 != 0) safeH else safeW
        val orientedH = if (rotationDegrees % 180 != 0) safeW else safeH

        val longest = max(orientedW, orientedH)
        val scaleFactor = min(1f, maxDimension.toFloat() / longest.toFloat())

        // Align to 16px macroblock boundaries required by hardware H.264 encoders
        val targetW = (((orientedW * scaleFactor) / 16f).roundToInt() * 16).coerceAtLeast(160)
        val targetH = (((orientedH * scaleFactor) / 16f).roundToInt() * 16).coerceAtLeast(160)
        return targetW to targetH
    }

    fun computeSavingsPercent(originalBytes: Long, compressedBytes: Long): Int {
        if (originalBytes <= 0L || compressedBytes >= originalBytes) return 0
        return (((originalBytes - compressedBytes).toDouble() / originalBytes.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 99)
    }

    fun calculateInSampleSize(width: Int, height: Int, reqMax: Int): Int {
        var inSampleSize = 1
        while (max(width / inSampleSize, height / inSampleSize) > reqMax * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun remuxTrimmedMp4(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        maxDurationMs: Long
    ): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(context, sourceUri, null)
            val trackCount = extractor.trackCount
            if (trackCount == 0) return false

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackIndexMap = mutableMapOf<Int, Int>()
            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime == MediaFormat.MIMETYPE_AUDIO_AAC) {
                    extractor.selectTrack(i)
                    trackIndexMap[i] = muxer.addTrack(format)
                }
            }
            if (trackIndexMap.isEmpty()) return false
            muxer.start()
            val buffer = ByteBuffer.allocate(512 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()
            val maxDurationUs = maxDurationMs * 1000L

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > maxDurationUs) break
                val dstTrack = trackIndexMap[extractor.sampleTrackIndex]
                if (dstTrack != null) {
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = sampleTime
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                }
                extractor.advance()
            }
            muxer.stop()
            true
        } catch (_: Exception) {
            runCatching { outputFile.delete() }
            false
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun copyFallbackVideo(context: Context, uri: Uri, outFile: File) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
    }

    private fun compressBitmapToBudget(bitmap: Bitmap, maxBytes: Int): ByteArray {
        var quality = 80
        var output = ByteArray(0)
        while (quality >= 35) {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            output = stream.toByteArray()
            if (output.size <= maxBytes) break
            quality -= 10
        }
        return output
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val newW = max(1, (bitmap.width * ratio).roundToInt())
        val newH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
            runCatching {
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) cursor.getLong(idx) else 0L
                } else 0L
            } ?: 0L
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(java.util.Locale.US, "%.1f MB", kb / 1024.0)
        } else {
            String.format(java.util.Locale.US, "%.0f KB", kb)
        }
    }
}
