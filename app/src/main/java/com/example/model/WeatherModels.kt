package com.example.model

import com.squareup.moshi.JsonClass
import java.util.Locale
import kotlin.math.ln
import kotlin.math.roundToInt

enum class VietnamRegion(val label: String) {
    ALL("Tất cả"),
    NORTH("Miền Bắc"),
    CENTRAL("Miền Trung"),
    SOUTH("Miền Nam")
}

enum class TempUnit(val symbol: String) { C("°C"), F("°F") }
enum class WindUnit(val symbol: String) { KMH("km/h"), MS("m/s") }
enum class PressureUnit(val symbol: String) { HPA("hPa"), MMHG("mmHg") }

@JsonClass(generateAdapter = true)
data class WeatherUnits(
    val tempUnit: TempUnit = TempUnit.C,
    val windUnit: WindUnit = WindUnit.KMH,
    val pressureUnit: PressureUnit = PressureUnit.HPA
)

@JsonClass(generateAdapter = true)
data class VietnamLocation(
    val id: String,
    val name: String,
    val adminArea: String = "",
    val region: String = "Việt Nam",
    val latitude: Double,
    val longitude: Double,
    val isGps: Boolean = false,
    val accuracyMeters: Float? = null,
    val provider: String? = null
) {
    val displaySubtitle: String
        get() = when {
            adminArea.isNotBlank() && !adminArea.equals(name, ignoreCase = true) -> adminArea
            region.isNotBlank() -> region
            else -> "Việt Nam"
        }

    val coordinatesFormatted: String
        get() = String.format(Locale.US, "%.4f°B, %.4f°Đ", latitude, longitude)
}

@JsonClass(generateAdapter = true)
data class CurrentWeatherData(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val windGustsKmh: Double,
    val windDirectionDeg: Int,
    val pressureMslHpa: Double,
    val surfacePressureHpa: Double,
    val visibilityMeters: Double,
    val uvIndex: Double,
    val cloudCoverPercent: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val dewPointC: Double
)

@JsonClass(generateAdapter = true)
data class HourlyForecastItem(
    val isoTime: String,
    val hourLabel: String,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val precipitationProbability: Int,
    val uvIndex: Double,
    val windSpeedKmh: Double,
    val humidityPercent: Int,
    val visibilityMeters: Double
)

@JsonClass(generateAdapter = true)
data class DailyForecastItem(
    val isoDate: String,
    val dayLabel: String,
    val dateShort: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipitationProbMax: Int,
    val precipitationSumMm: Double,
    val uvIndexMax: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val daylightDurationSeconds: Double,
    val windSpeedMaxKmh: Double
)

@JsonClass(generateAdapter = true)
data class SolarCycleData(
    val sunriseIso: String,
    val sunsetIso: String,
    val sunriseTimeLabel: String,
    val sunsetTimeLabel: String,
    val solarNoonLabel: String,
    val daylightDurationMinutes: Int,
    val currentTimeLabel: String,
    val currentMinutesOfDay: Int,
    val sunriseMinutesOfDay: Int,
    val sunsetMinutesOfDay: Int,
    val dayProgress: Float,
    val isDaytime: Boolean,
    val nextEventSummary: String
)

@JsonClass(generateAdapter = true)
data class HourlyAqiPoint(
    val isoTime: String,
    val hourLabel: String,
    val usAqi: Int,
    val pm25: Double
)

@JsonClass(generateAdapter = true)
data class AirQualityData(
    val usAqi: Int,
    val europeanAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val ozone: Double,
    val nitrogenDioxide: Double,
    val sulphurDioxide: Double,
    val carbonMonoxide: Double,
    val hourlyTrend: List<HourlyAqiPoint>
)

@JsonClass(generateAdapter = true)
data class FullWeatherReport(
    val location: VietnamLocation,
    val current: CurrentWeatherData,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
    val solar: SolarCycleData,
    val airQuality: AirQualityData,
    val updatedAtMillis: Long,
    val updatedTimeLabel: String,
    val timezone: String
)

@JsonClass(generateAdapter = true)
data class WidgetWeatherSnapshot(
    val locationName: String,
    val adminArea: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val tempMaxC: Double,
    val tempMinC: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val pressureMslHpa: Double = 1013.0,
    val visibilityMeters: Double = 10000.0,
    val uvIndex: Double,
    val usAqi: Int,
    val sunriseTime: String,
    val sunsetTime: String,
    val updatedTimeLabel: String,
    val isGps: Boolean
)

