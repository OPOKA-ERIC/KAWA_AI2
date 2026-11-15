package com.kawaai.app.ui.screens.weather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.R
import com.kawaai.app.core.FarmContext
import com.kawaai.app.core.Priority
import com.kawaai.app.core.deriveAdvice
import com.kawaai.app.core.i18n.localizeForecastDays
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.ui.components.*
import com.kawaai.app.ui.theme.*
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherScreen(
    farmContext: FarmContext,
    weather: WeatherBundle?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val cachedForecast = weather?.forecast.orEmpty()
    val forecast = remember(cachedForecast, locale) { localizeForecastDays(cachedForecast, locale) }
    val today = forecast.firstOrNull()
    val advice = remember(farmContext, forecast) {
        deriveAdvice(farmContext.copy(forecast = forecast))
    }
    val rainDays = forecast.count { it.rainPct >= 50 }
    val dryDays = forecast.count { it.rainPct < 50 }
    val firstDryDay = forecast.firstOrNull { it.rainPct < 50 }?.day
    val updated = weather?.summary?.fetchedAt?.let { timestamp ->
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))
    }
    val sources = weather?.summary?.sources.orEmpty()
    val updatedLabel = if (updated != null) {
        stringResource(R.string.weather_updated, updated)
    } else {
        stringResource(R.string.weather_no_data_title)
    }

    LaunchedEffect(Unit) {
        if (!loading) onRefresh()
    }

    Scaffold(
        containerColor = ScreenBg,
        bottomBar = { KawaBottomBar(selected = "weather", onNavigate = onNavigate) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 12.dp,
                bottom = 24.dp,
            ),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, null, tint = KawaGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        farmContext.district.ifBlank { stringResource(R.string.label_not_available) },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (farmContext.isOffline) OfflineBadge()
                }
            }

            if (loading && weather == null) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KawaGreen)
                    }
                }
            }

            if (weather == null && !loading) {
                item {
                    KawaCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                stringResource(R.string.weather_no_data_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Text(
                                stringResource(R.string.weather_no_data_body),
                                fontSize = 14.sp,
                                color = TextSecondary,
                            )
                            if (error != null) {
                                Text(error, fontSize = 13.sp, color = SeverityRed)
                            }
                            KawaPrimaryButton(
                                text = stringResource(R.string.action_refresh),
                                onClick = onRefresh,
                                leadingIcon = Icons.Outlined.Refresh,
                            )
                        }
                    }
                }
            }

            if (weather != null) {
                item {
                    KawaCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            WeatherIcon(today?.condition ?: "Dry", today?.rainPct ?: 0, size = 52.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${weather.summary.temperatureC.toInt()}°C",
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        if (today == null) "—" else weatherLabel(today),
                                        fontSize = 16.sp,
                                        color = today?.let { weatherColor(it) } ?: TextSecondary,
                                    )
                                    Text("·", color = TextSecondary)
                                    Text(
                                        "${today?.rainPct ?: 0}%",
                                        fontSize = 14.sp,
                                        color = TextSecondary,
                                    )
                                }
                                Text(
                                    stringResource(R.string.weather_humidity, weather.summary.humidity),
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                                Text(
                                    stringResource(R.string.weather_wind, weather.summary.windKmh.toString()),
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                            }
                            VerticalDivider(modifier = Modifier.height(64.dp), color = InputBorder)
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    stringResource(R.string.weather_rain_days),
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                )
                                Text(
                                    "$rainDays / ${forecast.size.coerceAtLeast(1)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rainDays >= 4) AdvisorMed else KawaGreen,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.weather_dry_days),
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                )
                                Text(
                                    "$dryDays / ${forecast.size.coerceAtLeast(1)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KawaGreen,
                                )
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.weather_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            stringResource(R.string.weather_scroll_hint),
                            fontSize = 12.sp,
                            color = TextSecondary,
                        )
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(forecast) { day ->
                            val isRain = day.rainPct >= 50
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isRain) RainSurface else MintSurface,
                            ) {
                                Column(
                                    modifier = Modifier.width(72.dp).padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        day.day,
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    WeatherIcon(day.condition, day.rainPct, size = 22.dp)
                                    Text(
                                        weatherLabel(day),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = weatherColor(day),
                                    )
                                    Text("${day.rainPct}%", fontSize = 11.sp, color = TextSecondary)
                                    Text(
                                        "${day.tempLow}°/${day.tempHigh}°",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                if (rainDays >= 3 && dryDays >= 3 && firstDryDay != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarnBannerBg,
                            border = BorderStroke(1.dp, WarnBannerBorder),
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Info, null, tint = WarnIcon, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    stringResource(R.string.weather_mixed_banner, firstDryDay),
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            if (error != null && weather != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarnBannerBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(R.string.weather_refresh_failed),
                            modifier = Modifier.padding(12.dp),
                            fontSize = 13.sp,
                            color = TextPrimary,
                        )
                    }
                }
            }

            item {
                Column {
                    Text(
                        stringResource(R.string.weather_advice_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    if (farmContext.cropStage.isNotBlank()) {
                        Text(
                            listOf(farmContext.cropStage, farmContext.variety)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            fontSize = 13.sp,
                            color = TextSecondary,
                        )
                    }
                }
            }

            if (advice.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.weather_advice_empty),
                        fontSize = 14.sp,
                        color = TextSecondary,
                    )
                }
            } else {
                val grouped = advice.groupBy { it.priority }
                listOf(Priority.DO_TODAY, Priority.THIS_WEEK, Priority.CAN_WAIT, Priority.AVOID).forEach { priority ->
                    val tasks = grouped[priority] ?: return@forEach
                    item {
                        PriorityTag(priority, modifier = Modifier.padding(top = 4.dp))
                    }
                    items(tasks) { task ->
                        val title = stringResource(task.titleRes, *task.titleArgs.toTypedArray())
                        val reason = stringResource(task.reasonRes, *task.reasonArgs.toTypedArray())
                        Surface(shape = RoundedCornerShape(14.dp), color = CardWhite, shadowElevation = 1.dp) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(10.dp).clip(CircleShape).background(
                                        when (priority) {
                                            Priority.DO_TODAY -> KawaGreen
                                            Priority.THIS_WEEK -> AdvisorMed
                                            Priority.CAN_WAIT -> DisabledGrey
                                            Priority.AVOID -> SeverityRed
                                        }
                                    ),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                    )
                                    Text(reason, fontSize = 13.sp, color = TextSecondary)
                                }
                                Spacer(Modifier.width(8.dp))
                                ListenButton("$title. $reason")
                            }
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AccessTime, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (sources.isEmpty()) updatedLabel else "$updatedLabel · ${sources.joinToString()}",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onRefresh, enabled = !loading) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = if (loading) DisabledGrey else KawaGreen,
                        )
                    }
                }
            }
        }
    }
}
