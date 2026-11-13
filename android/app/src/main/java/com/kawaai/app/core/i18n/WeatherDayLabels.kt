package com.kawaai.app.core.i18n

import com.kawaai.app.domain.model.DayWeather
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * The weather repository caches weekday labels in English for stable DB values.
 * Format them at the UI boundary so a language change also changes the labels.
 */
fun localizeForecastDays(forecast: List<DayWeather>, locale: Locale): List<DayWeather> {
    if (forecast.isEmpty()) return forecast
    val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val englishDay = SimpleDateFormat("EEE", Locale.ENGLISH)
    val localizedDay = SimpleDateFormat("EEE", locale)
    return forecast.map { day ->
        val parsed = day.date
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { isoDate.parse(it) }.getOrNull() }
            ?: runCatching { englishDay.parse(day.day) }.getOrNull()
        if (parsed == null) day else day.copy(day = localizedDay.format(parsed))
    }
}
