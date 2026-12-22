package com.example.data

import android.net.Uri
import java.io.File

/**
 * Pluggable hook for uploading compressed videos to an optional external free host
 * (e.g., Cloudinary Free or Cloudflare R2) if the developer connects one later.
 * Default implementation stays 100% on the $0/month Firebase Spark tier.
 */
interface VideoUploadProvider {
    val providerName: String
    fun isConfigured(): Boolean
    suspend fun uploadCompressedVideo(
        localFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<String>
}

object LocalOnlyVideoProvider : VideoUploadProvider {
    override val providerName: String = "On-device only"
    override fun isConfigured(): Boolean = false
    override suspend fun uploadCompressedVideo(
        localFile: File,
        onProgress: (Float) -> Unit
    ): Result<String> = Result.failure(
        IllegalStateException("No external video host configured. Clip stays saved on this device.")
    )
}

enum class PendingVideoStage {
    COMPRESSING,
    UPLOADING,
    FAILED
}

data class PendingLocalVideo(
    val localId: String,
    val sourceUri: Uri,
    val caption: String,
    val locationLabel: String? = null,
    val linkedEventId: String? = null,
    val linkedEventTitle: String? = null,
    val stage: PendingVideoStage = PendingVideoStage.COMPRESSING,
    val progress: Float = 0.05f,
    val statusText: String = "Preparing video…",
    val errorMessage: String? = null,
    val compressedResult: CompressedMediaResult? = null
)

object VideoUploadBridge {
    @Volatile
    var provider: VideoUploadProvider = LocalOnlyVideoProvider
}
