package com.example.data

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Pluggable hook for uploading background-optimized videos.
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
    override val providerName: String = "On-device"
    override fun isConfigured(): Boolean = false
    override suspend fun uploadCompressedVideo(
        localFile: File,
        onProgress: (Float) -> Unit
    ): Result<String> = Result.failure(
        IllegalStateException("Video stays saved on this device.")
    )
}

enum class PendingVideoStage {
    POSTING,
    FAILED
}

data class PendingLocalVideo(
    val localId: String,
    val circleId: String = "",
    val authorName: String = "You",
    val authorEmoji: String = "leaf",
    val sourceUri: Uri,
    val caption: String,
    val locationLabel: String? = null,
    val linkedEventId: String? = null,
    val linkedEventTitle: String? = null,
    val expiresAtEpochMs: Long = 0L,
    val mediaZoom: Float = 1f,
    val mediaPanX: Float = 0f,
    val mediaPanY: Float = 0f,
    val instantPosterB64: String? = null,
    val durationMs: Long = 0L,
    val stage: PendingVideoStage = PendingVideoStage.POSTING,
    val progress: Float = 0.08f,
    val errorMessage: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)

object VideoUploadQueue {
    private val _items = MutableStateFlow<List<PendingLocalVideo>>(emptyList())
    val items: StateFlow<List<PendingLocalVideo>> = _items.asStateFlow()

    fun enqueue(item: PendingLocalVideo) {
        _items.value = listOf(item) + _items.value.filterNot { it.localId == item.localId }
    }

    fun update(localId: String, transform: (PendingLocalVideo) -> PendingLocalVideo) {
        _items.value = _items.value.map { if (it.localId == localId) transform(it) else it }
    }

    fun remove(localId: String) {
        _items.value = _items.value.filterNot { it.localId == localId }
    }

    fun find(localId: String): PendingLocalVideo? =
        _items.value.firstOrNull { it.localId == localId }
}

object VideoUploadBridge {
    @Volatile
    var provider: VideoUploadProvider = LocalOnlyVideoProvider
}
