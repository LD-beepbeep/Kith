package com.example.data

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log
import android.view.Surface
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.Condition
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Hardware-accelerated video transcoder and resizer using MediaCodec + EGL14/GLES20 Surface-to-Surface
 * rendering and MediaMuxer MP4 packaging with AAC audio passthrough.
 */
internal object VideoTranscoder {
    private const val TAG = "VideoTranscoder"
    private const val TIMEOUT_US = 2_000L
    // Cap frame rate to ~24-30fps so 60fps/120fps phone videos transcode 2x-4x faster
    private const val MIN_FRAME_INTERVAL_US = 33_000L

    fun transcodeAndResize(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        targetWidth: Int,
        targetHeight: Int,
        targetBitrateBps: Int,
        maxDurationMs: Long,
        estimatedDurationMs: Long = maxDurationMs,
        onProgress: (Float) -> Unit = {}
    ): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var eglState: EglCodecSurface? = null
        var decodeSurface: Surface? = null
        var surfaceTexture: SurfaceTexture? = null
        var frameThread: HandlerThread? = null
        var muxerStarted = false

        return try {
            extractor.setDataSource(context, sourceUri, null)
            var videoTrackIdx = -1
            var audioTrackIdx = -1
            var videoFormat: MediaFormat? = null
            var audioFormat: MediaFormat? = null

            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (videoTrackIdx == -1 && mime.startsWith("video/")) {
                    videoTrackIdx = i
                    videoFormat = fmt
                } else if (audioTrackIdx == -1 && mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    audioFormat = fmt
                }
            }

            if (videoTrackIdx == -1 || videoFormat == null) return false
            val videoMime = videoFormat.getString(MediaFormat.KEY_MIME) ?: return false

