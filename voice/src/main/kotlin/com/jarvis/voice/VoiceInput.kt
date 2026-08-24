package com.jarvis.voice

/** Boundary for an explicitly initiated, single speech-recognition session. */
interface VoiceInput : AutoCloseable {
    val isRecognitionAvailable: Boolean

    fun start(
        languageTag: String,
        listener: VoiceInputListener,
    )

    fun stop()

    fun cancel()

    override fun close()
}

interface VoiceInputListener {
    fun onReady()

    fun onAudioLevel(rmsDb: Float)

    fun onSpeechEnded()

    fun onPartialTranscript(text: String)

    fun onFinalTranscript(text: String)

    fun onError(error: VoiceInputError)
}

enum class VoiceInputError {
    AUDIO,
    BUSY,
    CLIENT,
    INSUFFICIENT_PERMISSIONS,
    LANGUAGE_NOT_SUPPORTED,
    LANGUAGE_UNAVAILABLE,
    NETWORK,
    NETWORK_TIMEOUT,
    NO_MATCH,
    SERVER,
    SERVER_DISCONNECTED,
    SPEECH_TIMEOUT,
    TOO_MANY_REQUESTS,
    UNKNOWN,
}
