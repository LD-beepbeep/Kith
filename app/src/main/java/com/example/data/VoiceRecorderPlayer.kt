package com.example.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.math.sqrt

data class RecordedVoiceClip(
    val base64: String,
    val durationMs: Long
)

data class VoicePlaybackState(
    val clipId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

class VoiceRecorderManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _liveAmplitudes = MutableStateFlow<List<Float>>(emptyList())
    val liveAmplitudes: StateFlow<List<Float>> = _liveAmplitudes.asStateFlow()

    private val meterRunnable = object : Runnable {
        override fun run() {
            val activeRecorder = recorder ?: return
            _elapsedMs.value = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
            val rawAmp = runCatching { activeRecorder.maxAmplitude }.getOrDefault(0)
            // Square-root curve keeps quiet speech lively without clipping loud peaks
            val normalized = sqrt((rawAmp.toFloat() / 22_000f).coerceIn(0f, 1f))
                .coerceIn(0.10f, 1f)
            val updated = (_liveAmplitudes.value + normalized).takeLast(32)
            _liveAmplitudes.value = updated
            if (_isRecording.value) {
                mainHandler.postDelayed(this, 70L)
            }
        }
    }

    fun startRecording(): Result<Unit> {
        return runCatching {
            stopAndCleanupInternal()
            val outFile = File(context.cacheDir, "kith_voice_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(20_000)
                setAudioSamplingRate(16_000)
                setMaxDuration(35_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outFile
            startTimeMs = System.currentTimeMillis()
            _elapsedMs.value = 0L
            _liveAmplitudes.value = emptyList()
            _isRecording.value = true
            mainHandler.post(meterRunnable)
            Unit
        }.onFailure {
            stopAndCleanupInternal()
        }
    }

    fun stopRecording(): Result<RecordedVoiceClip> {
        return runCatching {
            mainHandler.removeCallbacks(meterRunnable)
            val file = currentFile ?: error("No active voice recording.")
            val durationMs = (System.currentTimeMillis() - startTimeMs).coerceIn(400L, 35_000L)
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            recorder = null
            _isRecording.value = false
            _elapsedMs.value = 0L
            _liveAmplitudes.value = emptyList()

            val bytes = file.readBytes()
            runCatching { file.delete() }
            currentFile = null

            require(bytes.isNotEmpty()) { "Voice recording was empty." }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            require(b64.length <= 178_000) { "Voice clip is too long. Try keeping it under 30 seconds." }
            RecordedVoiceClip(base64 = b64, durationMs = durationMs)
        }.onFailure {
            cancelRecording()
        }
    }

    fun cancelRecording() {
        stopAndCleanupInternal()
    }

    private fun stopAndCleanupInternal() {
        mainHandler.removeCallbacks(meterRunnable)
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentFile?.let { runCatching { it.delete() } }
        currentFile = null
        _isRecording.value = false
        _elapsedMs.value = 0L
        _liveAmplitudes.value = emptyList()
    }
}

class VoicePlayerManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var activeTempFile: File? = null
    private var currentClipId: String? = null
    private var playbackSpeed: Float = 1f
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _playingClipId = MutableStateFlow<String?>(null)
    val playingClipId: StateFlow<String?> = _playingClipId.asStateFlow()

    private val _playbackState = MutableStateFlow(VoicePlaybackState())
    val playbackState: StateFlow<VoicePlaybackState> = _playbackState.asStateFlow()

    private val progressRunnable = object : Runnable {
        override fun run() {
            val player = mediaPlayer ?: return
            val id = currentClipId ?: return
            val isPlayingNow = runCatching { player.isPlaying }.getOrDefault(false)
            if (isPlayingNow) {
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                val dur = runCatching { player.duration.toLong() }.getOrDefault(_playbackState.value.durationMs)
                _playbackState.value = VoicePlaybackState(
                    clipId = id,
                    isPlaying = true,
                    positionMs = pos.coerceAtLeast(0L),
                    durationMs = dur.coerceAtLeast(0L),
                    speed = playbackSpeed
                )
                mainHandler.postDelayed(this, 60L)
            }
        }
    }

    fun togglePlayback(clipId: String, audioB64: String) {
        val player = mediaPlayer
        if (currentClipId == clipId && player != null) {
            val isPlayingNow = runCatching { player.isPlaying }.getOrDefault(false)
            if (isPlayingNow) {
                runCatching { player.pause() }
                mainHandler.removeCallbacks(progressRunnable)
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(_playbackState.value.positionMs)
                _playingClipId.value = null
                _playbackState.value = _playbackState.value.copy(
                    clipId = clipId,
                    isPlaying = false,
                    positionMs = pos
                )
            } else {
                applySpeed(player, playbackSpeed)
                runCatching { player.start() }
                _playingClipId.value = clipId
                _playbackState.value = _playbackState.value.copy(
                    clipId = clipId,
                    isPlaying = true
                )
                mainHandler.post(progressRunnable)
            }
            return
        }
        startFresh(clipId, audioB64, seekFraction = 0f)
    }

    fun seekTo(clipId: String, audioB64: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val player = mediaPlayer
        if (currentClipId == clipId && player != null) {
            val dur = runCatching { player.duration.toLong() }.getOrDefault(_playbackState.value.durationMs)
            val targetMs = (dur * clamped).toInt().coerceIn(0, dur.toInt().coerceAtLeast(0))
            runCatching { player.seekTo(targetMs) }
            _playbackState.value = _playbackState.value.copy(
                clipId = clipId,
                positionMs = targetMs.toLong(),
                durationMs = dur
            )
        } else {
            startFresh(clipId, audioB64, seekFraction = clamped)
        }
    }

    fun cycleSpeed(): Float {
        playbackSpeed = when (playbackSpeed) {
            1f -> 1.5f
            1.5f -> 2f
            else -> 1f
        }
        mediaPlayer?.let { player ->
            val wasPlaying = runCatching { player.isPlaying }.getOrDefault(false)
            applySpeed(player, playbackSpeed)
            if (!wasPlaying) {
                runCatching { player.pause() }
            }
        }
        _playbackState.value = _playbackState.value.copy(speed = playbackSpeed)
        return playbackSpeed
    }

    private fun startFresh(clipId: String, audioB64: String, seekFraction: Float) {
        stop()
        runCatching {
            val bytes = Base64.decode(audioB64, Base64.DEFAULT)
            if (bytes.isEmpty()) return
            val tempFile = File(context.cacheDir, "kith_play_${clipId.hashCode()}.m4a")
            tempFile.writeBytes(bytes)
            val player = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    mainHandler.removeCallbacks(progressRunnable)
                    val dur = runCatching { duration.toLong() }.getOrDefault(_playbackState.value.durationMs)
                    _playingClipId.value = null
                    _playbackState.value = VoicePlaybackState(
                        clipId = null,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = dur,
                        speed = playbackSpeed
                    )
                    cleanupPlayerInternal()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepare()
                if (seekFraction > 0f && duration > 0) {
                    seekTo((duration * seekFraction).toInt().coerceIn(0, duration))
                }
                applySpeed(this, playbackSpeed)
                start()
            }
            mediaPlayer = player
            activeTempFile = tempFile
            currentClipId = clipId
            _playingClipId.value = clipId
            _playbackState.value = VoicePlaybackState(
                clipId = clipId,
                isPlaying = true,
                positionMs = (player.duration * seekFraction).toLong(),
                durationMs = player.duration.toLong().coerceAtLeast(0L),
                speed = playbackSpeed
            )
            mainHandler.post(progressRunnable)
        }.onFailure {
            stop()
        }
    }

    private fun applySpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                player.playbackParams = player.playbackParams.setSpeed(speed)
            }
        }
    }

    private fun cleanupPlayerInternal() {
        mainHandler.removeCallbacks(progressRunnable)
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        activeTempFile?.let { runCatching { it.delete() } }
        activeTempFile = null
        currentClipId = null
    }

    fun stop() {
        cleanupPlayerInternal()
        _playingClipId.value = null
        _playbackState.value = VoicePlaybackState(speed = playbackSpeed)
    }
}
