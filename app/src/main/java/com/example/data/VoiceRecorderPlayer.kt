package com.example.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class RecordedVoiceClip(
    val base64: String,
    val durationMs: Long
)

class VoiceRecorderManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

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
                setAudioEncodingBitRate(24_000)
                setAudioSamplingRate(16_000)
                setMaxDuration(20_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outFile
            startTimeMs = System.currentTimeMillis()
            _isRecording.value = true
        }.onFailure {
            stopAndCleanupInternal()
        }
    }

    fun stopRecording(): Result<RecordedVoiceClip> {
        return runCatching {
            val file = currentFile ?: error("No active voice recording.")
            val durationMs = (System.currentTimeMillis() - startTimeMs).coerceIn(400L, 20_000L)
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            recorder = null
            _isRecording.value = false

            val bytes = file.readBytes()
            runCatching { file.delete() }
            currentFile = null

            require(bytes.isNotEmpty()) { "Voice recording was empty." }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            require(b64.length <= 178_000) { "Voice clip is too long. Try keeping it under 18 seconds." }
            RecordedVoiceClip(base64 = b64, durationMs = durationMs)
        }.onFailure {
            cancelRecording()
        }
    }

    fun cancelRecording() {
        stopAndCleanupInternal()
    }

    private fun stopAndCleanupInternal() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentFile?.let { runCatching { it.delete() } }
        currentFile = null
        _isRecording.value = false
    }
}

class VoicePlayerManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    private val _playingClipId = MutableStateFlow<String?>(null)
    val playingClipId: StateFlow<String?> = _playingClipId.asStateFlow()

    fun togglePlayback(clipId: String, audioB64: String) {
        if (_playingClipId.value == clipId) {
            stop()
            return
        }
        stop()
        runCatching {
            val bytes = Base64.decode(audioB64, Base64.DEFAULT)
            if (bytes.isEmpty()) return
            val tempFile = File(context.cacheDir, "kith_play_${clipId.hashCode()}.m4a")
            tempFile.writeBytes(bytes)
            val player = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    _playingClipId.value = null
                    runCatching { release() }
                    mediaPlayer = null
                    runCatching { tempFile.delete() }
                }
                setOnErrorListener { _, _, _ ->
                    _playingClipId.value = null
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playingClipId.value = clipId
        }.onFailure {
            stop()
        }
    }

    fun stop() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _playingClipId.value = null
    }
}
