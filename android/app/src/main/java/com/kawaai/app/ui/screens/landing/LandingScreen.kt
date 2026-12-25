package com.kawaai.app.ui.screens.landing

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.core.i18n.AppLocale
import com.kawaai.app.ui.components.KawaLogo
import com.kawaai.app.ui.components.KawaOutlinedButton
import com.kawaai.app.ui.components.KawaPrimaryButton
import com.kawaai.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandingScreen(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit,
    showLanguageSheet: Boolean = false,
    currentLanguage: String = "English",
    onLanguageSelected: (String) -> Unit = {},
) {
    var langSheetOpen by remember { mutableStateOf(showLanguageSheet) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(modifier = Modifier.fillMaxSize()) {

        // ── Full-bleed hero photo ─────────────────────────────────────────
        Image(
            painter = painterResource(R.drawable.hero_coffee_farm),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Dark-green gradient overlay — top 60% of screen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.65f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            KawaGreenDeep.copy(alpha = 0.82f),
                            KawaGreenDeep.copy(alpha = 0.55f),
                            Color.Transparent,
                        )
                    )
                )
        )

        // ── Top bar: logo left, globe+language right ──────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KawaLogo(size = 22.dp, light = true)
            Spacer(Modifier.weight(1f))
            // Globe + current language chip
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier.clickable { langSheetOpen = true },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Outlined.Language, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                        stringResource(languageNameRes(currentLanguage)),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // ── Headline — lower third of photo area ─────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.52f),
            contentAlignment = Alignment.BottomStart,
        ) {
            Text(
                stringResource(R.string.landing_headline),
                modifier = Modifier.padding(start = 20.dp, end = 60.dp, bottom = 24.dp),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 36.sp,
            )
        }

        // ── Bottom sheet card — anchored to bottom, no empty gap ─────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = CardWhite,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                ) {
                    // Language choice is visible on the first screen, so farmers can pick
                    // Luganda, Runyankole or Swahili without finding the globe menu.
                    Text(
                        stringResource(R.string.landing_language_sheet_title),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppLocale.LANGUAGES.forEach { lang ->
                            val selected = lang == currentLanguage
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) KawaGreen else MintSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onLanguageSelected(lang) },
                            ) {
                                Text(
                                    stringResource(languageNameRes(lang)),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp, horizontal = 2.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) CardWhite else TextPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))

                    // 3-step row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top,
                    ) {
                        StepItem(
                            icon = Icons.Outlined.CameraAlt,
                            label = stringResource(R.string.landing_step_scan),
                            caption = stringResource(R.string.landing_step_scan_caption),
                            modifier = Modifier.weight(1f),
                        )
                        // Divider line between steps
                        Box(
                            modifier = Modifier
                                .padding(top = 22.dp)
                                .width(1.dp)
                                .height(32.dp)
                                .background(MintBorder)
                        )
                        StepItem(
                            icon = Icons.Outlined.Search,
                            label = stringResource(R.string.landing_step_diagnose),
                            caption = stringResource(R.string.landing_step_diagnose_caption),
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 22.dp)
                                .width(1.dp)
                                .height(32.dp)
                                .background(MintBorder)
                        )
                        StepItem(
                            icon = Icons.Outlined.Healing,
                            label = stringResource(R.string.landing_step_treat),
                            caption = stringResource(R.string.landing_step_treat_caption),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    KawaPrimaryButton(stringResource(R.string.landing_get_started), onGetStarted)

                    Spacer(Modifier.height(10.dp))

                    TextButton(
                        onClick = onLogin,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            stringResource(R.string.landing_log_in),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KawaGreen,
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        stringResource(R.string.landing_footer),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        color = TextSecondary,
                    )
                }
            }
        }
    }

    // ── Language bottom sheet ─────────────────────────────────────────────
    if (langSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { langSheetOpen = false },
            sheetState = sheetState,
            containerColor = CardWhite,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.landing_language_sheet_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                AppLocale.LANGUAGES.forEach { lang ->
                    val nameRes = languageNameRes(lang)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {
                                onLanguageSelected(lang)
                                langSheetOpen = false
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(nameRes),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (lang == currentLanguage) {
                                Icon(Icons.Outlined.CheckCircle, null, tint = KawaGreen)
                            } else {
                                Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

private fun languageNameRes(language: String): Int = when (language) {
    "Luganda" -> R.string.lang_luganda
    "Runyankole" -> R.string.lang_runyankole
    "Swahili" -> R.string.lang_swahili
    else -> R.string.lang_english
}

@Composable
private fun StepItem(
    icon: ImageVector,
    label: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MintSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = KawaGreen, modifier = Modifier.size(28.dp))
        }
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            caption,
            fontSize = 12.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun LandingPreview() {
    KawaAITheme { LandingScreen({}, {}) }
}
