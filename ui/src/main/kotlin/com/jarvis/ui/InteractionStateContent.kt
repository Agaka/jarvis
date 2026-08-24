package com.jarvis.ui

internal data class InteractionStateContent(
    val title: String,
    val description: String,
    val isActive: Boolean,
    val canRetry: Boolean = false,
)

internal fun InteractionState.content(): InteractionStateContent = when (this) {
    InteractionState.Idle -> InteractionStateContent(
        title = "Pronto",
        description = "Aguardando um comando de voz.",
        isActive = false,
    )
    InteractionState.Listening -> InteractionStateContent(
        title = "Ouvindo",
        description = "Fale naturalmente. Sua voz está sendo capturada.",
        isActive = true,
    )
    InteractionState.Transcribing -> InteractionStateContent(
        title = "Transcrevendo",
        description = "Transformando sua fala em texto.",
        isActive = true,
    )
    InteractionState.Sending -> InteractionStateContent(
        title = "Enviando",
        description = "Entregando a mensagem ao ChatGPT.",
        isActive = true,
    )
    InteractionState.Waiting -> InteractionStateContent(
        title = "Aguardando",
        description = "O ChatGPT está preparando a resposta.",
        isActive = true,
    )
    InteractionState.Compressing -> InteractionStateContent(
        title = "Resumindo",
        description = "Preparando uma resposta curta para fala.",
        isActive = true,
    )
    InteractionState.Speaking -> InteractionStateContent(
        title = "Falando",
        description = "Reproduzindo a resposta em voz alta.",
        isActive = true,
    )
    is InteractionState.Error -> InteractionStateContent(
        title = "Algo deu errado",
        description = message,
        isActive = false,
        canRetry = true,
    )
}
