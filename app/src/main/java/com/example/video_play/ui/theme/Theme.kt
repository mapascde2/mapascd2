package com.example.video_play.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = Slate950,
    primaryContainer = AccentBlueDim,
    secondary = AccentCyan,
    onSecondary = Slate950,
    tertiary = AccentCyan,
    onTertiary = Slate950,
    background = Slate950,
    onBackground = Slate200,
    surface = Slate900,
    onSurface = Slate200,
    surfaceContainerLow = Slate800,
    surfaceContainerHigh = SurfaceHigh,
    surfaceVariant = Slate700,
    onSurfaceVariant = Slate400,
    error = ErrorSoft,
    onError = Slate950,
)

private val LightScheme = lightColorScheme(
    primary = AccentBlueDim,
    onPrimary = Color(0xFFFFFFFF),
    secondary = AccentBlue,
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF8FAFC),
    onBackground = Slate900,
    surface = Color(0xFFFFFFFF),
    onSurface = Slate900,
    surfaceContainerLow = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
)

@Composable
fun Video_playTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkScheme else LightScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
