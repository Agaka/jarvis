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
import android.util.Log

class AndroidVoiceInput(context: Context) : VoiceInput {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var currentListener: VoiceInputListener? = null
    private var sessionGeneration = 0L

    override val isRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    override fun start(
        languageTag: String,
        listener: VoiceInputListener,
    ) = onMainThread {
        if (!isRecognitionAvailable) {
            listener.onError(VoiceInputError.SERVER)
            return@onMainThread
        }

        runCatching {
            currentListener = null
            releaseRecognizer(cancelFirst = true)
            val generation = ++sessionGeneration
            currentListener = listener
            val activeRecognizer = createRecognizer().also {
                recognizer = it
                it.setRecognitionListener(RecognitionCallbacks(generation))
            }
            Log.d(TAG, "Starting speech recognition session=$generation")
            activeRecognizer.startListening(createRecognizerIntent(languageTag))
        }.onFailure {
            currentListener = null
            releaseRecognizer()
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
        sessionGeneration++
        currentListener = null
        releaseRecognizer(cancelFirst = true)
    }

    override fun close() = onMainThread {
        sessionGeneration++
        currentListener = null
        releaseRecognizer(cancelFirst = true)
    }

    private fun createRecognizer(): SpeechRecognizer =
        SpeechRecognizer.createSpeechRecognizer(appContext)

    private fun createRecognizerIntent(languageTag: String) =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putExtra(
                    RecognizerIntent.EXTRA_ENABLE_FORMATTING,
                    RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY,
                )
            }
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

    private fun completeWithError(
        error: VoiceInputError,
        generation: Long = sessionGeneration,
    ) {
        if (generation != sessionGeneration) return
        val listener = currentListener ?: return
        currentListener = null
        sessionGeneration++
        releaseRecognizer()
        listener.onError(error)
    }

    private fun releaseRecognizer(cancelFirst: Boolean = false) {
        recognizer?.let { activeRecognizer ->
            if (cancelFirst) {
                runCatching { activeRecognizer.cancel() }
            }
            runCatching { activeRecognizer.destroy() }
        }
        recognizer = null
    }

    private inner class RecognitionCallbacks(
        private val generation: Long,
    ) : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "Speech recognition ready session=$generation")
            listenerForSession()?.onReady()
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            listenerForSession()?.onAudioLevel(rmsdB)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            Log.d(TAG, "Speech ended session=$generation")
            listenerForSession()?.onSpeechEnded()
        }

        override fun onError(error: Int) {
            val mappedError = mapSpeechRecognizerError(error)
            Log.w(TAG, "Speech recognition failed session=$generation error=$mappedError ($error)")
            completeWithError(mappedError, generation)
        }

        override fun onResults(results: Bundle?) {
            if (generation != sessionGeneration) return
            val listener = currentListener ?: return
            currentListener = null
            sessionGeneration++
            val transcript = firstTranscript(results)
            Log.d(TAG, "Speech result session=$generation hasTranscript=${transcript != null}")
            releaseRecognizer()
            transcript?.let(listener::onFinalTranscript)
                ?: listener.onError(VoiceInputError.NO_MATCH)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            firstTranscript(partialResults)?.let { transcript ->
                listenerForSession()?.onPartialTranscript(transcript)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        private fun listenerForSession(): VoiceInputListener? =
            currentListener.takeIf { generation == sessionGeneration }
    }

    private companion object {
        const val TAG = "JarvisVoiceInput"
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
