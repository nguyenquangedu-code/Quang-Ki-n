package com.example.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.SpeechAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "TtsManager"

data class TtsState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeTag: String? = null,
    val accent: SpeechAccent = SpeechAccent.US,
    val speechRate: Float = 1.0f,
    val statusMessage: String? = null
)

class TtsManager(context: Context) {
    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                applyAccent(_state.value.accent)
                tts?.setSpeechRate(_state.value.speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = true, activeTag = utteranceId)
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false, activeTag = null)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            isSpeaking = false,
                            activeTag = null,
                            statusMessage = "Không thể phát âm thanh trên thiết bị này."
                        )
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.value = _state.value.copy(
                            isSpeaking = false,
                            activeTag = null,
                            statusMessage = "Lỗi phát âm thanh (mã $errorCode)."
                        )
                    }
                })
                _state.value = _state.value.copy(isReady = true, statusMessage = null)
            } else {
                Log.e(TAG, "TextToSpeech init failed with status=$status")
                _state.value = _state.value.copy(
                    isReady = false,
                    statusMessage = "Thiết bị chưa kích hoạt bộ tổng hợp giọng nói tiếng Anh (TTS)."
                )
            }
        }
    }

    fun setAccent(accent: SpeechAccent) {
        _state.value = _state.value.copy(accent = accent)
        if (_state.value.isReady) {
            applyAccent(accent)
        }
    }

    fun setSpeechRate(rate: Float) {
        _state.value = _state.value.copy(speechRate = rate)
        tts?.setSpeechRate(rate)
    }

    private fun applyAccent(accent: SpeechAccent) {
        val locale = when (accent) {
            SpeechAccent.US -> Locale.US
            SpeechAccent.UK -> Locale.UK
        }
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Fallback to general English if exact UK/US pack isn't installed
            tts?.setLanguage(Locale.ENGLISH)
            _state.value = _state.value.copy(
                statusMessage = "Đang dùng giọng tiếng Anh mặc định (gói ${accent.labelVi} chưa tải trên máy)."
            )
        } else {
            _state.value = _state.value.copy(statusMessage = null)
        }
    }

    fun speak(text: String, tag: String = UUID.randomUUID().toString()) {
        val engine = tts ?: return
        if (!_state.value.isReady) {
            _state.value = _state.value.copy(
                statusMessage = "Bộ đọc giọng nói chưa sẵn sàng. Vui lòng thử lại sau giây lát."
            )
            return
        }
        applyAccent(_state.value.accent)
        engine.setSpeechRate(_state.value.speechRate)
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, tag)
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, tag)
    }

    fun stop() {
        tts?.stop()
        _state.value = _state.value.copy(isSpeaking = false, activeTag = null)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
