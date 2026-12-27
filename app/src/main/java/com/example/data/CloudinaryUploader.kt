package com.example.data

import android.content.Context
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class CloudinaryAssetRef(
    val cloudName: String,
    val resourceType: String,
    val publicId: String
)

/**
 * Direct unsigned Cloudinary uploader + safe asset cleanup for Kith photos and videos.
 * Reads CLOUDINARY_CLOUD_NAME, CLOUDINARY_UPLOAD_PRESET, and optional CLOUDINARY_DELETE_ENDPOINT
 * strictly from BuildConfig (injected via AI Studio Secrets / .env — never hardcoded).
 */
object CloudinaryUploader : VideoUploadProvider {

    private const val PLACEHOLDER_CLOUD = "YOUR_CLOUDINARY_CLOUD_NAME"
    private const val PLACEHOLDER_PRESET = "YOUR_CLOUDINARY_UPLOAD_PRESET"
    private const val PLACEHOLDER_DELETE_ENDPOINT = "YOUR_CLOUDINARY_DELETE_ENDPOINT"
    private const val DEFAULT_FOLDER = "kith_media"
    private const val TOKEN_PREFS = "kith_cloudinary_delete_tokens"
    private const val DELETE_TOKEN_TTL_MS = 9L * 60L * 1000L + 30L * 1000L // 9m 30s safety margin

    override val providerName: String = "Cloudinary"

    private val memoryTokens = ConcurrentHashMap<String, Pair<String, Long>>()
    @Volatile private var appContext: Context? = null

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun cloudName(): String = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()
    private fun uploadPreset(): String = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()
    private fun deleteEndpoint(): String = runCatching {
        BuildConfig.CLOUDINARY_DELETE_ENDPOINT.trim()
    }.getOrDefault("")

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

