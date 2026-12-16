package com.workflow360.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.workflow360.app.domain.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = HarborBlue, onPrimary = Paper,
    primaryContainer = HarborBlueContainer, onPrimaryContainer = Ink,
    secondary = DeepTeal, onSecondary = Paper,
    secondaryContainer = TealContainer, onSecondaryContainer = Ink,
    tertiary = Slate, onTertiary = Paper,
    background = Mist, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = Fog, onSurfaceVariant = Slate,
    surfaceContainerLowest = Paper, surfaceContainerLow = Paper,
    surfaceContainer = Paper, surfaceContainerHigh = Fog, surfaceContainerHighest = Fog,
    outline = Slate, outlineVariant = Fog,
    error = SignalRed, onError = Paper, errorContainer = SignalRedContainer, onErrorContainer = SignalRed
)

private val DarkColors = darkColorScheme(
    primary = SkyBlue, onPrimary = NightBackground,
    primaryContainer = SkyBlueContainer, onPrimaryContainer = NightText,
    secondary = AquaTeal, onSecondary = NightBackground,
    secondaryContainer = TealDarkContainer, onSecondaryContainer = NightText,
    tertiary = NightMuted, onTertiary = NightBackground,
    background = NightBackground, onBackground = NightText,
    surface = NightSurface, onSurface = NightText,
    surfaceVariant = NightSurfaceHigh, onSurfaceVariant = NightMuted,
    surfaceContainerLowest = NightBackground, surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurface, surfaceContainerHigh = NightSurfaceHigh, surfaceContainerHighest = NightSurfaceHigh,
    outline = NightMuted, outlineVariant = NightSurfaceHigh,
    error = NightRed, onError = NightBackground, errorContainer = RedDarkContainer, onErrorContainer = NightRed
)

/** Cards use a larger radius than inputs and chips, so hierarchy is visible in the shapes too. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun WorkFlowTheme(themeMode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
