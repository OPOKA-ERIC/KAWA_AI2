package com.kawaai.app.data.weather

import com.kawaai.app.domain.model.DayWeather
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.domain.model.WeatherSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

internal val weatherZone: ZoneId = ZoneId.of("Africa/Kampala")

private val dayLabelFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

internal fun weatherDayLabel(isoDate: String): String =
    runCatching { LocalDate.parse(isoDate).format(dayLabelFormatter) }.getOrDefault(isoDate)

internal interface WeatherSource {
    val name: String
    suspend fun fetch(district: String, latitude: Double, longitude: Double): WeatherBundle
}

internal object WeatherHttp {
    private const val USER_AGENT = "KawaAI/1.0 (com.kawaai.app)"

    fun getJson(url: URL, userAgent: String? = null): JSONObject {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", userAgent ?: USER_AGENT)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Weather service returned HTTP $code")
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }
}

internal class OpenMeteoWeatherSource : WeatherSource {
    override val name: String = "Open-Meteo"

    override suspend fun fetch(district: String, latitude: Double, longitude: Double): WeatherBundle =
        withContext(Dispatchers.IO) {
            val query = "latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code" +
                "&daily=weather_code,temperature_2m_min,temperature_2m_max,precipitation_probability_max" +
                "&timezone=${URLEncoder.encode("Africa/Kampala", "UTF-8")}&forecast_days=7"
            val json = WeatherHttp.getJson(URL("https://api.open-meteo.com/v1/forecast?$query"))
            parse(district, json)
        }

    private fun parse(district: String, json: JSONObject): WeatherBundle {
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val dates = daily.getJSONArray("time")
        val codes = daily.getJSONArray("weather_code")
        val mins = daily.getJSONArray("temperature_2m_min")
        val maxs = daily.getJSONArray("temperature_2m_max")
        val rain = daily.getJSONArray("precipitation_probability_max")

        val forecast = (0 until minOf(dates.length(), 7)).mapNotNull { i ->
            val rainPct = rain.optInt(i, 0)
            val code = codes.optInt(i, 0)
            val date = dates.optString(i, "")
            val low = mins.optDouble(i, Double.NaN)
            val high = maxs.optDouble(i, Double.NaN)
            if (date.isBlank() || low.isNaN() || high.isNaN()) return@mapNotNull null
            DayWeather(
                day = weatherDayLabel(date),
                rainPct = rainPct,
                tempLow = low.roundToInt(),
                tempHigh = high.roundToInt(),
                condition = if (rainPct >= 50 || isRainCode(code)) "Rain" else "Dry",
                date = date,
            )
        }

        val currentCode = current.optInt("weather_code", 0)
        val summary = WeatherSummary(
            district = district,
            condition = conditionLabel(currentCode),
            temperatureC = current.optDouble("temperature_2m", 0.0).toFloat(),
            humidity = current.optInt("relative_humidity_2m", 0),
            windKmh = current.optDouble("wind_speed_10m", 0.0).toFloat(),
            advice = buildWeatherAdvice(forecast),
            fetchedAt = System.currentTimeMillis(),
            sources = listOf(name),
        )
        return WeatherBundle(summary, forecast)
    }

    private fun isRainCode(code: Int): Boolean =
        code in 51..67 || code in 80..82 || code in 95..99

    private fun conditionLabel(code: Int): String = when {
        code == 0 -> "Clear"
        code in 1..3 -> "Cloudy"
        code == 45 || code == 48 -> "Fog"
        isRainCode(code) -> "Rain"
        else -> "Cloudy"
    }
}

internal class MetNorwayWeatherSource : WeatherSource {
    override val name: String = "MET Norway"

    override suspend fun fetch(district: String, latitude: Double, longitude: Double): WeatherBundle =
        withContext(Dispatchers.IO) {
            val json = WeatherHttp.getJson(
                URL("https://api.met.no/weatherapi/locationforecast/2.0/complete?lat=$latitude&lon=$longitude"),
                userAgent = "KawaAI/1.0 (com.kawaai.app)",
            )
            parse(district, json)
        }

