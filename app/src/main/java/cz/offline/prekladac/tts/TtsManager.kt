package cz.offline.prekladac.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Obal nad nativním Android TextToSpeech (funguje offline, pokud má
 * TTS engine v telefonu stažená hlasová data pro daný jazyk).
 */
class TtsManager(context: Context) : TextToSpeech.OnInitListener {

    enum class SpeakResult { OK, NOT_READY, LANGUAGE_MISSING, LANGUAGE_NOT_SUPPORTED, ERROR }

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            _isSpeaking.value = true
        }

        override fun onDone(utteranceId: String?) {
            _isSpeaking.value = false
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            _isSpeaking.value = false
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            _isSpeaking.value = false
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) {
            _isSpeaking.value = false
        }
    }

    // Vytvořeno až po inicializaci ostatních polí (onInit je může použít).
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)

    init {
        tts?.setOnUtteranceProgressListener(progressListener)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setOnUtteranceProgressListener(progressListener)
            _isReady.value = true
        } else {
            _isReady.value = false
        }
    }

    fun speak(text: String, locale: Locale): SpeakResult {
        val engine = tts ?: return SpeakResult.NOT_READY
        if (!_isReady.value) return SpeakResult.NOT_READY
        if (text.isBlank()) return SpeakResult.ERROR

        when (engine.setLanguage(locale)) {
            TextToSpeech.LANG_MISSING_DATA -> return SpeakResult.LANGUAGE_MISSING
            TextToSpeech.LANG_NOT_SUPPORTED -> return SpeakResult.LANGUAGE_NOT_SUPPORTED
        }

        val safeText = text.take(TextToSpeech.getMaxSpeechInputLength())
        val result = engine.speak(
            safeText,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "utterance_${System.currentTimeMillis()}"
        )
        return if (result == TextToSpeech.SUCCESS) SpeakResult.OK else SpeakResult.ERROR
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isReady.value = false
        _isSpeaking.value = false
    }
}
