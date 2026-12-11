package com.cmt.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Moss,
    onPrimaryContainer = Ink,
    secondary = Orange,
    onSecondary = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7EEE8),
    onSurfaceVariant = Muted,
    outline = Line,
)

private val DarkColors = darkColorScheme(
    primary = Moss,
    onPrimary = Ink,
    primaryContainer = ForestLight,
    onPrimaryContainer = Color.White,
    secondary = Orange,
    onSecondary = Ink,
)

@Composable
fun CmtTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