    private fun parse(district: String, json: JSONObject): WeatherBundle {
        val series = json.getJSONObject("properties").getJSONArray("timeseries")
        val now = Instant.now()
        val entries = (0 until series.length()).mapNotNull { index ->
            val entry = series.optJSONObject(index) ?: return@mapNotNull null
            val instant = runCatching { Instant.parse(entry.getString("time")) }.getOrNull()
                ?: return@mapNotNull null
            TimedEntry(entry, instant)
        }
        if (entries.isEmpty()) error("MET Norway returned an empty forecast")

        val currentEntry = entries.minByOrNull {
            abs(it.instant.epochSecond - now.epochSecond)
        } ?: error("MET Norway returned no current conditions")
        val currentData = currentEntry.entry.getJSONObject("data")
        val currentDetails = currentData.getJSONObject("instant").getJSONObject("details")
        val currentSymbol = periodSymbol(currentData, "next_1_hours")
            ?: periodSymbol(currentData, "next_6_hours")
            .orEmpty()
        val temperature = currentDetails.optDouble("air_temperature", 0.0)
        val humidity = currentDetails.optDouble("relative_humidity", 0.0)
        val windMs = currentDetails.optDouble("wind_speed", 0.0)

        val today = now.atZone(weatherZone).toLocalDate()
        val byDate = LinkedHashMap<LocalDate, DayAccumulator>()
        for (entry in entries) {
            val localDate = entry.instant.atZone(weatherZone).toLocalDate()
            if (localDate.isBefore(today)) continue
            val data = entry.entry.getJSONObject("data")
            val details = data.optJSONObject("instant")?.optJSONObject("details") ?: continue
            val temp = details.optDouble("air_temperature", Double.NaN)
            if (temp.isNaN()) continue
            val day = byDate.getOrPut(localDate) { DayAccumulator() }
            day.low = minOf(day.low, temp)
            day.high = maxOf(day.high, temp)

            val nextDetails = data.optJSONObject("next_6_hours")?.optJSONObject("details")
            nextDetails?.optDouble("air_temperature_min", Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?.let { day.low = minOf(day.low, it) }
            nextDetails?.optDouble("air_temperature_max", Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?.let { day.high = maxOf(day.high, it) }

            val symbol = periodSymbol(data, "next_1_hours")
                ?: periodSymbol(data, "next_6_hours")
                .orEmpty()
            if (symbol.isNotBlank()) day.rainPct = max(day.rainPct, rainChanceFromSymbol(symbol))
        }

        val forecast = byDate.entries.sortedBy { it.key }.take(7).mapNotNull { (date, day) ->
            if (day.low == Double.MAX_VALUE || day.high == -Double.MAX_VALUE) return@mapNotNull null
            DayWeather(
                day = weatherDayLabel(date.toString()),
                rainPct = day.rainPct,
                tempLow = day.low.roundToInt(),
                tempHigh = day.high.roundToInt(),
                condition = if (day.rainPct >= 50) "Rain" else "Dry",
                date = date.toString(),
            )
        }

        val summary = WeatherSummary(
            district = district,
            condition = conditionFromSymbol(currentSymbol),
            temperatureC = temperature.toFloat(),
            humidity = humidity.roundToInt(),
            windKmh = (windMs * 3.6).toFloat(),
            advice = buildWeatherAdvice(forecast),
            fetchedAt = System.currentTimeMillis(),
            sources = listOf(name),
        )
        return WeatherBundle(summary, forecast)
    }

    private fun periodSymbol(data: JSONObject, period: String): String? =
        data.optJSONObject(period)
            ?.optJSONObject("summary")
            ?.optString("symbol_code")
            ?.takeIf { it.isNotBlank() && it != "null" }

    private fun rainChanceFromSymbol(symbol: String): Int {
        val value = symbol.lowercase(Locale.ENGLISH)
        return when {
            value.contains("thunder") -> 90
            value.contains("heavyrain") -> 90
            value.contains("rain") || value.contains("shower") || value.contains("drizzle") -> 70
            value.contains("sleet") || value.contains("snow") -> 70
            value.contains("fog") -> 25
            value.contains("cloudy") -> 20
            value.contains("fair") -> 10
            value.contains("clearsky") -> 5
            else -> 10
        }
    }

    private fun conditionFromSymbol(symbol: String): String {
        val value = symbol.lowercase(Locale.ENGLISH)
        return when {
            value.contains("rain") || value.contains("shower") || value.contains("drizzle") ||
                value.contains("thunder") || value.contains("sleet") || value.contains("snow") -> "Rain"
            value.contains("fog") -> "Fog"
            value.contains("cloud") -> "Cloudy"
            else -> "Clear"
        }
    }

    private data class TimedEntry(val entry: JSONObject, val instant: Instant)

    private class DayAccumulator(
        var low: Double = Double.MAX_VALUE,
        var high: Double = -Double.MAX_VALUE,
        var rainPct: Int = 0,
    )
}

internal class WttrInWeatherSource : WeatherSource {
    override val name: String = "wttr.in"

    override suspend fun fetch(district: String, latitude: Double, longitude: Double): WeatherBundle =
        withContext(Dispatchers.IO) {
            val json = WeatherHttp.getJson(URL("https://wttr.in/$latitude,$longitude?format=j1"))
            parse(district, json)
        }

    private fun parse(district: String, json: JSONObject): WeatherBundle {
        val current = json.optJSONArray("current_condition")?.optJSONObject(0)
            ?: error("wttr.in returned no current conditions")
        val currentText = current.optJSONArray("weatherDesc")
            ?.optJSONObject(0)
            ?.optString("value")
            .orEmpty()
        val forecast = buildList {
            val days = json.optJSONArray("weather") ?: return@buildList
            for (i in 0 until days.length()) {
                val day = days.optJSONObject(i) ?: continue
                val date = day.optString("date")
                if (date.isBlank()) continue
                var rainPct = 0
                var rain = false
                val hourly = day.optJSONArray("hourly")
                if (hourly != null) {
                    for (h in 0 until hourly.length()) {
                        val hour = hourly.optJSONObject(h) ?: continue
                        rainPct = max(rainPct, hour.optInt("chanceofrain", 0))
                        val text = hour.optJSONArray("weatherDesc")
                            ?.optJSONObject(0)
                            ?.optString("value")
                            .orEmpty()
                        if (conditionFromText(text) == "Rain") rain = true
                    }
                }
                add(
                    DayWeather(
                        day = weatherDayLabel(date),
                        rainPct = rainPct,
                        tempLow = day.optInt("mintempC", 0),
                        tempHigh = day.optInt("maxtempC", 0),
                        condition = if (rain || rainPct >= 50) "Rain" else "Dry",
                        date = date,
                    )
                )
            }
        }

        val summary = WeatherSummary(
            district = district,
            condition = conditionFromText(currentText),
            temperatureC = current.optDouble("temp_C", 0.0).toFloat(),
            humidity = current.optInt("humidity", 0),
            windKmh = current.optDouble("windspeedKmph", 0.0).toFloat(),
            advice = buildWeatherAdvice(forecast),
            fetchedAt = System.currentTimeMillis(),
            sources = listOf(name),
        )
        return WeatherBundle(summary, forecast.take(7))
    }

    private fun conditionFromText(text: String): String {
        val value = text.lowercase(Locale.ENGLISH)
        return when {
            listOf("rain", "drizzle", "shower", "thunder", "sleet", "snow").any {
                value.contains(it)
            } -> "Rain"
            value.contains("fog") || value.contains("mist") -> "Fog"
            value.contains("cloud") || value.contains("overcast") -> "Cloudy"
            else -> "Clear"
        }
    }
}
