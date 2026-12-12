package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Atmospheric Dark-Sky & Spatial Glass Palette
val SkyMidnight = Color(0xFF06101F)
val SkyDeepNavy = Color(0xFF0B1C34)
val SkySlateBlue = Color(0xFF132E52)
val SkySurfaceCard = Color(0xFF0E223D)
val SkySurfaceElevated = Color(0xFF16355C)

val SolarAmber = Color(0xFFFFC44D)
val SolarGold = Color(0xFFFFA526)
val SkyCyan = Color(0xFF56D4FF)
val MintDew = Color(0xFF5CE6BE)
val CoralHeat = Color(0xFFFF7060)
val StormIndigo = Color(0xFF8A9BFF)

val TextPrimary = Color(0xFFF7FBFF)
val TextSecondary = Color(0xFFC2D7EE)
val TextMuted = Color(0xFF8AA6C7)

// Spatial Glass 3D Optical Material Tokens
val GlassBorder = Color(0x38FFFFFF)
val GlassFill = Color(0x18FFFFFF)
val GlassFillStrong = Color(0x28FFFFFF)

val SpatialGlassShadow = Color(0x8A010714)
val SpatialGlassTintDark = Color(0x6B08172D)
val SpatialGlassTintElevated = Color(0x880C203D)
val SpatialGlassTintRecessed = Color(0x4A050F1F)
val SpatialGlassDialogSurface = Color(0xE80C1F38)
val SpatialGlassSpecTop = Color(0x7AFFFFFF)
val SpatialGlassSpecMid = Color(0x24CBE8FF)
val SpatialGlassSpecBottom = Color(0x3DBEE6FF)
val SpatialGlassInnerLip = Color(0x3BFFFFFF)
val SpatialGlassCausticTop = Color(0x28E2F4FF)
val SpatialGlassDockSurface = Color(0xBF0A1B33)

// UV Index Official Colors
val UvLow = Color(0xFF4ADE80)
val UvModerate = Color(0xFFFACC15)
val UvHigh = Color(0xFFFB923C)
val UvVeryHigh = Color(0xFFF87171)
val UvExtreme = Color(0xFFC084FC)

// EPA Air Quality Colors
val AqiGood = Color(0xFF34D399)
val AqiModerate = Color(0xFFFBBF24)
val AqiSensitive = Color(0xFFFB923C)
val AqiUnhealthy = Color(0xFFF87171)
val AqiVeryUnhealthy = Color(0xFFC084FC)
val AqiHazardous = Color(0xFFE11D48)

object WeatherPalette {
    fun skyGradient(weatherCode: Int, isDay: Boolean): List<Color> {
        return when {
            !isDay -> listOf(
                Color(0xFF040B17),
                Color(0xFF0A1A33),
                Color(0xFF132D54)
            )
            weatherCode in listOf(95, 96, 99) -> listOf(
                Color(0xFF0B1224),
                Color(0xFF18243D),
                Color(0xFF282F4D)
            )
            weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> listOf(
                Color(0xFF0A1A2E),
                Color(0xFF143452),
                Color(0xFF1D4F70)
            )
            weatherCode in listOf(45, 48, 3) -> listOf(
                Color(0xFF0F2034),
                Color(0xFF1D3856),
                Color(0xFF2B4E70)
            )
            weatherCode in listOf(0, 1) -> listOf(
                Color(0xFF082557),
                Color(0xFF12468B),
                Color(0xFF1E6EB3)
            )
            else -> listOf(
                Color(0xFF092042),
                Color(0xFF133B6E),
                Color(0xFF1E578F)
            )
        }
    }

    fun uvColor(uv: Double): Color = when {
        uv < 3.0 -> UvLow
        uv < 6.0 -> UvModerate
        uv < 8.0 -> UvHigh
        uv < 11.0 -> UvVeryHigh
        else -> UvExtreme
    }

    fun aqiColor(aqi: Int): Color = when {
        aqi <= 50 -> AqiGood
        aqi <= 100 -> AqiModerate
        aqi <= 150 -> AqiSensitive
        aqi <= 200 -> AqiUnhealthy
        aqi <= 300 -> AqiVeryUnhealthy
        else -> AqiHazardous
    }
}
