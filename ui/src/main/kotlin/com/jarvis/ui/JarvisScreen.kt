package com.jarvis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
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
    onRetry: () -> Unit = {},
) {
    val content = state.content()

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
                    StateIndicator(state = state, isActive = content.isActive)
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = content.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = content.description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )

                    if (content.canRetry) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = onRetry) {
                            Text("Tentar novamente")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = "O app não mantém histórico de conversas.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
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

private class InteractionStatePreviewProvider : PreviewParameterProvider<InteractionState> {
    override val values: Sequence<InteractionState> = sequence {
        yieldAll(InteractionState.workflow)
        yield(InteractionState.Error("Não foi possível concluir a etapa."))
    }
}

@Preview(showBackground = true)
@Composable
private fun JarvisScreenPreview(
    @PreviewParameter(InteractionStatePreviewProvider::class) state: InteractionState,
) {
    JarvisTheme {
        JarvisScreen(state = state)
    }
}
