package dev.emlabs.idvision.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = VisionCyan,
    onPrimary = OnCyanDark,
    primaryContainer = VisionCyanDark,
    onPrimaryContainer = TextPrimaryDark,
    secondary = VisionIndigo,
    onSecondary = TextPrimaryDark,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = SlateBorder,
    error = ErrorRoseDark
)

private val LightColorScheme = lightColorScheme(
    primary = VisionCyanLightPrimary,
    onPrimary = OnCyanLight,
    primaryContainer = VisionCyanLightContainer,
    onPrimaryContainer = TextPrimaryLight,
    secondary = VisionIndigoLight,
    onSecondary = OnCyanLight,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    error = ErrorRoseLight
)

@Composable
fun IDVisionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = IDVisionTypography,
        content = content
    )
}
