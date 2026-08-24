package com.jarvis.app

import com.jarvis.voice.VoiceInputError
import org.junit.Assert.assertEquals
import org.junit.Test

class VoicePresentationTest {
    @Test
    fun `normalizes audio level to unit interval`() {
        assertEquals(0f, normalizeAudioLevel(-20f))
        assertEquals(0f, normalizeAudioLevel(-2f))
        assertEquals(0.5f, normalizeAudioLevel(4f))
        assertEquals(1f, normalizeAudioLevel(20f))
    }

    @Test
    fun `recognizer errors have readable messages`() {
        VoiceInputError.entries.forEach { error ->
            check(error.toUserMessage().isNotBlank())
        }
    }
}
