package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AirQualityData
import com.example.model.SolarCycleData
import com.example.model.WeatherInterpreter
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiHazardous
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.AqiVeryUnhealthy
import com.example.ui.theme.MintDew
import com.example.ui.theme.OutfitNumericFontFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UvExtreme
import com.example.ui.theme.UvHigh
import com.example.ui.theme.UvLow
import com.example.ui.theme.UvModerate
import com.example.ui.theme.UvVeryHigh
import com.example.ui.theme.WeatherPalette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Accurate astronomical Sunrise - Sunset Solar Elevation Chart
 * Maps 24 hours horizontally, horizon line cleanly separating daylight dome from night arc,
 * with exact sun/moon live marker calculated from real sunrise/sunset & local time.
 */
@Composable
fun SunriseSunsetCard(
    solar: SolarCycleData,
    modifier: Modifier = Modifier
) {
    GlassWeatherCard(
        modifier = modifier.testTag("sunrise_sunset_card"),
        highlightAccent = SolarAmber
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.WbTwilight,
            title = "Bình minh & Hoàng hôn",
            iconTint = SolarAmber,
            trailing = {
                StatusPillBadge(
                    text = if (solar.isDaytime) "Ban ngày" else "Ban đêm",
                    accentColor = if (solar.isDaytime) SolarAmber else SkyCyan
                )
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        AutoFitSingleLineText(
            text = solar.nextEventSummary,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            minFontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
        ) {
            val w = size.width
            val h = size.height
            val padH = 12.dp.toPx()
            val chartW = w - padH * 2
            val horizonY = h * 0.64f
            val dayAmplitude = h * 0.48f
            val nightAmplitude = h * 0.24f

            val srFrac = (solar.sunriseMinutesOfDay / 1440f).coerceIn(0.12f, 0.42f)
            val ssFrac = (solar.sunsetMinutesOfDay / 1440f).coerceIn(0.58f, 0.88f)
            val nowFrac = (solar.currentMinutesOfDay / 1440f).coerceIn(0f, 1f)

            fun elevationY(frac: Float): Float {
                return if (frac in srFrac..ssFrac) {
                    val dayT = (frac - srFrac) / (ssFrac - srFrac)
                    horizonY - sin(dayT * PI).toFloat() * dayAmplitude
                } else if (frac < srFrac) {
                    val t = frac / srFrac
                    horizonY + cos(t * PI / 2.0).toFloat() * nightAmplitude
                } else {
                    val t = (frac - ssFrac) / (1f - ssFrac).coerceAtLeast(0.01f)
                    horizonY + sin(t * PI / 2.0).toFloat() * nightAmplitude
                }
            }

            // Daylight golden area fill above horizon
            val dayFillPath = Path().apply {
                val steps = 80
                val startX = padH + srFrac * chartW
                moveTo(startX, horizonY)
                for (i in 0..steps) {
                    val f = srFrac + (ssFrac - srFrac) * (i / steps.toFloat())
                    lineTo(padH + f * chartW, elevationY(f))
                }
                lineTo(padH + ssFrac * chartW, horizonY)
                close()
            }
            drawPath(
                path = dayFillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SolarAmber.copy(alpha = 0.34f),
                        SolarGold.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    startY = horizonY - dayAmplitude,
                    endY = horizonY
                )
            )

            // Elapsed daylight glow up to current time if daytime
            if (solar.isDaytime && nowFrac > srFrac) {
                val elapsedPath = Path().apply {
                    val steps = 48
                    moveTo(padH + srFrac * chartW, horizonY)
                    for (i in 0..steps) {
                        val f = srFrac + (nowFrac - srFrac) * (i / steps.toFloat())
                        lineTo(padH + f * chartW, elevationY(f))
                    }
                    lineTo(padH + nowFrac * chartW, horizonY)
                    close()
                }
                drawPath(
                    path = elapsedPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            SolarAmber.copy(alpha = 0.42f),
                            SolarAmber.copy(alpha = 0.05f)
                        ),
                        startY = horizonY - dayAmplitude,
                        endY = horizonY
                    )
                )
            }

            // Horizon dashed line
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(padH, horizonY),
                end = Offset(w - padH, horizonY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            // Full 24h night + day solar path
            val nightLeftPath = Path()
            val dayArcPath = Path()
            val nightRightPath = Path()

            for (i in 0..120) {
                val f = i / 120f
                val pt = Offset(padH + f * chartW, elevationY(f))
                when {
                    f < srFrac -> {
                        if (nightLeftPath.isEmpty) nightLeftPath.moveTo(pt.x, pt.y)
                        else nightLeftPath.lineTo(pt.x, pt.y)
                    }
                    f <= ssFrac -> {
                        if (dayArcPath.isEmpty) {
                            nightLeftPath.lineTo(padH + srFrac * chartW, horizonY)
                            dayArcPath.moveTo(padH + srFrac * chartW, horizonY)
                        }
                        dayArcPath.lineTo(pt.x, pt.y)
                    }
                    else -> {
                        if (nightRightPath.isEmpty) {
                            dayArcPath.lineTo(padH + ssFrac * chartW, horizonY)
                            nightRightPath.moveTo(padH + ssFrac * chartW, horizonY)
                        }
                        nightRightPath.lineTo(pt.x, pt.y)
                    }
                }
            }

            val nightStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            drawPath(nightLeftPath, color = SkyCyan.copy(alpha = 0.45f), style = nightStroke)
            drawPath(nightRightPath, color = SkyCyan.copy(alpha = 0.45f), style = nightStroke)
            drawPath(
                dayArcPath,
                brush = Brush.horizontalGradient(
                    listOf(SolarGold, SolarAmber, Color(0xFFFF7A45))
                ),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Sunrise & Sunset intersection dots
            val srX = padH + srFrac * chartW
            val ssX = padH + ssFrac * chartW
            drawCircle(color = SolarAmber, radius = 4.5.dp.toPx(), center = Offset(srX, horizonY))
            drawCircle(color = Color(0xFFFF7A45), radius = 4.5.dp.toPx(), center = Offset(ssX, horizonY))

            // Vertical guide & live Sun/Moon orb at current time
            val sunX = padH + nowFrac * chartW
            val sunY = elevationY(nowFrac)
            val orbColor = if (solar.isDaytime) SolarAmber else SkyCyan

            drawLine(
                color = orbColor.copy(alpha = 0.35f),
                start = Offset(sunX, sunY),
                end = Offset(sunX, horizonY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbColor.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(sunX, sunY),
                    radius = 18.dp.toPx()
                ),
                radius = 18.dp.toPx(),
                center = Offset(sunX, sunY)
            )
            drawCircle(color = orbColor, radius = 6.5.dp.toPx(), center = Offset(sunX, sunY))
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(sunX, sunY))
        }

        // Time markers row — weighted evenly so labels & times stay single-line on any screen width
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SolarStatColumn(
                label = "Bình minh",
                value = solar.sunriseTimeLabel,
                accent = SolarAmber,
                alignment = Alignment.Start,
                modifier = Modifier.weight(1f)
            )
            SolarStatColumn(
                label = "Đỉnh nắng",
                value = solar.solarNoonLabel,
                accent = TextPrimary,
                alignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            )
            SolarStatColumn(
                label = "Nắng",
                value = WeatherInterpreter.formatDurationHoursMinutes(solar.daylightDurationMinutes),
                accent = MintDew,
                alignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1.1f)
            )
            SolarStatColumn(
                label = "Hoàng hôn",
                value = solar.sunsetTimeLabel,
                accent = Color(0xFFFF8A5B),
                alignment = Alignment.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SolarStatColumn(
    label: String,
    value: String,
    accent: Color,
    alignment: Alignment.Horizontal,
    modifier: Modifier = Modifier
) {
    val textAlign = when (alignment) {
        Alignment.Start -> TextAlign.Start
        Alignment.End -> TextAlign.End
        else -> TextAlign.Center
    }
    Column(
        modifier = modifier
            .spatialGlassRecessedWell(cornerRadius = 14.dp)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = alignment
    ) {
        AutoFitSingleLineText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            minFontSize = 9.sp,
            textAlign = textAlign
        )
        Spacer(modifier = Modifier.height(2.dp))
        AutoFitSingleLineText(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = OutfitNumericFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = accent,
            minFontSize = 11.sp,
            textAlign = textAlign
        )
    }
}

