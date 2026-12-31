package com.kawaai.app.data.weather

import com.kawaai.app.core.database.WeatherCacheDao
import com.kawaai.app.core.database.WeatherCacheEntity
import com.kawaai.app.domain.model.DayWeather
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.domain.model.WeatherSummary
import com.kawaai.app.domain.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Weather comes from several independent providers (Open-Meteo, MET Norway and
 * wttr.in) and is cached in Room so the advisor keeps working offline. Providers
 * are queried concurrently: any that fail are dropped, and the remaining
 * forecasts are averaged into one consensus bundle.
 */
@Singleton
class WeatherRepositoryImpl @Inject constructor(
    private val weatherCacheDao: WeatherCacheDao,
) : WeatherRepository {

    companion object {
        private val coordinates = mapOf(
            "Mbale" to (1.0771 to 34.1750),
            "Bugisu" to (1.0771 to 34.1750),
            "Kasese" to (0.1833 to 30.0833),
            "Mbarara" to (-0.6072 to 30.6545),
            "Masaka" to (-0.3333 to 31.7333),
            "Luweero" to (0.8492 to 32.4731),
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

    private val sources: List<WeatherSource> = listOf(
        OpenMeteoWeatherSource(),
        MetNorwayWeatherSource(),
        WttrInWeatherSource(),
    )

    override fun getWeather(district: String): Flow<WeatherBundle?> =
        weatherCacheDao.get(district).map { it?.toBundle() }

    /** Districts looked up online once, then kept for this app session. */
    private val resolvedCoordinates = java.util.concurrent.ConcurrentHashMap<String, Pair<Double, Double>>()

    /**
     * Coordinates for a district: built-in table first, then a cached lookup,
     * then a one-off Open-Meteo geocoding lookup limited to Uganda.
     * Returns null when the district cannot be placed, so we never show another place's weather.
     */
    private fun resolveCoordinates(district: String): Pair<Double, Double>? {
        coordinates[district]?.let { return it }
        resolvedCoordinates[district]?.let { return it }
        val name = java.net.URLEncoder.encode(district.trim(), "UTF-8")
        val json = runCatching {
            WeatherHttp.getJson(
                java.net.URL("https://geocoding-api.open-meteo.com/v1/search?name=$name&count=1&country=UG&format=json")
            )
        }.getOrNull() ?: return null
        val place = json.optJSONArray("results")?.optJSONObject(0) ?: return null
        if (!place.optString("country_code").equals("UG", ignoreCase = true)) return null
        val point = place.optDouble("latitude", Double.NaN) to place.optDouble("longitude", Double.NaN)
        if (point.first.isNaN() || point.second.isNaN()) return null
        resolvedCoordinates[district] = point
        return point
    }

    override suspend fun refreshWeather(district: String): Result<WeatherBundle> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (lat, lon) = resolveCoordinates(district)
                    ?: error("Could not find the location of $district. Check the district name on your Profile screen.")
                val bundles = supervisorScope {
                    sources.map { source ->
                        async { runCatching { source.fetch(district, lat, lon) } }
                    }.awaitAll()
                }.mapNotNull { it.getOrNull() }

                if (bundles.isEmpty()) error("All weather sources are unavailable")
                val bundle = WeatherAggregator.merge(district, bundles)
                weatherCacheDao.upsert(bundle.toEntity())
                bundle
            }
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
        sourcesJson = JSONArray(summary.sources).toString(),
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
        val sources = runCatching {
            val array = JSONArray(sourcesJson)
            (0 until array.length()).map { array.getString(it) }
        }.getOrDefault(emptyList())
        val summary = WeatherSummary(
            district = district,
            condition = condition,
            temperatureC = temperatureC,
            humidity = humidity,
            windKmh = windKmh,
            advice = advice,
            fetchedAt = fetchedAt,
            sources = sources,
        )
        return WeatherBundle(summary, forecast)
    }
}
