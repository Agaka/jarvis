package com.jarvis.chatgptbridge

/**
 * Boundary for the ChatGPT Android accessibility bridge.
 *
 * Accessibility selectors and heuristics must remain inside this module when the implementation
 * is added in SOB-7 and SOB-8.
 */
interface ChatGptBridge {
    suspend fun sendMessage(text: String): BridgeResult<Unit>

    suspend fun awaitAssistantResponse(timeoutMs: Long): BridgeResult<String>
}

sealed interface BridgeResult<out T> {
    data class Success<T>(val value: T) : BridgeResult<T>

    data class Failure(val message: String) : BridgeResult<Nothing>
}
