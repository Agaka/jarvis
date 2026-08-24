package com.jarvis.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class AndroidVoiceInput(context: Context) : VoiceInput {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var currentListener: VoiceInputListener? = null

    override val isRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext))

    override fun start(
        languageTag: String,
        listener: VoiceInputListener,
    ) = onMainThread {
        if (!isRecognitionAvailable) {
            listener.onError(VoiceInputError.SERVER)
            return@onMainThread
        }

        currentListener = listener

        runCatching {
            val activeRecognizer = recognizer ?: createRecognizer().also {
                recognizer = it
                it.setRecognitionListener(RecognitionCallbacks())
            }
            activeRecognizer.startListening(createRecognizerIntent(languageTag))
        }.onFailure {
            currentListener = null
            listener.onError(
                if (it is SecurityException) {
                    VoiceInputError.INSUFFICIENT_PERMISSIONS
                } else {
                    VoiceInputError.CLIENT
                },
            )
        }
    }

    override fun stop() = onMainThread {
        runCatching { recognizer?.stopListening() }
            .onFailure { completeWithError(VoiceInputError.CLIENT) }
    }

    override fun cancel() = onMainThread {
        currentListener = null
        runCatching { recognizer?.cancel() }
    }

    override fun close() = onMainThread {
        currentListener = null
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
    }

    private fun createRecognizer(): SpeechRecognizer =
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }

    private fun createRecognizerIntent(languageTag: String) =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

    private fun onMainThread(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun firstTranscript(results: Bundle?): String? =
        results
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            ?.trim()
            ?.takeIf(String::isNotEmpty)

    private fun completeWithError(error: VoiceInputError) {
        val listener = currentListener ?: return
        currentListener = null
        listener.onError(error)
    }

    private inner class RecognitionCallbacks : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            currentListener?.onReady()
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            currentListener?.onAudioLevel(rmsdB)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            currentListener?.onSpeechEnded()
        }

        override fun onError(error: Int) {
            completeWithError(mapSpeechRecognizerError(error))
        }

        override fun onResults(results: Bundle?) {
            val listener = currentListener ?: return
            currentListener = null
            firstTranscript(results)?.let(listener::onFinalTranscript)
                ?: listener.onError(VoiceInputError.NO_MATCH)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            firstTranscript(partialResults)?.let { transcript ->
                currentListener?.onPartialTranscript(transcript)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}

internal fun mapSpeechRecognizerError(error: Int): VoiceInputError = when (error) {
    SpeechRecognizer.ERROR_AUDIO -> VoiceInputError.AUDIO
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> VoiceInputError.BUSY
    SpeechRecognizer.ERROR_CLIENT -> VoiceInputError.CLIENT
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceInputError.INSUFFICIENT_PERMISSIONS
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> VoiceInputError.LANGUAGE_NOT_SUPPORTED
    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> VoiceInputError.LANGUAGE_UNAVAILABLE
    SpeechRecognizer.ERROR_NETWORK -> VoiceInputError.NETWORK
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> VoiceInputError.NETWORK_TIMEOUT
    SpeechRecognizer.ERROR_NO_MATCH -> VoiceInputError.NO_MATCH
    SpeechRecognizer.ERROR_SERVER -> VoiceInputError.SERVER
    SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> VoiceInputError.SERVER_DISCONNECTED
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceInputError.SPEECH_TIMEOUT
    SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> VoiceInputError.TOO_MANY_REQUESTS
    else -> VoiceInputError.UNKNOWN
}