/**
 * Accurate Air Quality Index (US AQI) Dashboard & Interactive 24-Hour Trend Chart
 * Displays current AQI ring, EPA Vietnamese health guidance, interactive 24h AQI curve,
 * and 6 key pollutants (PM2.5, PM10, O3, NO2, SO2, CO).
 */
@Composable
fun AirQualityChartCard(
    airQuality: AirQualityData,
    modifier: Modifier = Modifier
) {
    val aqiColor = WeatherPalette.aqiColor(airQuality.usAqi)
    val trend = airQuality.hourlyTrend
    var selectedIdx by remember(trend) { mutableIntStateOf(0) }
    val activePoint = trend.getOrNull(selectedIdx)

    GlassWeatherCard(
        modifier = modifier.testTag("air_quality_chart_card"),
        highlightAccent = aqiColor
    ) {
        CardSectionHeader(
            icon = Icons.Rounded.Air,
            title = "Chất lượng không khí (AQI)",
            iconTint = aqiColor,
            trailing = {
                StatusPillBadge(
                    text = WeatherInterpreter.aqiCategoryVi(airQuality.usAqi),
                    accentColor = aqiColor
                )
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Top AQI Gauge + Health recommendation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    val strokeW = 9.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val topLeft = Offset(inset, inset)
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // 3D frosted circular lens base behind AQI gauge
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                aqiColor.copy(alpha = 0.22f),
                                Color(0x5208172E),
                                Color(0x88051022)
                            ),
                            center = Offset(size.width * 0.36f, size.height * 0.32f),
                            radius = size.minDimension * 0.62f
                        ),
                        radius = size.minDimension / 2f - strokeW * 0.72f,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f)),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        radius = size.minDimension / 2f - strokeW * 0.72f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    val sweep = ((airQuality.usAqi.coerceIn(0, 300) / 300f) * 270f).coerceAtLeast(14f)
                    // Soft luminous halo behind active arc
                    drawArc(
                        color = aqiColor.copy(alpha = 0.24f),
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW + 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(AqiGood, AqiModerate, AqiSensitive, AqiUnhealthy, AqiVeryUnhealthy, AqiGood)
                        ),
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${airQuality.usAqi}",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = OutfitNumericFontFamily,
                            fontSize = 28.sp
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = "US AQI",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                AutoFitSingleLineText(
                    text = "Chuẩn EPA Hoa Kỳ · EU AQI: ${airQuality.europeanAqi}",
                    style = MaterialTheme.typography.labelMedium,
                    color = aqiColor,
                    minFontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = WeatherInterpreter.aqiAdviceVi(airQuality.usAqi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // 24-Hour AQI Trend Curve
        if (trend.size >= 4) {
            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoFitSingleLineText(
                    text = "Diễn biến AQI 24h",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    minFontSize = 11.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (activePoint != null) {
                    AutoFitSingleLineText(
                        text = "${activePoint.hourLabel}: AQI ${activePoint.usAqi} · PM2.5 ${
                            String.format(Locale.US, "%.1f", activePoint.pm25)
                        } µg/m³",
                        style = MaterialTheme.typography.labelMedium,
                        color = WeatherPalette.aqiColor(activePoint.usAqi),
                        minFontSize = 9.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val maxVal = (trend.maxOf { it.usAqi }.coerceAtLeast(100) * 1.15f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 12.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val plotH = h - topPad - bottomPad

                // Horizontal EPA threshold reference lines (50, 100, 150)
                listOf(50 to AqiGood, 100 to AqiModerate, 150 to AqiSensitive).forEach { (thresh, col) ->
                    if (thresh <= maxVal) {
                        val y = topPad + plotH * (1f - thresh / maxVal)
                        drawLine(
                            color = col.copy(alpha = 0.25f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )
                    }
                }

                val stepX = w / (trend.size - 1).coerceAtLeast(1)
                val points = trend.mapIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = topPad + plotH * (1f - (pt.usAqi / maxVal).coerceIn(0f, 1f))
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val ctrlX = (p0.x + p1.x) / 2f
                        cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, h - bottomPad)
                    lineTo(points.first().x, h - bottomPad)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            aqiColor.copy(alpha = 0.36f),
                            aqiColor.copy(alpha = 0.03f)
                        ),
                        startY = topPad,
                        endY = h - bottomPad
                    )
                )

                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        trend.map { WeatherPalette.aqiColor(it.usAqi) }
                    ),
                    style = Stroke(
                        width = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Highlight selected point
                val sel = points.getOrNull(selectedIdx)
                if (sel != null) {
                    val selColor = WeatherPalette.aqiColor(trend[selectedIdx].usAqi)
                    drawLine(
                        color = selColor.copy(alpha = 0.45f),
                        start = Offset(sel.x, topPad),
                        end = Offset(sel.x, h - bottomPad),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawCircle(color = selColor.copy(alpha = 0.3f), radius = 10.dp.toPx(), center = sel)
                    drawCircle(color = selColor, radius = 5.dp.toPx(), center = sel)
                    drawCircle(color = Color.White, radius = 2.2.dp.toPx(), center = sel)
                }
            }

            // Interactive time-slot selector chips across 24h
            val sampleIndices = remember(trend.size) {
                val count = 6
                val last = trend.lastIndex.coerceAtLeast(1)
                (0 until count).map { i -> ((i * last) / (count - 1)).coerceIn(0, last) }.distinct()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sampleIndices.forEach { idx ->
                    val pt = trend[idx]
                    val isSelected = selectedIdx == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .spatialGlassRecessedWell(
                                cornerRadius = 11.dp,
                                accentGlow = WeatherPalette.aqiColor(pt.usAqi),
                                selected = isSelected
                            )
                            .clickable { selectedIdx = idx }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AutoFitSingleLineText(
                            text = if (idx == 0) "Hiện tại" else pt.hourLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) TextPrimary else TextMuted,
                            minFontSize = 9.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // EPA Legend bar
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        ) {
            listOf(AqiGood, AqiModerate, AqiSensitive, AqiUnhealthy, AqiVeryUnhealthy, AqiHazardous).forEach { col ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(col)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 6 Pollutant detail chips (2 rows x 3 cols)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PollutantMiniTile("PM2.5", airQuality.pm25, "µg/m³", (airQuality.pm25 / 75.0).toFloat(), Modifier.weight(1f))
            PollutantMiniTile("PM10", airQuality.pm10, "µg/m³", (airQuality.pm10 / 150.0).toFloat(), Modifier.weight(1f))
            PollutantMiniTile("O₃", airQuality.ozone, "µg/m³", (airQuality.ozone / 180.0).toFloat(), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PollutantMiniTile("NO₂", airQuality.nitrogenDioxide, "µg/m³", (airQuality.nitrogenDioxide / 120.0).toFloat(), Modifier.weight(1f))
            PollutantMiniTile("SO₂", airQuality.sulphurDioxide, "µg/m³", (airQuality.sulphurDioxide / 80.0).toFloat(), Modifier.weight(1f))
            PollutantMiniTile("CO", airQuality.carbonMonoxide, "µg/m³", (airQuality.carbonMonoxide / 2000.0).toFloat(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun PollutantMiniTile(
    symbol: String,
    value: Double,
    unit: String,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0.06f, 1f)
    val barColor = when {
        clamped < 0.33f -> AqiGood
        clamped < 0.66f -> AqiModerate
        else -> AqiUnhealthy
    }
    Column(
        modifier = modifier
            .spatialGlassRecessedWell(cornerRadius = 16.dp)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        AutoFitSingleLineText(
            text = symbol,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            minFontSize = 9.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        AutoFitSingleLineText(
            text = if (value >= 100) "${value.toInt()}" else String.format(Locale.US, "%.1f", value),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitNumericFontFamily),
            color = TextPrimary,
            minFontSize = 12.sp
        )
        AutoFitSingleLineText(
            text = unit,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextMuted,
            minFontSize = 8.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun UvSpectrumBar(
    uvIndex: Double,
    modifier: Modifier = Modifier
) {
    val progress = (uvIndex / 12.0).toFloat().coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barH = 7.dp.toPx()
        val topY = (size.height - barH) / 2f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(UvLow, UvModerate, UvHigh, UvVeryHigh, UvExtreme)
            ),
            topLeft = Offset(0f, topY),
            size = Size(size.width, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )
        val cx = (size.width * progress).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
        drawCircle(
            color = Color(0xFF0A1D36),
            radius = 6.5.dp.toPx(),
            center = Offset(cx, size.height / 2f)
        )
        drawCircle(
            color = Color.White,
            radius = 4.5.dp.toPx(),
            center = Offset(cx, size.height / 2f)
        )
    }
}

@Composable
fun WindCompassDial(
    directionDeg: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(64.dp)) {
        val radius = size.minDimension / 2f - 4.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)

        // 3D convex frosted glass lens disc
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    MintDew.copy(alpha = 0.20f),
                    Color(0x5A0A1E38),
                    Color(0x88061224)
                ),
                center = Offset(size.width * 0.35f, size.height * 0.3f),
                radius = radius * 1.25f
            ),
            radius = radius,
            center = center
        )
        // Outer specular glass bevel ring
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.58f),
                    MintDew.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.24f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            radius = radius,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )

        // 12 dial ticks
        for (i in 0 until 12) {
            val angleRad = Math.toRadians((i * 30).toDouble())
            val isMajor = i % 3 == 0
            val innerR = radius - if (isMajor) 6.dp.toPx() else 3.dp.toPx()
            drawLine(
                color = if (isMajor) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f),
                start = Offset(
                    center.x + (innerR * sin(angleRad)).toFloat(),
                    center.y - (innerR * cos(angleRad)).toFloat()
                ),
                end = Offset(
                    center.x + (radius * sin(angleRad)).toFloat(),
                    center.y - (radius * cos(angleRad)).toFloat()
                ),
                strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx()
            )
        }

        // Direction arrow pointing in wind direction with subtle cyan glow
        val rad = Math.toRadians(directionDeg.toDouble())
        val tip = Offset(
            center.x + ((radius - 7.dp.toPx()) * sin(rad)).toFloat(),
            center.y - ((radius - 7.dp.toPx()) * cos(rad)).toFloat()
        )
        val tail = Offset(
            center.x - ((radius - 11.dp.toPx()) * sin(rad)).toFloat(),
            center.y + ((radius - 11.dp.toPx()) * cos(rad)).toFloat()
        )
        drawLine(
            color = SkyCyan.copy(alpha = 0.35f),
            start = tail,
            end = tip,
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = SkyCyan,
            start = tail,
            end = tip,
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = SkyCyan, radius = 3.8.dp.toPx(), center = tip)
        drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = center)
    }
}

