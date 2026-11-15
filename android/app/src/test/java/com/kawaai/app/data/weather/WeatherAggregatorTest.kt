package com.kawaai.app.data.weather

import com.kawaai.app.domain.model.DayWeather
import com.kawaai.app.domain.model.WeatherBundle
import com.kawaai.app.domain.model.WeatherSummary
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WeatherAggregatorTest {

    @Test
    fun mergesValuesAndSourcesAcrossProviders() {
        val tomorrow = LocalDate.now(weatherZone).plusDays(1).toString()
        val openMeteo = bundle(
            source = "Open-Meteo",
            temperature = 20f,
            humidity = 60,
            windKmh = 10f,
            date = tomorrow,
            rainPct = 80,
            tempLow = 15,
            tempHigh = 25,
        )
        val metNorway = bundle(
            source = "MET Norway",
            temperature = 24f,
            humidity = 80,
            windKmh = 20f,
            date = tomorrow,
            rainPct = 40,
            tempLow = 17,
            tempHigh = 27,
        )

        val merged = WeatherAggregator.merge("Kampala", listOf(openMeteo, metNorway))

        assertEquals(listOf("Open-Meteo", "MET Norway"), merged.summary.sources)
        assertEquals(22f, merged.summary.temperatureC, 0.01f)
        assertEquals(70, merged.summary.humidity)
        assertEquals(15f, merged.summary.windKmh, 0.01f)

        val day = merged.forecast.single()
        assertEquals(60, day.rainPct)
        assertEquals(16, day.tempLow)
        assertEquals(26, day.tempHigh)
        assertEquals("Rain", day.condition)
    }

    @Test
    fun keepsOnlyTheFirstSevenForecastDays() {
        val today = LocalDate.now(weatherZone)
        val source = WeatherBundle(
            summary = WeatherSummary(
                district = "Kampala",
                condition = "Clear",
                temperatureC = 22f,
                humidity = 70,
                windKmh = 8f,
                advice = emptyList(),
                fetchedAt = 0L,
                sources = listOf("Open-Meteo"),
            ),
            forecast = (0L..9L).map { offset ->
                val date = today.plusDays(offset).toString()
                DayWeather(
                    day = weatherDayLabel(date),
                    rainPct = 10,
                    tempLow = 16,
                    tempHigh = 26,
                    condition = "Dry",
                    date = date,
                )
            },
        )

        val merged = WeatherAggregator.merge("Kampala", listOf(source))

        assertEquals(7, merged.forecast.size)
    }

    private fun bundle(
        source: String,
        temperature: Float,
        humidity: Int,
        windKmh: Float,
        date: String,
        rainPct: Int,
        tempLow: Int,
        tempHigh: Int,
    ) = WeatherBundle(
        summary = WeatherSummary(
            district = "Kampala",
            condition = "Clear",
            temperatureC = temperature,
            humidity = humidity,
            windKmh = windKmh,
            advice = emptyList(),
            fetchedAt = 0L,
            sources = listOf(source),
        ),
        forecast = listOf(
            DayWeather(
                day = weatherDayLabel(date),
                rainPct = rainPct,
                tempLow = tempLow,
                tempHigh = tempHigh,
                condition = if (rainPct >= 50) "Rain" else "Dry",
                date = date,
            )
        ),
    )
}
