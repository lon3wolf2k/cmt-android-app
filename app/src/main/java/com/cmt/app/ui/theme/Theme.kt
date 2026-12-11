package com.cmt.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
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
    background = Color(0xFF0E1712),
    onBackground = Color(0xFFE6ECE7),
    surface = Color(0xFF16221B),
    onSurface = Color(0xFFE6ECE7),
    surfaceVariant = Color(0xFF243329),
    onSurfaceVariant = Color(0xFFB8C6BC),
    outline = Color(0xFF3B4C41),
)

private val LocalDark = staticCompositionLocalOf { false }

/** Brand colours that need a lighter shade on dark backgrounds to stay readable. */
object CmtColors {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalDark.current

    /** Orange text (dates, warnings). */
    val accentText: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Orange else OrangeDark

    /** Forest green text and icons. */
    val brand: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Moss else Forest

    /** "On route" green. */
    val ok: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Color(0xFF7BC89A) else Ok

    /** Text and outlines of the secondary SOS buttons. */
    val sosOutline: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Color(0xFFFF8A80) else Color(0xFF8E0000)
}

@Composable
fun CmtTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalDark provides useDarkTheme) {
        MaterialTheme(
            colorScheme = if (useDarkTheme) DarkColors else LightColors,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
