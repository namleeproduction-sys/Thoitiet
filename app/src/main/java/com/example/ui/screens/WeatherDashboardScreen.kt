package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CurrentWeatherData
import com.example.model.DailyForecastItem
import com.example.model.FullWeatherReport
import com.example.model.HourlyForecastItem
import com.example.model.WeatherInterpreter
import com.example.model.WeatherUnits
import com.example.ui.WeatherUiState
import com.example.ui.components.AirQualityChartCard
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.CardSectionHeader
import com.example.ui.components.DashboardUpdateBanner
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.PressureBarometerArc
import com.example.ui.components.SpatialGlassIconBadge
import com.example.ui.components.SpatialGlassIconOrb
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.SunriseSunsetCard
import com.example.ui.components.UvSpectrumBar
import com.example.ui.components.VisibilityClarityMeter
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.components.WindCompassDial
import com.example.ui.components.spatialGlassRecessedWell
import com.example.ui.components.spatialGlassSurface
import com.example.ui.theme.CoralHeat
import com.example.ui.theme.MintDew
import com.example.ui.theme.OutfitNumericFontFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WeatherPalette
import com.example.update.RemoteReleaseInfo
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeatherDashboardScreen(
    uiState: WeatherUiState,
    onRequestGps: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLocations: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissMessage: () -> Unit,
    onStartPlayUpdate: () -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onShowWebReleaseDetails: (RemoteReleaseInfo) -> Unit,
    onDismissUpdateBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report = uiState.report

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactWidth = maxWidth < 380.dp
        val isExpandedWidth = maxWidth >= 680.dp
        val horizontalPadding = when {
            isExpandedWidth -> 24.dp
            isCompactWidth -> 12.dp
            else -> 16.dp
        }
        val sectionSpacing = if (isCompactWidth) 12.dp else 14.dp

        if (uiState.isLoading && report == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = SolarAmber, strokeWidth = 3.dp)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Đang tải dữ liệu khí tượng Việt Nam...",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Đang đồng bộ nhiệt độ, UV, gió, tầm nhìn và AQI",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else if (report == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = SolarAmber,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = uiState.errorMessage ?: "Không thể kết nối máy chủ thời tiết",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("retry_weather_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = SkyMidnight)
                ) {
                    Text("Thử tải lại")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(sectionSpacing)
            ) {
                // Top Location & GPS Control Bar
                item(key = "header") {
                    DashboardTopHeader(
                        report = report,
                        isRefreshing = uiState.isRefreshing,
                        isLocatingGps = uiState.isLocatingGps,
                        onOpenLocations = onOpenLocations,
                        onRequestGps = onRequestGps,
                        onRefresh = onRefresh,
                        onOpenSettings = onOpenSettings
                    )
                }

                // Wireless App Update Banner (when a Play or OTA update is available/ready)
                item(key = "wireless_update_banner") {
                    DashboardUpdateBanner(
                        updateState = uiState.appUpdateState,
                        dismissed = uiState.updateBannerDismissed,
                        onStartPlayUpdate = onStartPlayUpdate,
                        onCompletePlayUpdate = onCompletePlayUpdate,
                        onShowWebReleaseDetails = onShowWebReleaseDetails,
                        onDismiss = onDismissUpdateBanner
                    )
                }

                // GPS Status / Error Notification Banner
                item(key = "status_banner") {
                    val bannerText = uiState.errorMessage ?: uiState.gpsMessage
                    AnimatedVisibility(visible = bannerText != null) {
                        if (bannerText != null) {
                            val isError = uiState.errorMessage != null
                            val accent = if (isError) CoralHeat else SkyCyan
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .spatialGlassSurface(
                                        cornerRadius = 18.dp,
                                        highlightAccent = accent,
                                        elevation = 10.dp,
                                        elevated = true
                                    )
                                    .clickable { onDismissMessage() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SpatialGlassIconBadge(
                                        icon = Icons.Rounded.GpsFixed,
                                        tint = accent,
                                        badgeSize = 28.dp,
                                        iconSize = 16.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = bannerText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Prompt for accurate GPS if currently viewing default city without GPS
                if (!report.location.isGps) {
                    item(key = "gps_prompt") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .spatialGlassSurface(
                                    cornerRadius = 20.dp,
                                    highlightAccent = SkyCyan,
                                    elevation = 12.dp,
                                    elevated = true
                                )
                                .clickable { onRequestGps() }
                                .testTag("quick_gps_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpatialGlassIconBadge(
                                    icon = Icons.Rounded.MyLocation,
                                    tint = SkyCyan,
                                    badgeSize = 32.dp,
                                    iconSize = 18.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Định vị GPS chuẩn xác vị trí của bạn",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Chạm để cập nhật thời tiết & AQI ngay tại nơi bạn đứng",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusPillBadge(
                                    text = "Định vị",
                                    accentColor = SkyCyan
                                )
                            }
                        }
                    }
                }

                // Sculptural Hero Weather Card
                item(key = "hero") {
                    HeroCurrentWeatherSection(
                        report = report,
                        units = uiState.units,
                        isCompactWidth = isCompactWidth
                    )
                }

                // 24-Hour Hourly Forecast
                if (report.hourly.isNotEmpty()) {
                    item(key = "hourly") {
                        HourlyForecastCard(
                            hourly = report.hourly,
                            units = uiState.units
                        )
                    }
                }

                // 7-Day Daily Forecast
                if (report.daily.isNotEmpty()) {
                    item(key = "daily") {
                        DailyForecastCard(
                            daily = report.daily,
                            units = uiState.units
                        )
                    }
                }

                // Accurate Air Quality Chart & Pollutant Breakdown
                item(key = "aqi_chart") {
                    AirQualityChartCard(airQuality = report.airQuality)
                }

                // Detailed Atmospheric Metrics Bento Grid (UV, Feels Like, Humidity, Wind, Pressure, Visibility)
                item(key = "metrics_grid") {
                    AtmosphericMetricsGrid(
                        current = report.current,
                        todayUvMax = report.daily.firstOrNull()?.uvIndexMax ?: report.current.uvIndex,
                        units = uiState.units
                    )
                }

                // Accurate Sunrise - Sunset Chart
                item(key = "solar_chart") {
                    SunriseSunsetCard(solar = report.solar)
                }

                // Footer attribution
                item(key = "footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoFitSingleLineText(
                            text = "Cập nhật lúc ${report.updatedTimeLabel} · ${report.location.coordinatesFormatted}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            minFontSize = 10.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        AutoFitSingleLineText(
                            text = "Dữ liệu khí tượng & AQI thời gian thực · Thời tiết",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted.copy(alpha = 0.75f),
                            minFontSize = 9.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTopHeader(
    report: FullWeatherReport,
    isRefreshing: Boolean,
    isLocatingGps: Boolean,
    onOpenLocations: () -> Unit,
    onRequestGps: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable { onOpenLocations() }
                .padding(vertical = 4.dp, horizontal = 4.dp)
                .testTag("location_header_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpatialGlassIconBadge(
                icon = if (report.location.isGps) Icons.Rounded.GpsFixed else Icons.Rounded.LocationOn,
                tint = if (report.location.isGps) SkyCyan else SolarAmber,
                badgeSize = 40.dp,
                iconSize = 20.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                AutoFitSingleLineText(
                    text = report.location.name,
                    style = MaterialTheme.typography.titleLarge.copy(
                        shadow = Shadow(
                            color = Color(0x55020814),
                            offset = Offset(0f, 3f),
                            blurRadius = 10f
                        )
                    ),
                    color = TextPrimary,
                    minFontSize = 14.sp
                )
                val subLine = buildString {
                    append(report.location.displaySubtitle)
                    if (report.location.isGps) {
                        append(" · GPS")
                        report.location.accuracyMeters?.let { append(" ±${it.roundToInt()}m") }
                    }
                }
                AutoFitSingleLineText(
                    text = subLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (report.location.isGps) SkyCyan else TextSecondary,
                    minFontSize = 10.sp
                )
            }
        }

        SpatialGlassIconOrb(
            onClick = onRequestGps,
            accentGlow = if (isLocatingGps) SkyCyan else null,
            modifier = Modifier.testTag("gps_locate_button")
        ) {
            if (isLocatingGps) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = SkyCyan,
                    strokeWidth = 2.2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.cd_locate_gps),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        SpatialGlassIconOrb(
            onClick = onRefresh,
            accentGlow = if (isRefreshing) SolarAmber else null,
            modifier = Modifier.testTag("refresh_weather_button")
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = SolarAmber,
                    strokeWidth = 2.2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        SpatialGlassIconOrb(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("open_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun HeroCurrentWeatherSection(
    report: FullWeatherReport,
    units: WeatherUnits,
    isCompactWidth: Boolean = false
) {
    val cur = report.current
    val today = report.daily.firstOrNull()
    val aqiColor = WeatherPalette.aqiColor(report.airQuality.usAqi)
    val uvColor = WeatherPalette.uvColor(cur.uvIndex)
    val baseHeroTempStyle = if (isCompactWidth) {
        MaterialTheme.typography.displayLarge.copy(fontSize = 62.sp)
    } else {
        MaterialTheme.typography.displayLarge
    }
    val heroTempStyle = baseHeroTempStyle.copy(
        shadow = Shadow(
            color = Color(0x73020918),
            offset = Offset(0f, 8f),
            blurRadius = 24f
        )
    )
    val iconAuraColor = if (cur.isDay) SolarAmber else SkyCyan

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    iconAuraColor.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                radius = size.maxDimension * 0.85f
                            )
                        )
                    }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                WeatherConditionIcon(
                    weatherCode = cur.weatherCode,
                    isDay = cur.isDay,
                    size = if (isCompactWidth) 52.dp else 62.dp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            AutoFitSingleLineText(
                text = WeatherInterpreter.formatTemp(cur.temperatureC, units.tempUnit),
                style = heroTempStyle,
                color = TextPrimary,
                minFontSize = 44.sp,
                modifier = Modifier.testTag("current_temperature_text")
            )
        }

        AutoFitSingleLineText(
            text = WeatherInterpreter.weatherDescriptionVi(cur.weatherCode, cur.isDay),
            style = MaterialTheme.typography.headlineMedium.copy(
                shadow = Shadow(
                    color = Color(0x55020918),
                    offset = Offset(0f, 4f),
                    blurRadius = 12f
                )
            ),
            color = TextPrimary,
            minFontSize = 15.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        val highStr = today?.let { WeatherInterpreter.formatTemp(it.tempMaxC, units.tempUnit) } ?: "--"
        val lowStr = today?.let { WeatherInterpreter.formatTemp(it.tempMinC, units.tempUnit) } ?: "--"
        val feelsStr = WeatherInterpreter.formatTemp(cur.apparentTemperatureC, units.tempUnit)

        AutoFitSingleLineText(
            text = "Cao $highStr · Thấp $lowStr · Cảm nhận $feelsStr",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            minFontSize = 11.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Quick atmospheric summary pills that never wrap onto 2 lines
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPillBadge(
                text = "AQI ${report.airQuality.usAqi} · ${WeatherInterpreter.aqiCategoryVi(report.airQuality.usAqi)}",
                accentColor = aqiColor,
                modifier = Modifier.weight(1f, fill = false)
            )
            StatusPillBadge(
                text = "UV ${String.format(Locale.US, "%.1f", cur.uvIndex)} · ${WeatherInterpreter.uvLevelVi(cur.uvIndex)}",
                accentColor = uvColor,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

@Composable
private fun HourlyForecastCard(
    hourly: List<HourlyForecastItem>,
    units: WeatherUnits
) {
    GlassWeatherCard(
        highlightAccent = SkyCyan,
        contentPadding = 16.dp
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.Schedule,
            title = "Dự báo 24 giờ tới",
            iconTint = SkyCyan
        )
        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(hourly) { index, item ->
                val isNow = index == 0
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .spatialGlassRecessedWell(
                            cornerRadius = 20.dp,
                            accentGlow = SkyCyan,
                            selected = isNow
                        )
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AutoFitSingleLineText(
                        text = item.hourLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isNow) TextPrimary else TextSecondary,
                        minFontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    WeatherConditionIcon(
                        weatherCode = item.weatherCode,
                        isDay = item.isDay,
                        size = 24.dp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    AutoFitSingleLineText(
                        text = if (item.precipitationProbability >= 10) "${item.precipitationProbability}%" else " ",
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyCyan,
                        minFontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    AutoFitSingleLineText(
                        text = WeatherInterpreter.formatTemp(item.temperatureC, units.tempUnit),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitNumericFontFamily
                        ),
                        color = TextPrimary,
                        minFontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AtmosphericMetricsGrid(
    current: CurrentWeatherData,
    todayUvMax: Double,
    units: WeatherUnits
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isThreeCols = maxWidth >= 620.dp
        val isCompactCard = !isThreeCols && maxWidth < 360.dp
        val gap = if (isCompactCard) 10.dp else 12.dp
        val cardPad = if (isCompactCard) 12.dp else 15.dp

        if (isThreeCols) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    UvMetricCard(current.uvIndex, todayUvMax, cardPad, Modifier.weight(1f))
                    FeelsLikeMetricCard(current, units, cardPad, Modifier.weight(1f))
                    HumidityMetricCard(current, units, cardPad, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    WindMetricCard(current, units, cardPad, Modifier.weight(1f))
                    PressureMetricCard(current, units, cardPad, Modifier.weight(1f))
                    VisibilityMetricCard(current, cardPad, Modifier.weight(1f))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    UvMetricCard(current.uvIndex, todayUvMax, cardPad, Modifier.weight(1f))
                    FeelsLikeMetricCard(current, units, cardPad, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    HumidityMetricCard(current, units, cardPad, Modifier.weight(1f))
                    WindMetricCard(current, units, cardPad, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    PressureMetricCard(current, units, cardPad, Modifier.weight(1f))
                    VisibilityMetricCard(current, cardPad, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun UvMetricCard(
    uvIndex: Double,
    todayUvMax: Double,
    cardPadding: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val uvColor = WeatherPalette.uvColor(uvIndex)
    GlassWeatherCard(
        modifier = modifier
            .heightIn(min = 182.dp)
            .testTag("metric_uv_card"),
        highlightAccent = uvColor,
        contentPadding = cardPadding
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.WbSunny,
            title = "Chỉ số UV",
            iconTint = uvColor
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            AutoFitSingleLineText(
                text = String.format(Locale.US, "%.1f", uvIndex),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                color = TextPrimary,
                minFontSize = 20.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            AutoFitSingleLineText(
                text = WeatherInterpreter.uvLevelVi(uvIndex),
                style = MaterialTheme.typography.labelLarge,
                color = uvColor,
                minFontSize = 10.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 5.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        UvSpectrumBar(uvIndex = uvIndex)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Đỉnh hôm nay: ${String.format(Locale.US, "%.1f", todayUvMax)} · ${WeatherInterpreter.uvAdviceVi(uvIndex)}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FeelsLikeMetricCard(
    current: CurrentWeatherData,
    units: WeatherUnits,
    cardPadding: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val feelsDiff = (current.apparentTemperatureC - current.temperatureC).roundToInt()
    val accent = when {
        feelsDiff >= 2 -> CoralHeat
        feelsDiff <= -2 -> SkyCyan
        else -> SolarAmber
    }
    GlassWeatherCard(
        modifier = modifier
            .heightIn(min = 182.dp)
            .testTag("metric_feels_like_card"),
        highlightAccent = accent,
        contentPadding = cardPadding
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.DeviceThermostat,
            title = "Cảm nhận",
            iconTint = accent
        )
        Spacer(modifier = Modifier.height(10.dp))
        AutoFitSingleLineText(
            text = WeatherInterpreter.formatTemp(current.apparentTemperatureC, units.tempUnit, includeUnit = true),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
            color = TextPrimary,
            minFontSize = 20.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        AutoFitSingleLineText(
            text = "Thực tế: ${WeatherInterpreter.formatTemp(current.temperatureC, units.tempUnit, includeUnit = true)}",
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            minFontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = WeatherInterpreter.feelsLikeComparisonVi(
                current.temperatureC,
                current.apparentTemperatureC
            ),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HumidityMetricCard(
    current: CurrentWeatherData,
    units: WeatherUnits,
    cardPadding: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    GlassWeatherCard(
        modifier = modifier
            .heightIn(min = 182.dp)
            .testTag("metric_humidity_card"),
        highlightAccent = SkyCyan,
        contentPadding = cardPadding
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.WaterDrop,
            title = "Độ ẩm",
            iconTint = SkyCyan
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            AutoFitSingleLineText(
                text = "${current.humidityPercent}%",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                color = TextPrimary,
                minFontSize = 20.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            AutoFitSingleLineText(
                text = WeatherInterpreter.humidityStatusVi(current.humidityPercent),
                style = MaterialTheme.typography.labelMedium,
                color = SkyCyan,
                minFontSize = 10.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 5.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .spatialGlassRecessedWell(cornerRadius = 50.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((current.humidityPercent / 100f).coerceIn(0.05f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(MintDew, SkyCyan)))
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Điểm sương: ${WeatherInterpreter.formatTemp(current.dewPointC, units.tempUnit, includeUnit = true)}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WindMetricCard(
    current: CurrentWeatherData,
    units: WeatherUnits,
    cardPadding: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    GlassWeatherCard(
        modifier = modifier
            .heightIn(min = 182.dp)
            .testTag("metric_wind_card"),
        highlightAccent = MintDew,
        contentPadding = cardPadding
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.Air,
            title = "Tốc độ gió",
            iconTint = MintDew
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AutoFitSingleLineText(
                    text = WeatherInterpreter.formatWind(current.windSpeedKmh, units.windUnit),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitNumericFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextPrimary,
                    minFontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                AutoFitSingleLineText(
                    text = "Hướng ${WeatherInterpreter.windDirectionVi(current.windDirectionDeg)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MintDew,
                    minFontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            WindCompassDial(directionDeg = current.windDirectionDeg)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "${WeatherInterpreter.windBeaufortVi(current.windSpeedKmh)} · Giật ${
                WeatherInterpreter.formatWind(current.windGustsKmh, units.windUnit)
            }",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PressureMetricCard(
    current: CurrentWeatherData,
    units: WeatherUnits,
    cardPadding: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    GlassWeatherCard(
        modifier = modifier
            .heightIn(min = 182.dp)
            .testTag("metric_pressure_card"),
        highlightAccent = SolarAmber,
        contentPadding = cardPadding
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.Compress,
            title = "Áp suất",
            iconTint = SolarAmber
        )
        Spacer(modifier = Modifier.height(6.dp))
        AutoFitSingleLineText(
            text = WeatherInterpreter.formatPressure(current.pressureMslHpa, units.pressureUnit),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = OutfitNumericFontFamily,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = TextPrimary,
            minFontSize = 15.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        PressureBarometerArc(pressureHpa = current.pressureMslHpa)
        Spacer(modifier = Modifier.height(8.dp))
        AutoFitSingleLineText(
            text = WeatherInterpreter.pressureStatusVi(current.pressureMslHpa),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            minFontSize = 10.sp
        )
    }
}

@Composable
private fun VisibilityMetricCard(
    current: CurrentWeatherData,
    cardPadding: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    GlassWeatherCard(
        modifier = modifier
            .heightIn(min = 182.dp)
            .testTag("metric_visibility_card"),
        highlightAccent = SkyCyan,
        contentPadding = cardPadding
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.Visibility,
            title = "Tầm nhìn",
            iconTint = SkyCyan
        )
        Spacer(modifier = Modifier.height(10.dp))
        AutoFitSingleLineText(
            text = WeatherInterpreter.formatVisibilityKm(current.visibilityMeters),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 28.sp),
            color = TextPrimary,
            minFontSize = 18.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        VisibilityClarityMeter(visibilityMeters = current.visibilityMeters)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "${WeatherInterpreter.visibilityStatusVi(current.visibilityMeters)} · Mây ${current.cloudCoverPercent}%",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DailyForecastCard(
    daily: List<DailyForecastItem>,
    units: WeatherUnits
) {
    val weekMin = daily.minOf { it.tempMinC }
    val weekMax = daily.maxOf { it.tempMaxC }.coerceAtLeast(weekMin + 1.0)

    GlassWeatherCard(
        modifier = Modifier.testTag("daily_forecast_card"),
        highlightAccent = SolarAmber,
        contentPadding = 16.dp
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.CalendarMonth,
            title = "Dự báo 7 ngày tới",
            iconTint = SolarAmber
        )
        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 340.dp
            val dayColW = if (narrow) 72.dp else 86.dp
            val iconColW = if (narrow) 56.dp else 66.dp
            val tempColW = if (narrow) 32.dp else 38.dp

            Column(modifier = Modifier.fillMaxWidth()) {
                daily.forEachIndexed { idx, day ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(dayColW)) {
                            AutoFitSingleLineText(
                                text = day.dayLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (idx == 0) SolarAmber else TextPrimary,
                                minFontSize = 11.sp
                            )
                            AutoFitSingleLineText(
                                text = day.dateShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                minFontSize = 9.sp
                            )
                        }

                        Row(
                            modifier = Modifier.width(iconColW),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WeatherConditionIcon(
                                weatherCode = day.weatherCode,
                                isDay = true,
                                size = 22.dp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AutoFitSingleLineText(
                                text = if (day.precipitationProbMax >= 10) "${day.precipitationProbMax}%" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyCyan,
                                minFontSize = 9.sp
                            )
                        }

                        AutoFitSingleLineText(
                            text = WeatherInterpreter.formatTemp(day.tempMinC, units.tempUnit),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitNumericFontFamily),
                            color = TextSecondary,
                            minFontSize = 11.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(tempColW)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // Proportional temperature bar across the 7-day range
                        val startFrac = ((day.tempMinC - weekMin) / (weekMax - weekMin)).toFloat().coerceIn(0f, 0.9f)
                        val endFrac = ((day.tempMaxC - weekMin) / (weekMax - weekMin)).toFloat().coerceIn(startFrac + 0.08f, 1f)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .spatialGlassRecessedWell(cornerRadius = 50.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (startFrac > 0.01f) {
                                    Spacer(modifier = Modifier.weight(startFrac))
                                }
                                Box(
                                    modifier = Modifier
                                        .weight((endFrac - startFrac).coerceAtLeast(0.08f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(listOf(SkyCyan, SolarAmber, CoralHeat))
                                        )
                                )
                                if (1f - endFrac > 0.01f) {
                                    Spacer(modifier = Modifier.weight((1f - endFrac).coerceAtLeast(0.01f)))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        AutoFitSingleLineText(
                            text = WeatherInterpreter.formatTemp(day.tempMaxC, units.tempUnit),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = OutfitNumericFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = TextPrimary,
                            minFontSize = 11.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(tempColW)
                        )
                    }
                }
            }
        }
    }
}
