package com.kawaai.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class KawaPalette(
    val green: Color,
    val greenDark: Color,
    val greenDeep: Color,
    val mintSurface: Color,
    val mintBorder: Color,
    val screenBg: Color,
    val cardWhite: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textHint: Color,
    val inputBorder: Color,
    val warnBannerBg: Color,
    val warnBannerBorder: Color,
    val warnIcon: Color,
    val offlineBannerBg: Color,
    val offlineBannerBorder: Color,
    val rankGold: Color,
    val rankBronze: Color,
    val severityRed: Color,
    val severityRedBg: Color,
    val impactLow: Color,
    val impactMedium: Color,
    val advisorHigh: Color,
    val advisorMed: Color,
    val advisorLow: Color,
    val droughtBg: Color,
    val disabledGrey: Color,
    val weatherRain: Color,
    val rainSurface: Color,
)

internal val LightKawaPalette = KawaPalette(
    green = Color(0xFF1F9D55),
    greenDark = Color(0xFF146C3B),
    greenDeep = Color(0xFF0F4D2A),
    mintSurface = Color(0xFFEAF5EE),
    mintBorder = Color(0xFFCFE6D6),
    screenBg = Color(0xFFF6F9F7),
    cardWhite = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF1B2420),
    textSecondary = Color(0xFF5F6B65),
    textHint = Color(0xFF9AA5A0),
    inputBorder = Color(0xFFD9E2DD),
    warnBannerBg = Color(0xFFFFF3C4),
    warnBannerBorder = Color(0xFFF2D96B),
    warnIcon = Color(0xFFE0A800),
    offlineBannerBg = Color(0xFFE3F3E8),
    offlineBannerBorder = Color(0xFF9ED3B1),
    rankGold = Color(0xFFF2B01E),
    rankBronze = Color(0xFFA8742A),
    severityRed = Color(0xFFE5484D),
    severityRedBg = Color(0xFFFDECEC),
    impactLow = Color(0xFF1F9D55),
    impactMedium = Color(0xFF3B3B3B),
    advisorHigh = Color(0xFFE5484D),
    advisorMed = Color(0xFFF08A24),
    advisorLow = Color(0xFF5BBF8A),
    droughtBg = Color(0xFFFFF1C9),
    disabledGrey = Color(0xFFD9DEDB),
    weatherRain = Color(0xFF1565C0),
    rainSurface = Color(0xFFE3EEF9),
)

internal val DarkKawaPalette = KawaPalette(
    green = Color(0xFF4ADE80),
    greenDark = Color(0xFF86EFAC),
    greenDeep = Color(0xFFBBF7D0),
    mintSurface = Color(0xFF1B2A22),
    mintBorder = Color(0xFF2F4A3A),
    screenBg = Color(0xFF0F1512),
    cardWhite = Color(0xFF18201C),
    textPrimary = Color(0xFFE8F0EB),
    textSecondary = Color(0xFFA6B4AC),
    textHint = Color(0xFF74827A),
    inputBorder = Color(0xFF33443B),
    warnBannerBg = Color(0xFF3A2F12),
    warnBannerBorder = Color(0xFF6B5518),
    warnIcon = Color(0xFFF2C94C),
    offlineBannerBg = Color(0xFF16301F),
    offlineBannerBorder = Color(0xFF2F6B45),
    rankGold = Color(0xFFF2C94C),
    rankBronze = Color(0xFFC98B4B),
    severityRed = Color(0xFFFF6B6E),
    severityRedBg = Color(0xFF3A1B1C),
    impactLow = Color(0xFF4ADE80),
    impactMedium = Color(0xFFC4C4C4),
    advisorHigh = Color(0xFFFF6B6E),
    advisorMed = Color(0xFFFFA94D),
    advisorLow = Color(0xFF6EE7A8),
    droughtBg = Color(0xFF3A2F12),
    disabledGrey = Color(0xFF3A423D),
    weatherRain = Color(0xFF64B5F6),
    rainSurface = Color(0xFF13293D),
)

internal val LocalKawaPalette = staticCompositionLocalOf { LightKawaPalette }

val KawaGreen: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.green

val KawaGreenDark: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.greenDark

val KawaGreenDeep: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.greenDeep

val MintSurface: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.mintSurface

val MintBorder: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.mintBorder

val ScreenBg: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.screenBg

val CardWhite: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.cardWhite

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.textPrimary

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.textSecondary

val TextHint: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.textHint

val InputBorder: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.inputBorder

val WarnBannerBg: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.warnBannerBg

val WarnBannerBorder: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.warnBannerBorder

val WarnIcon: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.warnIcon

val OfflineBannerBg: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.offlineBannerBg

val OfflineBannerBorder: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.offlineBannerBorder

val RankGold: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.rankGold

val RankBronze: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.rankBronze

val SeverityRed: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.severityRed

val SeverityRedBg: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.severityRedBg

val ImpactLow: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.impactLow

val ImpactMedium: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.impactMedium

val AdvisorHigh: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.advisorHigh

val AdvisorMed: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.advisorMed

val AdvisorLow: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.advisorLow

val DroughtBg: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.droughtBg

val DisabledGrey: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.disabledGrey

val WeatherRain: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.weatherRain

val RainSurface: Color
    @Composable @ReadOnlyComposable get() = LocalKawaPalette.current.rainSurface