@Composable
fun PressureBarometerArc(
    pressureHpa: Double,
    modifier: Modifier = Modifier
) {
    val norm = ((pressureHpa - 975.0) / (1045.0 - 975.0)).toFloat().coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val strokeW = 7.dp.toPx()
        val arcDiameter = minOf(size.width * 0.78f, size.height * 1.75f)
        val left = (size.width - arcDiameter) / 2f
        val top = 6.dp.toPx()
        val arcSize = Size(arcDiameter, arcDiameter)

        drawArc(
            color = Color.White.copy(alpha = 0.16f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(left, top),
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        drawArc(
            color = SolarAmber.copy(alpha = 0.20f),
            startAngle = 180f,
            sweepAngle = (180f * norm).coerceAtLeast(8f),
            useCenter = false,
            topLeft = Offset(left, top),
            size = arcSize,
            style = Stroke(width = strokeW + 4.dp.toPx(), cap = StrokeCap.Round)
        )

        drawArc(
            brush = Brush.horizontalGradient(listOf(SkyCyan, MintDew, SolarAmber)),
            startAngle = 180f,
            sweepAngle = (180f * norm).coerceAtLeast(8f),
            useCenter = false,
            topLeft = Offset(left, top),
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Glowing 3D glass indicator bead along semicircle
        val angleRad = Math.toRadians(180.0 + 180.0 * norm)
        val r = arcDiameter / 2f
        val cx = left + r + (r * cos(angleRad)).toFloat()
        val cy = top + r + (r * sin(angleRad)).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SolarAmber.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(cx, cy),
                radius = 10.dp.toPx()
            ),
            radius = 10.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
fun VisibilityClarityMeter(
    visibilityMeters: Double,
    modifier: Modifier = Modifier
) {
    val km = (visibilityMeters / 1000.0).coerceAtLeast(0.1)
    val litBars = when {
        km >= 10.0 -> 5
        km >= 7.0 -> 4
        km >= 4.0 -> 3
        km >= 2.0 -> 2
        else -> 1
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 1..5) {
            val active = i <= litBars
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((10 + i * 5).dp)
                    .spatialGlassRecessedWell(
                        cornerRadius = 7.dp,
                        accentGlow = SkyCyan,
                        selected = active
                    )
                    .background(
                        if (active) {
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.25f),
                                    SkyCyan.copy(alpha = 0.35f + i * 0.11f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Transparent)
                            )
                        }
                    )
            )
        }
    }
}
