package com.example.data

import android.content.Context
import com.example.data.api.AirQualityApiResponse
import com.example.data.api.WeatherApiResponse
import com.example.data.api.WeatherNetworkClient
import com.example.model.AirQualityData
import com.example.model.CurrentWeatherData
import com.example.model.DailyForecastItem
import com.example.model.FullWeatherReport
import com.example.model.HourlyAqiPoint
import com.example.model.HourlyForecastItem
import com.example.model.SolarCycleData
import com.example.model.VietnamLocation
import com.example.model.WeatherInterpreter
import com.example.widget.WeatherAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

class WeatherRepository(
    private val context: Context,
    val preferencesStore: WeatherPreferencesStore = WeatherPreferencesStore(context),
    val locationTracker: LocationTracker = LocationTracker(context)
) {

    suspend fun fetchFullWeather(location: VietnamLocation): Result<FullWeatherReport> =
        withContext(Dispatchers.IO) {
            try {
                val (weatherRes, aqiRes) = coroutineScope {
                    val weatherDeferred = async {
                        WeatherNetworkClient.weatherApi.getForecast(
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                    }
                    val aqiDeferred = async {
                        runCatching {
                            WeatherNetworkClient.airQualityApi.getAirQuality(
                                latitude = location.latitude,
                                longitude = location.longitude
                            )
                        }.getOrNull()
                    }
                    weatherDeferred.await() to aqiDeferred.await()
                }

                val report = mapToFullReport(location, weatherRes, aqiRes)
                preferencesStore.saveActiveLocation(location)
                preferencesStore.saveCachedReport(report)
                WeatherAppWidgetProvider.updateAllWidgets(context)
                Result.success(report)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchCityPreviewTemp(location: VietnamLocation): Pair<Double, Int>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val res = WeatherNetworkClient.weatherApi.getForecast(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    forecastDays = 1
                )
                val cur = res.current ?: return@runCatching null
                cur.temperature2m to cur.weatherCode
            }.getOrNull()
        }

    suspend fun searchLocations(query: String): List<VietnamLocation> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        val localMatches = VietnamCitiesCatalog.searchLocalCatalog(trimmed)

        val remoteMatches = runCatching {
            val res = WeatherNetworkClient.geocodingApi.searchLocations(trimmed)
            res.results.orEmpty()
                .sortedByDescending { it.countryCode.equals("VN", ignoreCase = true) }
                .map { dto ->
                    val isVn = dto.countryCode.equals("VN", ignoreCase = true)
                    if (isVn) {
                        val (normName, normProvince, normRegion) = VietnamAdminMerger.normalizeTwoTierAddress(
                            rawLocality = dto.name,
                            rawCityOrDistrict = dto.admin2,
                            rawProvince = dto.admin1,
                            latitude = dto.latitude,
                            countryCode = "VN"
                        )
                        VietnamLocation(
                            id = "geo_${dto.id}",
                            name = normName,
                            adminArea = normProvince,
                            region = normRegion,
                            latitude = dto.latitude,
                            longitude = dto.longitude
                        )
                    } else {
                        VietnamLocation(
                            id = "geo_${dto.id}",
                            name = dto.name,
                            adminArea = listOfNotNull(dto.admin1, dto.country)
                                .filter { it.isNotBlank() && !it.equals(dto.name, ignoreCase = true) }
                                .distinct()
                                .joinToString(", ")
                                .ifBlank { dto.country ?: "Quốc tế" },
                            region = dto.country ?: "Quốc tế",
                            latitude = dto.latitude,
                            longitude = dto.longitude
                        )
                    }
                }
        }.getOrDefault(emptyList())

        (localMatches + remoteMatches)
            .distinctBy {
                "${VietnamAdminMerger.normalizeKey(it.name)}_${(it.latitude * 10).roundToInt()}_${(it.longitude * 10).roundToInt()}"
            }
            .take(18)
    }

    private fun mapToFullReport(
        location: VietnamLocation,
        weather: WeatherApiResponse,
        aqi: AirQualityApiResponse?
    ): FullWeatherReport {
        val cur = weather.current
        val hourlyDto = weather.hourly
        val dailyDto = weather.daily

        val currentTimeIso = cur?.time.orEmpty()
        val currentHourPrefix = currentTimeIso.take(13) // "yyyy-MM-ddTHH"

        // Find index matching current hour in hourly arrays
        val hourlyTimes = hourlyDto?.time.orEmpty()
        val startIndex = hourlyTimes.indexOfFirst { it.startsWith(currentHourPrefix) }
            .takeIf { it >= 0 } ?: 0

        val currentVisibility = hourlyDto?.visibility?.getOrNull(startIndex) ?: 10000.0
        val currentUvFromWeather = hourlyDto?.uvIndex?.getOrNull(startIndex)
        val currentUv = aqi?.current?.uvIndex ?: currentUvFromWeather ?: 0.0

        val tempC = cur?.temperature2m ?: 26.0
        val humidity = cur?.relativeHumidity2m ?: 70
        val dewPoint = WeatherInterpreter.calculateDewPointC(tempC, humidity)

        val currentData = CurrentWeatherData(
            temperatureC = tempC,
            apparentTemperatureC = cur?.apparentTemperature ?: tempC,
            humidityPercent = humidity,
            windSpeedKmh = cur?.windSpeed10m ?: 0.0,
            windGustsKmh = cur?.windGusts10m ?: (cur?.windSpeed10m ?: 0.0),
            windDirectionDeg = cur?.windDirection10m ?: 0,
            pressureMslHpa = cur?.pressureMsl ?: 1013.0,
            surfacePressureHpa = cur?.surfacePressure ?: 1013.0,
            visibilityMeters = currentVisibility,
            uvIndex = currentUv.coerceAtLeast(0.0),
            cloudCoverPercent = cur?.cloudCover ?: 0,
            precipitationMm = cur?.precipitation ?: 0.0,
            weatherCode = cur?.weatherCode ?: 0,
            isDay = (cur?.isDay ?: 1) == 1,
            dewPointC = dewPoint
        )

        // Build next 24 hours forecast
        val hourlyList = mutableListOf<HourlyForecastItem>()
        val endIndex = minOf(hourlyTimes.size, startIndex + 24)
        for (i in startIndex until endIndex) {
            val iso = hourlyTimes[i]
            val hourLabel = if (i == startIndex) "Bây giờ" else extractTimeHHmm(iso)
            hourlyList += HourlyForecastItem(
                isoTime = iso,
                hourLabel = hourLabel,
                temperatureC = hourlyDto?.temperature2m?.getOrNull(i) ?: tempC,
                apparentTemperatureC = hourlyDto?.apparentTemperature?.getOrNull(i) ?: tempC,
                weatherCode = hourlyDto?.weatherCode?.getOrNull(i) ?: currentData.weatherCode,
                isDay = (hourlyDto?.isDay?.getOrNull(i) ?: 1) == 1,
                precipitationProbability = hourlyDto?.precipitationProbability?.getOrNull(i) ?: 0,
                uvIndex = (hourlyDto?.uvIndex?.getOrNull(i) ?: 0.0).coerceAtLeast(0.0),
                windSpeedKmh = hourlyDto?.windSpeed10m?.getOrNull(i) ?: 0.0,
                humidityPercent = hourlyDto?.relativeHumidity2m?.getOrNull(i) ?: humidity,
                visibilityMeters = hourlyDto?.visibility?.getOrNull(i) ?: currentVisibility
            )
        }

        // Build 7-day daily forecast
        val dailyDates = dailyDto?.time.orEmpty()
        val dailyList = dailyDates.indices.map { idx ->
            val dateStr = dailyDates[idx]
            val (dayLabel, dateShort) = formatVietnameseDayLabel(dateStr, idx)
            DailyForecastItem(
                isoDate = dateStr,
                dayLabel = dayLabel,
                dateShort = dateShort,
                weatherCode = dailyDto?.weatherCode?.getOrNull(idx) ?: 0,
                tempMaxC = dailyDto?.temperature2mMax?.getOrNull(idx) ?: tempC,
                tempMinC = dailyDto?.temperature2mMin?.getOrNull(idx) ?: (tempC - 4.0),
                precipitationProbMax = dailyDto?.precipitationProbabilityMax?.getOrNull(idx) ?: 0,
                precipitationSumMm = dailyDto?.precipitationSum?.getOrNull(idx) ?: 0.0,
                uvIndexMax = (dailyDto?.uvIndexMax?.getOrNull(idx) ?: 0.0).coerceAtLeast(0.0),
                sunriseIso = dailyDto?.sunrise?.getOrNull(idx).orEmpty(),
                sunsetIso = dailyDto?.sunset?.getOrNull(idx).orEmpty(),
                daylightDurationSeconds = dailyDto?.daylightDuration?.getOrNull(idx) ?: 43200.0,
                windSpeedMaxKmh = dailyDto?.windSpeed10mMax?.getOrNull(idx) ?: 0.0
            )
        }

        // Accurate Solar Cycle calculation from today's exact sunrise/sunset & local timezone
        val today = dailyList.firstOrNull()
        val solar = buildSolarCycleData(
            sunriseIso = today?.sunriseIso.orEmpty(),
            sunsetIso = today?.sunsetIso.orEmpty(),
            daylightSeconds = today?.daylightDurationSeconds ?: 43200.0,
            timezoneId = weather.timezone.ifBlank { "Asia/Ho_Chi_Minh" }
        )

        // Accurate Air Quality & 24h AQI Trend
        val aqiHourlyTimes = aqi?.hourly?.time.orEmpty()
        val aqiStart = aqiHourlyTimes.indexOfFirst { it.startsWith(currentHourPrefix) }
            .takeIf { it >= 0 } ?: 0
        val aqiTrend = mutableListOf<HourlyAqiPoint>()
        val aqiEnd = minOf(aqiHourlyTimes.size, aqiStart + 24)
        for (i in aqiStart until aqiEnd) {
            val iso = aqiHourlyTimes[i]
            val pointAqi = aqi?.hourly?.usAqi?.getOrNull(i) ?: aqi?.current?.usAqi ?: 35
            val pointPm25 = aqi?.hourly?.pm25?.getOrNull(i) ?: aqi?.current?.pm25 ?: 10.0
            aqiTrend += HourlyAqiPoint(
                isoTime = iso,
                hourLabel = extractHourShort(iso),
                usAqi = pointAqi.coerceAtLeast(0),
                pm25 = pointPm25.coerceAtLeast(0.0)
            )
        }

        val currentUsAqi = aqi?.current?.usAqi ?: aqiTrend.firstOrNull()?.usAqi ?: 35
        val airQualityData = AirQualityData(
            usAqi = currentUsAqi.coerceAtLeast(0),
            europeanAqi = (aqi?.current?.europeanAqi ?: currentUsAqi).coerceAtLeast(0),
            pm25 = (aqi?.current?.pm25 ?: aqiTrend.firstOrNull()?.pm25 ?: 8.0).coerceAtLeast(0.0),
            pm10 = (aqi?.current?.pm10 ?: 14.0).coerceAtLeast(0.0),
            ozone = (aqi?.current?.ozone ?: 45.0).coerceAtLeast(0.0),
            nitrogenDioxide = (aqi?.current?.nitrogenDioxide ?: 12.0).coerceAtLeast(0.0),
            sulphurDioxide = (aqi?.current?.sulphurDioxide ?: 4.0).coerceAtLeast(0.0),
            carbonMonoxide = (aqi?.current?.carbonMonoxide ?: 280.0).coerceAtLeast(0.0),
            hourlyTrend = aqiTrend
        )

        val nowMillis = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(weather.timezone.ifBlank { "Asia/Ho_Chi_Minh" })
        }

        return FullWeatherReport(
            location = location,
            current = currentData,
            hourly = hourlyList,
            daily = dailyList,
            solar = solar,
            airQuality = airQualityData,
            updatedAtMillis = nowMillis,
            updatedTimeLabel = timeFmt.format(Date(nowMillis)),
            timezone = weather.timezone.ifBlank { "Asia/Ho_Chi_Minh" }
        )
    }

    private fun buildSolarCycleData(
        sunriseIso: String,
        sunsetIso: String,
        daylightSeconds: Double,
        timezoneId: String
    ): SolarCycleData {
        val sunriseMins = extractMinutesOfDay(sunriseIso) ?: (5 * 60 + 45)
        val sunsetMins = extractMinutesOfDay(sunsetIso) ?: (17 * 60 + 45)
        val tz = TimeZone.getTimeZone(timezoneId)
        val cal = Calendar.getInstance(tz)
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val daylightMins = ((sunsetMins - sunriseMins).takeIf { it > 0 }
            ?: (daylightSeconds / 60.0).roundToInt()).coerceAtLeast(1)
        val solarNoonMins = sunriseMins + daylightMins / 2
        val progress = (nowMins - sunriseMins).toFloat() / daylightMins.toFloat()
        val isDaytime = nowMins in sunriseMins..sunsetMins

        val nextEvent = when {
            nowMins < sunriseMins -> {
                val diff = sunriseMins - nowMins
                "Còn ${WeatherInterpreter.formatDurationHoursMinutes(diff)} đến bình minh"
            }
            nowMins <= sunsetMins -> {
                val diff = sunsetMins - nowMins
                "Còn ${WeatherInterpreter.formatDurationHoursMinutes(diff)} đến hoàng hôn"
            }
            else -> {
                val diff = (24 * 60 - nowMins) + sunriseMins
                "Còn ${WeatherInterpreter.formatDurationHoursMinutes(diff)} đến bình minh ngày mai"
            }
        }

        return SolarCycleData(
            sunriseIso = sunriseIso,
            sunsetIso = sunsetIso,
            sunriseTimeLabel = formatMinutesHHmm(sunriseMins),
            sunsetTimeLabel = formatMinutesHHmm(sunsetMins),
            solarNoonLabel = formatMinutesHHmm(solarNoonMins),
            daylightDurationMinutes = daylightMins,
            currentTimeLabel = formatMinutesHHmm(nowMins),
            currentMinutesOfDay = nowMins,
            sunriseMinutesOfDay = sunriseMins,
            sunsetMinutesOfDay = sunsetMins,
            dayProgress = progress,
            isDaytime = isDaytime,
            nextEventSummary = nextEvent
        )
    }

    private fun extractTimeHHmm(iso: String): String {
        val tIndex = iso.indexOf('T')
        return if (tIndex >= 0 && iso.length >= tIndex + 6) {
            iso.substring(tIndex + 1, tIndex + 6)
        } else {
            "--:--"
        }
    }

    private fun extractHourShort(iso: String): String {
        val tIndex = iso.indexOf('T')
        return if (tIndex >= 0 && iso.length >= tIndex + 3) {
            "${iso.substring(tIndex + 1, tIndex + 3)}h"
        } else {
            "--"
        }
    }

    private fun extractMinutesOfDay(iso: String): Int? {
        val hhmm = extractTimeHHmm(iso)
        val parts = hhmm.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }

    private fun formatMinutesHHmm(totalMins: Int): String {
        val normalized = ((totalMins % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun formatVietnameseDayLabel(isoDate: String, index: Int): Pair<String, String> {
        val parts = isoDate.split("-")
        if (parts.size != 3) return (if (index == 0) "Hôm nay" else isoDate) to ""
        val year = parts[0].toIntOrNull() ?: 2026
        val month = parts[1].toIntOrNull() ?: 1
        val day = parts[2].toIntOrNull() ?: 1
        val dateShort = String.format(Locale.US, "%02d/%02d", day, month)

        val dayLabel = when (index) {
            0 -> "Hôm nay"
            1 -> "Ngày mai"
            else -> {
                val cal = Calendar.getInstance().apply {
                    set(year, month - 1, day)
                }
                when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> "Thứ 2"
                    Calendar.TUESDAY -> "Thứ 3"
                    Calendar.WEDNESDAY -> "Thứ 4"
                    Calendar.THURSDAY -> "Thứ 5"
                    Calendar.FRIDAY -> "Thứ 6"
                    Calendar.SATURDAY -> "Thứ 7"
                    Calendar.SUNDAY -> "Chủ nhật"
                    else -> dateShort
                }
            }
        }
        return dayLabel to dateShort
    }
}
