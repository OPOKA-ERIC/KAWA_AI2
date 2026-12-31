package com.kawaai.app.data.weather

import com.kawaai.app.domain.model.DayWeather
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.domain.model.WeatherSummary
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Merges forecasts from independent providers. A failed provider is dropped by
 * the repository before this runs; successful providers are averaged per day
 * so one bad model cannot dominate the advice.
 */
internal object WeatherAggregator {

    fun merge(district: String, bundles: List<WeatherBundle>): WeatherBundle {
        require(bundles.isNotEmpty()) { "At least one weather source is required" }
        val forecast = mergeForecast(bundles)
        val sources = bundles
            .flatMap { it.summary.sources }
            .filter { it.isNotBlank() }
            .distinct()
        val summary = WeatherSummary(
            district = district,
            condition = mergeCondition(bundles.map { it.summary.condition }),
            temperatureC = bundles.map { it.summary.temperatureC.toDouble() }.average().toFloat(),
            humidity = bundles.map { it.summary.humidity.toDouble() }.average().roundToInt(),
            windKmh = bundles.map { it.summary.windKmh.toDouble() }.average().toFloat(),
            advice = buildWeatherAdvice(forecast),
            fetchedAt = System.currentTimeMillis(),
            sources = sources,
        )
        return WeatherBundle(summary, forecast)
    }

    private fun mergeForecast(bundles: List<WeatherBundle>): List<DayWeather> {
        val today = LocalDate.now(weatherZone)
        return bundles
            .flatMap { it.forecast }
            .filter { it.date.isNotBlank() }
            .groupBy { it.date }
            .toSortedMap()
            .entries
            .asSequence()
            .filter { (date, _) ->
                runCatching { !LocalDate.parse(date).isBefore(today) }.getOrDefault(true)
            }
            .take(7)
            .map { (date, days) ->
                val rainPct = days.map { it.rainPct }.average().roundToInt().coerceIn(0, 100)
                DayWeather(
                    day = weatherDayLabel(date),
                    rainPct = rainPct,
                    tempLow = days.map { it.tempLow }.average().roundToInt(),
                    tempHigh = days.map { it.tempHigh }.average().roundToInt(),
                    condition = if (rainPct >= 50) "Rain" else "Dry",
                    date = date,
                )
            }
            .toList()
    }

    private fun mergeCondition(conditions: List<String>): String = when {
        conditions.any { it.equals("Rain", ignoreCase = true) } -> "Rain"
        conditions.any { it.equals("Fog", ignoreCase = true) } -> "Fog"
        conditions.any { it.equals("Cloudy", ignoreCase = true) } -> "Cloudy"
        else -> "Clear"
    }
}

internal fun buildWeatherAdvice(forecast: List<DayWeather>): List<String> {
    val tomorrow = forecast.getOrNull(1)
    val month = java.time.LocalDate.now(weatherZone).monthValue
    return buildList {
        val today = forecast.firstOrNull()
        if (today != null && today.rainPct >= 50) {
            add("Delay spraying — rain is likely today")
        } else if (today != null) {
            add("Good window for spraying today")
        }
        val sprayDays = forecast.filter { it.rainPct < 30 }.take(3).map { it.day }
        if (sprayDays.isNotEmpty()) {
            add("Safe spray days this week: ${sprayDays.joinToString(", ")}")
        } else if (forecast.isNotEmpty()) {
            add("No dry day for spraying this week. Wait for a dry spell.")
        }
        when (month) {
            3, 4, 5, 9, 10, 11 -> add("Rainy season: keep drains clear and scout for leaf spot")
            else -> add("Drier season: mulch and water young trees")
        }
        if (forecast.count { it.rainPct < 50 } >= 3) add("Mulch to conserve soil moisture")
        if (forecast.count { it.rainPct >= 50 } >= 3) add("Check drainage and watch for leaf spot")
        if (tomorrow != null) {
            add("${tomorrow.day}: ${tomorrow.rainPct}% rain, ${tomorrow.tempLow}–${tomorrow.tempHigh}°C")
        }
    }
}
