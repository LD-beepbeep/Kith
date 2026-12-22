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
import android.os.Build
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
    /** Ultra-lean profile for avatars, covers, and Data Saver mode. */
    COMPACT(
        label = "Compact 480p",
        maxPhotoDimension = 640,
        maxPhotoBytes = 68_000,
        maxVideoDimension = 480,
        videoBitrateBps = 580_000,
        maxVideoDurationMs = 60_000L
    ),
    /** Default crisp quality encoded as lossy WebP (30-50% smaller than JPEG). */
    BALANCED(
        label = "Balanced 720p",
        maxPhotoDimension = 880,
        maxPhotoBytes = 115_000,
        maxVideoDimension = 720,
        videoBitrateBps = 1_050_000,
        maxVideoDurationMs = 60_000L
    ),
    /** Secondary archive tier used to slim down older uploaded media automatically. */
    ARCHIVE(
        label = "Archive",
        maxPhotoDimension = 600,
        maxPhotoBytes = 46_000,
        maxVideoDimension = 480,
        videoBitrateBps = 480_000,
        maxVideoDurationMs = 60_000L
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
    const val MAX_VIDEO_DURATION_MS = 60_000L
    private const val MAX_POSTER_DIMENSION = 560
    private const val MAX_POSTER_BYTES = 58_000
    private const val DEFAULT_LOCAL_VIDEO_MAX_AGE_DAYS = 14
    private const val DEFAULT_LOCAL_VIDEO_MAX_BYTES = 120_000_000L

    suspend fun readVideoDurationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractQuickPosterBase64(context: Context, uri: Uri): Pair<String?, Long> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (frame == null) return@withContext null to durationMs
            val scaled = scaleDownBitmap(frame, MAX_POSTER_DIMENSION)
            if (scaled !== frame) frame.recycle()
            val bytes = compressBitmapToBudget(scaled, MAX_POSTER_BYTES)
            scaled.recycle()
            Base64.encodeToString(bytes, Base64.NO_WRAP) to durationMs
        } catch (_: Exception) {
            null to 0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun compressPhoto(
        context: Context,
        uri: Uri,
        preset: CompressionPreset = CompressionPreset.BALANCED
    ): CompressedMediaResult = withContext(Dispatchers.IO) {
        val originalBytes = queryFileSize(context, uri)
        val sourceBytes = runCatching { readUriBytesSafely(context, uri) }.getOrNull()

        var decodedFromImageDecoder: Bitmap? = null
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        if (sourceBytes != null && sourceBytes.isNotEmpty()) {
            BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, boundsOptions)
        } else {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOptions)
            }
        }

        if ((boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) {
            decodedFromImageDecoder = runCatching {
                val src = if (sourceBytes != null && sourceBytes.isNotEmpty()) {
                    android.graphics.ImageDecoder.createSource(ByteBuffer.wrap(sourceBytes))
                } else {
                    android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                }
                android.graphics.ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    val longest = max(info.size.width, info.size.height).coerceAtLeast(1)
                    if (longest > preset.maxPhotoDimension) {
                        val s = preset.maxPhotoDimension.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * s).roundToInt().coerceAtLeast(1),
                            (info.size.height * s).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        }

        if (decodedFromImageDecoder == null && (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0)) {
            val err = IllegalStateException("Could not read image dimensions from selected photo.")
            KithDiagnostics.recordError("Media", "Photo bounds failed", err)
            throw err
        }

        val rawW = decodedFromImageDecoder?.width ?: max(1, boundsOptions.outWidth)
        val rawH = decodedFromImageDecoder?.height ?: max(1, boundsOptions.outHeight)
        var sampleSize = calculateInSampleSize(rawW, rawH, preset.maxPhotoDimension)

        var sampled: Bitmap? = decodedFromImageDecoder
        var attempt = 0
        while (sampled == null && attempt < 4) {
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = if (attempt == 0) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            sampled = try {
                if (sourceBytes != null && sourceBytes.isNotEmpty()) {
                    BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, decodeOptions)
                } else {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        BitmapFactory.decodeStream(input, null, decodeOptions)
                    }
                }
            } catch (oom: OutOfMemoryError) {
                KithDiagnostics.recordError("Media", "OOM decoding photo attempt=$attempt", oom)
                null
            }
            sampleSize *= 2
            attempt++
        }
        val decoded = sampled ?: run {
            val err = IllegalStateException("Could not decode selected photo. Try another image.")
            KithDiagnostics.recordError("Media", "Photo decode returned null", err)
            throw err
        }

        val rotated = if (decodedFromImageDecoder != null) {
            decoded // ImageDecoder already applies EXIF orientation
        } else if (sourceBytes != null && sourceBytes.isNotEmpty()) {
            applyExifOrientationFromBytes(sourceBytes, decoded)
        } else {
            applyExifOrientation(context, uri, decoded)
        }
        var current = scaleDownBitmap(rotated, preset.maxPhotoDimension)
        if (rotated !== decoded) decoded.recycle()
        if (current !== rotated) rotated.recycle()

        var encodedBytes = compressBitmapToBudget(current, preset.maxPhotoBytes)
        // Adaptive fallback downscale guarantees Firestore Base64 safety even for noisy/detailed photos
        val fallbackDims = listOf(
            (preset.maxPhotoDimension * 0.78f).roundToInt().coerceAtLeast(360),
            (preset.maxPhotoDimension * 0.58f).roundToInt().coerceAtLeast(280)
        )
        for (dim in fallbackDims) {
            if (encodedBytes.size <= preset.maxPhotoBytes && encodedBytes.size <= 195_000) break
            val smaller = scaleDownBitmap(current, dim)
            if (smaller !== current) {
                current.recycle()
                current = smaller
            }
            encodedBytes = compressBitmapToBudget(current, min(preset.maxPhotoBytes, 185_000))
        }

        val resolutionLabel = if (rawW != current.width || rawH != current.height) {
            "${rawW}x${rawH} → ${current.width}x${current.height}"
        } else {
            "${current.width}x${current.height}"
        }
        current.recycle()

        if (encodedBytes.isEmpty()) {
            val err = IllegalStateException("Could not compress selected photo.")
            KithDiagnostics.recordError("Media", "Compressed photo bytes empty", err)
            throw err
        }

        val b64 = Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
        CompressedMediaResult(
            previewBase64 = b64,
            originalBytes = max(
                if (originalBytes > 0L) originalBytes else (sourceBytes?.size?.toLong() ?: 0L),
                encodedBytes.size.toLong()
            ),
            compressedBytes = encodedBytes.size.toLong(),
            resolutionLabel = resolutionLabel,
            presetLabel = preset.label,
            transcoded = true
        )
    }

    /**
     * Secondary "tiered" optimization pass (similar to how large social apps store a slimmer
     * WebP version after upload). Returns null if the image is already compact enough.
     */
    suspend fun recompressBase64ForArchive(
        base64: String,
        targetMaxDimension: Int = CompressionPreset.ARCHIVE.maxPhotoDimension,
        targetMaxBytes: Int = CompressionPreset.ARCHIVE.maxPhotoBytes
    ): String? = withContext(Dispatchers.Default) {
        if (base64.isBlank()) return@withContext null
        val estimatedRawBytes = (base64.length * 3) / 4
        if (estimatedRawBytes <= targetMaxBytes) return@withContext null

        val rawBytes = runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull() ?: return@withContext null
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@withContext null
        val scaled = scaleDownBitmap(decoded, targetMaxDimension)
        if (scaled !== decoded) decoded.recycle()

        val slimBytes = compressBitmapToBudget(scaled, targetMaxBytes)
        scaled.recycle()

        // Only replace if we achieve a meaningful reduction (>= 20% smaller)
        if (slimBytes.size >= (rawBytes.size * 0.80).toInt()) return@withContext null
        Base64.encodeToString(slimBytes, Base64.NO_WRAP)
    }

    suspend fun compressAndResizeVideo(
        context: Context,
        uri: Uri,
        preset: CompressionPreset = CompressionPreset.BALANCED,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): CompressedMediaResult = withContext(Dispatchers.IO) {
        onProgress(0.06f, "Reading video…")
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

            val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                val aspect = if (rawHeight > 0) rawWidth.toFloat() / rawHeight.toFloat() else 1f
                val dstW = if (rawWidth >= rawHeight) MAX_POSTER_DIMENSION else (MAX_POSTER_DIMENSION * aspect).roundToInt().coerceAtLeast(160)
                val dstH = if (rawHeight > rawWidth) MAX_POSTER_DIMENSION else (MAX_POSTER_DIMENSION / aspect).roundToInt().coerceAtLeast(160)
                retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, dstW, dstH)
            } else {
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
            if (rawFrame != null) {
                val poster = scaleDownBitmap(rawFrame, MAX_POSTER_DIMENSION)
                if (poster !== rawFrame) rawFrame.recycle()
                posterBytes = compressBitmapToBudget(poster, MAX_POSTER_BYTES)
                poster.recycle()
            }
        } finally {
            retriever.release()
        }
        onProgress(0.16f, "Optimizing video…")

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
        val withinDuration = durationMs <= preset.maxVideoDurationMs
        val cloudConfigured = VideoUploadBridge.provider.isConfigured()
        val fastCapBytes = if (cloudConfigured) 48_000_000L else 28_000_000L
        // Fast path handles everyday clips (incl. 1080p/4K short clips & URIs with unknown size) in <0.5s
        val alreadyOptimized = withinDuration && (
            (originalBytes in 1L..16_000_000L && maxDim <= 1920) ||
                (cloudConfigured && originalBytes in 1L..24_000_000L)
            )
        val fastRemuxEligible = originalBytes <= fastCapBytes && (maxDim <= 2160 || cloudConfigured || originalBytes == 0L)

        var transcoded = false
        val remuxed = when {
            alreadyOptimized -> {
                onProgress(0.55f, "Preparing video…")
                copyFallbackVideo(context, uri, outFile)
                outFile.exists() && outFile.length() > 0L
            }
            fastRemuxEligible -> {
                onProgress(0.45f, "Preparing video…")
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
                maxDurationMs = preset.maxVideoDurationMs,
                estimatedDurationMs = durationMs,
                onProgress = { pct ->
                    onProgress(0.18f + (pct * 0.78f), "Optimizing video…")
                }
            )
        }

        val finalRemuxed = if (!remuxed && !transcoded) {
            onProgress(0.75f, "Finishing up…")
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

    /**
     * Automatically clears old local video clips and stale voice playback temp files
     * so on-device storage stays healthy without manual user cleanup.
     */
    suspend fun pruneOldLocalVideos(
        context: Context,
        maxAgeDays: Int = DEFAULT_LOCAL_VIDEO_MAX_AGE_DAYS,
        maxTotalBytes: Long = DEFAULT_LOCAL_VIDEO_MAX_BYTES
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cutoffMs = now - maxAgeDays * 86_400_000L

        // Clean stale voice cache temp files older than 2 hours
        context.cacheDir.listFiles()?.forEach { file ->
            if ((file.name.startsWith("kith_play_") || file.name.startsWith("kith_voice_")) &&
                file.lastModified() < now - 2 * 3_600_000L
            ) {
                runCatching { file.delete() }
            }
        }

        val videoDir = File(context.filesDir, "kith_videos")
        if (!videoDir.exists()) return@withContext
        val files = videoDir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return@withContext

        var totalBytes = files.sumOf { it.length() }
        for (file in files) {
            if (file.lastModified() < cutoffMs || totalBytes > maxTotalBytes) {
                val len = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    totalBytes -= len
                }
            }
        }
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
            val buffer = ByteBuffer.allocateDirect(1024 * 1024)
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

    private fun webpFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    private fun compressBitmapToBudget(bitmap: Bitmap, maxBytes: Int): ByteArray {
        val format = webpFormat()
        var quality = 78
        var output = ByteArray(0)
        while (quality >= 28) {
            val stream = ByteArrayOutputStream()
            val ok = bitmap.compress(format, quality, stream)
            if (!ok) {
                stream.reset()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            }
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

    private fun readUriBytesSafely(context: Context, uri: Uri, maxBytes: Int = 22 * 1024 * 1024): ByteArray? {
        val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
        if (stream != null) {
            return stream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@use null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                java.io.FileInputStream(pfd.fileDescriptor).use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) return@use null
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
            }
        }.getOrNull()
    }

    private fun applyExifOrientationFromBytes(bytes: ByteArray, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(java.io.ByteArrayInputStream(bytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return rotateBitmapForOrientation(orientation, bitmap)
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return rotateBitmapForOrientation(orientation, bitmap)
    }

    private fun rotateBitmapForOrientation(orientation: Int, bitmap: Bitmap): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        val queried = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else 0L
                    } else 0L
                } ?: 0L
        }.getOrDefault(0L)
        if (queried > 0L) return queried
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                if (pfd.statSize > 0L) pfd.statSize else 0L
            } ?: 0L
        }.getOrDefault(0L)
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
