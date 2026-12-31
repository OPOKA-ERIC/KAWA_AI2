package com.kawaai.app.ui.screens.landing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    Box(modifier = Modifier.fillMaxSize()) {

        // Full-bleed hero photo
        Image(
            painter = painterResource(R.drawable.hero_coffee_farm),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Deep green wash from the top, so the badge and headline read clearly
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            KawaGreenDeep.copy(alpha = 0.88f),
                            KawaGreenDeep.copy(alpha = 0.6f),
                            Color.Transparent,
                        )
                    )
                )
        )

        // Foreground stack: top bar, headline, then the bottom card at the very bottom
        Column(modifier = Modifier.fillMaxSize()) {
        // Top bar: logo badge on the left, language pill on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardWhite.copy(alpha = 0.95f),
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.kawa_emblem),
                        contentDescription = stringResource(R.string.logo_desc),
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        "KawaAI",
                        color = KawaGreenDark,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.clickable { langSheetOpen = true },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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

        // Headline block, above the bottom card
        Spacer(Modifier.weight(1f))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 60.dp, bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(WarnIcon),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(R.string.landing_headline),
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 37.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.landing_subtitle),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
        }

        // Bottom card, slides in on first open
        AnimatedVisibility(
            visible = entered,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = CardWhite,
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                ) {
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
                                shape = RoundedCornerShape(14.dp),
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

                    Spacer(Modifier.height(22.dp))

                    // Three numbered steps
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StepCard(
                            number = 1,
                            icon = Icons.Outlined.CameraAlt,
                            label = stringResource(R.string.landing_step_scan),
                            caption = stringResource(R.string.landing_step_scan_caption),
                            modifier = Modifier.weight(1f),
                        )
                        StepCard(
                            number = 2,
                            icon = Icons.Outlined.Search,
                            label = stringResource(R.string.landing_step_diagnose),
                            caption = stringResource(R.string.landing_step_diagnose_caption),
                            modifier = Modifier.weight(1f),
                        )
                        StepCard(
                            number = 3,
                            icon = Icons.Outlined.Healing,
                            label = stringResource(R.string.landing_step_treat),
                            caption = stringResource(R.string.landing_step_treat_caption),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    KawaPrimaryButton(stringResource(R.string.landing_get_started), onGetStarted)

                    Spacer(Modifier.height(4.dp))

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
    }

    // Language bottom sheet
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
private fun StepCard(
    number: Int,
    icon: ImageVector,
    label: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MintSurface)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(KawaGreen),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", color = CardWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Icon(icon, null, tint = KawaGreen, modifier = Modifier.size(26.dp))
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        Text(
            caption,
            fontSize = 11.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun LandingPreview() {
    KawaAITheme { LandingScreen({}, {}) }
}
