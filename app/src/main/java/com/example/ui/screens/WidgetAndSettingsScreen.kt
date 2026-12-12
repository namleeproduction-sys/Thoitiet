package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FullWeatherReport
import com.example.model.SolarThemeResolver
import com.example.model.WeatherInterpreter
import com.example.model.WeatherUnits
import com.example.model.WidgetDisplayConfig
import com.example.model.WidgetMetricType
import com.example.model.WidgetThemeStyle
import com.example.ui.WeatherUiState
import com.example.ui.components.AtmosphericWeatherBackdrop
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.CardSectionHeader
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.components.spatialGlassRecessedWell
import com.example.ui.theme.MintDew
import com.example.ui.theme.OutfitNumericFontFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpatialGlassShadow
import com.example.ui.theme.SpatialGlassSpecBottom
import com.example.ui.theme.SpatialGlassSpecTop
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WeatherPalette
import com.example.widget.WeatherAppWidgetProvider
import com.example.widget.WeatherBackdropEffect
import com.example.widget.WidgetWeatherBackdropRenderer
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetAndSettingsScreen(
    uiState: WeatherUiState,
    onSyncWidget: () -> Unit,
    onUpdateWidgetConfig: ((WidgetDisplayConfig) -> WidgetDisplayConfig) -> Unit,
    onToggleWidgetMetric: (WidgetMetricType) -> Unit,
    onResetWidgetConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val report = uiState.report
    val config = uiState.widgetConfig

    val nowMinutes = remember(report?.updatedAtMillis) {
        val cal = Calendar.getInstance()
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }
    val sunriseMinutes = report?.solar?.sunriseMinutesOfDay ?: SolarThemeResolver.DEFAULT_SUNRISE_MINUTES
    val sunsetMinutes = report?.solar?.sunsetMinutesOfDay ?: SolarThemeResolver.DEFAULT_SUNSET_MINUTES
    val realtimeSolarTheme = SolarThemeResolver.resolveRealtimeTheme(
        nowMinutes = nowMinutes,
        sunriseMinutes = sunriseMinutes,
        sunsetMinutes = sunsetMinutes
    )
    val activeEffect = WidgetWeatherBackdropRenderer.resolveEffect(
        weatherCode = report?.current?.weatherCode ?: 2,
        isDay = report?.current?.isDay ?: (realtimeSolarTheme != WidgetThemeStyle.OCEAN_NIGHT)
    )
    val sunriseLabel = report?.solar?.sunriseTimeLabel ?: "05:45"
    val sunsetLabel = report?.solar?.sunsetTimeLabel ?: "18:00"
    val pinnedWidgetCount = WeatherAppWidgetProvider.getPinnedWidgetCount(context)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalPad = when {
            maxWidth >= 680.dp -> 24.dp
            maxWidth < 380.dp -> 12.dp
            else -> 16.dp
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "title") {
                Column {
                    AutoFitSingleLineText(
                        text = "Widget & Tùy biến",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                        minFontSize = 22.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Widget 4×2 tự động cân chỉnh mọi màn hình với hiệu ứng thời tiết dưới nền theo thời gian thực",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Live Home Screen Widget Studio Preview Card
            item(key = "widget_studio") {
                GlassWeatherCard(highlightAccent = SkyCyan) {
                    CardSectionHeader(
                        icon = Icons.Rounded.Widgets,
                        title = "Xem trước widget màn hình chính (4×2)",
                        iconTint = SkyCyan,
                        trailing = {
                            StatusPillBadge(
                                text = if (pinnedWidgetCount > 0) "Đã gắn: $pinnedWidgetCount" else "Tự đồng bộ",
                                accentColor = MintDew
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    LiveWidgetPreviewCard(
                        report = report,
                        fallbackLocationName = uiState.activeLocation.name,
                        units = uiState.units,
                        config = config,
                        activeThemeStyle = realtimeSolarTheme,
                        activeEffect = activeEffect
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Real-time weather backdrop & solar status banner in recessed 3D glass well
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .spatialGlassRecessedWell(cornerRadius = 14.dp)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbTwilight,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AutoFitSingleLineText(
                            text = "Hiệu ứng nền: ${activeEffect.labelVi} · ${realtimeSolarTheme.displayName} (☀ $sunriseLabel–$sunsetLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            minFontSize = 9.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            onSyncWidget()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val appWidgetManager = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, WeatherAppWidgetProvider::class.java)
                                if (appWidgetManager.isRequestPinAppWidgetSupported) {
                                    val pinnedCallback = WeatherAppWidgetProvider.createPinnedCallbackPendingIntent(context)
                                    appWidgetManager.requestPinAppWidget(provider, null, pinnedCallback)
                                    Toast.makeText(
                                        context,
                                        "Xác nhận trên hộp thoại hệ thống để thêm Widget Thời tiết!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Giữ lâu trên màn hình chính → Chọn Tiện ích (Widgets) → Thời tiết 4x2",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    "Giữ lâu trên màn hình chính → Chọn Tiện ích (Widgets) → Thời tiết 4x2",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_widget_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SkyCyan,
                            contentColor = SkyMidnight
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddToHomeScreen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AutoFitSingleLineText(
                            text = "Thêm widget vào màn hình chính",
                            style = MaterialTheme.typography.labelLarge,
                            color = SkyMidnight,
                            minFontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            onSyncWidget()
                            Toast.makeText(
                                context,
                                if (pinnedWidgetCount > 0) {
                                    "Đã đồng bộ dữ liệu & giao diện mới nhất lên $pinnedWidgetCount widget!"
                                } else {
                                    "Đã lưu cấu hình widget mới nhất."
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sync_widget_button"),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AutoFitSingleLineText(
                            text = "Đồng bộ lên widget ngay",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            minFontSize = 11.sp
                        )
                    }
                }
            }

            // Personal Widget Customization Controls Card (forecast mode, opacity, components)
            item(key = "widget_personalization") {
                GlassWeatherCard(
                    modifier = Modifier.testTag("widget_customization_card"),
                    highlightAccent = SolarAmber
                ) {
                    CardSectionHeader(
                        icon = Icons.Rounded.Palette,
                        title = "Tùy biến nội dung hiển thị Widget",
                        iconTint = SolarAmber,
                        trailing = {
                            TextButton(
                                onClick = onResetWidgetConfig,
                                modifier = Modifier.testTag("reset_widget_config_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                AutoFitSingleLineText(
                                    text = "Mặc định",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    minFontSize = 10.sp
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Display Component Toggles
                    AutoFitSingleLineText(
                        text = "Thành phần hiển thị trên widget",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        minFontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    WidgetToggleRow(
                        title = "Dòng Chất lượng không khí (AQI)",
                        subtitle = "Hiển thị \"Chất lượng không khí: 67 · Tốt\" cạnh nhiệt độ",
                        checked = config.showAqiSummary,
                        testTag = "toggle_widget_aqi_summary",
                        onCheckedChange = { checked ->
                            onUpdateWidgetConfig { it.copy(showAqiSummary = checked) }
                        }
                    )
                    WidgetToggleRow(
                        title = "Mô tả trạng thái thời tiết",
                        subtitle = "Hiển thị dòng như \"Hầu hết nhiều mây\", \"Chủ yếu nắng\"",
                        checked = config.showConditionText,
                        testTag = "toggle_widget_condition",
                        onCheckedChange = { checked ->
                            onUpdateWidgetConfig { it.copy(showConditionText = checked) }
                        }
                    )
                    WidgetToggleRow(
                        title = "Thanh chỉ số bổ sung (UV, Độ ẩm, Gió...)",
                        subtitle = "Hiển thị hàng ô chỉ số tùy chọn (Cảm nhận, UV, Độ ẩm, Gió...)",
                        checked = config.showMetricsRow,
                        testTag = "toggle_widget_metrics_row",
                        onCheckedChange = { checked ->
                            onUpdateWidgetConfig { it.copy(showMetricsRow = checked) }
                        }
                    )

                    AnimatedVisibility(visible = config.showMetricsRow) {
                        Column {
                            Spacer(modifier = Modifier.height(6.dp))
                            AutoFitSingleLineText(
                                text = "Chọn chỉ số bổ sung (${config.selectedMetrics.size}/4)",
                                style = MaterialTheme.typography.labelLarge,
                                color = SolarAmber,
                                minFontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetMetricType.entries.forEach { metric ->
                                    val orderIdx = config.selectedMetrics.indexOf(metric)
                                    val selected = orderIdx >= 0
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleWidgetMetric(metric) },
                                        modifier = Modifier.testTag("widget_metric_chip_${metric.name.lowercase(Locale.ROOT)}"),
                                        label = {
                                            AutoFitSingleLineText(
                                                text = if (selected) "${orderIdx + 1}. ${metric.shortLabel}" else metric.shortLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) TextPrimary else TextSecondary,
                                                minFontSize = 10.sp
                                            )
                                        },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SolarAmber.copy(alpha = 0.24f),
                                            selectedLabelColor = TextPrimary,
                                            selectedLeadingIconColor = SolarAmber,
                                            containerColor = Color.White.copy(alpha = 0.06f),
                                            labelColor = TextSecondary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = Color.White.copy(alpha = 0.18f),
                                            selectedBorderColor = SolarAmber
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    WidgetToggleRow(
                        title = "Nhiệt độ Cao / Thấp trong ngày",
                        subtitle = "Hiển thị mức nhiệt cao nhất & thấp nhất ở dòng đáy",
                        checked = config.showHighLow,
                        testTag = "toggle_widget_high_low",
                        onCheckedChange = { checked ->
                            onUpdateWidgetConfig { it.copy(showHighLow = checked) }
                        }
                    )
                    WidgetToggleRow(
                        title = "Giờ Bình minh – Hoàng hôn",
                        subtitle = "Hiển thị mốc mặt trời mọc và lặn ở góc dưới bên phải widget",
                        checked = config.showSunriseSunset,
                        testTag = "toggle_widget_solar",
                        onCheckedChange = { checked ->
                            onUpdateWidgetConfig { it.copy(showSunriseSunset = checked) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveWidgetPreviewCard(
    report: FullWeatherReport?,
    fallbackLocationName: String,
    units: WeatherUnits,
    config: WidgetDisplayConfig,
    activeThemeStyle: WidgetThemeStyle,
    activeEffect: WeatherBackdropEffect
) {
    val cur = report?.current
    val today = report?.daily?.firstOrNull()
    val aqi = report?.airQuality?.usAqi ?: 42
    val themeColors = remember(activeThemeStyle, activeEffect) {
        WidgetWeatherBackdropRenderer.resolveGradientColorInts(activeThemeStyle, activeEffect)
            .map { Color(it) }
    }
    val borderColor = if (activeThemeStyle == WidgetThemeStyle.SUNSET_AMBER &&
        activeEffect in listOf(WeatherBackdropEffect.SUNNY_CLEAR, WeatherBackdropEffect.PARTLY_CLOUDY_DAY)
    ) {
        Color(0x55FFD399)
    } else {
        Color.White.copy(alpha = 0.28f)
    }

    val highLowText = if (config.showHighLow && today != null) {
        "C:${WeatherInterpreter.formatTemp(today.tempMaxC, units.tempUnit)} · T:${
            WeatherInterpreter.formatTemp(today.tempMinC, units.tempUnit)
        }"
    } else {
        ""
    }
    val sunriseText = report?.solar?.sunriseTimeLabel ?: "05:45"
    val sunsetText = report?.solar?.sunsetTimeLabel ?: "18:00"
    val hasFooter = highLowText.isNotEmpty() || config.showSunriseSunset
    val hasMetrics = config.showMetricsRow && config.selectedMetrics.isNotEmpty()
    val activeRows = 2 + (if (hasMetrics) 1 else 0) + (if (hasFooter) 1 else 0)
    val tempFontSize = when {
        activeRows >= 4 -> 32.sp
        activeRows == 3 -> 36.sp
        else -> 42.sp
    }

    val previewShape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .shadow(
                elevation = 16.dp,
                shape = previewShape,
                clip = false,
                ambientColor = SpatialGlassShadow,
                spotColor = SkyCyan.copy(alpha = 0.25f)
            )
            .clip(previewShape)
            .background(Brush.verticalGradient(themeColors))
            .drawWithContent {
                drawContent()
                val strokePx = 1.3.dp.toPx()
                val r = 26.dp.toPx() - strokePx / 2f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            SpatialGlassSpecTop,
                            borderColor,
                            Color.White.copy(alpha = 0.14f),
                            SpatialGlassSpecBottom
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokePx)
                )
            }
            .testTag("widget_live_preview")
    ) {
        LiveWeatherEffectCanvas(
            effect = activeEffect,
            solarTheme = activeThemeStyle,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row 1: Location Pin + Name (Left) | Condition + Weather Icon (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                AutoFitSingleLineText(
                    text = report?.location?.name ?: fallbackLocationName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    minFontSize = 11.5.sp,
                    modifier = Modifier.weight(1f)
                )
                if (config.showConditionText) {
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoFitSingleLineText(
                        text = if (cur != null) {
                            WeatherInterpreter.weatherDescriptionVi(cur.weatherCode, cur.isDay)
                        } else {
                            "Hầu hết nhiều mây"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White.copy(alpha = 0.95f),
                        minFontSize = 10.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                WeatherConditionIcon(
                    weatherCode = cur?.weatherCode ?: 2,
                    isDay = cur?.isDay ?: true,
                    size = 21.dp
                )
            }

            // Row 2: Large Bold Temp (Left) | AQI Summary (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoFitSingleLineText(
                    text = if (cur != null) {
                        WeatherInterpreter.formatTemp(cur.temperatureC, units.tempUnit)
                    } else {
                        "20°"
                    },
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = OutfitNumericFontFamily,
                        fontSize = tempFontSize,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    minFontSize = 24.sp
                )
                Spacer(modifier = Modifier.width(10.dp))
                if (config.showAqiSummary) {
                    AutoFitSingleLineText(
                        text = "Chất lượng không khí: $aqi · ${WeatherInterpreter.aqiCategoryVi(aqi)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White.copy(alpha = 0.95f),
                        minFontSize = 9.5.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 3: Optional Custom Metric Chips Row
            if (hasMetrics) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    config.selectedMetrics.take(4).forEach { metric ->
                        val (valueText, accentColor) = previewMetricValueAndColor(
                            metric = metric,
                            report = report,
                            aqi = aqi,
                            units = units
                        )
                        WidgetPreviewChip(
                            label = metric.shortLabel,
                            value = valueText,
                            accent = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Row 4: Optional Footer Row: High/Low (left) + Sunrise-Sunset (right)
            if (hasFooter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (highLowText.isNotEmpty()) {
                        AutoFitSingleLineText(
                            text = highLowText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.90f),
                            minFontSize = 8.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (config.showSunriseSunset) {
                        Spacer(modifier = Modifier.width(8.dp))
                        AutoFitSingleLineText(
                            text = "☀ $sunriseText–$sunsetText",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(0xFFFFE9B8),
                            minFontSize = 8.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveWeatherEffectCanvas(
    effect: WeatherBackdropEffect,
    solarTheme: WidgetThemeStyle,
    modifier: Modifier = Modifier
) {
    AtmosphericWeatherBackdrop(
        effect = effect,
        solarTheme = solarTheme,
        isFullScreen = false,
        modifier = modifier
    )
}

private fun previewMetricValueAndColor(
    metric: WidgetMetricType,
    report: FullWeatherReport?,
    aqi: Int,
    units: WeatherUnits
): Pair<String, Color> {
    val cur = report?.current ?: return "--" to TextPrimary
    return when (metric) {
        WidgetMetricType.FEELS_LIKE ->
            WeatherInterpreter.formatTemp(cur.apparentTemperatureC, units.tempUnit) to SolarAmber
        WidgetMetricType.UV ->
            String.format(Locale.US, "%.1f", cur.uvIndex) to WeatherPalette.uvColor(cur.uvIndex)
        WidgetMetricType.HUMIDITY ->
            "${cur.humidityPercent}%" to SkyCyan
        WidgetMetricType.AQI ->
            "$aqi" to WeatherPalette.aqiColor(aqi)
        WidgetMetricType.WIND ->
            WeatherInterpreter.formatWind(cur.windSpeedKmh, units.windUnit) to MintDew
        WidgetMetricType.PRESSURE ->
            WeatherInterpreter.formatPressure(cur.pressureMslHpa, units.pressureUnit) to SolarAmber
        WidgetMetricType.VISIBILITY ->
            WeatherInterpreter.formatVisibilityKm(cur.visibilityMeters) to SkyCyan
    }
}

@Composable
private fun WidgetToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = SkyMidnight,
                checkedTrackColor = SkyCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
private fun WidgetPreviewChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .spatialGlassRecessedWell(cornerRadius = 12.dp)
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AutoFitSingleLineText(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = Color.White.copy(alpha = 0.85f),
            minFontSize = 8.sp,
            textAlign = TextAlign.Center
        )
        AutoFitSingleLineText(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = OutfitNumericFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            ),
            color = accent,
            minFontSize = 9.sp,
            textAlign = TextAlign.Center
        )
    }
}
