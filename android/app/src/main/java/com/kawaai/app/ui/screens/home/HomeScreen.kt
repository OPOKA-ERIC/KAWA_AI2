package com.kawaai.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kawaai.app.R
import com.kawaai.app.core.FarmContext
import com.kawaai.app.core.bestSprayDay
import com.kawaai.app.core.deriveAdvice
import com.kawaai.app.core.i18n.localizeForecastDays
import com.kawaai.app.domain.model.ScanResult
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*
import java.io.File
import java.util.Locale

@Composable
fun HomeScreen(
    farmContext: FarmContext,
    latestScan: ScanResult?,
    onScan: () -> Unit,
    onWeather: () -> Unit,
    onNavigate: (String) -> Unit,
    onViewDiagnosis: (String) -> Unit,
    onViewHistory: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val forecast = remember(farmContext.forecast, locale) {
        localizeForecastDays(farmContext.forecast, locale)
    }
    val advice = remember(farmContext, forecast) {
        deriveAdvice(farmContext.copy(forecast = forecast))
    }
    val checkedItems = remember { mutableStateListOf<Int>() }
    val today = forecast.firstOrNull()
    val fallbackName = stringResource(R.string.farmer_fallback)

    Scaffold(
        containerColor = ScreenBg,
        bottomBar = { KawaBottomBar(selected = "home", onNavigate = onNavigate) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 12.dp,
                bottom = 24.dp,
            ),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FarmerAvatar(farmContext.farmerName, size = 44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(
                                R.string.home_greeting,
                                farmContext.farmerName.ifBlank { fallbackName },
                            ),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                        )
                        if (farmContext.district.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.LocationOn, null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(farmContext.district, fontSize = 13.sp, color = TextSecondary)
                            }
                        }
                    }
                    if (farmContext.isOffline) OfflineBadge()
                }
            }

            item {
                Button(
                    onClick = onScan,
                    modifier = Modifier.fillMaxWidth().height(68.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KawaGreen),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.home_scan_leaf),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintSurface,
                    modifier = Modifier.fillMaxWidth().clickable { onWeather() },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        WeatherIcon(today?.condition ?: "Dry", today?.rainPct ?: 0, size = 28.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.home_todays_weather),
                                fontSize = 13.sp,
                                color = TextSecondary,
                            )
                            Text(
                                if (today == null) {
                                    stringResource(R.string.weather_no_data_title)
                                } else {
                                    "${today.tempLow}°–${today.tempHigh}°C · " +
                                        stringResource(if (today.rainPct >= 50) R.string.weather_rain else R.string.weather_dry) +
                                        " · ${today.rainPct}%"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                        }
                        Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary)
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.home_recent_diagnosis),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onViewHistory) {
                        Text(stringResource(R.string.action_view_history), fontSize = 13.sp, color = KawaGreen)
                    }
                }
            }
            item {
                val diag = farmContext.latestDiagnosis
                if (diag == null) {
                    EmptyState(
                        title = stringResource(R.string.home_no_diagnosis_title),
                        subtitle = stringResource(R.string.home_no_diagnosis_subtitle),
                        actionLabel = stringResource(R.string.home_scan_leaf),
                        onAction = onScan,
                    )
                } else {
                    KawaCard(Modifier.fillMaxWidth().clickable { onViewDiagnosis(diag.id) }) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MintSurface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (latestScan != null && File(latestScan.imageUri).exists()) {
                                        AsyncImage(
                                            model = File(latestScan.imageUri),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(Icons.Outlined.Yard, null, tint = KawaGreen, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        diag.diseaseName,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        "${stringResource(R.string.diagnosis_days_ago, diag.daysAgo)} · ${diag.confidence}%",
                                        fontSize = 13.sp,
                                        color = TextSecondary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val statusColor = if (diag.status == "Treating") WarnIcon else KawaGreen
                                    val statusBg = if (diag.status == "Treating") WarnBannerBg else MintSurface
                                    Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                                        Text(
                                            stringResource(
                                                if (diag.status == "Treating") R.string.status_treating
                                                else R.string.status_healthy
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                        )
                                    }
                                }
                            }
                            if (diag.nextTreatmentStep.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = MintBorder)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Science, null, tint = KawaGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            stringResource(R.string.home_next_step, diag.nextTreatmentStep),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary,
                                        )
                                        if (forecast.isNotEmpty()) {
                                            Text(
                                                stringResource(
                                                    R.string.home_best_spray_day,
                                                    bestSprayDay(forecast)
                                                        ?: stringResource(R.string.advice_when_dry),
                                                ),
                                                fontSize = 12.sp,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    stringResource(R.string.home_todays_advice),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
            }
            if (advice.isEmpty()) {
                item {
                    KawaCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                stringResource(R.string.weather_advice_empty),
                                fontSize = 14.sp,
                                color = TextSecondary,
                            )
                            TextButton(onClick = onWeather) {
                                Text(stringResource(R.string.action_refresh), color = KawaGreen)
                            }
                        }
                    }
                }
            } else {
                items(advice.take(4).size) { i ->
                    val task = advice[i]
                    val title = stringResource(task.titleRes, *task.titleArgs.toTypedArray())
                    val reason = stringResource(task.reasonRes, *task.reasonArgs.toTypedArray())
                    val isActionable = task.isActionable
                    val checked = i in checkedItems
                    KawaCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isActionable) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) checkedItems.add(i) else checkedItems.remove(i)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = KawaGreen),
                                )
                            } else {
                                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Info, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (checked) TextSecondary else TextPrimary,
                                )
                                Text(reason, fontSize = 13.sp, color = TextSecondary)
                            }
                            Spacer(Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PriorityTag(task.priority)
                                ListenButton("$title. $reason")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HomePreview() {
    KawaAITheme { HomeScreen(FarmContext(), null, {}, {}, {}, {}, {}) }
}
