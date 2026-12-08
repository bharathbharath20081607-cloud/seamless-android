@file:Suppress("DEPRECATION")
package com.seamless.android.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

enum class AudioRoute {
    EARPIECE,
    SPEAKER,
    BLUETOOTH,
    WIRED_HEADSET
}

/**
 * Full-duplex low-latency 16 kHz Wideband HD Voice engine engineered for:
 * 1. Direct P2P UDP sockets (20 ms frames, ultra-low latency)
 * 2. Tor v3 .onion TCP circuits & Active-Active Multipath (40 ms self-contained IMA-ADPCM frames
 *    paired with explicit DTX SID comfort packets, decoupled non-blocking outbound dispatch,
 *    128-slot sliding-window multipath deduplication, pitch-matched Autocorrelation PLC,
 *    pitch-preserving WSOLA time-scale jitter catch-up, and 3-way Bluetooth/Headset/Speaker routing).
 */
class CallAudioEngine(
    private val context: Context,
    private val onEncodedFrameReady: (sequence: Long, timestampMs: Long, payload: ByteArray) -> Unit
) {
    companion object {
        private const val TAG = "CallAudioEngine"

        const val SAMPLE_RATE_HZ = 16_000
        const val TOR_FRAME_DURATION_MS = 40
        const val P2P_FRAME_DURATION_MS = 20

        const val TOR_SAMPLES_PER_FRAME = (SAMPLE_RATE_HZ * TOR_FRAME_DURATION_MS) / 1000 // 640 samples
        const val P2P_SAMPLES_PER_FRAME = (SAMPLE_RATE_HZ * P2P_FRAME_DURATION_MS) / 1000 // 320 samples

        // Explicit 6-byte DTX Comfort-Noise (SID) marker (stepIndex=0xFE is impossible in valid 0..88 ADPCM)
        internal val DTX_SID_MARKER_BYTE: Byte = 0xFE.toByte()
        private const val DEDUP_WINDOW_SIZE = 128
        private const val DEDUP_WINDOW_MASK = DEDUP_WINDOW_SIZE - 1
        private const val UNDERRUN_DECAY_WINDOW_MS = 10_000L

        internal class MicDspState {
            var prevX: Float = 0f
            var prevY: Float = 0f
            var envelope: Float = 0f
        }

        internal fun encodeDtxSidFrame(): ByteArray = byteArrayOf(
            0x00, 0x00, DTX_SID_MARKER_BYTE, 0x00, 0x00, 0x00
        )

        internal fun isDtxSidFrame(data: ByteArray): Boolean =
            data.size == 6 && data[2] == DTX_SID_MARKER_BYTE

        /**
         * Applies a 1st-order ~82 Hz DC-blocking high-pass filter plus optional smooth Hermite
         * speech gain (skipped to unity when hardware AutomaticGainControl is already active to avoid pumping).
         */
        internal fun applyDcBlockAndSmoothSpeechGain(
            pcm: ShortArray,
            length: Int,
            state: MicDspState = MicDspState(),
            hardwareAgcActive: Boolean = false
        ) {
            for (i in 0 until length) {
                val x = pcm[i].toFloat()
                val hp = x - state.prevX + 0.968f * state.prevY
                state.prevX = x
                state.prevY = hp

                val gain = if (hardwareAgcActive) {
                    1.0f
                } else {
                    val mag = abs(hp)
                    state.envelope = 0.94f * state.envelope + 0.06f * mag
                    val t = (state.envelope / 140f).coerceIn(0f, 1f)
                    val smoothT = t * t * (3f - 2f * t)
                    0.55f + (1.62f - 0.55f) * smoothT
                }

                val boosted = hp * gain
                val absBoosted = abs(boosted)
                val limited = if (absBoosted > 22_000f) {
                    val over = absBoosted - 22_000f
                    val comp = 22_000f + (over / (1f + over / 10_767f))
                    if (boosted >= 0f) comp else -comp
                } else {
                    boosted
                }
                pcm[i] = limited.toInt().coerceIn(-32767, 32767).toShort()
            }
        }

        /**
         * Estimates the fundamental voice pitch period in samples [40..200] (80 Hz - 400 Hz at 16 kHz)
         * using normalized autocorrelation over the trailing window.
         */
        internal fun estimatePitchPeriod(pcm: ShortArray, minLag: Int = 40, maxLag: Int = 200): Int {
            val n = pcm.size
            val clampedMax = min(maxLag, n / 2)
            if (clampedMax <= minLag) return minLag.coerceAtMost(n / 2).coerceAtLeast(16)
            val win = min(160, n - clampedMax)
            if (win < 32) return 80
            val startA = n - win

            var energyA = 0.0
            for (i in 0 until win) {
                val v = pcm[startA + i].toDouble()
                energyA += v * v
            }
            if (energyA < 1e-3) return 80

            var bestLag = 80.coerceIn(minLag, clampedMax)
            var bestCorr = -1.0
            for (lag in minLag..clampedMax) {
                val startB = startA - lag
                var dot = 0.0
                var energyB = 0.0
                for (i in 0 until win) {
                    val a = pcm[startA + i].toDouble()
                    val b = pcm[startB + i].toDouble()
                    dot += a * b
                    energyB += b * b
                }
                if (energyB > 1e-3) {
                    val corr = dot / sqrt(energyA * energyB)
                    if (corr > bestCorr) {
                        bestCorr = corr
                        bestLag = lag
                    }
                }
            }
            return if (bestCorr > 0.30) bestLag else 80.coerceIn(minLag, clampedMax)
        }

        /**
         * Pitch-preserving WSOLA (Waveform Similarity Overlap-Add) time-compression.
         * Removes exactly one pitch period T using linear cross-fade so jitter backlog drains
         * without chipmunk pitch-shift or click artifacts.
         */
        internal fun wsolaTimeCompressPcm(input: ShortArray): ShortArray {
            val n = input.size
            if (n < 160) return input
            val period = estimatePitchPeriod(input, minLag = 40, maxLag = min(160, n / 3))
            if (period <= 0 || period >= n / 2) return input

            val outSize = n - period
            val out = ShortArray(outSize)
            val cutStart = (outSize / 2).coerceAtLeast(1)
            val overlapLen = min(period, min(cutStart, outSize - cutStart)).coerceAtLeast(16)
            val fadeStart = (cutStart - overlapLen / 2).coerceAtLeast(0)
            val safeOverlap = min(overlapLen, outSize - fadeStart)

            // Copy prefix before overlap
            System.arraycopy(input, 0, out, 0, fadeStart)

            // Cross-fade input[fadeStart + j] -> input[fadeStart + period + j]
            for (j in 0 until safeOverlap) {
                val w = j.toFloat() / safeOverlap.toFloat()
                val s1 = input[fadeStart + j].toFloat()
                val s2 = input[fadeStart + period + j].toFloat()
                out[fadeStart + j] = (s1 * (1f - w) + s2 * w).toInt().coerceIn(-32767, 32767).toShort()
            }

            // Copy remaining tail shifted left by one pitch period
            val dstTail = fadeStart + safeOverlap
            val srcTail = dstTail + period
            val tailLen = outSize - dstTail
            if (tailLen > 0 && srcTail + tailLen <= n) {
                System.arraycopy(input, srcTail, out, dstTail, tailLen)
            }
            return out
        }

        /**
         * Autocorrelation pitch-matched Packet Loss Concealment (PLC).
         * Repeats the final estimated pitch cycle with smooth boundary cross-fade, gradual
         * exponential attenuation, and subtle -66 dBFS comfort noise floor.
         */
        internal fun synthesizePitchMatchedPlc(
            previousPcm: ShortArray,
            plcIndex: Int,
            noiseSeed: Int
        ): ShortArray {
            val n = previousPcm.size
            if (n == 0) return ShortArray(0)
            val attenuation = when (plcIndex) {
                1 -> 0.72f
                2 -> 0.45f
                else -> 0.24f
            }
            val period = estimatePitchPeriod(previousPcm, minLag = 40, maxLag = min(200, n / 2))
                .coerceIn(1, n)
            val cycleStart = n - period
            val out = ShortArray(n)
            var seed = noiseSeed
            val blendLen = min(16, period)
            val prevLast = previousPcm[n - 1].toFloat()

            for (i in 0 until n) {
                val srcSample = previousPcm[cycleStart + (i % period)].toFloat()
                val blended = if (i < blendLen) {
                    val alpha = (i + 1).toFloat() / (blendLen + 1).toFloat()
                    prevLast * (1f - alpha) + srcSample * alpha
                } else {
                    srcSample
                }
                val env = attenuation * (1f - (i.toFloat() / n) * 0.28f)
                seed = seed * 1664525 + 1013904223
                val cng = ((seed ushr 26) and 0x1F) - 16
                out[i] = ((blended * env).toInt() + cng).coerceIn(-32767, 32767).toShort()
            }
            return out
        }
    }

    private data class OutboundEncodedFrame(
        val sequence: Long,
        val timestampMs: Long,
        val payload: ByteArray
    )

    private data class QueuedAudioFrame(
        val sequence: Long,
        val timestampMs: Long,
        val pcm: ShortArray,
        val voiceLevel: Float,
        val isDtxSid: Boolean = false,
        val receivedAtMs: Long = System.currentTimeMillis()
    ) : Comparable<QueuedAudioFrame> {
        override fun compareTo(other: QueuedAudioFrame): Int = this.sequence.compareTo(other.sequence)
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    private val running = AtomicBoolean(false)
    private val ioRunning = AtomicBoolean(false)
    @Volatile
    private var lastPlayedSequence: Long = -1L
    private val muted = AtomicBoolean(false)
    private val focusDucked = AtomicBoolean(false)
    private val speakerphone = AtomicBoolean(false)
    private val useDirectP2pFraming = AtomicBoolean(false)
    private val deviceIoSuspended = AtomicBoolean(false)

    @Volatile private var captureThread: Thread? = null
    @Volatile private var dispatchThread: Thread? = null
    @Volatile private var playbackThread: Thread? = null
    @Volatile private var hardwareAgcEnabled = false
    private val outboundQueue = ArrayBlockingQueue<OutboundEncodedFrame>(8)

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var gainControl: AutomaticGainControl? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var proximityWakeLock: PowerManager.WakeLock? = null
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerphone: Boolean = false
    private var lastTransitMs: Long = Long.MIN_VALUE
    @Volatile private var rfc3550JitterMs: Double = 0.0

    private val _audioRoute = MutableStateFlow(AudioRoute.EARPIECE)
    val audioRoute: StateFlow<AudioRoute> = _audioRoute.asStateFlow()

    private val _availableRoutes = MutableStateFlow(setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER))
    val availableRoutes: StateFlow<Set<AudioRoute>> = _availableRoutes.asStateFlow()

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                focusDucked.set(true)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                focusDucked.set(false)
                if (running.get()) {
                    runCatching { audioManager.mode = AudioManager.MODE_IN_COMMUNICATION }
                    setAudioRoute(_audioRoute.value)
                }
            }
        }
    }

    private val outboundSequence = AtomicLong(0L)
    private val jitterQueue = PriorityBlockingQueue<QueuedAudioFrame>(64)
    private val dedupLock = Any()
    private val recentSequences = LongArray(DEDUP_WINDOW_SIZE) { -1L }

    private val _localVoiceLevel = MutableStateFlow(0f)
    val localVoiceLevel: StateFlow<Float> = _localVoiceLevel.asStateFlow()

    private val _remoteVoiceLevel = MutableStateFlow(0f)
    val remoteVoiceLevel: StateFlow<Float> = _remoteVoiceLevel.asStateFlow()

    private val _jitterBufferMs = MutableStateFlow(0)
    val jitterBufferMs: StateFlow<Int> = _jitterBufferMs.asStateFlow()

    private val _estimatedOneWayLatencyMs = MutableStateFlow(0)
    val estimatedOneWayLatencyMs: StateFlow<Int> = _estimatedOneWayLatencyMs.asStateFlow()

    fun currentJitterMs(): Double = rfc3550JitterMs

    fun start(initialSpeakerphone: Boolean = false, isDirectP2p: Boolean = false): Boolean {
        if (!running.compareAndSet(false, true)) return true

        muted.set(false)
        focusDucked.set(false)
        speakerphone.set(initialSpeakerphone)
        useDirectP2pFraming.set(isDirectP2p)
        outboundSequence.set(0L)
        lastPlayedSequence = -1L
        outboundQueue.clear()
        jitterQueue.clear()
        synchronized(dedupLock) {
            recentSequences.fill(-1L)
            lastTransitMs = Long.MIN_VALUE
            rfc3550JitterMs = 0.0
        }

        try {
            refreshAvailableRoutes()
            configureAudioSession(initialSpeakerphone)
            updateProximityLock(_audioRoute.value)

            if (!openDeviceIo(initialSpeakerphone)) {
                running.set(false)
                releaseProximityLock()
                restoreAudioSession()
                return false
            }

            Log.i(TAG, "🎙️ CallAudioEngine started (sampleRate=${SAMPLE_RATE_HZ}Hz, route=${_audioRoute.value}, directP2P=$isDirectP2p)")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start CallAudioEngine: ${e.message}", e)
            stop()
            return false
        }
    }

    fun suspendDeviceIo() {
        if (!running.get() || deviceIoSuspended.getAndSet(true)) return
        closeDeviceIo()
        Log.i(TAG, "⏸️ CallAudioEngine device I/O suspended")
    }

    fun resumeDeviceIo(): Boolean {
        if (!running.get() || !deviceIoSuspended.getAndSet(false)) return running.get()
        jitterQueue.clear()
        outboundQueue.clear()
        synchronized(dedupLock) { recentSequences.fill(-1L) }
        val ok = try {
            openDeviceIo(speakerphone.get())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to resume CallAudioEngine I/O: ${e.message}", e)
            false
        }
        Log.i(TAG, "▶️ CallAudioEngine device I/O resumed=$ok")
        return ok
    }

    private fun openDeviceIo(initialSpeakerphone: Boolean): Boolean {
        val minRecordBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(P2P_SAMPLES_PER_FRAME * 4)

        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minRecordBuf * 2
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return false
        }
        audioRecord = record
        attachHardwareDsp(record.audioSessionId)

        val minTrackBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(P2P_SAMPLES_PER_FRAME * 4)

        val trackBuilder = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE_HZ)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minTrackBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            trackBuilder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
        }

        val track = trackBuilder.build()
        audioTrack = track
        ioRunning.set(true)
        record.startRecording()
        track.play()

        // Re-assert chosen communication device route after streams start (Android 12-15 HAL requirement)
        setAudioRoute(_audioRoute.value.takeIf { it != AudioRoute.EARPIECE || !initialSpeakerphone } ?: defaultRoute(initialSpeakerphone))

        dispatchThread = Thread({ runOutboundDispatchLoop() }, "SeamlessAudioDispatch").apply {
            isDaemon = true
            start()
        }
        captureThread = Thread({ runCaptureLoop(record) }, "SeamlessAudioCapture").apply {
            isDaemon = true
            start()
        }
        playbackThread = Thread({ runPlaybackLoop(track) }, "SeamlessAudioPlayback").apply {
            isDaemon = true
            start()
        }
        return true
    }

    private fun closeDeviceIo() {
        ioRunning.set(false)
        val cThread = captureThread
        val dThread = dispatchThread
        val pThread = playbackThread
        captureThread = null
        dispatchThread = null
        playbackThread = null

        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioTrack?.stop() } catch (_: Exception) {}
        outboundQueue.clear()
        dThread?.interrupt()

        val curThread = Thread.currentThread()
        if (cThread != null && cThread !== curThread) {
            try { cThread.join(350L) } catch (_: Exception) {}
        }
        if (dThread != null && dThread !== curThread) {
            try { dThread.join(250L) } catch (_: Exception) {}
        }
        if (pThread != null && pThread !== curThread) {
            try { pThread.join(350L) } catch (_: Exception) {}
        }

        jitterQueue.clear()
        outboundQueue.clear()
        _localVoiceLevel.value = 0f
        _remoteVoiceLevel.value = 0f
        _jitterBufferMs.value = 0

        try { echoCanceler?.release() } catch (_: Exception) {}
        try { noiseSuppressor?.release() } catch (_: Exception) {}
        try { gainControl?.release() } catch (_: Exception) {}
        echoCanceler = null
        noiseSuppressor = null
        gainControl = null
        hardwareAgcEnabled = false

        try { audioRecord?.release() } catch (_: Exception) {}
        audioRecord = null

        try { audioTrack?.release() } catch (_: Exception) {}
        audioTrack = null
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        deviceIoSuspended.set(false)
        closeDeviceIo()
        synchronized(dedupLock) {
            recentSequences.fill(-1L)
        }

        releaseProximityLock()
        restoreAudioSession()
        Log.i(TAG, "🛑 CallAudioEngine stopped")
    }

    fun setMuted(isMuted: Boolean) {
        muted.set(isMuted)
        if (isMuted) {
            _localVoiceLevel.value = 0f
        }
    }

    fun setSpeakerphone(enabled: Boolean) {
        val target = if (enabled) {
            AudioRoute.SPEAKER
        } else {
            val routes = refreshAvailableRoutes()
            when {
                AudioRoute.BLUETOOTH in routes -> AudioRoute.BLUETOOTH
                AudioRoute.WIRED_HEADSET in routes -> AudioRoute.WIRED_HEADSET
                else -> AudioRoute.EARPIECE
            }
        }
        setAudioRoute(target)
    }

    fun cycleAudioRoute(): AudioRoute {
        val routes = refreshAvailableRoutes()
        val order = listOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER, AudioRoute.BLUETOOTH, AudioRoute.WIRED_HEADSET)
            .filter { it in routes }
        if (order.isEmpty()) return _audioRoute.value
        val curIdx = order.indexOf(_audioRoute.value)
        val next = order[(curIdx + 1) % order.size]
        setAudioRoute(next)
        return next
    }

    fun setAudioRoute(route: AudioRoute) {
        val routes = refreshAvailableRoutes()
        val effective = if (route in routes) route else defaultRoute(route == AudioRoute.SPEAKER)
        val isSpeaker = effective == AudioRoute.SPEAKER
        speakerphone.set(isSpeaker)
        _audioRoute.value = effective

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = audioManager.availableCommunicationDevices
                val targetDevice = when (effective) {
                    AudioRoute.SPEAKER -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    AudioRoute.BLUETOOTH -> if (hasBluetoothConnectPermission()) {
                        devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }
                            ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
                    } else null
                    AudioRoute.WIRED_HEADSET -> devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                    }
                    AudioRoute.EARPIECE -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                }
                if (targetDevice != null) {
                    val ok = audioManager.setCommunicationDevice(targetDevice)
                    if (!ok) {
                        audioManager.clearCommunicationDevice()
                        audioManager.isSpeakerphoneOn = isSpeaker
                    }
                } else {
                    audioManager.clearCommunicationDevice()
                    audioManager.isSpeakerphoneOn = isSpeaker
                }
            } else {
                when (effective) {
                    AudioRoute.BLUETOOTH -> {
                        audioManager.isSpeakerphoneOn = false
                        audioManager.isBluetoothScoOn = true
                        audioManager.startBluetoothSco()
                    }
                    else -> {
                        runCatching {
                            if (audioManager.isBluetoothScoOn) {
                                audioManager.stopBluetoothSco()
                                audioManager.isBluetoothScoOn = false
                            }
                        }
                        audioManager.isSpeakerphoneOn = isSpeaker
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio route switch fallback ($effective): ${e.message}")
            runCatching { audioManager.isSpeakerphoneOn = isSpeaker }
        }
        updateProximityLock(effective)
    }

    private fun defaultRoute(preferSpeaker: Boolean): AudioRoute {
        val routes = refreshAvailableRoutes()
        return when {
            preferSpeaker -> AudioRoute.SPEAKER
            AudioRoute.BLUETOOTH in routes -> AudioRoute.BLUETOOTH
            AudioRoute.WIRED_HEADSET in routes -> AudioRoute.WIRED_HEADSET
            else -> AudioRoute.EARPIECE
        }
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun refreshAvailableRoutes(): Set<AudioRoute> {
        val routes = linkedSetOf(AudioRoute.SPEAKER)
        var hasEarpiece = false
        runCatching {
            val devices = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.availableCommunicationDevices
            } else {
                audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
            }
            devices.forEach { dev ->
                when (dev.type) {
                    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> hasEarpiece = true
                    AudioDeviceInfo.TYPE_BLE_HEADSET,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> {
                        if (hasBluetoothConnectPermission()) routes.add(AudioRoute.BLUETOOTH)
                    }
                    AudioDeviceInfo.TYPE_USB_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> routes.add(AudioRoute.WIRED_HEADSET)
                }
            }
        }
        if (hasEarpiece || routes.size == 1) {
            routes.add(AudioRoute.EARPIECE)
        }
        _availableRoutes.value = routes
        return routes
    }

    @Suppress("MissingPermission")
    fun getConnectedBluetoothName(): String? {
        if (!hasBluetoothConnectPermission()) return null
        return runCatching {
            val devices = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.availableCommunicationDevices
            } else {
                audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
            }
            devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }?.productName?.toString()?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun setDialingProximityActive(active: Boolean) {
        if (active && _audioRoute.value == AudioRoute.EARPIECE) {
            updateProximityLock(AudioRoute.EARPIECE)
        } else if (!active && !running.get()) {
            releaseProximityLock()
        }
    }

    fun setTransportMode(isDirectP2p: Boolean) {
        useDirectP2pFraming.set(isDirectP2p)
    }

    /**
     * Feed an incoming encoded IMA-ADPCM voice frame (or 6-byte DTX SID comfort frame)
     * from either Tor or Direct P2P.
     */
    fun onRemoteAudioFrame(sequence: Long, timestampMs: Long, encodedData: ByteArray) {
        if (!running.get() || encodedData.size < 6) return
        val played = lastPlayedSequence
        if (played >= 0L && sequence <= played) return

        val arrivalElapsedMs = SystemClock.elapsedRealtime()
        synchronized(dedupLock) {
            val slot = (sequence.toInt() and DEDUP_WINDOW_MASK)
            if (recentSequences[slot] == sequence) {
                return
            }
            recentSequences[slot] = sequence

            val transit = arrivalElapsedMs - timestampMs
            if (lastTransitMs != Long.MIN_VALUE) {
                val d = abs(transit - lastTransitMs).toDouble()
                rfc3550JitterMs += (d - rfc3550JitterMs) / 16.0
            }
            lastTransitMs = transit
        }

        val now = System.currentTimeMillis()
        while (jitterQueue.size >= 48) {
            jitterQueue.poll()
        }

        if (isDtxSidFrame(encodedData)) {
            jitterQueue.offer(
                QueuedAudioFrame(
                    sequence = sequence,
                    timestampMs = timestampMs,
                    pcm = ShortArray(0),
                    voiceLevel = 0f,
                    isDtxSid = true,
                    receivedAtMs = now
                )
            )
            return
        }

        val decoded = ImaAdpcmCodec.decode(encodedData) ?: return
        jitterQueue.offer(
            QueuedAudioFrame(
                sequence = sequence,
                timestampMs = timestampMs,
                pcm = decoded.samples,
                voiceLevel = decoded.voiceLevel,
                isDtxSid = false,
                receivedAtMs = now
            )
        )
    }

    private fun runOutboundDispatchLoop() {
        while (ioRunning.get() && running.get()) {
            val item = try {
                outboundQueue.poll(100L, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                if (!ioRunning.get() || !running.get()) break else null
            } ?: continue
            try {
                onEncodedFrameReady(item.sequence, item.timestampMs, item.payload)
            } catch (e: Exception) {
                Log.w(TAG, "Error dispatching encoded audio frame: ${e.message}")
            }
        }
    }

    private fun enqueueOutbound(sequence: Long, timestampMs: Long, payload: ByteArray) {
        val frame = OutboundEncodedFrame(sequence, timestampMs, payload)
        if (!outboundQueue.offer(frame)) {
            outboundQueue.poll()
            outboundQueue.offer(frame)
        }
    }

    private fun runCaptureLoop(record: AudioRecord) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        } catch (_: Exception) {}

        val encoder = ImaAdpcmCodec.Encoder()
        val dspState = MicDspState()
        val pcmBuffer = ShortArray(TOR_SAMPLES_PER_FRAME)
        var hangoverFrames = 8
        var silentSkippedCount = 0

        while (ioRunning.get() && running.get()) {
            val directMode = useDirectP2pFraming.get()
            val targetSamples = if (directMode) {
                P2P_SAMPLES_PER_FRAME
            } else {
                TOR_SAMPLES_PER_FRAME
            }

            var totalRead = 0
            while (totalRead < targetSamples && ioRunning.get() && running.get()) {
                val read = record.read(pcmBuffer, totalRead, targetSamples - totalRead)
                if (read <= 0) {
                    try { Thread.sleep(10L) } catch (_: Exception) {}
                    break
                }
                totalRead += read
            }
            if (totalRead < targetSamples || !ioRunning.get() || !running.get()) continue

            val level: Float
            if (muted.get() || focusDucked.get()) {
                pcmBuffer.fill(0, 0, targetSamples)
                level = 0f
                _localVoiceLevel.value = 0f
            } else {
                applyDcBlockAndSmoothSpeechGain(
                    pcm = pcmBuffer,
                    length = targetSamples,
                    state = dspState,
                    hardwareAgcActive = hardwareAgcEnabled
                )
                level = computeVoiceLevel(pcmBuffer, targetSamples)
                _localVoiceLevel.value = level
            }

            // Smart VAD + Explicit DTX SID framing on Tor so silence pauses never trigger false PLC
            var sendSid = false
            if (level >= 0.005f) {
                hangoverFrames = 25 // ~1000ms post-speech hangover tail
                silentSkippedCount = 0
            } else if (!directMode) {
                if (hangoverFrames > 0) {
                    hangoverFrames--
                } else {
                    silentSkippedCount++
                    if (silentSkippedCount == 1 || silentSkippedCount % 4 == 0) {
                        sendSid = true
                    } else {
                        continue
                    }
                }
            }

            val encoded = if (sendSid) encodeDtxSidFrame() else encoder.encode(pcmBuffer, targetSamples)
            val seq = outboundSequence.incrementAndGet()
            val now = System.currentTimeMillis()
            enqueueOutbound(seq, now, encoded)
        }
    }

    private fun runPlaybackLoop(track: AudioTrack) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        } catch (_: Exception) {}

        var prebuffering = true
        lastPlayedSequence = -1L
        var lastTailSample: Short = 0
        var lastVoicedPcm: ShortArray? = null
        var inRemoteDtx = false
        var plcConsecutiveCount = 0
        var lastUnderrunCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) track.underrunCount else 0
        var lastUnderrunAtMs = System.currentTimeMillis()
        var adaptiveExtraPrebuffer = 0
        var cngSeed = 0x13579BDF

        fun fillGentleComfortNoise(buf: ShortArray, fadeTail: Boolean) {
            var tail = lastTailSample
            for (i in buf.indices) {
                cngSeed = cngSeed * 1664525 + 1013904223
                val noise = ((cngSeed ushr 26) and 0x1F) - 16
                tail = if (fadeTail) ((tail * 7) / 8).toShort() else 0
                buf[i] = (tail + noise).coerceIn(-32767, 32767).toShort()
            }
            lastTailSample = tail
        }

        val comfortBuffer = ShortArray(P2P_SAMPLES_PER_FRAME)

        while (ioRunning.get() && running.get()) {
            // Pause remote audio playback when another app / cellular call holds AudioFocus
            if (focusDucked.get()) {
                while (jitterQueue.size > 2) jitterQueue.poll()
                _remoteVoiceLevel.value = 0f
                try { Thread.sleep(20L) } catch (_: Exception) {}
                continue
            }

            val directMode = useDirectP2pFraming.get()
            val frameMs = if (directMode) P2P_FRAME_DURATION_MS else TOR_FRAME_DURATION_MS
            val nowMs = System.currentTimeMillis()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val underruns = track.underrunCount
                if (underruns > lastUnderrunCount) {
                    lastUnderrunCount = underruns
                    lastUnderrunAtMs = nowMs
                    if (!inRemoteDtx) {
                        adaptiveExtraPrebuffer = (adaptiveExtraPrebuffer + 1).coerceAtMost(2)
                    }
                } else if (adaptiveExtraPrebuffer > 0 && nowMs - lastUnderrunAtMs >= UNDERRUN_DECAY_WINDOW_MS) {
                    adaptiveExtraPrebuffer--
                    lastUnderrunAtMs = nowMs
                }
            }

            val jitterSnap = rfc3550JitterMs
            val dynamicBase = if (directMode) {
                (1 + (jitterSnap / 18.0).toInt()).coerceIn(1, 4)
            } else {
                (2 + (jitterSnap / 35.0).toInt()).coerceIn(2, 6)
            }
            val minPrebufferFrames = (dynamicBase + adaptiveExtraPrebuffer).coerceIn(1, 6)
            val softMaxFrames = if (directMode) 4 else 7
            val hardMaxFrames = if (directMode) 14 else 16

            val currentQueueSize = jitterQueue.size
            _jitterBufferMs.value = currentQueueSize * frameMs
            _estimatedOneWayLatencyMs.value = currentQueueSize * frameMs + (jitterSnap * 0.5).toInt() + if (directMode) 20 else 40

            if (prebuffering) {
                val oldest = jitterQueue.peek()
                val oldestWaitMs = if (oldest != null) (nowMs - oldest.receivedAtMs) else 0L
                val maxWaitMs = if (directMode) 32L else 65L
                val readyToPlay = currentQueueSize >= minPrebufferFrames || (oldest != null && oldestWaitMs >= maxWaitMs)
                if (!readyToPlay) {
                    _remoteVoiceLevel.value = 0f
                    try { Thread.sleep(6L) } catch (_: Exception) {}
                    continue
                }
                prebuffering = false
                plcConsecutiveCount = 0
            }

            while (jitterQueue.size > hardMaxFrames) {
                val dropped = jitterQueue.poll()
                if (dropped != null && dropped.sequence > lastPlayedSequence) {
                    lastPlayedSequence = dropped.sequence
                }
            }

            val headBeforeWait = jitterQueue.peek()
            if (headBeforeWait != null && lastPlayedSequence != -1L && headBeforeWait.sequence > lastPlayedSequence + 1L) {
                val graceDeadline = System.currentTimeMillis() + (frameMs / 2).toLong().coerceIn(8L, 18L)
                while (ioRunning.get() && running.get() && System.currentTimeMillis() < graceDeadline) {
                    val curHead = jitterQueue.peek()
                    if (curHead != null && curHead.sequence <= lastPlayedSequence + 1L) break
                    try { Thread.sleep(4L) } catch (_: Exception) {}
                }
            }

            var frame = jitterQueue.poll()
            while (frame != null && lastPlayedSequence != -1L && frame.sequence <= lastPlayedSequence) {
                frame = jitterQueue.poll()
            }

            if (frame == null) {
                if (inRemoteDtx) {
                    fillGentleComfortNoise(comfortBuffer, fadeTail = false)
                    _remoteVoiceLevel.value = 0f
                    track.write(comfortBuffer, 0, comfortBuffer.size)
                    continue
                }

                val prevPcm = lastVoicedPcm
                if (plcConsecutiveCount < 3 && prevPcm != null && prevPcm.isNotEmpty()) {
                    plcConsecutiveCount++
                    val plcFrame = synthesizePitchMatchedPlc(prevPcm, plcConsecutiveCount, cngSeed)
                    cngSeed = cngSeed * 1664525 + 1013904223
                    lastTailSample = plcFrame[plcFrame.lastIndex]
                    _remoteVoiceLevel.value *= 0.65f
                    track.write(plcFrame, 0, plcFrame.size)
                    continue
                }

                fillGentleComfortNoise(comfortBuffer, fadeTail = true)
                _remoteVoiceLevel.value = 0f
                track.write(comfortBuffer, 0, comfortBuffer.size)
                prebuffering = true
                continue
            }

            plcConsecutiveCount = 0

            if (frame.isDtxSid) {
                inRemoteDtx = true
                if (frame.sequence > lastPlayedSequence) lastPlayedSequence = frame.sequence
                fillGentleComfortNoise(comfortBuffer, fadeTail = true)
                _remoteVoiceLevel.value = 0f
                track.write(comfortBuffer, 0, comfortBuffer.size)
                continue
            }

            inRemoteDtx = false

            val backlog = jitterQueue.size
            if (backlog >= softMaxFrames && frame.voiceLevel < 0.03f) {
                val peeked = jitterQueue.peek()
                if (peeked != null && !peeked.isDtxSid) {
                    jitterQueue.poll()
                    frame = peeked
                }
            }

            if (frame.sequence > lastPlayedSequence) {
                lastPlayedSequence = frame.sequence
            }
            _remoteVoiceLevel.value = frame.voiceLevel

            val pcmToPlay = if (jitterQueue.size >= softMaxFrames) {
                wsolaTimeCompressPcm(frame.pcm)
            } else {
                frame.pcm
            }

            if (pcmToPlay.isNotEmpty()) {
                lastVoicedPcm = pcmToPlay
                lastTailSample = pcmToPlay[pcmToPlay.lastIndex]
                track.write(pcmToPlay, 0, pcmToPlay.size)
            }
        }
    }

    private fun computeVoiceLevel(pcm: ShortArray, length: Int): Float {
        if (length <= 0) return 0f
        var sumSquares = 0.0
        for (i in 0 until length) {
            val normalized = pcm[i] / 32768.0
            sumSquares += normalized * normalized
        }
        val rms = sqrt(sumSquares / length).toFloat()
        return (rms * 3.8f).coerceIn(0f, 1f)
    }

    private fun attachHardwareDsp(audioSessionId: Int) {
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(audioSessionId)?.apply { enabled = true }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hardware AEC unavailable: ${e.message}")
        }
        try {
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(audioSessionId)?.apply { enabled = true }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hardware NS unavailable: ${e.message}")
        }
        try {
            if (AutomaticGainControl.isAvailable()) {
                gainControl = AutomaticGainControl.create(audioSessionId)?.apply { enabled = true }
                hardwareAgcEnabled = gainControl?.enabled == true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hardware AGC unavailable: ${e.message}")
            hardwareAgcEnabled = false
        }
    }

    private fun configureAudioSession(enableSpeaker: Boolean) {
        try {
            previousAudioMode = audioManager.mode
            previousSpeakerphone = audioManager.isSpeakerphoneOn

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                audioFocusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                audioManager.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
                )
            }

            if (audioDeviceCallback == null) {
                val cb = object : AudioDeviceCallback() {
                    override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                        if (!running.get()) return
                        val routes = refreshAvailableRoutes()
                        if (AudioRoute.BLUETOOTH in routes || AudioRoute.WIRED_HEADSET in routes) {
                            if (_audioRoute.value == AudioRoute.EARPIECE) {
                                setAudioRoute(defaultRoute(false))
                            }
                        }
                    }

                    override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                        if (!running.get()) return
                        val routes = refreshAvailableRoutes()
                        if (_audioRoute.value !in routes) {
                            setAudioRoute(defaultRoute(speakerphone.get()))
                        }
                    }
                }
                audioDeviceCallback = cb
                audioManager.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
            }

            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION

            try {
                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
                if (maxVol > 0 && curVol <= 1) {
                    val targetVol = (maxVol * 0.65f).toInt().coerceAtLeast(1)
                    audioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, targetVol, 0)
                }
            } catch (_: Exception) {}

            setAudioRoute(defaultRoute(enableSpeaker))
        } catch (e: Exception) {
            Log.w(TAG, "Could not configure audio mode: ${e.message}")
        }
    }

    private fun restoreAudioSession() {
        try {
            audioDeviceCallback?.let { cb ->
                runCatching { audioManager.unregisterAudioDeviceCallback(cb) }
            }
            audioDeviceCallback = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else if (audioManager.isBluetoothScoOn) {
                runCatching {
                    audioManager.stopBluetoothSco()
                    audioManager.isBluetoothScoOn = false
                }
            }
            audioManager.isSpeakerphoneOn = previousSpeakerphone
            audioManager.mode = previousAudioMode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                audioManager.abandonAudioFocus(audioFocusListener)
            }
            audioFocusRequest = null
        } catch (e: Exception) {
            Log.w(TAG, "Could not restore audio session: ${e.message}")
        }
    }

    @Synchronized
    private fun updateProximityLock(route: AudioRoute) {
        // Hold proximity screen-off lock ONLY when using the built-in earpiece (never Bluetooth A2DP/SCO, wired headset, or speaker)
        if (route != AudioRoute.EARPIECE) {
            releaseProximityLock()
            return
        }
        try {
            if (powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                val lock = proximityWakeLock ?: powerManager.newWakeLock(
                    PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                    "Seamless:VoiceCallProximity"
                ).apply { setReferenceCounted(false) }.also { proximityWakeLock = it }
                if (!lock.isHeld) {
                    lock.acquire(60 * 60 * 1000L)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Proximity wake lock unavailable: ${e.message}")
        }
    }

    @Synchronized
    private fun releaseProximityLock() {
        try {
            proximityWakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (_: Exception) {}
        proximityWakeLock = null
    }
}

/**
 * Self-contained 4-bit IMA-ADPCM Speech Codec.
 */
object ImaAdpcmCodec {
    const val HEADER_BYTES = 4
    const val P2P_ENCODED_BYTES = HEADER_BYTES + (CallAudioEngine.P2P_SAMPLES_PER_FRAME / 2)
    const val TOR_ENCODED_BYTES = HEADER_BYTES + (CallAudioEngine.TOR_SAMPLES_PER_FRAME / 2)
    private val INDEX_TABLE = intArrayOf(
        -1, -1, -1, -1, 2, 4, 6, 8,
        -1, -1, -1, -1, 2, 4, 6, 8
    )

    private val STEP_TABLE = intArrayOf(
        7, 8, 9, 10, 11, 12, 13, 14, 16, 17,
        19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
        50, 55, 60, 66, 73, 80, 88, 97, 107, 118,
        130, 143, 157, 173, 190, 209, 230, 253, 279, 307,
        337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
        876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358,
        5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
        15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
    )

    data class DecodedFrame(
        val samples: ShortArray,
        val voiceLevel: Float
    )

    /** Only the two negotiated call frame durations may reach the decoder. */
    fun isSupportedVoiceFrame(data: ByteArray): Boolean =
        data.size == P2P_ENCODED_BYTES || data.size == TOR_ENCODED_BYTES

    class Encoder {
        private var predictor = 0
        private var stepIndex = 0

        fun encode(pcm: ShortArray, sampleCount: Int): ByteArray {
            val evenCount = sampleCount and 0x7FFFFFFE
            val out = ByteArray(4 + evenCount / 2)

            out[0] = ((predictor shr 8) and 0xFF).toByte()
            out[1] = (predictor and 0xFF).toByte()
            out[2] = stepIndex.toByte()

            var peak = 0
            var outIdx = 4
            var i = 0
            while (i < evenCount) {
                val s0 = pcm[i].toInt()
                val s1 = pcm[i + 1].toInt()
                peak = maxOf(peak, abs(s0), abs(s1))

                val nibble0 = encodeSample(s0)
                val nibble1 = encodeSample(s1)
                out[outIdx++] = ((nibble0 and 0x0F) or ((nibble1 and 0x0F) shl 4)).toByte()
                i += 2
            }

            val levelByte = min(255, (peak * 255) / 20000)
            out[3] = levelByte.toByte()
            return out
        }

        private fun encodeSample(sample: Int): Int {
            val step = STEP_TABLE[stepIndex]
            var diff = sample - predictor
            var nibble = 0
            if (diff < 0) {
                nibble = 8
                diff = -diff
            }
            var vpdiff = step shr 3
            if (diff >= step) {
                nibble = nibble or 4
                diff -= step
                vpdiff += step
            }
            if (diff >= (step shr 1)) {
                nibble = nibble or 2
                diff -= (step shr 1)
                vpdiff += (step shr 1)
            }
            if (diff >= (step shr 2)) {
                nibble = nibble or 1
                vpdiff += (step shr 2)
            }

            if ((nibble and 8) != 0) {
                predictor -= vpdiff
            } else {
                predictor += vpdiff
            }
            predictor = predictor.coerceIn(-32768, 32767)
            stepIndex = (stepIndex + INDEX_TABLE[nibble]).coerceIn(0, 88)
            return nibble
        }
    }

    fun decode(data: ByteArray): DecodedFrame? {
        if (!isSupportedVoiceFrame(data)) return null
        var predictor = ((data[0].toInt() shl 8) or (data[1].toInt() and 0xFF)).toShort().toInt()
        var stepIndex = (data[2].toInt() and 0xFF).coerceIn(0, 88)
        val levelByte = data[3].toInt() and 0xFF
        val voiceLevel = (levelByte / 255f).coerceIn(0f, 1f)

        val payloadBytes = data.size - 4
        val out = ShortArray(payloadBytes * 2)
        var outIdx = 0

        for (bIdx in 4 until data.size) {
            val packed = data[bIdx].toInt() and 0xFF
            val nibble0 = packed and 0x0F
            val nibble1 = (packed shr 4) and 0x0F

            for (pass in 0..1) {
                val nibble = if (pass == 0) nibble0 else nibble1
                val step = STEP_TABLE[stepIndex]
                var vpdiff = step shr 3
                if ((nibble and 4) != 0) vpdiff += step
                if ((nibble and 2) != 0) vpdiff += (step shr 1)
                if ((nibble and 1) != 0) vpdiff += (step shr 2)

                if ((nibble and 8) != 0) {
                    predictor -= vpdiff
                } else {
                    predictor += vpdiff
                }
                predictor = predictor.coerceIn(-32768, 32767)
                stepIndex = (stepIndex + INDEX_TABLE[nibble]).coerceIn(0, 88)
                out[outIdx++] = predictor.toShort()
            }
        }
        return DecodedFrame(out, voiceLevel)
    }
}
