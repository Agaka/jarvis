package com.jarvis.ui

sealed interface InteractionState {
    val key: String

    data object Idle : InteractionState {
        override val key = "idle"
    }

    data object Listening : InteractionState {
        override val key = "listening"
    }

    data object Transcribing : InteractionState {
        override val key = "transcribing"
    }

    data object Sending : InteractionState {
        override val key = "sending"
    }

    data object Waiting : InteractionState {
        override val key = "waiting"
    }

    data object Compressing : InteractionState {
        override val key = "compressing"
    }

    data object Speaking : InteractionState {
        override val key = "speaking"
    }

    data class Error(val message: String) : InteractionState {
        override val key = "error"

        init {
            require(message.isNotBlank()) { "Error message must not be blank" }
        }
    }

    companion object {
        val workflow: List<InteractionState> = listOf(
            Idle,
            Listening,
            Transcribing,
            Sending,
            Waiting,
            Compressing,
            Speaking,
        )
    }
}
