package com.kawaai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val LightKawaColorScheme = lightColorScheme(
    primary = LightKawaPalette.green,
    onPrimary = LightKawaPalette.cardWhite,
    primaryContainer = LightKawaPalette.mintSurface,
    onPrimaryContainer = LightKawaPalette.greenDark,
    secondary = LightKawaPalette.greenDark,
    onSecondary = LightKawaPalette.cardWhite,
    secondaryContainer = LightKawaPalette.mintSurface,
    onSecondaryContainer = LightKawaPalette.greenDeep,
    background = LightKawaPalette.screenBg,
    onBackground = LightKawaPalette.textPrimary,
    surface = LightKawaPalette.cardWhite,
    onSurface = LightKawaPalette.textPrimary,
    surfaceVariant = LightKawaPalette.mintSurface,
    onSurfaceVariant = LightKawaPalette.textSecondary,
    outline = LightKawaPalette.inputBorder,
    error = LightKawaPalette.severityRed,
    onError = LightKawaPalette.cardWhite,
    errorContainer = LightKawaPalette.severityRedBg,
)

private val DarkKawaColorScheme = darkColorScheme(
    primary = DarkKawaPalette.green,
    onPrimary = DarkKawaPalette.cardWhite,
    primaryContainer = DarkKawaPalette.mintSurface,
    onPrimaryContainer = DarkKawaPalette.greenDeep,
    secondary = DarkKawaPalette.greenDark,
    onSecondary = DarkKawaPalette.cardWhite,
    secondaryContainer = DarkKawaPalette.mintSurface,
    onSecondaryContainer = DarkKawaPalette.greenDeep,
    background = DarkKawaPalette.screenBg,
    onBackground = DarkKawaPalette.textPrimary,
    surface = DarkKawaPalette.cardWhite,
    onSurface = DarkKawaPalette.textPrimary,
    surfaceVariant = DarkKawaPalette.mintSurface,
    onSurfaceVariant = DarkKawaPalette.textSecondary,
    outline = DarkKawaPalette.inputBorder,
    error = DarkKawaPalette.severityRed,
    onError = DarkKawaPalette.cardWhite,
    errorContainer = DarkKawaPalette.severityRedBg,
)

@Composable
fun KawaAITheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkKawaPalette else LightKawaPalette
    val colorScheme = if (darkTheme) DarkKawaColorScheme else LightKawaColorScheme
    CompositionLocalProvider(LocalKawaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KawaTypography,
            shapes = KawaShapes,
            content = content,
        )
    }
}
