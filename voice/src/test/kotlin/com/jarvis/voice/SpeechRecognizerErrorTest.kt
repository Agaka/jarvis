package com.jarvis.voice

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechRecognizerErrorTest {
    @Test
    fun `maps common recognizer failures to domain errors`() {
        assertEquals(
            VoiceInputError.SPEECH_TIMEOUT,
            mapSpeechRecognizerError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT),
        )
        assertEquals(
            VoiceInputError.NO_MATCH,
            mapSpeechRecognizerError(SpeechRecognizer.ERROR_NO_MATCH),
        )
        assertEquals(
            VoiceInputError.INSUFFICIENT_PERMISSIONS,
            mapSpeechRecognizerError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS),
        )
    }

    @Test
    fun `maps unknown recognizer failure safely`() {
        assertEquals(VoiceInputError.UNKNOWN, mapSpeechRecognizerError(Int.MAX_VALUE))
    }
}