enum class WidgetMetricType(val shortLabel: String) {
    FEELS_LIKE("Cảm nhận"),
    UV("UV"),
    HUMIDITY("Độ ẩm"),
    AQI("AQI"),
    WIND("Gió"),
    PRESSURE("Áp suất"),
    VISIBILITY("Tầm nhìn")
}

enum class WidgetThemeStyle(val displayName: String) {
    DAWN_MIST("Bình minh"),
    SKY_BRIGHT("Ban ngày"),
    SUNSET_AMBER("Hoàng hôn"),
    OCEAN_NIGHT("Ban đêm")
}

object SolarThemeResolver {
    const val DEFAULT_SUNRISE_MINUTES = 5 * 60 + 45 // 05:45
    const val DEFAULT_SUNSET_MINUTES = 18 * 60      // 18:00
    private const val PRE_SUNRISE_OFFSET = 35
    private const val POST_SUNRISE_OFFSET = 55
    private const val PRE_SUNSET_OFFSET = 45
    private const val POST_SUNSET_OFFSET = 35

    fun parseMinutesOfDay(timeLabel: String?, fallback: Int): Int {
        if (timeLabel.isNullOrBlank()) return fallback
        val parts = timeLabel.trim().split(":")
        if (parts.size < 2) return fallback
        val h = parts[0].toIntOrNull() ?: return fallback
        val m = parts[1].take(2).toIntOrNull() ?: return fallback
        if (h !in 0..23 || m !in 0..59) return fallback
        return h * 60 + m
    }

    fun resolveRealtimeTheme(
        nowMinutes: Int,
        sunriseMinutes: Int = DEFAULT_SUNRISE_MINUTES,
        sunsetMinutes: Int = DEFAULT_SUNSET_MINUTES
    ): WidgetThemeStyle {
        val now = ((nowMinutes % 1440) + 1440) % 1440
        val dawnStart = (sunriseMinutes - PRE_SUNRISE_OFFSET).coerceIn(0, 1439)
        val dayStart = (sunriseMinutes + POST_SUNRISE_OFFSET).coerceIn(dawnStart + 1, 1439)
        val sunsetStart = (sunsetMinutes - PRE_SUNSET_OFFSET).coerceIn(dayStart + 1, 1439)
        val nightStart = (sunsetMinutes + POST_SUNSET_OFFSET).coerceIn(sunsetStart + 1, 1439)

        return when {
            now in dawnStart until dayStart -> WidgetThemeStyle.DAWN_MIST
            now in dayStart until sunsetStart -> WidgetThemeStyle.SKY_BRIGHT
            now in sunsetStart until nightStart -> WidgetThemeStyle.SUNSET_AMBER
            else -> WidgetThemeStyle.OCEAN_NIGHT
        }
    }

    fun transitionMinutesOfDay(
        sunriseMinutes: Int = DEFAULT_SUNRISE_MINUTES,
        sunsetMinutes: Int = DEFAULT_SUNSET_MINUTES
    ): List<Int> {
        val dawnStart = (sunriseMinutes - PRE_SUNRISE_OFFSET).coerceIn(0, 1439)
        val dayStart = (sunriseMinutes + POST_SUNRISE_OFFSET).coerceIn(dawnStart + 1, 1439)
        val sunsetStart = (sunsetMinutes - PRE_SUNSET_OFFSET).coerceIn(dayStart + 1, 1439)
        val nightStart = (sunsetMinutes + POST_SUNSET_OFFSET).coerceIn(sunsetStart + 1, 1439)
        return listOf(dawnStart, dayStart, sunsetStart, nightStart).distinct().sorted()
    }
}

@JsonClass(generateAdapter = true)
data class WidgetDisplayConfig(
    val selectedMetrics: List<WidgetMetricType> = listOf(
        WidgetMetricType.FEELS_LIKE,
        WidgetMetricType.UV,
        WidgetMetricType.HUMIDITY,
        WidgetMetricType.WIND
    ),
    val showAqiSummary: Boolean = true,
    val showConditionText: Boolean = true,
    val showMetricsRow: Boolean = true,
    val showHighLow: Boolean = true,
    val showSunriseSunset: Boolean = true
)

