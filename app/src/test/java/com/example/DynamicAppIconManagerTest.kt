package com.example

import com.example.widget.DynamicAppIconManager
import com.example.widget.WeatherAppIconVariant
import org.junit.Assert.assertEquals
import org.junit.Test

class DynamicAppIconManagerTest {

    @Test
    fun resolveVariant_mapsRealWeatherStatesAccurately() {
        assertEquals(
            WeatherAppIconVariant.SUNNY,
            DynamicAppIconManager.resolveVariant(weatherCode = 0, isDay = true)
        )
        assertEquals(
            WeatherAppIconVariant.PARTLY_CLOUDY,
            DynamicAppIconManager.resolveVariant(weatherCode = 2, isDay = true)
        )
        assertEquals(
            WeatherAppIconVariant.CLOUDY,
            DynamicAppIconManager.resolveVariant(weatherCode = 3, isDay = true)
        )
        assertEquals(
            WeatherAppIconVariant.RAIN,
            DynamicAppIconManager.resolveVariant(weatherCode = 61, isDay = true)
        )
        assertEquals(
            WeatherAppIconVariant.STORM,
            DynamicAppIconManager.resolveVariant(weatherCode = 95, isDay = false)
        )
        assertEquals(
            WeatherAppIconVariant.NIGHT_CLEAR,
            DynamicAppIconManager.resolveVariant(weatherCode = 0, isDay = false)
        )
        assertEquals(
            WeatherAppIconVariant.NIGHT_CLOUDY,
            DynamicAppIconManager.resolveVariant(weatherCode = 3, isDay = false)
        )
    }
}
