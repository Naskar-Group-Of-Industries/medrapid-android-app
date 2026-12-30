package com.rapidmed.app.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Realistic GTA-Style Tactical Female Dispatch Radio Engine.
 *
 * Instead of dry robotic TTS output, this engine:
 * 1. Selects the highest-quality neural female voice available on Android.
 * 2. Renders speech to PCM WAV via TextToSpeech.synthesizeToFile().
 * 3. Processes the audio through a real-time VHF EMS Radio DSP Chain:
 *    - 320 Hz High-Pass + 3200 Hz Low-Pass biquad bandpass filter
 *    - Soft-clipping radio preamp saturation (tanh) & automatic gain leveling
 *    - Subtle live radio carrier bed noise + Motorola/GTA PTT chirp & closing squelch
 * 4. Plays processed studio-realistic dispatch radio through AudioTrack.
 */
class DispatchVoiceEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val playbackMutex = Mutex()
    private val synthWaiters = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    private var tts: TextToSpeech? = null
    @Volatile
    private var activeTrack: AudioTrack? = null
    @Volatile
    private var isReady: Boolean = false
    @Volatile
    private var voiceEnabled: Boolean = LocalStorage.isVoiceEnabled(appContext)
    @Volatile
    private var lastAnnouncement: String = ""

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _lastTranscript = MutableStateFlow("Dispatch radio standing by")
    val lastTranscript: StateFlow<String> = _lastTranscript.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    configureRealisticFemaleVoice()
                    isReady = true
                }
            }
        } catch (_: Exception) {
            isReady = false
        }
    }

    private fun configureRealisticFemaleVoice() {
        val engine = tts ?: return
        try {
            engine.language = Locale.US
            // Natural calm female dispatch pacing (not sped-up robotic)
            engine.setSpeechRate(0.98f)
            engine.setPitch(1.04f)

            val voices = engine.voices
            if (!voices.isNullOrEmpty()) {
                val chosen = selectBestNeuralFemaleVoice(voices)
                if (chosen != null) {
                    engine.voice = chosen
                }
            }

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    if (utteranceId != null && !synthWaiters.containsKey(utteranceId)) {
                        _isSpeaking.value = true
                    }
                }

                override fun onDone(utteranceId: String?) {
                    if (utteranceId != null) {
                        val deferred = synthWaiters.remove(utteranceId)
                        if (deferred != null) {
                            deferred.complete(true)
                            return
                        }
                    }
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId != null) {
                        synthWaiters.remove(utteranceId)?.complete(false)
                    }
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId != null) {
                        synthWaiters.remove(utteranceId)?.complete(false)
                    }
                    _isSpeaking.value = false
                }
            })
        } catch (_: Exception) {
            // Keep safe defaults
        }
    }

    private fun selectBestNeuralFemaleVoice(voices: Set<Voice>): Voice? {
        val englishVoices = voices.filter {
            it.locale != null && it.locale.language.equals("en", ignoreCase = true)
        }
        if (englishVoices.isEmpty()) return null

        // Prioritize realistic Neural / Studio Google female voices first
        val femalePriorityTokens = listOf(
            "en-us-x-tpf",
            "en-us-x-iob",
            "en-us-x-sfg",
            "en-us-x-tpc",
            "en-gb-x-gba",
            "en-gb-x-rjs",
            "en-au-x-afa",
            "en-in-x-ena",
            "en-in-x-enc",
            "female"
        )

        // Sort highest quality voices first (QUALITY_VERY_HIGH = 500, QUALITY_HIGH = 400)
        val sortedByQuality = englishVoices.sortedWith(
            compareByDescending<Voice> { it.quality }
                .thenBy { it.latency }
        )

        for (token in femalePriorityTokens) {
            val match = sortedByQuality.firstOrNull { v ->
                v.name.contains(token, ignoreCase = true) && !v.name.contains("male", ignoreCase = true)
            }
            if (match != null) return match
        }

        return sortedByQuality.firstOrNull { v ->
            v.locale.country.equals("US", ignoreCase = true) && !v.name.contains("male", ignoreCase = true)
        } ?: sortedByQuality.firstOrNull()
    }

    fun setEnabled(enabled: Boolean) {
        voiceEnabled = enabled
        LocalStorage.saveVoiceEnabled(appContext, enabled)
        if (!enabled) {
            stop()
        }
    }

    fun isEnabled(): Boolean = voiceEnabled

    fun speakDispatch(message: String, interrupt: Boolean = true) {
        lastAnnouncement = message
        _lastTranscript.value = message
        if (!voiceEnabled || !isReady) return

        if (interrupt) {
            stopCurrentTrack()
        }

        scope.launch {
            playbackMutex.withLock {
                if (!voiceEnabled || !isReady) return@withLock
                _isSpeaking.value = true
                val wavFile = File(appContext.cacheDir, "rm_radio_${System.currentTimeMillis()}.wav")
                try {
                    val synthOk = synthesizeSpeechToFile(message, wavFile)
                    if (synthOk && wavFile.exists() && wavFile.length() > 128) {
                        val processed = processWavThroughRadioDsp(wavFile)
                        if (processed != null) {
                            playProcessedRadioPcm(processed.first, processed.second)
                            return@withLock
                        }
                    }
                    // Safe fallback if OEM blocks synthesizeToFile
                    fallbackDirectSpeak(message)
                } catch (_: Exception) {
                    fallbackDirectSpeak(message)
                } finally {
                    try {
                        wavFile.delete()
                    } catch (_: Exception) {
                    }
                    _isSpeaking.value = false
                }
            }
        }
    }

    private suspend fun synthesizeSpeechToFile(message: String, targetFile: File): Boolean {
        val engine = tts ?: return false
        val uttId = "synth_${System.nanoTime()}"
        val waiter = CompletableDeferred<Boolean>()
        synthWaiters[uttId] = waiter

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val res = engine.synthesizeToFile(message, params, targetFile, uttId)
        if (res != TextToSpeech.SUCCESS) {
            synthWaiters.remove(uttId)
            return false
        }
        return withTimeoutOrNull(7500L) { waiter.await() } ?: false
    }

    private fun fallbackDirectSpeak(message: String) {
        try {
            val engine = tts ?: return
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            engine.speak(message, TextToSpeech.QUEUE_FLUSH, params, "direct_${System.nanoTime()}")
        } catch (_: Exception) {
        }
    }

    /**
     * Parses WAV PCM and runs a real VHF EMS Dispatch Radio DSP chain:
     * Pre-Chirp + (320Hz..3200Hz Bandpass -> Warm Radio Saturation -> Carrier Bed) + Post-Squelch
     */
    private fun processWavThroughRadioDsp(wavFile: File): Pair<ShortArray, Int>? {
        val bytes = wavFile.readBytes()
        if (bytes.size < 44) return null

        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        // Parse RIFF/WAVE chunks robustly
        var sampleRate = 22050
        var channels = 1
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        var pos = 12
        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(pos + 4)
            if (chunkId == "fmt " && pos + 24 <= bytes.size) {
                channels = bb.getShort(pos + 10).toInt().coerceAtLeast(1)
                sampleRate = bb.getInt(pos + 12).coerceIn(8000, 48000)
                bitsPerSample = bb.getShort(pos + 22).toInt()
            } else if (chunkId == "data") {
                dataOffset = pos + 8
                dataSize = chunkSize.coerceAtMost(bytes.size - dataOffset)
                break
            }
            val advance = 8 + chunkSize + (chunkSize and 1)
            if (advance <= 0) break
            pos += advance
        }

        if (dataOffset < 0 || dataSize <= 0 || bitsPerSample != 16) return null

        val totalFrames = dataSize / (2 * channels)
        if (totalFrames <= 0) return null

        val monoFloat = FloatArray(totalFrames)
        var byteIdx = dataOffset
        for (i in 0 until totalFrames) {
            var sum = 0f
            for (ch in 0 until channels) {
                if (byteIdx + 1 < bytes.size) {
                    val sample = bb.getShort(byteIdx).toFloat() / 32768f
                    sum += sample
                    byteIdx += 2
                }
            }
            monoFloat[i] = sum / channels
        }

        // Biquad High-Pass @ 320 Hz (removes booming bass -> crisp radio voice)
        val hp = BiquadFilter.highPass(sampleRate.toDouble(), 320.0, 0.707)
        // Biquad Low-Pass @ 3150 Hz (classic tactical dispatch radio bandwidth)
        val lp = BiquadFilter.lowPass(sampleRate.toDouble(), 3150.0, 0.85)
        // Mid-presence boost @ 1650 Hz (+4.5 dB for clear GTA dispatcher articulation)
        val midBoost = BiquadFilter.peakingEq(sampleRate.toDouble(), 1650.0, 1.2, 4.5)

        val preChirpSamples = (sampleRate * 0.13).toInt()
        val postSquelchSamples = (sampleRate * 0.09).toInt()
        val out = ShortArray(preChirpSamples + totalFrames + postSquelchSamples)

        // 1. Pre-transmission GTA/Motorola dual-tone PTT chirp + brief static open
        for (i in 0 until preChirpSamples) {
            val t = i.toDouble() / sampleRate
            val env = fadeEnvelope(i, preChirpSamples, 60)
            val s = if (i < preChirpSamples * 0.52) {
                (sin(2.0 * PI * 1240.0 * t) * 0.55 + sin(2.0 * PI * 1680.0 * t) * 0.35) * 0.24 * env
            } else {
                Random.nextDouble(-1.0, 1.0) * 0.055 * env
            }
            out[i] = floatToShort(s.toFloat())
        }

        // 2. Filtered, compressed female dispatcher speech + ultra-subtle VHF carrier bed
        var noiseLp = 0.0
        for (i in 0 until totalFrames) {
            val x = monoFloat[i].toDouble()
            val y1 = hp.process(x)
            val y2 = lp.process(y1)
            val y3 = midBoost.process(y2)
            // Soft radio saturation & loudness leveling
            val driven = tanh(y3 * 2.25) * 0.82
            // Filtered soft radio carrier hiss
            val white = Random.nextDouble(-1.0, 1.0)
            noiseLp = noiseLp * 0.82 + white * 0.18
            val carrierBed = noiseLp * 0.011
            out[preChirpSamples + i] = floatToShort((driven + carrierBed).toFloat())
        }

        // 3. Closing radio squelch tail ("ksh-chk")
        val tailStart = preChirpSamples + totalFrames
        for (i in 0 until postSquelchSamples) {
            val t = i.toDouble() / sampleRate
            val env = fadeEnvelope(i, postSquelchSamples, 40)
            val click = sin(2.0 * PI * 860.0 * t) * 0.16 + Random.nextDouble(-1.0, 1.0) * 0.085
            out[tailStart + i] = floatToShort((click * env).toFloat())
        }

        return out to sampleRate
    }

    private fun playProcessedRadioPcm(pcm: ShortArray, sampleRate: Int) {
        if (!voiceEnabled) return
        val byteLen = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf.coerceAtLeast(8192))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeTrack = track
        try {
            track.play()
            var offset = 0
            val chunkSize = 2048
            while (offset < pcm.size && voiceEnabled && activeTrack === track) {
                val count = (pcm.size - offset).coerceAtMost(chunkSize)
                val written = track.write(pcm, offset, count)
                if (written <= 0) break
                offset += written
            }
            // Allow audio buffer to drain cleanly
            val drainMs = ((minBuf.toDouble() / (sampleRate * 2.0)) * 1000.0).toLong().coerceIn(80L, 260L)
            Thread.sleep(drainMs)
        } catch (_: Exception) {
        } finally {
            try {
                if (activeTrack === track) activeTrack = null
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun stopCurrentTrack() {
        val t = activeTrack
        activeTrack = null
        try {
            t?.pause()
            t?.flush()
            t?.stop()
            t?.release()
        } catch (_: Exception) {
        }
    }

    fun replayLast() {
        val line = lastAnnouncement.ifBlank {
            "Central dispatch online. RapidMed emergency ambulance units standing by, code three ready."
        }
        speakDispatch(line, interrupt = true)
    }

    // ===== GTA-STYLE FEMALE DISPATCH RADIO CALLOUTS =====

    fun announceSearching(city: String, unitTitle: String) {
        speakDispatch(
            "Attention all units. Code three medical emergency in $city. Assigning nearest $unitTitle ambulance."
        )
    }

    fun announceUnitDispatched(
        vehiclePlate: String,
        unitTitle: String,
        distanceMeters: Int,
        trafficReport: TrafficReport,
        hasNurse: Boolean,
        hasDoctor: Boolean
    ) {
        val cleanPlate = vehiclePlate.replace("-", " ")
        val distStr = TrafficAnalyzer.formatSpokenDistance(distanceMeters)
        val crewNote = buildString {
            if (hasNurse) append(" Special on-board nurse confirmed.")
            if (hasDoctor) append(" Critical emergency doctor on board.")
        }
        speakDispatch(
            "Dispatch confirmed. $unitTitle unit $cleanPlate is en route, $distStr away. Moving at ${trafficReport.speedKmh} kilometers per hour in ${trafficReport.spokenTrafficDesc}. Estimated arrival, ${trafficReport.adjustedEtaMins} minutes.$crewNote"
        )
    }

    /**
     * Called automatically every 30 seconds during live ambulance tracking.
     * Reports live distance, current speed, analyzed road traffic, and updated ETA.
     */
    fun announcePeriodicTelemetryUpdate(
        isHeadingToHospital: Boolean,
        destinationLabel: String,
        remainingMeters: Int,
        trafficReport: TrafficReport
    ) {
        val distStr = TrafficAnalyzer.formatSpokenDistance(remainingMeters)
        val targetPhrase = if (isHeadingToHospital) {
            "to $destinationLabel"
        } else {
            "from your pickup location"
        }
        speakDispatch(
            "Thirty second dispatch update. Ambulance is $distStr $targetPhrase, traveling at ${trafficReport.speedKmh} kilometers per hour through ${trafficReport.spokenTrafficDesc}. Updated arrival time, ${trafficReport.adjustedEtaMins} minutes.",
            interrupt = false
        )
    }

    fun announceArrivedAtPickup(pin: String) {
        val spacedPin = pin.toCharArray().joinToString(" ")
        speakDispatch(
            "Unit on scene at pickup. Confirm four-digit start pin, $spacedPin, with paramedic crew."
        )
    }

    fun announceEnRouteHospital(
        hospitalName: String,
        distanceMeters: Int,
        trafficReport: TrafficReport,
        hasPriorityBed: Boolean
    ) {
        val distStr = TrafficAnalyzer.formatSpokenDistance(distanceMeters)
        val bedLine = if (hasPriorityBed) {
            " Priority hospital admission bed is locked and waiting."
        } else {
            " Hospital emergency reception has been alerted."
        }
        speakDispatch(
            "Patient on board. Proceeding code three to $hospitalName, $distStr ahead. Average speed ${trafficReport.speedKmh} kilometers per hour in ${trafficReport.spokenTrafficDesc}. Estimated arrival, ${trafficReport.adjustedEtaMins} minutes.$bedLine"
        )
    }


    fun announceMidTripDoctorEscalation(hospitalName: String) {
        speakDispatch(
            "Priority override. Code red escalation confirmed. Patient marked uncontrollable. Nearest emergency physician dispatched to intercept and $hospitalName trauma team placed on immediate standby."
        )
    }

    fun announceArrivedAtHospital(hospitalName: String, totalAmount: Int) {
        speakDispatch(
            "Unit arrived at $hospitalName. Medical handover complete. Your twenty-four hour post-pay bill for rupees $totalAmount is ready."
        )
    }

    fun stop() {
        stopCurrentTrack()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }

    private fun fadeEnvelope(i: Int, total: Int, edge: Int): Double {
        return when {
            i < edge -> i.toDouble() / edge
            i > total - edge -> ((total - i).coerceAtLeast(0)).toDouble() / edge
            else -> 1.0
        }
    }

    private fun floatToShort(v: Float): Short {
        return (v.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
    }

    private class BiquadFilter(
        private val b0: Double,
        private val b1: Double,
        private val b2: Double,
        private val a1: Double,
        private val a2: Double
    ) {
        private var z1 = 0.0
        private var z2 = 0.0

        fun process(input: Double): Double {
            val out = b0 * input + z1
            z1 = b1 * input - a1 * out + z2
            z2 = b2 * input - a2 * out
            return out
        }

        companion object {
            fun highPass(fs: Double, fc: Double, q: Double): BiquadFilter {
                val w0 = 2.0 * PI * fc / fs
                val alpha = sin(w0) / (2.0 * q)
                val c = cos(w0)
                val a0 = 1.0 + alpha
                return BiquadFilter(
                    b0 = ((1.0 + c) / 2.0) / a0,
                    b1 = (-(1.0 + c)) / a0,
                    b2 = ((1.0 + c) / 2.0) / a0,
                    a1 = (-2.0 * c) / a0,
                    a2 = (1.0 - alpha) / a0
                )
            }

            fun lowPass(fs: Double, fc: Double, q: Double): BiquadFilter {
                val w0 = 2.0 * PI * fc / fs
                val alpha = sin(w0) / (2.0 * q)
                val c = cos(w0)
                val a0 = 1.0 + alpha
                return BiquadFilter(
                    b0 = ((1.0 - c) / 2.0) / a0,
                    b1 = (1.0 - c) / a0,
                    b2 = ((1.0 - c) / 2.0) / a0,
                    a1 = (-2.0 * c) / a0,
                    a2 = (1.0 - alpha) / a0
                )
            }

            fun peakingEq(fs: Double, fc: Double, q: Double, gainDb: Double): BiquadFilter {
                val a = Math.pow(10.0, gainDb / 40.0)
                val w0 = 2.0 * PI * fc / fs
                val alpha = sin(w0) / (2.0 * q)
                val c = cos(w0)
                val a0 = 1.0 + alpha / a
                return BiquadFilter(
                    b0 = (1.0 + alpha * a) / a0,
                    b1 = (-2.0 * c) / a0,
                    b2 = (1.0 - alpha * a) / a0,
                    a1 = (-2.0 * c) / a0,
                    a2 = (1.0 - alpha / a) / a0
                )
            }
        }
    }
}
