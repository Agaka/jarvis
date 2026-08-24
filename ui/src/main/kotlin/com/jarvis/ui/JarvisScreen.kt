package com.jarvis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.jarvis.ui.theme.JarvisTheme

@Composable
fun JarvisScreen(
    state: InteractionState,
    modifier: Modifier = Modifier,
    transcript: String? = null,
    partialTranscript: String? = null,
    audioLevel: Float = 0f,
    retryLabel: String = "Tentar novamente",
    onPushToTalkStart: () -> Unit = {},
    onPushToTalkEnd: () -> Unit = {},
    onCancel: () -> Unit = {},
    onDiscardTranscript: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val content = state.content()
    val visibleTranscript = partialTranscript ?: transcript
    val description = if (state == InteractionState.Idle && transcript != null) {
        "Confira a transcrição antes da próxima etapa."
    } else {
        content.description
    }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Text(
                text = "JARVIS",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Voice bridge",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )

            Spacer(modifier = Modifier.weight(1f))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { stateDescription = state.key },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state == InteractionState.Idle || state == InteractionState.Listening) {
                        PushToTalkControl(
                            isListening = state == InteractionState.Listening,
                            isRepeat = transcript != null,
                            audioLevel = audioLevel,
                            onStart = onPushToTalkStart,
                            onStop = onPushToTalkEnd,
                            onCancel = onCancel,
                        )
                    } else {
                        StateIndicator(state = state, isActive = content.isActive)
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = content.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )

                    visibleTranscript?.takeIf(String::isNotBlank)?.let { text ->
                        Spacer(modifier = Modifier.height(24.dp))
                        TranscriptCard(
                            text = text,
                            isPartial = partialTranscript != null,
                        )
                    }

                    when {
                        state is InteractionState.Error -> {
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(onClick = onRetry) {
                                Text(retryLabel)
                            }
                        }
                        state == InteractionState.Listening ||
                            state == InteractionState.Transcribing -> {
                            Spacer(modifier = Modifier.height(16.dp))
                            TextButton(onClick = onCancel) {
                                Text("Cancelar")
                            }
                        }
                        state == InteractionState.Idle && transcript != null -> {
                            Spacer(modifier = Modifier.height(16.dp))
                            TextButton(onClick = onDiscardTranscript) {
                                Text("Descartar transcrição")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = "O microfone só é usado enquanto você mantém o botão pressionado.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PushToTalkControl(
    isListening: Boolean,
    isRepeat: Boolean,
    audioLevel: Float,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onCancel: () -> Unit,
) {
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnStop by rememberUpdatedState(onStop)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentIsListening by rememberUpdatedState(isListening)
    val label = when {
        isListening -> "Solte para transcrever"
        isRepeat -> "Segure para repetir"
        else -> "Segure para falar"
    }
    val buttonColor = if (isListening) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier
                .size(132.dp)
                .scale(1f + (audioLevel.coerceIn(0f, 1f) * 0.1f))
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = label
                    onClick(
                        label = if (isListening) {
                            "Parar e transcrever"
                        } else {
                            "Iniciar captura de voz"
                        },
                    ) {
                        if (currentIsListening) currentOnStop() else currentOnStart()
                        true
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false).consume()
                        currentOnStart()
                        if (waitForUpOrCancellation() != null) {
                            currentOnStop()
                        } else {
                            currentOnCancel()
                        }
                    }
                },
            shape = CircleShape,
            color = buttonColor,
            contentColor = Color.White,
            shadowElevation = if (isListening) 12.dp else 4.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    modifier = Modifier.size(48.dp),
                    painter = painterResource(R.drawable.ic_mic),
                    contentDescription = null,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = label,
            color = buttonColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TranscriptCard(
    text: String,
    isPartial: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isPartial) "TRANSCRIÇÃO AO VIVO" else "TRANSCRIÇÃO",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (isPartial) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SelectionContainer {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun StateIndicator(
    state: InteractionState,
    isActive: Boolean,
) {
    val indicatorColor = when (state) {
        InteractionState.Idle -> MaterialTheme.colorScheme.primary
        is InteractionState.Error -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }

    Box(
        modifier = Modifier.size(88.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isActive) {
            CircularProgressIndicator(
                modifier = Modifier.fillMaxSize(),
                color = indicatorColor,
                strokeWidth = 4.dp,
            )
        }
        Box(
            modifier = Modifier
                .size(if (isActive) 56.dp else 72.dp)
                .clip(CircleShape)
                .background(indicatorColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(indicatorColor),
            )
        }
    }
}

private data class PreviewScenario(
    val state: InteractionState,
    val transcript: String? = null,
    val partialTranscript: String? = null,
    val audioLevel: Float = 0f,
)

private class InteractionStatePreviewProvider : PreviewParameterProvider<PreviewScenario> {
    override val values = sequenceOf(
        PreviewScenario(InteractionState.Idle),
        PreviewScenario(
            state = InteractionState.Listening,
            partialTranscript = "Esta é uma transcrição parcial enquanto eu falo.",
            audioLevel = 0.6f,
        ),
        PreviewScenario(
            state = InteractionState.Transcribing,
            partialTranscript = "Esta é uma transcrição parcial enquanto eu falo.",
        ),
        PreviewScenario(
            state = InteractionState.Idle,
            transcript = "Esta é a transcrição final pronta para ser revisada.",
        ),
        PreviewScenario(InteractionState.Error("Não foi possível concluir a transcrição.")),
    )
}

@Preview(showBackground = true)
@Composable
private fun JarvisScreenPreview(
    @PreviewParameter(InteractionStatePreviewProvider::class) scenario: PreviewScenario,
) {
    JarvisTheme {
        JarvisScreen(
            state = scenario.state,
            transcript = scenario.transcript,
            partialTranscript = scenario.partialTranscript,
            audioLevel = scenario.audioLevel,
        )
    }
}
