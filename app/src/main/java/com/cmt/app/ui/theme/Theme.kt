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
    primary = Ink,
    onPrimary = Paper,
    primaryContainer = Lime,
    onPrimaryContainer = Ink,
    secondary = Olive,
    onSecondary = Color.White,
    secondaryContainer = PaperHigh,
    onSecondaryContainer = Ink,
    tertiary = Olive,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperHigh,
    onSurfaceVariant = Muted,
    surfaceContainerLowest = PaperPanel,
    surfaceContainerLow = PaperPanel,
    surfaceContainer = PaperPanel,
    surfaceContainerHigh = PaperHigh,
    surfaceContainerHighest = PaperHighest,
    outline = Line,
    outlineVariant = Line,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Bone,
    onPrimary = Night,
    primaryContainer = Lime,
    onPrimaryContainer = Night,
    secondary = Lime,
    onSecondary = Night,
    secondaryContainer = PanelHigh,
    onSecondaryContainer = Bone,
    tertiary = Lime,
    background = Night,
    onBackground = Bone,
    surface = Night,
    onSurface = Bone,
    surfaceVariant = PanelHigh,
    onSurfaceVariant = Fog,
    surfaceContainerLowest = Night,
    surfaceContainerLow = Panel,
    surfaceContainer = Panel,
    surfaceContainerHigh = PanelHigh,
    surfaceContainerHighest = PanelHighest,
    outline = FogLine,
    outlineVariant = FogLine,
    inverseSurface = Bone,
    inverseOnSurface = Night,
    error = Color(0xFFFF8A80),
)

private val LocalDark = staticCompositionLocalOf { false }

/** App colours beyond Material's roles. */
object CmtColors {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalDark.current

    /** Bento panels and cards (no border, no shadow). */
    val panel: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Panel else PaperPanel

    /** Tiles inside a panel. */
    val tile: Color
        @Composable @ReadOnlyComposable get() = if (isDark) PanelHigh else PaperHigh

    /** The lime accent as text: live values, countdowns. */
    val accentText: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Lime else Olive

    /** Filled accent (main action, progress bar). Text on it is always [Ink]. */
    val accentFill: Color get() = Lime

    /** Warnings such as "off route". */
    val warn: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Amber else AmberDark

    /** Small icons and labels that used to be brand green. */
    val brand: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Bone else Ink

    /** "On route" / "saved". */
    val ok: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Lime else Olive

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
