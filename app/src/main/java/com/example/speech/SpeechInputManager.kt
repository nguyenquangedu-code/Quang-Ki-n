package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.data.model.SpeechAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "SpeechInputManager"

data class SpeechInputState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val errorMessage: String? = null,
    val preferTextFallback: Boolean = false
)

class SpeechInputManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private val recognitionSupported = SpeechRecognizer.isRecognitionAvailable(context)

    private val _state = MutableStateFlow(
        SpeechInputState(
            isAvailable = recognitionSupported,
            preferTextFallback = !recognitionSupported,
            errorMessage = if (!recognitionSupported) {
                "Thiết bị chưa hỗ trợ nhận diện giọng nói (Speech-to-Text). Đã tự động bật khung nhập văn bản thay thế."
            } else {
                null
            }
        )
    )
    val state: StateFlow<SpeechInputState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null

    fun setPreferTextFallback(prefer: Boolean) {
        _state.value = _state.value.copy(preferTextFallback = prefer)
    }

    fun markPermissionDenied() {
        _state.value = _state.value.copy(
            isListening = false,
            preferTextFallback = true,
            errorMessage = "Chưa có quyền Micro. Bạn có thể nhập câu trả lời bằng bàn phím bên dưới để tiếp tục luyện tập."
        )
    }

    fun startListening(accent: SpeechAccent) {
        if (!recognitionSupported) {
            _state.value = _state.value.copy(
                isAvailable = false,
                preferTextFallback = true,
                errorMessage = "Thiết bị không hỗ trợ nhận diện giọng nói. Hãy dùng khung nhập văn bản bên dưới."
            )
            return
        }

        try {
            stopListening()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        partialTranscript = "",
                        errorMessage = null
                    )
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH ->
                            "Không nhận rõ giọng nói. Bạn hãy thử nói lại hoặc dùng khung nhập văn bản."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "Chưa nghe thấy giọng nói. Nhấn Micro để thử lại."
                        SpeechRecognizer.ERROR_AUDIO ->
                            "Không thể thu âm từ Micro. Đã bật khung nhập văn bản thay thế."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Thiếu quyền truy cập Micro. Đã bật khung nhập văn bản thay thế."
                        else ->
                            "Nhận diện giọng nói tạm thời không khả dụng (mã $error). Bạn có thể nhập trực tiếp bên dưới."
                    }
                    Log.w(TAG, "SpeechRecognizer error=$error")
                    val shouldFallback = error == SpeechRecognizer.ERROR_AUDIO ||
                        error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                        error == SpeechRecognizer.ERROR_SERVER
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorMessage = message,
                        preferTextFallback = _state.value.preferTextFallback || shouldFallback
                    )
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    _state.value = _state.value.copy(
                        isListening = false,
                        partialTranscript = best,
                        errorMessage = null
                    )
                    if (best.isNotBlank()) {
                        onFinalTranscript(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = _state.value.copy(partialTranscript = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, accent.languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, accent.languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _state.value = _state.value.copy(
                isListening = false,
                isAvailable = false,
                preferTextFallback = true,
                errorMessage = "Không khởi động được Micro. Đã tự động chuyển sang khung nhập văn bản."
            )
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            _state.value = _state.value.copy(isListening = false)
        }
    }

    fun destroy() {
        stopListening()
    }
}
