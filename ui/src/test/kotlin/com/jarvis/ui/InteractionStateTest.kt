package com.jarvis.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InteractionStateTest {
    @Test
    fun `workflow exposes states in pipeline order`() {
        assertEquals(
            listOf(
                "idle",
                "listening",
                "transcribing",
                "sending",
                "waiting",
                "compressing",
                "speaking",
            ),
            InteractionState.workflow.map(InteractionState::key),
        )
    }

    @Test
    fun `only error exposes retry action`() {
        InteractionState.workflow.forEach { state ->
            assertFalse(state.content().canRetry)
        }

        assertTrue(InteractionState.Error("Timeout").content().canRetry)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `error requires a useful message`() {
        InteractionState.Error("  ")
    }
}
