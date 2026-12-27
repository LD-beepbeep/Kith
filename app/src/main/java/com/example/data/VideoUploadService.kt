package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PostMediaType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Keeps video preparation and upload running smoothly in the background even if the user
 * closes or leaves Kith. Uses calm, non-technical status copy in the notification shade.
 */
class VideoUploadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeCount = AtomicInteger(0)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val localId = intent?.getStringExtra(EXTRA_LOCAL_ID) ?: return START_NOT_STICKY
        val circleId = intent.getStringExtra(EXTRA_CIRCLE_ID) ?: return START_NOT_STICKY
        val authorName = intent.getStringExtra(EXTRA_AUTHOR_NAME) ?: "You"
        val authorEmoji = intent.getStringExtra(EXTRA_AUTHOR_EMOJI) ?: "leaf"
        val sourceUriStr = intent.getStringExtra(EXTRA_SOURCE_URI) ?: return START_NOT_STICKY
        val caption = intent.getStringExtra(EXTRA_CAPTION).orEmpty()
        val locationLabel = intent.getStringExtra(EXTRA_LOCATION)
        val linkedEventId = intent.getStringExtra(EXTRA_EVENT_ID)
        val linkedEventTitle = intent.getStringExtra(EXTRA_EVENT_TITLE)
        val expiresAtEpochMs = intent.getLongExtra(EXTRA_EXPIRES_AT, 0L)
        val mediaZoom = intent.getFloatExtra(EXTRA_MEDIA_ZOOM, 1f).coerceIn(1f, 3f)
        val mediaPanX = intent.getFloatExtra(EXTRA_MEDIA_PAN_X, 0f).coerceIn(-1f, 1f)
        val mediaPanY = intent.getFloatExtra(EXTRA_MEDIA_PAN_Y, 0f).coerceIn(-1f, 1f)
        val memberUids = intent.getStringArrayListExtra(EXTRA_MEMBER_UIDS)?.toList().orEmpty()
        val useDataSaver = intent.getBooleanExtra(EXTRA_DATA_SAVER, false)

        val sourceUri = Uri.parse(sourceUriStr)
        val notification = buildProgressNotification("Posting video…", 8, indeterminate = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID_PROGRESS, notification)
        }

        activeCount.incrementAndGet()
        serviceScope.launch {
            try {
                handleUploadJob(
                    localId = localId,
                    circleId = circleId,
                    authorName = authorName,
                    authorEmoji = authorEmoji,
                    sourceUri = sourceUri,
                    caption = caption,
                    locationLabel = locationLabel,
                    linkedEventId = linkedEventId,
                    linkedEventTitle = linkedEventTitle,
                    expiresAtEpochMs = expiresAtEpochMs,
                    mediaZoom = mediaZoom,
                    mediaPanX = mediaPanX,
                    mediaPanY = mediaPanY,
                    memberUids = memberUids,
                    preset = if (useDataSaver) CompressionPreset.COMPACT else CompressionPreset.BALANCED
                )
            } finally {
                if (activeCount.decrementAndGet() <= 0) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    } else {
                        @Suppress("DEPRECATION")
                        stopForeground(true)
                    }
                    stopSelf()
                }
            }
        }
        return START_REDELIVER_INTENT
    }

    private suspend fun handleUploadJob(
        localId: String,
        circleId: String,
        authorName: String,
        authorEmoji: String,
        sourceUri: Uri,
        caption: String,
        locationLabel: String?,
        linkedEventId: String?,
        linkedEventTitle: String?,
        expiresAtEpochMs: Long,
        mediaZoom: Float,
        mediaPanX: Float,
        mediaPanY: Float,
        memberUids: List<String>,
        preset: CompressionPreset
    ) {
        val compressed = runCatching {
            MediaCompressor.compressAndResizeVideo(
                context = applicationContext,
                uri = sourceUri,
                preset = preset,
                onProgress = { pct, _ ->
                    val scaled = (pct * 0.55f).coerceIn(0.08f, 0.58f)
                    VideoUploadQueue.update(localId) {
                        it.copy(stage = PendingVideoStage.POSTING, progress = scaled)
                    }
                    updateProgressNotification("Posting video…", (scaled * 100).toInt())
                }
            )
        }.getOrElse { err ->
            KithDiagnostics.recordError("Video", "Background preparation failed", err)
            markFailed(localId, "Couldn't post this video. Tap retry.")
            return
        }

        var cloudUrl: String? = null
        var uploadStatus = "LOCAL_ONLY"
        val provider = VideoUploadBridge.provider
        val localFile = compressed.localVideoPath?.let { File(it) }
        if (provider.isConfigured() && localFile != null && localFile.exists()) {
            provider.uploadCompressedVideo(localFile) { pct ->
                val scaled = (0.58f + pct * 0.36f).coerceIn(0.58f, 0.94f)
                VideoUploadQueue.update(localId) {
                    it.copy(stage = PendingVideoStage.POSTING, progress = scaled)
                }
                updateProgressNotification("Posting video…", (scaled * 100).toInt())
            }.onSuccess { url ->
                cloudUrl = url
                uploadStatus = "READY"
            }.onFailure { err ->
                KithDiagnostics.recordError("Video", "Background upload failed", err)
                markFailed(localId, "Couldn't finish posting. Tap retry.")
                return
            }
        }

        val db = runCatching {
            FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        }.getOrElse { err ->
            KithDiagnostics.recordError("Video", "Firestore init failed in service", err)
            markFailed(localId, "Couldn't finish posting. Tap retry.")
            return
        }
        val repo = KithRepository(db, Firebase.auth)
        repo.createPost(
            circleId = circleId,
            authorName = authorName,
            authorEmoji = authorEmoji,
            mediaType = PostMediaType.VIDEO,
            caption = caption,
            compressedMedia = compressed,
            videoUrl = cloudUrl,
            uploadStatus = uploadStatus,
            locationLabel = locationLabel,
            mediaZoom = mediaZoom,
            mediaPanX = mediaPanX,
            mediaPanY = mediaPanY,
            linkedEventId = linkedEventId,
            linkedEventTitle = linkedEventTitle,
            expiresAtEpochMs = expiresAtEpochMs,
            targetMemberUids = memberUids
        ).onSuccess {
            VideoUploadQueue.remove(localId)
            showResultNotification("Video posted", if (caption.isNotBlank()) caption else "Shared with your circle.")
        }.onFailure { err ->
            KithDiagnostics.recordError("Video", "Post publish failed in service", err)
            markFailed(localId, "Couldn't finish posting. Tap retry.")
        }
    }

    private fun markFailed(localId: String, message: String) {
        VideoUploadQueue.update(localId) {
            it.copy(stage = PendingVideoStage.FAILED, errorMessage = message)
        }
        showResultNotification("Couldn't post video", "Open Kith to try again.")
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Video posting",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows progress while sharing a video in the background."
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildProgressNotification(title: String, progress: Int, indeterminate: Boolean): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kith_notif)
            .setContentTitle(title)
            .setContentText("You can close Kith — it will finish on its own.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress.coerceIn(0, 100), indeterminate)
            .setContentIntent(openAppIntent())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    private fun updateProgressNotification(title: String, progress: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.notify(
                NOTIFICATION_ID_PROGRESS,
                buildProgressNotification(title, progress, indeterminate = false)
            )
        }
    }

    private fun showResultNotification(title: String, body: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kith_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID_RESULT, notif) }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "kith_video_posting"
        private const val NOTIFICATION_ID_PROGRESS = 4101
        private const val NOTIFICATION_ID_RESULT = 4102

        private const val EXTRA_LOCAL_ID = "extra_local_id"
        private const val EXTRA_CIRCLE_ID = "extra_circle_id"
        private const val EXTRA_AUTHOR_NAME = "extra_author_name"
        private const val EXTRA_AUTHOR_EMOJI = "extra_author_emoji"
        private const val EXTRA_SOURCE_URI = "extra_source_uri"
        private const val EXTRA_CAPTION = "extra_caption"
        private const val EXTRA_LOCATION = "extra_location"
        private const val EXTRA_EVENT_ID = "extra_event_id"
        private const val EXTRA_EVENT_TITLE = "extra_event_title"
        private const val EXTRA_EXPIRES_AT = "extra_expires_at"
        private const val EXTRA_MEDIA_ZOOM = "extra_media_zoom"
        private const val EXTRA_MEDIA_PAN_X = "extra_media_pan_x"
        private const val EXTRA_MEDIA_PAN_Y = "extra_media_pan_y"
        private const val EXTRA_MEMBER_UIDS = "extra_member_uids"
        private const val EXTRA_DATA_SAVER = "extra_data_saver"

        fun enqueueAndStart(
            context: Context,
            item: PendingLocalVideo,
            memberUids: List<String>,
            useDataSaver: Boolean
        ) {
            val intent = Intent(context, VideoUploadService::class.java).apply {
                putExtra(EXTRA_LOCAL_ID, item.localId)
                putExtra(EXTRA_CIRCLE_ID, item.circleId)
                putExtra(EXTRA_AUTHOR_NAME, item.authorName)
                putExtra(EXTRA_AUTHOR_EMOJI, item.authorEmoji)
                putExtra(EXTRA_SOURCE_URI, item.sourceUri.toString())
                putExtra(EXTRA_CAPTION, item.caption)
                item.locationLabel?.let { putExtra(EXTRA_LOCATION, it) }
                item.linkedEventId?.let { putExtra(EXTRA_EVENT_ID, it) }
                item.linkedEventTitle?.let { putExtra(EXTRA_EVENT_TITLE, it) }
                putExtra(EXTRA_EXPIRES_AT, item.expiresAtEpochMs)
                putExtra(EXTRA_MEDIA_ZOOM, item.mediaZoom)
                putExtra(EXTRA_MEDIA_PAN_X, item.mediaPanX)
                putExtra(EXTRA_MEDIA_PAN_Y, item.mediaPanY)
                putStringArrayListExtra(EXTRA_MEMBER_UIDS, ArrayList(memberUids))
                putExtra(EXTRA_DATA_SAVER, useDataSaver)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure { err ->
                KithDiagnostics.recordError("Video", "Could not start background service", err)
                VideoUploadQueue.update(item.localId) {
                    it.copy(stage = PendingVideoStage.FAILED, errorMessage = "Couldn't start posting. Tap retry.")
                }
            }
        }
    }
}
