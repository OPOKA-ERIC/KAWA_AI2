package com.kawaai.app.core.i18n

import com.kawaai.app.domain.model.DayWeather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class WeatherDayLabelsTest {

    private fun day(date: String, label: String = "Sun") = DayWeather(
        day = label,
        rainPct = 10,
        tempLow = 18,
        tempHigh = 26,
        condition = "Dry",
        date = date,
    )

    @Test
    fun `localizes the cached ISO date instead of the English label`() {
        val locale = Locale.GERMAN
        val result = localizeForecastDays(listOf(day("2026-11-15")), locale).single()
        val expected = SimpleDateFormat("EEE", locale)
            .format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2026-11-15")!!)

        assertEquals(expected, result.day)
        assertNotEquals("Sun", result.day)
    }

    @Test
    fun `falls back to the legacy English label when date is missing`() {
        val locale = Locale.GERMAN
        val result = localizeForecastDays(listOf(day("", "Mon")), locale).single()
        val expected = SimpleDateFormat("EEE", locale)
            .format(SimpleDateFormat("EEE", Locale.ENGLISH).parse("Mon")!!)

        assertEquals(expected, result.day)
    }

    @Test
    fun `keeps an unparseable label unchanged`() {
        val result = localizeForecastDays(listOf(day("", "not-a-day")), Locale.FRENCH).single()
        assertEquals("not-a-day", result.day)
    }

    @Test
    fun `empty forecast stays empty`() {
        assertEquals(emptyList<DayWeather>(), localizeForecastDays(emptyList(), Locale.FRENCH))
    }
}
