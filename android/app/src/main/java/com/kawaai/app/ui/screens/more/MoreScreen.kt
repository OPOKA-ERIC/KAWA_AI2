package com.kawaai.app.ui.screens.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.core.FarmContext
import com.kawaai.app.core.i18n.AppLocale
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*

private val CROP_STAGES = listOf("Seedling", "Flowering", "Fruiting", "Harvest")

private fun stageNameRes(stage: String): Int = when (stage) {
    "Seedling" -> R.string.stage_seedling
    "Flowering" -> R.string.stage_flowering
    "Fruiting" -> R.string.stage_fruiting
    else -> R.string.stage_harvest
}

private fun languageNameRes(language: String): Int = when (language) {
    "Luganda" -> R.string.lang_luganda
    "Runyankole" -> R.string.lang_runyankole
    "Swahili" -> R.string.lang_swahili
    else -> R.string.lang_english
}

@Composable
fun MoreScreen(
    farmContext: FarmContext,
    onNavigate: (String) -> Unit,
    onEditProfile: () -> Unit,
    onHistory: () -> Unit,
    onOfflineData: () -> Unit,
    onHelp: () -> Unit,
    onCropStageChange: (String) -> Unit,
    onAlertsChange: (Boolean) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onLogOut: () -> Unit,
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    val fallbackName = stringResource(R.string.farmer_fallback)

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.more_logout_confirm_title), fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.more_logout_confirm_body), fontSize = 15.sp, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityRed),
                ) { Text(stringResource(R.string.more_logout), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        containerColor = ScreenBg,
        bottomBar = { KawaBottomBar(selected = "more", onNavigate = onNavigate) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 12.dp,
                bottom = 24.dp,
            ),
        ) {
            item {
                Text(
                    stringResource(R.string.more_title),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = KawaGreen) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FarmerAvatar(farmContext.farmerName, size = 60.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(
                                        R.string.more_farm_card_title,
                                        farmContext.farmerName.ifBlank { fallbackName },
                                    ),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CardWhite,
                                )
                                if (farmContext.district.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.LocationOn,
                                            null,
                                            tint = CardWhite.copy(alpha = 0.8f),
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            farmContext.district,
                                            fontSize = 14.sp,
                                            color = CardWhite.copy(alpha = 0.9f),
                                        )
                                    }
                                }
                                if (farmContext.variety.isNotBlank()) {
                                    Text(
                                        farmContext.variety,
                                        fontSize = 13.sp,
                                        color = CardWhite.copy(alpha = 0.8f),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(CardWhite.copy(alpha = 0.15f))
                                    .clickable(onClick = onEditProfile),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    tint = CardWhite,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.more_crop_stage_label),
                            fontSize = 12.sp,
                            color = CardWhite.copy(alpha = 0.7f),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CROP_STAGES.forEach { stage ->
                                val selected = stage == farmContext.cropStage
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) CardWhite else CardWhite.copy(alpha = 0.2f),
                                    modifier = Modifier.weight(1f).clickable { onCropStageChange(stage) },
                                ) {
                                    Box(Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            stringResource(stageNameRes(stage)),
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) KawaGreen else CardWhite,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                MoreRow(
                    icon = Icons.Outlined.History,
                    title = stringResource(R.string.more_treatment_history),
                    subtitle = stringResource(R.string.more_treatment_history_sub),
                    onClick = onHistory,
                )
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = CardWhite, shadowElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MoreIcon(Icons.Outlined.Language)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.more_language),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Text(
                                    stringResource(R.string.more_language_sub),
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLocale.LANGUAGES.forEach { language ->
                                val selected = language == farmContext.language
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) KawaGreen else MintSurface,
                                    modifier = Modifier.weight(1f).clickable {
                                        onLanguageSelected(language)
                                    },
                                ) {
                                    Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            stringResource(languageNameRes(language)),
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) CardWhite else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = CardWhite, shadowElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MoreIcon(Icons.Outlined.DarkMode)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.more_theme),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Text(
                                    stringResource(R.string.more_theme_sub),
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                false to R.string.more_theme_light,
                                true to R.string.more_theme_dark,
                            ).forEach { (isDark, labelRes) ->
                                val selected = farmContext.darkMode == isDark
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) KawaGreen else MintSurface,
                                    modifier = Modifier.weight(1f).clickable {
                                        onDarkModeChange(isDark)
                                    },
                                ) {
                                    Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            stringResource(labelRes),
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) CardWhite else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = CardWhite, shadowElevation = 1.dp) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MoreIcon(Icons.Outlined.NotificationsActive)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.more_alerts),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Text(
                                stringResource(R.string.more_alerts_sub),
                                fontSize = 13.sp,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = farmContext.alertsEnabled,
                            onCheckedChange = onAlertsChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = KawaGreen,
                                checkedTrackColor = MintSurface,
                            ),
                        )
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = CardWhite, shadowElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MoreIcon(Icons.Outlined.CloudDownload)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.more_offline_data),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Text(
                                    stringResource(R.string.more_offline_summary),
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        KawaOutlinedButton(
                            stringResource(R.string.more_manage_offline),
                            onClick = onOfflineData,
                            leadingIcon = Icons.Outlined.Storage,
                        )
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = CardWhite, shadowElevation = 1.dp) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MoreIcon(Icons.AutoMirrored.Outlined.HelpOutline)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.more_help),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Text(
                                    stringResource(R.string.more_help_sub),
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        KawaOutlinedButton(
                            stringResource(R.string.more_support_call),
                            onClick = onHelp,
                            leadingIcon = Icons.Outlined.Phone,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }

            item {
                TextButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = SeverityRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.more_logout),
                        fontSize = 15.sp,
                        color = SeverityRed,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MintSurface),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = KawaGreen, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MoreRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardWhite,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            MoreIcon(icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(subtitle, fontSize = 13.sp, color = TextSecondary)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary)
        }
    }
}