    fun isDeleteEndpointConfigured(): Boolean {
        val endpoint = deleteEndpoint()
        return endpoint.startsWith("https://") &&
            endpoint != PLACEHOLDER_DELETE_ENDPOINT &&
            !endpoint.contains("YOUR_")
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

    /**
     * Parses cloud name, resource type ("image" or "video"), and full public_id (with folder)
     * from any standard Cloudinary delivery URL.
     */
    fun parseCloudinaryAsset(url: String): CloudinaryAssetRef? {
        val clean = url.trim().substringBefore('?').substringBefore('#')
        if (!clean.contains("res.cloudinary.com/")) return null
        val afterHost = clean.substringAfter("res.cloudinary.com/")
        val segments = afterHost.split('/').filter { it.isNotBlank() }
        if (segments.size < 4) return null
        val cloud = segments[0]
        val resourceType = segments[1].lowercase()
        if (resourceType != "image" && resourceType != "video" && resourceType != "raw") return null

        val uploadIdx = segments.indexOf("upload")
        if (uploadIdx < 0 || uploadIdx + 1 >= segments.size) return null

        var cursor = uploadIdx + 1
        // Skip optional transformation segments (e.g. "c_limit,w_480,q_auto")
        while (cursor < segments.size - 1) {
            val seg = segments[cursor]
            if (isVersionSegment(seg)) {
                cursor++
                break
            }
            if (seg.contains(',') || seg.matches(Regex("^[a-z]{1,3}_[^/]+$"))) {
                cursor++
            } else {
                break
            }
        }
        if (cursor >= segments.size) return null
        val idPath = segments.subList(cursor, segments.size).joinToString("/")
        val publicId = if (resourceType == "raw") idPath else idPath.substringBeforeLast('.', idPath)
        if (publicId.isBlank()) return null
        return CloudinaryAssetRef(cloudName = cloud, resourceType = resourceType, publicId = publicId)
    }

    private fun isVersionSegment(seg: String): Boolean =
        seg.length >= 2 && seg[0] == 'v' && seg.substring(1).all { it.isDigit() }

    /**
     * Deletes a Cloudinary asset referenced by [url].
     * 1) If a fresh unsigned delete_token (< 10 min) exists locally, deletes immediately via delete_by_token.
     * 2) Otherwise, if CLOUDINARY_DELETE_ENDPOINT is configured, delegates signed destroy to your backend
     *    with the user's Firebase ID token so no API secret ever ships in the APK.
     */
    suspend fun deleteMediaForUrl(
        url: String?,
        firebaseIdToken: String? = null,
        resourceTypeHint: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanUrl = url?.trim().orEmpty()
        if (!cleanUrl.contains("res.cloudinary.com/")) {
            return@withContext Result.success(false)
        }
        val asset = parseCloudinaryAsset(cleanUrl)
        val effectiveType = asset?.resourceType ?: resourceTypeHint ?: "image"

        // Strategy 1: Immediate cleanup via Cloudinary delete_token (< 10 min after upload)
        val token = consumeFreshDeleteToken(cleanUrl)
        if (!token.isNullOrBlank() && isConfigured()) {
            val byTokenOk = runCatching {
                val destroyUrl = "https://api.cloudinary.com/v1_1/${cloudName()}/delete_by_token"
                val form = FormBody.Builder().add("token", token).build()
                val req = Request.Builder().url(destroyUrl).post(form).build()
                client.newCall(req).execute().use { resp ->
                    resp.isSuccessful
                }
            }.getOrDefault(false)
            if (byTokenOk) {
                KithDiagnostics.recordEvent("Cloudinary", "Asset deleted via delete_token ($effectiveType)")
                return@withContext Result.success(true)
            }
        }

        // Strategy 2: Permanent signed cleanup via optional backend endpoint
        val endpoint = deleteEndpoint()
        if (isDeleteEndpointConfigured() && asset != null) {
            return@withContext runCatching {
                val payload = JSONObject().apply {
                    put("publicId", asset.publicId)
                    put("resourceType", effectiveType)
                    put("url", cleanUrl)
                }.toString()
                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                if (!firebaseIdToken.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer $firebaseIdToken")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("Cleanup endpoint returned ${resp.code}")
                    }
                    KithDiagnostics.recordEvent("Cloudinary", "Asset deleted via endpoint (${asset.publicId})")
                    true
                }
            }.onFailure { err ->
                KithDiagnostics.recordError("Cloudinary", "Endpoint cleanup failed", err)
            }
        }

        Result.success(false)
    }

    private fun saveDeleteToken(secureUrl: String, token: String?) {
        if (token.isNullOrBlank()) return
        val now = System.currentTimeMillis()
        memoryTokens[secureUrl] = token to now
        val ctx = appContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences(TOKEN_PREFS, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            // Prune expired tokens opportunistically
            prefs.all.forEach { (k, v) ->
                val savedAt = (v as? String)?.substringAfterLast('|')?.toLongOrNull() ?: 0L
                if (now - savedAt > DELETE_TOKEN_TTL_MS) editor.remove(k)
            }
            editor.putString(secureUrl, "$token|$now").apply()
        }
    }

    private fun consumeFreshDeleteToken(secureUrl: String): String? {
        val now = System.currentTimeMillis()
        memoryTokens.remove(secureUrl)?.let { (tok, savedAt) ->
            if (now - savedAt <= DELETE_TOKEN_TTL_MS) {
                appContext?.getSharedPreferences(TOKEN_PREFS, Context.MODE_PRIVATE)?.edit()?.remove(secureUrl)?.apply()
                return tok
            }
        }
        val ctx = appContext ?: return null
        val prefs = ctx.getSharedPreferences(TOKEN_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(secureUrl, null) ?: return null
        prefs.edit().remove(secureUrl).apply()
        val sep = raw.lastIndexOf('|')
        if (sep <= 0) return null
        val tok = raw.substring(0, sep)
        val savedAt = raw.substring(sep + 1).toLongOrNull() ?: return null
        return if (now - savedAt <= DELETE_TOKEN_TTL_MS && tok.isNotBlank()) tok else null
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
            val deleteToken = json.optString("delete_token").trim().ifBlank { null }
            saveDeleteToken(secureUrl, deleteToken)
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
