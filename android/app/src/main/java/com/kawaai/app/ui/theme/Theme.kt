package com.kawaai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val KawaColorScheme = lightColorScheme(
    primary = KawaGreen,
    onPrimary = CardWhite,
    primaryContainer = MintSurface,
    onPrimaryContainer = KawaGreenDark,
    secondary = KawaGreenDark,
    onSecondary = CardWhite,
    secondaryContainer = MintSurface,
    onSecondaryContainer = KawaGreenDeep,
    background = ScreenBg,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = MintSurface,
    onSurfaceVariant = TextSecondary,
    outline = InputBorder,
    error = SeverityRed,
    onError = CardWhite,
    errorContainer = SeverityRedBg,
)

@Composable
fun KawaAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KawaColorScheme,
        typography = KawaTypography,
        shapes = KawaShapes,
        content = content,
    )
}
