package com.openjarvis.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val VoidDarkColors = darkColorScheme(
    primary = VoidColor.Cyan,
    onPrimary = VoidColor.VoidBlack,
    primaryContainer = VoidColor.CyanSoft,
    onPrimaryContainer = VoidColor.CyanBright,
    secondary = VoidColor.Violet,
    onSecondary = VoidColor.TextPrimary,
    secondaryContainer = VoidColor.Void800,
    onSecondaryContainer = VoidColor.TextPrimary,
    tertiary = VoidColor.Green,
    onTertiary = VoidColor.VoidBlack,
    background = VoidColor.VoidBlack,
    onBackground = VoidColor.TextPrimary,
    surface = VoidColor.VoidDeep,
    onSurface = VoidColor.TextPrimary,
    surfaceVariant = VoidColor.VoidSurface,
    onSurfaceVariant = VoidColor.TextSecondary,
    surfaceContainer = VoidColor.VoidSurface,
    surfaceContainerHigh = VoidColor.VoidSurface2,
    surfaceContainerHighest = VoidColor.VoidSurface3,
    outline = VoidColor.BorderSubtle,
    outlineVariant = VoidColor.BorderGlowDim,
    error = VoidColor.Red,
    onError = VoidColor.TextPrimary,
    errorContainer = VoidColor.Red.copy(alpha = 0.16f),
    onErrorContainer = VoidColor.TextPrimary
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

private val VoidTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 29.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )
)

@Composable
fun OpenJarvisTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) VoidDarkColors else VoidLightColors,
        typography = VoidTypography,
        content = content
    )
}