            val encoderFormat = MediaFormat.createVideoFormat(
                MediaFormat.MIMETYPE_VIDEO_AVC,
                targetWidth,
                targetHeight
            ).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, targetBitrateBps)
                setInteger(MediaFormat.KEY_FRAME_RATE, 24)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 3)
                setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
                // Optional fast-encode hints (retried without these if a device codec rejects them)
                setInteger(MediaFormat.KEY_OPERATING_RATE, Short.MAX_VALUE.toInt())
                setInteger(MediaFormat.KEY_PRIORITY, 0)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                try {
                    configure(encoderFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                } catch (hintErr: Exception) {
                    Log.w(TAG, "Encoder rejected fast hints (${hintErr.message}); retrying standard config")
                    val safeFormat = MediaFormat.createVideoFormat(
                        MediaFormat.MIMETYPE_VIDEO_AVC,
                        targetWidth,
                        targetHeight
                    ).apply {
                        setInteger(
                            MediaFormat.KEY_COLOR_FORMAT,
                            MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                        )
                        setInteger(MediaFormat.KEY_BIT_RATE, targetBitrateBps)
                        setInteger(MediaFormat.KEY_FRAME_RATE, 24)
                        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 3)
                    }
                    configure(safeFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                }
            }
            val encoderInputSurface = encoder.createInputSurface()
            encoder.start()

            eglState = EglCodecSurface(encoderInputSurface)
            eglState.makeCurrent()
            val renderer = Texture2dProgram()
            val texId = renderer.createOesTexture()
            surfaceTexture = SurfaceTexture(texId)
            frameThread = HandlerThread("kith_video_frame_cb").apply { start() }
            val frameHandler = Handler(frameThread.looper)
            val frameLock = ReentrantLock()
            val frameCondition = frameLock.newCondition()
            val frameAvailable = AtomicBoolean(false)
            surfaceTexture.setOnFrameAvailableListener({
                frameLock.withLock {
                    frameAvailable.set(true)
                    frameCondition.signalAll()
                }
            }, frameHandler)
            decodeSurface = Surface(surfaceTexture)

            decoder = MediaCodec.createDecoderByType(videoMime).apply {
                configure(videoFormat, decodeSurface, null, 0)
                start()
            }

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).apply {
                // Orientation is normalized when Texture2dProgram applies SurfaceTexture's transform matrix
                setOrientationHint(0)
            }

            extractor.selectTrack(videoTrackIdx)
            val maxDurationUs = maxDurationMs * 1000L

            var muxerVideoTrack = -1
            var muxerAudioTrack = -1
            var extractorDone = false
            var decoderDone = false
            var encoderDone = false
            val decoderBufferInfo = MediaCodec.BufferInfo()
            val encoderBufferInfo = MediaCodec.BufferInfo()
            val stMatrix = FloatArray(16)
            val pendingAudioSamples = mutableListOf<Pair<ByteBuffer, MediaCodec.BufferInfo>>()
            var lastRenderedPtsUs = -MIN_FRAME_INTERVAL_US
            val progressDenomUs = (if (estimatedDurationMs > 0L) minOf(estimatedDurationMs, maxDurationMs) else maxDurationMs) * 1000L
            var lastReportedPct = -1
            var consecutiveTimeouts = 0
            var eosDrainMisses = 0
            val transcodeDeadlineNs = System.nanoTime() + TimeUnit.SECONDS.toNanos(75L)

            val audioMime = audioFormat?.getString(MediaFormat.KEY_MIME)
            if (audioTrackIdx >= 0 && audioFormat != null && audioMime == MediaFormat.MIMETYPE_AUDIO_AAC) {
                runCatching {
                    muxerAudioTrack = muxer.addTrack(audioFormat)
                }.onFailure {
                    muxerAudioTrack = -1
                }
            }

            while (!encoderDone) {
                if (System.nanoTime() > transcodeDeadlineNs) {
                    Log.w(TAG, "Transcode wall-clock budget exceeded; falling back to fast copy")
                    return false
                }
                if (!extractorDone) {
                    val inIdx = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            val sampleTime = extractor.sampleTime
                            if (sampleSize < 0 || sampleTime > maxDurationUs) {
                                decoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                extractorDone = true
                            } else {
                                decoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    sampleSize,
                                    sampleTime,
                                    extractor.sampleFlags
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                var decoderOutputAvailable = !decoderDone
                while (decoderOutputAvailable) {
                    val outIdx = decoder.dequeueOutputBuffer(decoderBufferInfo, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> decoderOutputAvailable = false
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                        outIdx < 0 -> Unit
                        else -> {
                            val isEos = (decoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            val ptsUs = decoderBufferInfo.presentationTimeUs
                            val withinFpsCap = (ptsUs - lastRenderedPtsUs) >= MIN_FRAME_INTERVAL_US
                            val doRender = decoderBufferInfo.size > 0 && !isEos && withinFpsCap
                            decoder.releaseOutputBuffer(outIdx, doRender)

                            if (doRender) {
                                val received = awaitFrame(frameLock, frameCondition, frameAvailable)
                                if (received) {
                                    consecutiveTimeouts = 0
                                    lastRenderedPtsUs = ptsUs
                                    surfaceTexture.updateTexImage()
                                    surfaceTexture.getTransformMatrix(stMatrix)
                                    GLES20.glViewport(0, 0, targetWidth, targetHeight)
                                    renderer.drawFrame(texId, stMatrix)
                                    eglState.setPresentationTime(ptsUs * 1000L)
                                    eglState.swapBuffers()
                                    if (progressDenomUs > 0L) {
                                        val pct = ((ptsUs.toFloat() / progressDenomUs.toFloat()) * 100f).toInt().coerceIn(0, 99)
                                        if (pct - lastReportedPct >= 3) {
                                            lastReportedPct = pct
                                            onProgress(pct / 100f)
                                        }
                                    }
                                } else {
                                    consecutiveTimeouts++
                                    if (consecutiveTimeouts >= 3) {
                                        Log.w(TAG, "Too many SurfaceTexture timeouts; aborting transcode for fast fallback")
                                        return false
                                    }
                                }
                            }

                            if (isEos) {
                                encoder.signalEndOfInputStream()
                                decoderDone = true
                                decoderOutputAvailable = false
                            }
                        }
                    }

                    // Drain encoder packets frequently so surface queue never stalls
                    var drainEncoder = true
                    while (drainEncoder) {
                        val encIdx = encoder.dequeueOutputBuffer(encoderBufferInfo, 0L)
                        when {
                            encIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> drainEncoder = false
                            encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                if (!muxerStarted) {
                                    muxerVideoTrack = muxer.addTrack(encoder.outputFormat)
                                    muxer.start()
                                    muxerStarted = true
                                }
                            }
                            encIdx < 0 -> Unit
                            else -> {
                                val encodedBuf = encoder.getOutputBuffer(encIdx)
                                if (encodedBuf != null) {
                                    if ((encoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                        encoderBufferInfo.size = 0
                                    }
                                    if (encoderBufferInfo.size > 0 && muxerStarted && muxerVideoTrack >= 0) {
                                        encodedBuf.position(encoderBufferInfo.offset)
                                        encodedBuf.limit(encoderBufferInfo.offset + encoderBufferInfo.size)
                                        muxer.writeSampleData(muxerVideoTrack, encodedBuf, encoderBufferInfo)
                                    }
                                }
                                encoder.releaseOutputBuffer(encIdx, false)
                                if ((encoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    encoderDone = true
                                    drainEncoder = false
                                }
                            }
                        }
                    }
                    if (!decoderOutputAvailable && decoderDone && !encoderDone) {
                        // Continue draining remaining encoder output until EOS arrives
                        val encIdx = encoder.dequeueOutputBuffer(encoderBufferInfo, TIMEOUT_US)
                        if (encIdx >= 0) {
                            val encodedBuf = encoder.getOutputBuffer(encIdx)
                            if (encodedBuf != null) {
                                if ((encoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                    encoderBufferInfo.size = 0
                                }
                                if (encoderBufferInfo.size > 0 && muxerStarted && muxerVideoTrack >= 0) {
                                    encodedBuf.position(encoderBufferInfo.offset)
                                    encodedBuf.limit(encoderBufferInfo.offset + encoderBufferInfo.size)
                                    muxer.writeSampleData(muxerVideoTrack, encodedBuf, encoderBufferInfo)
                                }
                            }
                            encoder.releaseOutputBuffer(encIdx, false)
                            if ((encoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                encoderDone = true
                            }
                        } else if (encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED && !muxerStarted) {
                            muxerVideoTrack = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        } else if (encIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                            eosDrainMisses++
                            if (eosDrainMisses >= 40) {
                                Log.w(TAG, "Encoder EOS drain timed out; finishing with available frames")
                                encoderDone = true
                            }
                        }
                    }
                }
            }

            // Passthrough audio samples up to maxDurationUs
            if (muxerStarted && muxerAudioTrack >= 0 && audioTrackIdx >= 0) {
                extractor.unselectTrack(videoTrackIdx)
                extractor.selectTrack(audioTrackIdx)
                extractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                val audioBuf = ByteBuffer.allocateDirect(512 * 1024)
                val audioInfo = MediaCodec.BufferInfo()
                while (true) {
                    val size = extractor.readSampleData(audioBuf, 0)
                    if (size < 0) break
                    val pts = extractor.sampleTime
                    if (pts > maxDurationUs) break
                    audioInfo.offset = 0
                    audioInfo.size = size
                    audioInfo.presentationTimeUs = pts
                    audioInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxerAudioTrack, audioBuf, audioInfo)
                    extractor.advance()
                }
            }
            pendingAudioSamples.clear()

            if (muxerStarted) {
                muxer.stop()
            }
            muxerStarted && outputFile.exists() && outputFile.length() > 0L
        } catch (e: Exception) {
            Log.w(TAG, "Hardware resize/transcode fell back due to: ${e.message}")
            runCatching { outputFile.delete() }
            false
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { decodeSurface?.release() }
            runCatching { surfaceTexture?.release() }
            runCatching { frameThread?.quitSafely() }
            runCatching { eglState?.release() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun awaitFrame(
        lock: ReentrantLock,
        condition: Condition,
        frameAvailable: AtomicBoolean
    ): Boolean {
        lock.withLock {
            val deadlineNs = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(400L)
            while (!frameAvailable.get()) {
                val remainingNs = deadlineNs - System.nanoTime()
                if (remainingNs <= 0L) return false
                runCatching { condition.awaitNanos(remainingNs) }
            }
            frameAvailable.set(false)
            return true
        }
    }
}

private class EglCodecSurface(private var surface: Surface?) {
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

    init {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        require(eglDisplay != EGL14.EGL_NO_DISPLAY) { "Unable to get EGL14 display" }
        val version = IntArray(2)
        require(EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) { "Unable to initialize EGL14" }

        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            0x3142, 1, // EGL_RECORDABLE_ANDROID
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, configs.size, numConfigs, 0)
        val config = configs[0] ?: error("No suitable EGLConfig found")

        val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, surface, surfaceAttribs, 0)
        require(eglSurface != EGL14.EGL_NO_SURFACE) { "Failed to create EGL window surface" }
    }

    fun makeCurrent() {
        EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
    }

    fun setPresentationTime(nsecs: Long) {
        EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, nsecs)
    }

    fun swapBuffers() {
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
    }

    fun release() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
            EGL14.eglDestroyContext(eglDisplay, eglContext)
            EGL14.eglReleaseThread()
            EGL14.eglTerminate(eglDisplay)
        }
        surface?.release()
        surface = null
        eglDisplay = EGL14.EGL_NO_DISPLAY
        eglContext = EGL14.EGL_NO_CONTEXT
        eglSurface = EGL14.EGL_NO_SURFACE
    }
}