@JsonClass(generateAdapter = true)
data class WeatherAlertSettings(
    val autoLocateOnMove: Boolean = true,
    val updateIntervalMinutes: Int = 30,
    val rainAlertEnabled: Boolean = true,
    val rainAlertStartHour: Int = 6,
    val rainAlertEndHour: Int = 22,
    val severeWeatherAlert: Boolean = true,
    val commuteWeatherAlert: Boolean = true,
    val dailyForecastNotification: Boolean = true,
    val weeklyForecastNotification: Boolean = true,
    val realtimeNotificationEnabled: Boolean = false,
    val realtimeFollowedCityId: String = "CURRENT"
) {
    val rainAlertWindowLabel: String
        get() = if (rainAlertEnabled) "${rainAlertStartHour}:00-${rainAlertEndHour}:00" else "Đã tắt"

    val updateIntervalLabel: String
        get() = formatIntervalMinutesVi(updateIntervalMinutes)

    companion object {
        const val FOLLOW_CURRENT_CITY = "CURRENT"
        const val MIN_UPDATE_INTERVAL_MINUTES = 5
        const val MAX_UPDATE_INTERVAL_MINUTES = 240
        const val DEFAULT_UPDATE_INTERVAL_MINUTES = 30

        fun formatIntervalMinutesVi(minutes: Int): String {
            val safe = minutes.coerceIn(MIN_UPDATE_INTERVAL_MINUTES, MAX_UPDATE_INTERVAL_MINUTES)
            return "$safe phút/lần"
        }
    }
}

object WeatherInterpreter {

    fun calculateDewPointC(tempC: Double, humidityPercent: Int): Double {
        val rh = humidityPercent.coerceIn(1, 100) / 100.0
        val a = 17.625
        val b = 243.04
        val alpha = ln(rh) + (a * tempC) / (b + tempC)
        return (b * alpha) / (a - alpha)
    }

    fun formatTemp(tempC: Double, unit: TempUnit, includeUnit: Boolean = false): String {
        val value = if (unit == TempUnit.C) tempC else (tempC * 9.0 / 5.0) + 32.0
        val rounded = value.roundToInt()
        return if (includeUnit) "$rounded${unit.symbol}" else "$rounded°"
    }

    fun formatWind(kmh: Double, unit: WindUnit): String {
        return when (unit) {
            WindUnit.KMH -> String.format(Locale.US, "%.1f km/h", kmh)
            WindUnit.MS -> String.format(Locale.US, "%.1f m/s", kmh / 3.6)
        }
    }

    fun formatPressure(hpa: Double, unit: PressureUnit): String {
        return when (unit) {
            PressureUnit.HPA -> "${hpa.roundToInt()} hPa"
            PressureUnit.MMHG -> "${(hpa * 0.750062).roundToInt()} mmHg"
        }
    }

    fun formatVisibilityKm(meters: Double): String {
        val km = (meters / 1000.0).coerceAtLeast(0.1)
        return if (km >= 10.0) {
            "${km.roundToInt()} km"
        } else {
            String.format(Locale.US, "%.1f km", km)
        }
    }

    fun weatherDescriptionVi(code: Int, isDay: Boolean = true): String = when (code) {
        0 -> if (isDay) "Trời quang nắng đẹp" else "Trời quang ít mây"
        1 -> if (isDay) "Chủ yếu nắng" else "Trời khá quang"
        2 -> "Có mây rải rác"
        3 -> "Nhiều mây âm u"
        45 -> "Sương mù"
        48 -> "Sương mù dày đặc"
        51 -> "Mưa phùn nhẹ"
        53 -> "Mưa phùn vừa"
        55 -> "Mưa phùn dày"
        56, 57 -> "Mưa phùn lạnh"
        61 -> "Mưa rào nhẹ"
        63 -> "Mưa vừa"
        65 -> "Mưa to"
        66, 67 -> "Mưa lạnh"
        71, 73, 75, 77 -> "Tuyết rơi"
        80 -> "Mưa rào rải rác"
        81 -> "Mưa rào vừa"
        82 -> "Mưa rào rất to"
        85, 86 -> "Mưa tuyết"
        95 -> "Mưa dông có sấm sét"
        96, 99 -> "Dông kèm mưa đá"
        else -> "Biến đổi nhẹ"
    }

    fun weatherShortVi(code: Int, isDay: Boolean = true): String = when (code) {
        0 -> if (isDay) "Nắng đẹp" else "Quang mây"
        1 -> if (isDay) "Ít mây" else "Ít mây"
        2 -> "Có mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 56, 57 -> "Mưa phùn"
        61, 80 -> "Mưa nhẹ"
        63, 81 -> "Mưa vừa"
        65, 82 -> "Mưa to"
        95, 96, 99 -> "Mưa dông"
        else -> "Có mây"
    }

