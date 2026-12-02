package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceEngineState(
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val partialTranscript: String = "",
    val audioLevel: Float = 0f,
    val speechRecognitionAvailable: Boolean = true,
    val ttsReady: Boolean = false,
    val activeVoiceLabel: String = "System Default",
    val errorMessage: String? = null
)

class VoiceEngine(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var currentVoiceGender: String = "female"
    private var currentSpeechSpeed: Float = 1.0f
    private var currentLanguageCode: String = "en-US"
    private var onFinalTranscriptCallback: ((String) -> Unit)? = null
    private var onSpeechFinishedCallback: (() -> Unit)? = null

    private val _state = MutableStateFlow(
        VoiceEngineState(
            speechRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
        )
    )
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(speaking = true, errorMessage = null)
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(speaking = false)
                        val callback = onSpeechFinishedCallback
                        onSpeechFinishedCallback = null
                        if (callback != null) {
                            mainHandler.post { callback() }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            speaking = false,
                            errorMessage = "Text-to-speech playback encountered an error."
                        )
                    }
                })
                applyVoicePreferences(currentVoiceGender, currentSpeechSpeed, currentLanguageCode)
                _state.value = _state.value.copy(ttsReady = true)
            } else {
                _state.value = _state.value.copy(
                    ttsReady = false,
                    errorMessage = "Android Text-to-Speech engine is unavailable on this device."
                )
            }
        }
    }

    fun applyVoicePreferences(voiceGender: String, speechSpeed: Float, languageCode: String) {
        currentVoiceGender = voiceGender
        currentSpeechSpeed = speechSpeed.coerceIn(0.5f, 2.0f)
        currentLanguageCode = languageCode.ifBlank { "en-US" }
        val engine = tts ?: return

        val locale = Locale.forLanguageTag(currentLanguageCode)
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setSpeechRate(currentSpeechSpeed)

        val selectedVoice = pickMatchingVoice(engine, locale, currentVoiceGender)
        if (selectedVoice != null) {
            engine.voice = selectedVoice
            engine.setPitch(1.0f)
            _state.value = _state.value.copy(activeVoiceLabel = formatVoiceLabel(selectedVoice, currentVoiceGender))
        } else {
            val pitch = when (currentVoiceGender) {
                "male" -> 0.86f
                "female" -> 1.12f
                else -> 1.0f
            }
            engine.setPitch(pitch)
            val fallbackLabel = when (currentVoiceGender) {
                "male" -> "Male Tone (${locale.displayLanguage})"
                "female" -> "Female Tone (${locale.displayLanguage})"
                else -> "System Default (${locale.displayLanguage})"
            }
            _state.value = _state.value.copy(activeVoiceLabel = fallbackLabel)
        }
    }

    private fun pickMatchingVoice(engine: TextToSpeech, locale: Locale, gender: String): Voice? {
        if (gender == "default") return null
        val voices = runCatching { engine.voices }.getOrNull() ?: return null
        val langVoices = voices.filter {
            it.locale.language.equals(locale.language, ignoreCase = true) && !it.isNetworkConnectionRequired
        }.ifEmpty {
            voices.filter { it.locale.language.equals(locale.language, ignoreCase = true) }
        }
        if (langVoices.isEmpty()) return null

        val keywords = if (gender == "male") {
            listOf("male", "-iom-", "-iol-", "-sfb-", "-tpd-", "-tpc-", "#male", "en-us-x-iom", "en-us-x-tpd")
        } else {
            listOf("female", "-sfg-", "-tpf-", "-iob-", "-iog-", "#female", "en-us-x-sfg", "en-us-x-tpf")
        }

        val matched = langVoices.firstOrNull { voice ->
            val lower = voice.name.lowercase(Locale.ROOT)
            val features = voice.features?.joinToString(",")?.lowercase(Locale.ROOT).orEmpty()
            keywords.any { lower.contains(it) || features.contains(it) }
        }
        return matched
    }

    private fun formatVoiceLabel(voice: Voice, gender: String): String {
        val genderTitle = gender.replaceFirstChar { it.uppercase() }
        return "$genderTitle • ${voice.locale.displayLanguage}"
    }

    fun startListening(onFinalResult: (String) -> Unit) {
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _state.value = _state.value.copy(
                    speechRecognitionAvailable = false,
                    listening = false,
                    errorMessage = "Speech recognition service is not available on this device."
                )
                return@post
            }

            onFinalTranscriptCallback = onFinalResult
            runCatching { speechRecognizer?.destroy() }
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        listening = true,
                        partialTranscript = "",
                        audioLevel = 0.15f,
                        errorMessage = null
                    )
                }

                override fun onBeginningOfSpeech() {
                    _state.value = _state.value.copy(listening = true)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1.0f)
                    _state.value = _state.value.copy(audioLevel = normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(listening = false, audioLevel = 0f)
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network error during speech recognition."
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Tap the orb to try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap the orb to speak."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Try again."
                        else -> "Could not recognize speech (code $error)."
                    }
                    _state.value = _state.value.copy(
                        listening = false,
                        audioLevel = 0f,
                        errorMessage = if (error == SpeechRecognizer.ERROR_CLIENT) null else message
                    )
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val transcript = matches?.firstOrNull()?.trim().orEmpty()
                    _state.value = _state.value.copy(
                        listening = false,
                        audioLevel = 0f,
                        partialTranscript = transcript,
                        errorMessage = null
                    )
                    if (transcript.isNotBlank()) {
                        val cb = onFinalTranscriptCallback
                        onFinalTranscriptCallback = null
                        cb?.invoke(transcript)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = _state.value.copy(partialTranscript = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguageCode)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            runCatching {
                recognizer.startListening(intent)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    listening = false,
                    errorMessage = err.localizedMessage ?: "Failed to start microphone."
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            onFinalTranscriptCallback = null
            runCatching { speechRecognizer?.stopListening() }
            runCatching { speechRecognizer?.cancel() }
            _state.value = _state.value.copy(listening = false, audioLevel = 0f)
        }
    }

    fun speak(text: String, onFinished: (() -> Unit)? = null) {
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isBlank()) {
            onFinished?.invoke()
            return
        }
        mainHandler.post {
            val engine = tts
            if (engine == null || !_state.value.ttsReady) {
                _state.value = _state.value.copy(
                    errorMessage = "Text-to-speech is initializing. Please try again."
                )
                onFinished?.invoke()
                return@post
            }
            onSpeechFinishedCallback = onFinished
            val utteranceId = "ultron_${UUID.randomUUID()}"
            val maxChunkLen = 3500
            val toSpeak = if (cleaned.length > maxChunkLen) {
                cleaned.take(maxChunkLen)
            } else {
                cleaned
            }
            _state.value = _state.value.copy(speaking = true, errorMessage = null)
            engine.speak(toSpeak, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            onSpeechFinishedCallback = null
            runCatching { tts?.stop() }
            _state.value = _state.value.copy(speaking = false)
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " Code block omitted for voice playback. ")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("[*_#>~]+"), " ")
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun release() {
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }
}
