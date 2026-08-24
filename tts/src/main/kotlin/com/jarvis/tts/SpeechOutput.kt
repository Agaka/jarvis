package com.jarvis.tts

/** Android text-to-speech boundary. Implemented in SOB-10. */
interface SpeechOutput {
    fun speak(text: String)

    fun stop()
}
