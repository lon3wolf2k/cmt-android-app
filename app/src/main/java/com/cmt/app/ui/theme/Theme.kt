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
    primary = OrangeOnLight,
    onPrimary = Color.White,
    primaryContainer = Orange,
    onPrimaryContainer = Ink,
    secondary = Moss,
    onSecondary = Color.White,
    secondaryContainer = MistTile,
    onSecondaryContainer = Ink,
    tertiary = OrangeOnLight,
    background = Mist,
    onBackground = Ink,
    surface = Mist,
    onSurface = Ink,
    surfaceVariant = MistTile,
    onSurfaceVariant = Moss,
    surfaceContainerLowest = MistPanel,
    surfaceContainerLow = MistPanel,
    surfaceContainer = MistPanel,
    surfaceContainerHigh = MistTile,
    surfaceContainerHighest = MistTileHigh,
    outline = Color(0xFF7D9485),
    outlineVariant = MistTile,
    inverseSurface = Ink,
    inverseOnSurface = Mist,
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = OrangeOnDark,
    onPrimary = Ink,
    primaryContainer = Orange,
    onPrimaryContainer = Ink,
    secondary = Lichen,
    onSecondary = Ink,
    secondaryContainer = ForestTile,
    onSecondaryContainer = Snow,
    tertiary = OrangeOnDark,
    background = Forest,
    onBackground = Snow,
    surface = Forest,
    onSurface = Snow,
    surfaceVariant = ForestTile,
    onSurfaceVariant = Lichen,
    surfaceContainerLowest = Forest,
    surfaceContainerLow = ForestPanel,
    surfaceContainer = ForestPanel,
    surfaceContainerHigh = ForestTile,
    surfaceContainerHighest = ForestControl,
    outline = Color(0xFF7E9A8A),
    outlineVariant = ForestTile,
    inverseSurface = Snow,
    inverseOnSurface = Forest,
    error = Color(0xFFFFB4AB),
)

private val LocalDark = staticCompositionLocalOf { false }

/** App colours beyond Material's roles. */
object CmtColors {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalDark.current

    /** Panels and cards (no border, no shadow). */
    val panel: Color
        @Composable @ReadOnlyComposable get() = if (isDark) ForestPanel else MistPanel

    /** Tiles inside a panel, and the lines between rows. */
    val tile: Color
        @Composable @ReadOnlyComposable get() = if (isDark) ForestTile else MistTile

    /** Buttons and labels that float over the map. */
    val control: Color
        @Composable @ReadOnlyComposable get() = if (isDark) ForestControl else MistPanel

    /** The mountain silhouettes drawn from the GPX elevation. */
    val ridge: Color
        @Composable @ReadOnlyComposable get() = if (isDark) ForestRidge else MistRidge

    /** The orange accent as text: live values, countdowns. */
    val accentText: Color
        @Composable @ReadOnlyComposable get() = if (isDark) OrangeOnDark else OrangeOnLight

    /** Filled accent (main action, the part already run). Text on it is always [Ink]. */
    val accentFill: Color get() = Orange

    /** Warnings such as "off route". */
    val warn: Color
        @Composable @ReadOnlyComposable get() = if (isDark) WarnOnDark else WarnOnLight

    /** Text and outlines of the secondary SOS buttons. */
    val sosOutline: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Color(0xFFFFB4AB) else Color(0xFF8E0000)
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
