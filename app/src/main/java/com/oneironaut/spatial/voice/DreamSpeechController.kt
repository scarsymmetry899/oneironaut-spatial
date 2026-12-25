package com.oneironaut.spatial.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class SpeechUiState(
    val available: Boolean = true,
    val listening: Boolean = false,
    val partial: String = "",
    val finalText: String = "",
    val rms: Float = 0f,
    val status: String = "Mic ready",
    val error: String? = null,
)

class DreamSpeechController(
    context: Context,
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private val _state = MutableStateFlow(
        SpeechUiState(available = SpeechRecognizer.isRecognitionAvailable(appContext)),
    )
    val state: StateFlow<SpeechUiState> = _state

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                available = false,
                status = "Speech recognition unavailable",
                error = "This device has no speech recognizer.",
            )
            return
        }
        stopInternal(resetListening = false)
        val speech = SpeechRecognizer.createSpeechRecognizer(appContext)
        recognizer = speech
        speech.setRecognitionListener(listener)
        val intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
        _state.value = _state.value.copy(listening = true, status = "Listening", error = null, partial = "")
        speech.startListening(intent)
    }

    fun stop() {
        recognizer?.stopListening()
        _state.value = _state.value.copy(listening = false, status = "Stopped")
    }

    fun release() {
        stopInternal(resetListening = true)
    }

    private fun stopInternal(resetListening: Boolean) {
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        if (resetListening) {
            _state.value = _state.value.copy(listening = false, rms = 0f)
        }
    }

    private val listener =
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(status = "Listening", listening = true)
            }

            override fun onBeginningOfSpeech() {
                _state.value = _state.value.copy(status = "Hearing speech")
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _state.value = _state.value.copy(rms = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(status = "Finishing", listening = false, rms = 0f)
            }

            override fun onError(error: Int) {
                _state.value =
                    _state.value.copy(
                        listening = false,
                        rms = 0f,
                        status = "Mic idle",
                        error = errorLabel(error),
                    )
            }

            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                _state.value =
                    _state.value.copy(
                        listening = false,
                        rms = 0f,
                        finalText = text,
                        partial = text,
                        status = if (text.isBlank()) "No speech captured" else "Transcript ready",
                    )
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text =
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) {
                    _state.value = _state.value.copy(partial = text, status = "Listening")
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }

    private fun errorLabel(code: Int): String =
        when (code) {
            SpeechRecognizer.ERROR_AUDIO -> "Microphone error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network needed for speech"
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech matched"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard"
            else -> "Speech error $code"
        }
}
