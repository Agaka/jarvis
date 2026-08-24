package com.jarvis.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.ui.InteractionState
import com.jarvis.voice.AndroidVoiceInput
import com.jarvis.voice.VoiceInput
import com.jarvis.voice.VoiceInputError
import com.jarvis.voice.VoiceInputListener
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JarvisVoiceUiState(
    val interactionState: InteractionState = InteractionState.Idle,
    val transcript: String? = null,
    val partialTranscript: String? = null,
    val audioLevel: Float = 0f,
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {
    private val voiceInput: VoiceInput = AndroidVoiceInput(application)
    private val _uiState = MutableStateFlow(JarvisVoiceUiState())
    private var timeoutJob: Job? = null

    val uiState = _uiState.asStateFlow()

    fun startListening() {
        val currentState = _uiState.value.interactionState
        if (currentState == InteractionState.Listening ||
            currentState == InteractionState.Transcribing
        ) {
            return
        }

        if (!voiceInput.isRecognitionAvailable) {
            showError("O reconhecimento de voz não está disponível neste aparelho.")
            return
        }

        _uiState.value = JarvisVoiceUiState(interactionState = InteractionState.Listening)
        scheduleTimeout(LISTENING_TIMEOUT_MS) {
            voiceInput.cancel()
            showError("Tempo limite atingido. Segure o botão e tente falar novamente.")
        }

        voiceInput.start(
            languageTag = Locale.getDefault().toLanguageTag(),
            listener = recognitionListener,
        )
    }

    fun stopListening() {
        if (_uiState.value.interactionState != InteractionState.Listening) {
            return
        }

        voiceInput.stop()
        beginTranscribing()
    }

    fun cancelListening() {
        timeoutJob?.cancel()
        timeoutJob = null
        voiceInput.cancel()
        _uiState.value = JarvisVoiceUiState()
    }

    fun discardTranscript() {
        if (_uiState.value.interactionState == InteractionState.Listening ||
            _uiState.value.interactionState == InteractionState.Transcribing
        ) {
            voiceInput.cancel()
        }
        timeoutJob?.cancel()
        timeoutJob = null
        _uiState.value = JarvisVoiceUiState()
    }

    fun onMicrophonePermissionDenied() {
        showError("Permita o acesso ao microfone para usar o push-to-talk.")
    }

    fun dismissError() {
        if (_uiState.value.interactionState is InteractionState.Error) {
            _uiState.value = JarvisVoiceUiState()
        }
    }

    override fun onCleared() {
        timeoutJob?.cancel()
        voiceInput.close()
        super.onCleared()
    }

    private fun beginTranscribing() {
        if (_uiState.value.interactionState == InteractionState.Transcribing) {
            return
        }

        timeoutJob?.cancel()
        _uiState.update {
            it.copy(
                interactionState = InteractionState.Transcribing,
                audioLevel = 0f,
            )
        }
        scheduleTimeout(TRANSCRIPTION_TIMEOUT_MS) {
            voiceInput.cancel()
            showError("A transcrição demorou demais. Tente novamente.")
        }
    }

    private fun completeTranscript(text: String) {
        timeoutJob?.cancel()
        timeoutJob = null
        _uiState.value = JarvisVoiceUiState(
            interactionState = InteractionState.Idle,
            transcript = text,
        )
    }

    private fun showError(message: String) {
        timeoutJob?.cancel()
        timeoutJob = null
        val recoverableTranscript = _uiState.value.partialTranscript
        _uiState.value = JarvisVoiceUiState(
            interactionState = InteractionState.Error(message),
            transcript = recoverableTranscript,
        )
    }

    private fun scheduleTimeout(
        timeoutMs: Long,
        onTimeout: () -> Unit,
    ) {
        timeoutJob?.cancel()
        timeoutJob = viewModelScope.launch {
            delay(timeoutMs)
            onTimeout()
        }
    }

    private val recognitionListener = object : VoiceInputListener {
        override fun onReady() = Unit

        override fun onAudioLevel(rmsDb: Float) {
            if (_uiState.value.interactionState == InteractionState.Listening) {
                _uiState.update {
                    it.copy(audioLevel = normalizeAudioLevel(rmsDb))
                }
            }
        }

        override fun onSpeechEnded() {
            if (_uiState.value.interactionState == InteractionState.Listening) {
                beginTranscribing()
            }
        }

        override fun onPartialTranscript(text: String) {
            _uiState.update { it.copy(partialTranscript = text) }
        }

        override fun onFinalTranscript(text: String) {
            completeTranscript(text)
        }

        override fun onError(error: VoiceInputError) {
            showError(error.toUserMessage())
        }
    }

    private companion object {
        const val LISTENING_TIMEOUT_MS = 20_000L
        const val TRANSCRIPTION_TIMEOUT_MS = 10_000L
    }
}

internal fun normalizeAudioLevel(rmsDb: Float): Float =
    ((rmsDb + 2f) / 12f).coerceIn(0f, 1f)

internal fun VoiceInputError.toUserMessage(): String = when (this) {
    VoiceInputError.AUDIO -> "Não foi possível capturar o áudio. Verifique o microfone."
    VoiceInputError.BUSY -> "O reconhecimento de voz está ocupado. Aguarde e tente novamente."
    VoiceInputError.INSUFFICIENT_PERMISSIONS ->
        "O acesso ao microfone é necessário para transcrever sua voz."
    VoiceInputError.LANGUAGE_NOT_SUPPORTED,
    VoiceInputError.LANGUAGE_UNAVAILABLE,
    -> "O reconhecimento no idioma do aparelho não está disponível."
    VoiceInputError.NETWORK,
    VoiceInputError.NETWORK_TIMEOUT,
    VoiceInputError.SERVER,
    VoiceInputError.SERVER_DISCONNECTED,
    -> "O serviço de reconhecimento de voz está indisponível. Tente novamente."
    VoiceInputError.NO_MATCH -> "Não consegui entender a fala. Segure o botão e tente novamente."
    VoiceInputError.SPEECH_TIMEOUT -> "Nenhuma fala foi detectada. Tente novamente."
    VoiceInputError.TOO_MANY_REQUESTS -> "Muitas tentativas seguidas. Aguarde um instante."
    VoiceInputError.CLIENT,
    VoiceInputError.UNKNOWN,
    -> "Não foi possível concluir a transcrição. Tente novamente."
}
