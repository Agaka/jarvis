package com.jarvis.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2856A3),
    onPrimary = Color.White,
    tertiary = Color(0xFF087F6C),
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFECEFF4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    tertiary = Color(0xFF78D8C3),
    background = Color(0xFF101318),
    surface = Color(0xFF101318),
    surfaceContainer = Color(0xFF1B2028),
)

@Composable
fun JarvisTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
