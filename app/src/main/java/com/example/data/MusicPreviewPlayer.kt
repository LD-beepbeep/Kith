package com.example.data

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MusicPreviewState(
    val activeKey: String? = null,
    val isBuffering: Boolean = false,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val errorMessage: String? = null
)

/**
 * Shared singleton audio preview player for Deezer 30-second MP3 streams.
 * Ensures only one preview plays at a time across the Feed, Moments, and Profiles.
 */
object MusicPreviewPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var lookupJob: Job? = null

    private val _state = MutableStateFlow(MusicPreviewState())
    val state: StateFlow<MusicPreviewState> = _state.asStateFlow()

    fun toggleTrackPreview(
        trackKey: String,
        title: String,
        artist: String,
        directPreviewUrl: String? = null,
        trackId: String? = null
    ) {
        val current = _state.value
        if (current.activeKey == trackKey && (current.isPlaying || current.isBuffering)) {
            stop()
            return
        }
        stop()

        _state.value = MusicPreviewState(
            activeKey = trackKey,
            isBuffering = true,
            isPlaying = false,
            progress = 0f
        )

        lookupJob = scope.launch {
            val streamUrl = if (!directPreviewUrl.isNullOrBlank()) {
                directPreviewUrl
            } else {
                MusicSearchClient.findPreviewForTrack(title, artist, trackId = trackId)
            }

            if (_state.value.activeKey != trackKey) return@launch

            if (streamUrl.isNullOrBlank()) {
                _state.value = MusicPreviewState(errorMessage = "Preview unavailable for this track")
                return@launch
            }

            startStream(trackKey, streamUrl)
        }
    }

    private fun startStream(trackKey: String, streamUrl: String) {
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(streamUrl)
                setOnPreparedListener { mp ->
                    if (_state.value.activeKey != trackKey) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    mp.start()
                    _state.value = MusicPreviewState(
                        activeKey = trackKey,
                        isBuffering = false,
                        isPlaying = true,
                        progress = 0f
                    )
                    startProgressTicker(trackKey, mp)
                }
                setOnCompletionListener {
                    if (_state.value.activeKey == trackKey) {
                        stop()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (_state.value.activeKey == trackKey) {
                        stop()
                        _state.value = MusicPreviewState(errorMessage = "Could not play preview")
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure {
            stop()
            _state.value = MusicPreviewState(errorMessage = "Could not play preview")
        }
    }

    private fun startProgressTicker(trackKey: String, player: MediaPlayer) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && _state.value.activeKey == trackKey) {
                val dur = runCatching { player.duration }.getOrDefault(0)
                val pos = runCatching { player.currentPosition }.getOrDefault(0)
                if (dur > 0) {
                    _state.value = _state.value.copy(progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                }
                delay(160L)
            }
        }
    }

    fun stop() {
        lookupJob?.cancel()
        lookupJob = null
        progressJob?.cancel()
        progressJob = null
        val old = mediaPlayer
        mediaPlayer = null
        if (old != null) {
            runCatching { if (old.isPlaying) old.stop() }
            runCatching { old.release() }
        }
        _state.value = MusicPreviewState()
    }
}