private class Texture2dProgram {
    private val vertexData: FloatBuffer = ByteBuffer.allocateDirect(TRIANGLE_VERTICES.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(TRIANGLE_VERTICES)
            position(0)
        }

    private val mvpMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val programId: Int
    private val aPositionLoc: Int
    private val aTextureLoc: Int
    private val uMvpLoc: Int
    private val uStMatrixLoc: Int

    init {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vShader)
            GLES20.glAttachShader(prog, fShader)
            GLES20.glLinkProgram(prog)
        }
        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aTextureLoc = GLES20.glGetAttribLocation(programId, "aTextureCoord")
        uMvpLoc = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uStMatrixLoc = GLES20.glGetUniformLocation(programId, "uSTMatrix")
    }

    fun createOesTexture(): Int {
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        val id = tex[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, id)
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR.toFloat())
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR.toFloat())
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        return id
    }

    fun drawFrame(texId: Int, stMatrix: FloatArray) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(programId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texId)

        vertexData.position(0)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 20, vertexData)
        GLES20.glEnableVertexAttribArray(aPositionLoc)

        vertexData.position(3)
        GLES20.glVertexAttribPointer(aTextureLoc, 2, GLES20.GL_FLOAT, false, 20, vertexData)
        GLES20.glEnableVertexAttribArray(aTextureLoc)

        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uStMatrixLoc, 1, false, stMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private companion object {
        val TRIANGLE_VERTICES = floatArrayOf(
            -1.0f, -1.0f, 0f, 0f, 0f,
            1.0f, -1.0f, 0f, 1f, 0f,
            -1.0f, 1.0f, 0f, 0f, 1f,
            1.0f, 1.0f, 0f, 1f, 1f
        )

        const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uSTMatrix;
            attribute vec4 aPosition;
            attribute vec4 aTextureCoord;
            varying vec2 vTextureCoord;
            void main() {
                gl_Position = uMVPMatrix * aPosition;
                vTextureCoord = (uSTMatrix * aTextureCoord).xy;
            }
        """

        const val FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vTextureCoord;
            uniform samplerExternalOES sTexture;
            void main() {
                gl_FragColor = texture2D(sTexture, vTextureCoord);
            }
        """
    }
}
