package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.core.model.TutorEmotion
import com.example.core.model.TutorPersona
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.sin

class VoiceManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private var pulseJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    val isSpeechRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        startSpeakingWavePulse()
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        stopWavePulse()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        stopWavePulse()
                    }
                })
            } else {
                ttsReady = false
            }
        }
    }

    fun speakEnglish(
        text: String,
        localeTag: String = "en-US",
        speed: Float = 0.95f,
        pitch: Float = 1.0f,
        emotion: TutorEmotion = TutorEmotion.CALM,
        persona: TutorPersona = TutorPersona.FRIENDLY,
        naturalMode: Boolean = true
    ) {
        if (!ttsReady || text.isBlank()) return
        val locale = when (localeTag) {
            "en-GB" -> Locale.UK
            "uz-UZ" -> Locale("uz", "UZ")
            else -> Locale.US
        }
        val langResult = tts?.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.US
        }

        val emotionPitchOffset = if (!naturalMode) {
            0f
        } else {
            when (emotion) {
                TutorEmotion.HAPPY, TutorEmotion.PROUD -> 0.08f
                TutorEmotion.ENCOURAGING -> 0.04f
                TutorEmotion.SERIOUS -> -0.06f
                else -> 0f
            }
        }
        val personaOffset = if (persona == TutorPersona.STRICT_TEACHER) -0.04f else 0.02f
        val effectivePitch = (pitch + emotionPitchOffset + personaOffset).coerceIn(0.75f, 1.40f)
        val effectiveRate = speed.coerceIn(0.70f, 1.40f)

        tts?.setPitch(effectivePitch)
        tts?.setSpeechRate(effectiveRate)
        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
        stopWavePulse()
    }

    fun startListening(
        localeTag: String = "en-US",
        onFinalResult: (String) -> Unit,
        onFallbackToText: (String) -> Unit
    ) {
        _voiceError.value = null
        if (!isSpeechRecognitionAvailable) {
            val msg = "Ovozni tanish xizmati qurilmada mavjud emas — matnli rejim faol."
            _voiceError.value = msg
            onFallbackToText(msg)
            return
        }

        stopSpeaking()
        _partialTranscript.value = ""

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _audioLevel.value = 0.25f
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.12f, 1.0f)
                    _audioLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _audioLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _audioLevel.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "Ovoz aniq eshitilmadi. Qayta urinib ko‘ring yoki matn yozing."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Mikrofon ruxsati berilmadi. Matnli rejimda davom eting."
                        else ->
                            "Ovozli rejim vaqtincha ishlamadi. Matnli rejimda davom etishingiz mumkin."
                    }
                    _voiceError.value = msg
                    onFallbackToText(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _audioLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull().orEmpty().trim()
                    if (best.isNotEmpty()) {
                        _partialTranscript.value = best
                        onFinalResult(best)
                    } else {
                        onFallbackToText("Ovoz tushunarsiz bo‘ldi. Matn bilan yozib ko‘ring.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        _partialTranscript.value = text
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val safeLang = if (localeTag in listOf("en-US", "en-GB", "uz-UZ")) localeTag else "en-US"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, safeLang)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            _audioLevel.value = 0f
            val msg = "Mikrofon ishga tushmadi — matnli rejimda davom eting."
            _voiceError.value = msg
            onFallbackToText(msg)
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _isListening.value = false
        _audioLevel.value = 0f
    }

    fun clearVoiceError() {
        _voiceError.value = null
    }

    private fun startSpeakingWavePulse() {
        pulseJob?.cancel()
        pulseJob = scope.launch {
            var t = 0f
            while (_isSpeaking.value) {
                t += 0.25f
                _audioLevel.value = (0.45f + 0.4f * kotlin.math.abs(sin(t))).coerceIn(0.2f, 1.0f)
                delay(55L)
            }
        }
    }

    private fun stopWavePulse() {
        pulseJob?.cancel()
        _audioLevel.value = 0f
    }

    fun release() {
        pulseJob?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
