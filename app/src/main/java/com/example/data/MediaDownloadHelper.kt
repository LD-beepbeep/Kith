package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Zero-permission MediaStore saver for Kith photos & videos (Android 10+ scoped storage).
 */
object MediaDownloadHelper {

    suspend fun savePhoto(context: Context, photoDataOrUrl: String, filePrefix: String = "Kith"): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = when {
                    photoDataOrUrl.startsWith("http://", true) || photoDataOrUrl.startsWith("https://", true) -> {
                        downloadBytes(photoDataOrUrl)
                    }
                    photoDataOrUrl.startsWith("content://") || photoDataOrUrl.startsWith("file://") -> {
                        context.contentResolver.openInputStream(Uri.parse(photoDataOrUrl))?.use { it.readBytes() }
                            ?: error("Could not read local image.")
                    }
                    else -> {
                        val cleaned = photoDataOrUrl.substringAfter("base64,", photoDataOrUrl)
                        Base64.decode(cleaned, Base64.DEFAULT)
                    }
                }
                if (bytes.isEmpty()) error("Image is empty.")

                val isPng = bytes.size >= 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()
                val mime = if (isPng) "image/png" else "image/jpeg"
                val ext = if (isPng) "png" else "jpg"
                val name = "${filePrefix}_${System.currentTimeMillis()}.$ext"

                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, mime)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Kith")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create gallery entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    if (!isPng && bytes.size > 0) {
                        // Ensure valid JPEG bytes if source was WebP
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bmp != null && photoDataOrUrl.contains("webp", true)) {
                            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out)
                            bmp.recycle()
                        } else {
                            out.write(bytes)
                        }
                    } else {
                        out.write(bytes)
                    }
                } ?: error("Could not write image file.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                name
            }
        }

    suspend fun saveVideo(
        context: Context,
        videoUrl: String?,
        localVideoPath: String?,
        filePrefix: String = "Kith_Video"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val localFile = localVideoPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            val name = "${filePrefix}_${System.currentTimeMillis()}.mp4"
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Kith")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create video entry.")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    when {
                        localFile != null -> localFile.inputStream().use { it.copyTo(out, 64 * 1024) }
                        !videoUrl.isNullOrBlank() -> {
                            val conn = (URL(videoUrl).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 10_000
                                readTimeout = 30_000
                            }
                            try {
                                if (conn.responseCode !in 200..299) {
                                    error("Video server returned HTTP ${conn.responseCode}.")
                                }
                                conn.inputStream.use { it.copyTo(out, 64 * 1024) }
                            } finally {
                                conn.disconnect()
                            }
                        }
                        else -> error("No video available to download yet.")
                    }
                } ?: error("Could not write video file.")
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            name
        }
    }

    private fun downloadBytes(urlString: String): ByteArray {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 20_000
        }
        return try {
            if (conn.responseCode !in 200..299) error("Could not download media (HTTP ${conn.responseCode}).")
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }
}
