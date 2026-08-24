package com.jarvis.voice

/** Boundary for push-to-talk speech recognition. Implemented in SOB-6. */
interface VoiceInput {
    fun start(listener: VoiceInputListener)

    fun stop()

    fun cancel()
}

interface VoiceInputListener {
    fun onListening()

    fun onPartialTranscript(text: String)

    fun onFinalTranscript(text: String)

    fun onError(message: String)
}
