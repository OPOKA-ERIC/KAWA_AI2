package com.kawaai.app.data.weather

import com.kawaai.app.core.database.WeatherCacheDao
import com.kawaai.app.core.database.WeatherCacheEntity
import com.kawaai.app.domain.model.DayWeather
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.domain.model.WeatherSummary
import com.kawaai.app.domain.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Weather comes from Open-Meteo (no API key) and is cached in Room so the
 * advisor keeps working offline. If a district is unknown the nearest default
 * (central Uganda) is used rather than inventing a forecast.
 */
@Singleton
class WeatherRepositoryImpl @Inject constructor(
    private val weatherCacheDao: WeatherCacheDao,
) : WeatherRepository {

    companion object {
        private const val DEFAULT_LAT = 0.3476
        private const val DEFAULT_LON = 32.5825

        private val coordinates = mapOf(
            "Mbale" to (1.0771 to 34.1750),
            "Bugisu" to (1.0771 to 34.1750),
            "Kasese" to (0.1833 to 30.0833),
            "Mbarara" to (-0.6072 to 30.6545),
            "Masaka" to (-0.3333 to 31.7333),
            "Luwero" to (0.8492 to 32.4731),
            "Mukono" to (0.3533 to 32.7553),
            "Kabale" to (-1.2486 to 29.9899),
            "Rukungiri" to (-0.7944 to 29.9333),
            "Bushenyi" to (-0.5333 to 30.1833),
            "Nebbi" to (2.4778 to 31.0889),
            "Zombo" to (2.5139 to 30.9081),
            "Kapchorwa" to (1.4000 to 34.4500),
            "Sironko" to (1.2333 to 34.2500),
            "Bududa" to (1.0114 to 34.3311),
            "Manafwa" to (0.9786 to 34.2822),
            "Kampala" to (0.3476 to 32.5825),
            "Jinja" to (0.4244 to 33.2041),
            "Gulu" to (2.7746 to 32.2990),
            "Lira" to (2.2499 to 32.8998),
            "Fort Portal" to (0.6710 to 30.2749),
            "Hoima" to (1.4333 to 31.3500),
            "Soroti" to (1.7146 to 33.6111),
            "Tororo" to (0.6928 to 34.1809),
            "Iganga" to (0.6092 to 33.4686),
            "Wakiso" to (0.4044 to 32.4592),
        )
    }

    override fun getWeather(district: String): Flow<WeatherBundle?> =
        weatherCacheDao.get(district).map { it?.toBundle() }

    override suspend fun refreshWeather(district: String): Result<WeatherBundle> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (lat, lon) = coordinates[district] ?: (DEFAULT_LAT to DEFAULT_LON)
                val url = buildUrl(lat, lon)
                val json = getJson(url)
                val bundle = parse(district, json)
                weatherCacheDao.upsert(bundle.toEntity())
                bundle
            }
        }

    private fun buildUrl(lat: Double, lon: Double): URL {
        val query = "latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code" +
            "&daily=weather_code,temperature_2m_min,temperature_2m_max,precipitation_probability_max" +
            "&timezone=${URLEncoder.encode("Africa/Kampala", "UTF-8")}&forecast_days=7"
        return URL("https://api.open-meteo.com/v1/forecast?$query")
    }

    private fun getJson(url: URL): JSONObject {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Weather service returned HTTP $code")
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(district: String, json: JSONObject): WeatherBundle {
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val dates = daily.getJSONArray("time")
        val codes = daily.getJSONArray("weather_code")
        val mins = daily.getJSONArray("temperature_2m_min")
        val maxs = daily.getJSONArray("temperature_2m_max")
        val rain = daily.getJSONArray("precipitation_probability_max")

        val dayFormat = SimpleDateFormat("EEE", Locale.ENGLISH)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val forecast = (0 until minOf(dates.length(), 7)).map { i ->
            val rainPct = rain.optInt(i, 0)
            val code = codes.optInt(i, 0)
            val date = runCatching { dateFormat.parse(dates.getString(i)) }.getOrNull() ?: Date()
            DayWeather(
                day = dayFormat.format(date),
                rainPct = rainPct,
                tempLow = mins.optDouble(i, 0.0).toInt(),
                tempHigh = maxs.optDouble(i, 0.0).toInt(),
                condition = if (rainPct >= 50 || isRainCode(code)) "Rain" else "Dry",
                date = dates.getString(i),
            )
        }

        val currentCode = current.optInt("weather_code", 0)
        val condition = conditionLabel(currentCode)
        val tomorrow = forecast.getOrNull(1)
        val advice = buildList {
            val today = forecast.firstOrNull()
            if (today != null && today.rainPct >= 50) {
                add("Delay spraying — rain is likely today")
            } else if (today != null) {
                add("Good window for spraying today")
            }
            if (forecast.count { it.rainPct < 50 } >= 3) add("Mulch to conserve soil moisture")
            if (forecast.count { it.rainPct >= 50 } >= 3) add("Check drainage and watch for leaf spot")
            if (tomorrow != null) add("${tomorrow.day}: ${tomorrow.rainPct}% rain, ${tomorrow.tempLow}–${tomorrow.tempHigh}°C")
        }

        val summary = WeatherSummary(
            district = district,
            condition = condition,
            temperatureC = current.optDouble("temperature_2m", 0.0).toFloat(),
            humidity = current.optInt("relative_humidity_2m", 0),
            windKmh = current.optDouble("wind_speed_10m", 0.0).toFloat(),
            advice = advice,
            fetchedAt = System.currentTimeMillis(),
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

    private fun WeatherBundle.toEntity() = WeatherCacheEntity(
        district = summary.district,
        condition = summary.condition,
        temperatureC = summary.temperatureC,
        humidity = summary.humidity,
        windKmh = summary.windKmh,
        adviceJson = JSONArray(summary.advice).toString(),
        forecastJson = JSONArray(forecast.map {
            mapOf(
                "day" to it.day,
                "rainPct" to it.rainPct,
                "tempLow" to it.tempLow,
                "tempHigh" to it.tempHigh,
                "condition" to it.condition,
                "date" to it.date,
            )
        }).toString(),
        fetchedAt = summary.fetchedAt,
    )

    private fun WeatherCacheEntity.toBundle(): WeatherBundle {
        val advice = runCatching {
            val array = JSONArray(adviceJson)
            (0 until array.length()).map { array.getString(it) }
        }.getOrDefault(emptyList())
        val forecast = runCatching {
            val array = JSONArray(forecastJson)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                DayWeather(
                    day = item.getString("day"),
                    rainPct = item.getInt("rainPct"),
                    tempLow = item.getInt("tempLow"),
                    tempHigh = item.getInt("tempHigh"),
                    condition = item.getString("condition"),
                    date = item.optString("date", ""),
                )
            }
        }.getOrDefault(emptyList())
        val summary = WeatherSummary(
            district = district,
            condition = condition,
            temperatureC = temperatureC,
            humidity = humidity,
            windKmh = windKmh,
            advice = advice,
            fetchedAt = fetchedAt,
        )
        return WeatherBundle(summary, forecast)
    }
}
