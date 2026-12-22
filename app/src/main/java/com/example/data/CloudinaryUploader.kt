package com.example.data

import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Direct unsigned Cloudinary uploader for Kith photos and videos.
 * Reads CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET strictly from BuildConfig
 * (injected via AI Studio Secrets / .env — never hardcoded).
 */
object CloudinaryUploader : VideoUploadProvider {

    private const val PLACEHOLDER_CLOUD = "YOUR_CLOUDINARY_CLOUD_NAME"
    private const val PLACEHOLDER_PRESET = "YOUR_CLOUDINARY_UPLOAD_PRESET"
    private const val DEFAULT_FOLDER = "kith_media"

    override val providerName: String = "Cloudinary"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun cloudName(): String = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()
    private fun uploadPreset(): String = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()

    override fun isConfigured(): Boolean {
        val cloud = cloudName()
        val preset = uploadPreset()
        return cloud.isNotBlank() &&
            preset.isNotBlank() &&
            cloud != PLACEHOLDER_CLOUD &&
            preset != PLACEHOLDER_PRESET &&
            !cloud.startsWith("YOUR_") &&
            !preset.startsWith("YOUR_")
    }

    override suspend fun uploadCompressedVideo(
        localFile: File,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Cloudinary is not configured in Secrets yet.")
            )
        }
        if (!localFile.exists() || localFile.length() <= 0L) {
            return@withContext Result.failure(IllegalArgumentException("Video file not found."))
        }
        uploadMultipart(
            resourceType = "video",
            fileName = localFile.name.ifBlank { "kith_video.mp4" },
            contentType = "video/mp4".toMediaType(),
            fileBody = ProgressFileRequestBody(localFile, "video/mp4".toMediaType(), onProgress)
        )
    }

    suspend fun uploadPhotoBytes(
        bytes: ByteArray,
        fileName: String = "kith_photo_${System.currentTimeMillis()}.jpg",
        mimeType: String = "image/jpeg"
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Cloudinary is not configured in Secrets yet.")
            )
        }
        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Photo data is empty."))
        }
        uploadMultipart(
            resourceType = "image",
            fileName = fileName,
            contentType = mimeType.toMediaType(),
            fileBody = bytes.toRequestBody(mimeType.toMediaType())
        )
    }

    suspend fun uploadPhotoBase64(base64Payload: String): Result<String> {
        val clean = base64Payload.trim()
        if (clean.startsWith("https://") || clean.startsWith("http://")) {
            return Result.success(clean)
        }
        val bytes = runCatching { Base64.decode(clean, Base64.DEFAULT) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Could not decode photo bytes."))
        val mime = when {
            bytes.size >= 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() -> "image/webp"
            bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() -> "image/png"
            else -> "image/jpeg"
        }
        val ext = when (mime) {
            "image/webp" -> "webp"
            "image/png" -> "png"
            else -> "jpg"
        }
        return uploadPhotoBytes(bytes, "kith_photo_${System.currentTimeMillis()}.$ext", mime)
    }

    private fun uploadMultipart(
        resourceType: String,
        fileName: String,
        contentType: MediaType,
        fileBody: RequestBody
    ): Result<String> = runCatching {
        val url = "https://api.cloudinary.com/v1_1/${cloudName()}/$resourceType/upload"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset())
            .addFormDataPart("folder", DEFAULT_FOLDER)
            .addFormDataPart("file", fileName, fileBody)
            .build()

        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val msg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { "Upload failed (${response.code})" }
                throw IOException(msg)
            }
            val json = JSONObject(raw)
            val secureUrl = json.optString("secure_url").trim()
            if (secureUrl.isBlank() || !secureUrl.startsWith("https://")) {
                throw IOException("Cloudinary response missing secure_url.")
            }
            secureUrl
        }
    }.onFailure { err ->
        KithDiagnostics.recordError("Cloudinary", "Upload failed ($resourceType)", err)
    }

    private class ProgressFileRequestBody(
        private val file: File,
        private val mediaType: MediaType,
        private val onProgress: (Float) -> Unit
    ) : RequestBody() {
        override fun contentType(): MediaType = mediaType
        override fun contentLength(): Long = file.length()

        override fun writeTo(sink: BufferedSink) {
            val total = file.length().coerceAtLeast(1L)
            var uploaded = 0L
            var lastEmit = 0f
            file.source().use { source ->
                var read: Long
                while (source.read(sink.buffer, 65_536L).also { read = it } != -1L) {
                    uploaded += read
                    sink.emitCompleteSegments()
                    val pct = (uploaded.toFloat() / total.toFloat()).coerceIn(0f, 0.98f)
                    if (pct - lastEmit >= 0.05f || pct >= 0.97f) {
                        lastEmit = pct
                        onProgress(pct)
                    }
                }
            }
        }
    }
}
