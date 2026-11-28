package com.openjarvis.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val VoidDarkColors = darkColorScheme(
    primary = VoidColor.Cyan,
    onPrimary = VoidColor.VoidBlack,
    primaryContainer = VoidColor.Cyan.copy(alpha = 0.15f),
    onPrimaryContainer = VoidColor.TextPrimary,
    secondary = VoidColor.Violet,
    onSecondary = VoidColor.TextPrimary,
    secondaryContainer = VoidColor.Violet.copy(alpha = 0.15f),
    onSecondaryContainer = VoidColor.TextPrimary,
    tertiary = VoidColor.Amber,
    onTertiary = VoidColor.VoidBlack,
    background = VoidColor.VoidBlack,
    onBackground = VoidColor.TextPrimary,
    surface = VoidColor.VoidDeep,
    onSurface = VoidColor.TextPrimary,
    surfaceVariant = VoidColor.VoidSurface2,
    onSurfaceVariant = VoidColor.TextSecondary,
    outline = VoidColor.BorderSubtle,
    outlineVariant = VoidColor.BorderGlowDim,
    error = VoidColor.Red,
    onError = VoidColor.TextPrimary,
    surfaceDim = VoidColor.VoidBlack,
    surfaceBright = VoidColor.VoidSurface2,
    surfaceContainerLow = VoidColor.VoidSurface,
    surfaceContainerMedium = VoidColor.VoidSurface2,
    surfaceContainerHigh = VoidColor.Void800,
    surfaceContainerHighest = VoidColor.Void800,
)

private val VoidLightColors = lightColorScheme(
    primary = VoidColor.Violet,
    onPrimary = VoidColor.TextPrimary,
    secondary = VoidColor.Cyan,
    background = VoidColor.Void50,
    onBackground = VoidColor.Void950,
    surface = VoidColor.Void100,
    onSurface = VoidColor.Void950,
    error = VoidColor.Red,
    onError = VoidColor.TextPrimary
)

@Composable
fun OpenJarvisTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) VoidDarkColors else VoidLightColors,
        content = content
    )
}
