package com.kawaai.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.kawaai.app.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.domain.model.DayWeather
import com.kawaai.app.ui.theme.*

/** Farmer initials on a green circle — never blank */
@Composable
fun FarmerAvatar(name: String, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val initials = name.trim().split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifEmpty { "?" }
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(KawaGreen),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials,
            color = Color.White,
            fontSize = (size.value * 0.38f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Consistent rain/dry icon — raindrop for rain, sun for dry */
@Composable
fun WeatherIcon(condition: String, rainPct: Int, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    val isRain = condition == "Rain" || rainPct >= 50
    Icon(
        imageVector = if (isRain) Icons.Outlined.WaterDrop else Icons.Outlined.WbSunny,
        contentDescription = stringResource(if (isRain) R.string.weather_rain else R.string.weather_dry),
        tint = if (isRain) Color(0xFF1565C0) else KawaGreen,
        modifier = modifier.size(size),
    )
}

/** Rain/Dry label text */
@Composable
fun weatherLabel(day: DayWeather) = stringResource(if (day.rainPct >= 50) R.string.weather_rain else R.string.weather_dry)
fun weatherColor(day: DayWeather) = if (day.rainPct >= 50) Color(0xFF1565C0) else 0xFF1F9D55.let { Color(it) }
