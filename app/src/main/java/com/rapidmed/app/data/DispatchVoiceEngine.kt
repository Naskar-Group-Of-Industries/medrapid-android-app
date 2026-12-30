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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * GTA-Style Female Emergency Dispatch Radio Engine.
 * Combines a synthesized tactical radio PTT chirp/squelch (via AudioTrack PCM)
 * with a female-tuned Android TextToSpeech dispatcher cadence.
 */
class DispatchVoiceEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var tts: TextToSpeech? = null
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
                    configureFemaleDispatchVoice()
                    isReady = true
                }
            }
        } catch (_: Exception) {
            isReady = false
        }
    }

    private fun configureFemaleDispatchVoice() {
        val engine = tts ?: return
        try {
            engine.language = Locale.US
            // GTA female dispatch cadence: crisp, calm, slightly authoritative
            engine.setSpeechRate(1.06f)
            engine.setPitch(1.09f)

            val voices = engine.voices
            if (!voices.isNullOrEmpty()) {
                val chosen = selectBestFemaleVoice(voices)
                if (chosen != null) {
                    engine.voice = chosen
                }
            }

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    scope.launch {
                        playRadioSquelch(isStart = false)
                        delay(120)
                        _isSpeaking.value = false
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                }
            })
        } catch (_: Exception) {
            // Keep default engine configuration
        }
    }

    private fun selectBestFemaleVoice(voices: Set<Voice>): Voice? {
        val englishVoices = voices.filter {
            it.locale != null && it.locale.language.equals("en", ignoreCase = true)
        }
        if (englishVoices.isEmpty()) return null

        // Preferred Google Android female English voice IDs (US / UK / IN)
        val preferredTokens = listOf(
            "en-us-x-sfg",
            "en-us-x-tpf",
            "en-us-x-iob",
            "en-us-x-tpc",
            "en-gb-x-gba",
            "en-gb-x-rjs",
            "en-in-x-ena",
            "en-in-x-enc",
            "female"
        )

        for (token in preferredTokens) {
            val match = englishVoices.firstOrNull { v ->
                v.name.contains(token, ignoreCase = true) && !v.isNetworkConnectionRequired
            } ?: englishVoices.firstOrNull { v ->
                v.name.contains(token, ignoreCase = true)
            }
            if (match != null) return match
        }

        // Fallback to any non-male local US English voice
        return englishVoices.firstOrNull { v ->
            v.locale.country.equals("US", ignoreCase = true) &&
                !v.name.contains("male", ignoreCase = true) &&
                !v.isNetworkConnectionRequired
        } ?: englishVoices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: englishVoices.firstOrNull()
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

        scope.launch {
            try {
                if (interrupt) {
                    tts?.stop()
                }
                _isSpeaking.value = true
                playRadioSquelch(isStart = true)
                delay(70)

                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
                val mode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val uttId = "rapidmed_dispatch_${System.currentTimeMillis()}"
                tts?.speak(message, mode, params, uttId)
            } catch (_: Exception) {
                _isSpeaking.value = false
            }
        }
    }

    fun replayLast() {
        val line = lastAnnouncement.ifBlank {
            "Central dispatch online. All RapidMed emergency units standing by, code three ready."
        }
        speakDispatch(line, interrupt = true)
    }

    fun testRadioCheck() {
        speakDispatch(
            "Attention all units. RapidMed central dispatch is online. Code three ambulance and medical crew standing by on your frequency.",
            interrupt = true
        )
    }

    // ===== GTA-STYLE EMERGENCY CALLOUT GENERATORS =====

    fun announceSearching(city: String, unitTitle: String) {
        speakDispatch(
            "All units, stand by. Code three medical emergency logged in $city. Locating nearest $unitTitle ambulance."
        )
    }

    fun announceUnitDispatched(
        vehiclePlate: String,
        unitTitle: String,
        etaMins: Int,
        hasNurse: Boolean,
        hasDoctor: Boolean
    ) {
        val cleanPlate = vehiclePlate.replace("-", " ")
        val crewAdd = buildString {
            if (hasNurse) append(" Special on-board nurse confirmed.")
            if (hasDoctor) append(" Critical emergency physician riding with unit.")
        }
        speakDispatch(
            "Dispatch confirmed. $unitTitle unit $cleanPlate is on the way, code three. Estimated arrival, $etaMins minutes.$crewAdd"
        )
    }

    fun announceHalfwayPickup(remainingMins: Int) {
        speakDispatch(
            "Dispatch update. Ambulance unit is halfway to pickup. Estimated arrival, $remainingMins minutes. Keep patient calm and ready.",
            interrupt = false
        )
    }

    fun announceArrivedAtPickup(pin: String) {
        val spacedPin = pin.toCharArray().joinToString(" ")
        speakDispatch(
            "Unit on scene at pickup location. Confirm four-digit start pin, $spacedPin, with paramedic crew."
        )
    }

    fun announceEnRouteHospital(hospitalName: String, hasPriorityBed: Boolean) {
        val bedLine = if (hasPriorityBed) {
            " Priority hospital admission bed is locked and waiting."
        } else {
            " Hospital emergency desk has been pre-alerted."
        }
        speakDispatch(
            "Patient on board. Proceeding code three to $hospitalName.$bedLine"
        )
    }

    fun announceTurnGuidance(instruction: String) {
        if (instruction.isBlank() || instruction.contains("Arriving", ignoreCase = true)) return
        speakDispatch("Dispatch navigation. $instruction.", interrupt = false)
    }

    fun announceArrivedAtHospital(hospitalName: String, totalAmount: Int) {
        speakDispatch(
            "Unit has arrived at $hospitalName. Medical handover complete. Twenty-four hour post-pay bill for rupees $totalAmount is ready."
        )
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
        _isSpeaking.value = false
    }

    /**
     * Synthesizes a subtle GTA police/EMS tactical radio PTT beep + static squelch click.
     * Pure PCM audio — zero external assets required.
     */
    private fun playRadioSquelch(isStart: Boolean) {
        val sampleRate = 16000
        val durationMs = if (isStart) 115 else 65
        val numSamples = (sampleRate * durationMs) / 1000
        val pcm = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = when {
                i < 80 -> i / 80.0
                i > numSamples - 120 -> ((numSamples - i).coerceAtLeast(0)) / 120.0
                else -> 1.0
            }
            val sample = if (isStart) {
                if (i < numSamples * 0.55) {
                    // Crisp dual-tone tactical radio chirp
                    val tone = sin(2.0 * PI * 1320.0 * t) * 0.55 + sin(2.0 * PI * 1760.0 * t) * 0.35
                    tone * 0.22 * env
                } else {
                    // Subtle static burst ("kshh")
                    (Random.nextDouble(-1.0, 1.0)) * 0.08 * env
                }
            } else {
                // Short closing squelch tail ("chk")
                val click = sin(2.0 * PI * 920.0 * t) * 0.25
                val staticNoise = Random.nextDouble(-1.0, 1.0) * 0.11
                (click + staticNoise) * env
            }
            pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(numSamples * 2)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
        } catch (_: Exception) {
            // Silently ignore if audio focus unavailable
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