    fun uvLevelVi(uv: Double): String = when {
        uv < 3.0 -> "Thấp"
        uv < 6.0 -> "Trung bình"
        uv < 8.0 -> "Cao"
        uv < 11.0 -> "Rất cao"
        else -> "Cực kỳ cao"
    }

    fun uvAdviceVi(uv: Double): String = when {
        uv < 3.0 -> "An toàn cho hoạt động ngoài trời."
        uv < 6.0 -> "Nên đeo kính râm, đội mũ khi ra nắng."
        uv < 8.0 -> "Thoa kem chống nắng SPF 30+, che chắn kỹ."
        uv < 11.0 -> "Hạn chế ra nắng 11h–15h, dùng SPF 50+."
        else -> "Tránh ánh nắng trực tiếp, bảo vệ da tối đa."
    }

    fun aqiCategoryVi(aqi: Int): String = when {
        aqi <= 50 -> "Tốt"
        aqi <= 100 -> "Trung bình"
        aqi <= 150 -> "Kém (Nhạy cảm)"
        aqi <= 200 -> "Xấu"
        aqi <= 300 -> "Rất xấu"
        else -> "Nguy hại"
    }

    fun aqiAdviceVi(aqi: Int): String = when {
        aqi <= 50 -> "Không khí trong lành, lý tưởng để tập thể dục ngoài trời."
        aqi <= 100 -> "Chất lượng không khí chấp nhận được; nhóm nhạy cảm nên lưu ý."
        aqi <= 150 -> "Người mắc bệnh hô hấp, trẻ em và người cao tuổi nên đeo khẩu trang."
        aqi <= 200 -> "Nên đeo khẩu trang lọc bụi mịn PM2.5 và giảm vận động ngoài trời."
        aqi <= 300 -> "Cảnh báo sức khỏe: hạn chế tối đa ra ngoài, đóng kín cửa sổ."
        else -> "Mức nguy hại nghiêm trọng: ở trong nhà và sử dụng máy lọc không khí."
    }

    fun windDirectionVi(degrees: Int): String {
        val dirs = listOf("Bắc", "Đông Bắc", "Đông", "Đông Nam", "Nam", "Tây Nam", "Tây", "Tây Bắc")
        val normalized = ((degrees % 360) + 360) % 360
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return dirs[index]
    }

    fun windDirectionShortVi(degrees: Int): String {
        val dirs = listOf("B", "ĐB", "Đ", "ĐN", "N", "TN", "T", "TB")
        val normalized = ((degrees % 360) + 360) % 360
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return dirs[index]
    }

    fun windBeaufortVi(kmh: Double): String = when {
        kmh < 2.0 -> "Lặng gió"
        kmh < 12.0 -> "Gió nhẹ"
        kmh < 20.0 -> "Gió hiu hiu"
        kmh < 29.0 -> "Gió vừa"
        kmh < 39.0 -> "Gió khá mạnh"
        kmh < 50.0 -> "Gió mạnh"
        kmh < 62.0 -> "Gió rất mạnh"
        else -> "Gió giật bão"
    }

    fun humidityStatusVi(humidity: Int): String = when {
        humidity < 40 -> "Khô hanh"
        humidity <= 65 -> "Thoải mái"
        humidity <= 80 -> "Hơi ẩm"
        else -> "Rất ẩm ướt"
    }

    fun pressureStatusVi(hpa: Double): String = when {
        hpa < 1005.0 -> "Áp thấp · Dễ có mưa"
        hpa <= 1020.0 -> "Áp suất ổn định"
        else -> "Áp cao · Trời quang"
    }

    fun visibilityStatusVi(meters: Double): String {
        val km = meters / 1000.0
        return when {
            km >= 10.0 -> "Rất rõ nét"
            km >= 5.0 -> "Khá rõ"
            km >= 2.0 -> "Sương nhẹ"
            else -> "Tầm nhìn hạn chế"
        }
    }

    fun feelsLikeComparisonVi(actualC: Double, feelsC: Double): String {
        val diff = (feelsC - actualC).roundToInt()
        return when {
            diff >= 3 -> "Nóng hơn thực tế ${diff}° do độ ẩm cao"
            diff in 1..2 -> "Hơi ấm hơn nhiệt độ thực tế"
            diff <= -3 -> "Mát lạnh hơn thực tế ${-diff}° do gió"
            diff in -2..-1 -> "Dịu mát hơn nhiệt độ thực tế"
            else -> "Tương đương nhiệt độ thực tế"
        }
    }

    fun formatDurationHoursMinutes(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return "${hours}g ${String.format(Locale.US, "%02d", mins)}p"
    }
}
