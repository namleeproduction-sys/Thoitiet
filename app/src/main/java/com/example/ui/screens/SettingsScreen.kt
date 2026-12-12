package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PressureUnit
import com.example.model.TempUnit
import com.example.model.WeatherAlertSettings
import com.example.model.WindUnit
import com.example.ui.WeatherUiState
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.OtaChannelConfigDialog
import com.example.ui.components.SettingsWirelessUpdateSection
import com.example.ui.components.SpatialGlassIconOrb
import com.example.ui.components.spatialGlassRecessedWell
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpatialGlassDialogSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.update.AppUpdateChannel
import com.example.update.RemoteReleaseInfo

private enum class SettingsPickerDialog {
    NONE, UPDATE_INTERVAL, RAIN_WINDOW, TEMP_UNIT, WIND_UNIT, PRESSURE_UNIT, OTA_CHANNEL
}

@Composable
fun SettingsScreen(
    uiState: WeatherUiState,
    onBack: () -> Unit,
    onOpenRealtimeSettings: () -> Unit,
    onToggleAutoLocateOnMove: (Boolean) -> Unit,
    onUpdateIntervalMinutes: (Int) -> Unit,
    onUpdateRainSchedule: (Boolean, Int, Int) -> Unit,
    onUpdateAlertSettings: ((WeatherAlertSettings) -> WeatherAlertSettings) -> Unit,
    onRequestNotificationPermissionIfNeeded: () -> Unit,
    onSelectTempUnit: (TempUnit) -> Unit,
    onSelectWindUnit: (WindUnit) -> Unit,
    onSelectPressureUnit: (PressureUnit) -> Unit,
    onToggleAutoAppUpdate: (Boolean) -> Unit,
    onSaveOtaChannelConfig: (AppUpdateChannel, String, String) -> Unit,
    onCheckAppUpdateNow: () -> Unit,
    onStartPlayUpdate: () -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onShowWebReleaseDetails: (RemoteReleaseInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val alerts = uiState.alertSettings
    val units = uiState.units
    var activeDialog by remember { mutableStateOf(SettingsPickerDialog.NONE) }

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
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "top_bar") {
                SettingsTopBar(
                    title = "Cài đặt",
                    onBack = onBack
                )
            }

            // Section: Auto-Locate & Periodic Update Interval
            item(key = "section_location_auto") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionLabel("Định vị & Cập nhật tự động")
                    GlassWeatherCard(contentPadding = 0.dp) {
                        SettingsSwitchRow(
                            title = "Tự động định vị khi di chuyển",
                            subtitle = "Tự động cập nhật vị trí GPS và dự báo thời tiết khi bạn di chuyển sang khu vực, xã/phường hoặc tỉnh thành khác.",
                            checked = alerts.autoLocateOnMove,
                            testTag = "toggle_auto_locate_move",
                            onCheckedChange = onToggleAutoLocateOnMove
                        )
                        SettingsRowDivider()
                        SettingsSelectorRow(
                            title = "Thời gian cập nhật vị trí & dự báo",
                            valueText = alerts.updateIntervalLabel,
                            testTag = "settings_update_interval_row",
                            onClick = { activeDialog = SettingsPickerDialog.UPDATE_INTERVAL }
                        )
                    }
                }
            }

            // Section: Weather Alerts (matching reference screenshot)
            item(key = "section_alerts") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionLabel("Cảnh báo thời tiết")
                    GlassWeatherCard(contentPadding = 0.dp) {
                        SettingsNavigationRow(
                            title = "Cảnh báo mưa",
                            trailingValue = alerts.rainAlertWindowLabel,
                            testTag = "settings_rain_alert_row",
                            onClick = { activeDialog = SettingsPickerDialog.RAIN_WINDOW }
                        )
                        SettingsRowDivider()

                        SettingsSwitchRow(
                            title = "Cảnh báo thời tiết khắc nghiệt",
                            subtitle = null,
                            checked = alerts.severeWeatherAlert,
                            testTag = "toggle_severe_alert",
                            onCheckedChange = { enabled ->
                                if (enabled) onRequestNotificationPermissionIfNeeded()
                                onUpdateAlertSettings { it.copy(severeWeatherAlert = enabled) }
                            }
                        )
                        SettingsRowDivider()

                        SettingsSwitchRow(
                            title = "Thông báo thời tiết chuyến đi",
                            subtitle = "Nhận thông báo về dự báo thời tiết, chất lượng không khí, chỉ số UV, phấn hoa và nhiều thông tin khác.",
                            checked = alerts.commuteWeatherAlert,
                            testTag = "toggle_commute_alert",
                            onCheckedChange = { enabled ->
                                if (enabled) onRequestNotificationPermissionIfNeeded()
                                onUpdateAlertSettings { it.copy(commuteWeatherAlert = enabled) }
                            }
                        )
                        SettingsRowDivider()

                        SettingsSwitchRow(
                            title = "Dự báo thời tiết hằng ngày",
                            subtitle = "Nhận thông tin cập nhật về thời tiết dành cho thành phố hiện tại của bạn hai lần một ngày, một lần cho ngày hôm nay và một lần khác cho ngày mai.",
                            checked = alerts.dailyForecastNotification,
                            testTag = "toggle_daily_forecast_alert",
                            onCheckedChange = { enabled ->
                                if (enabled) onRequestNotificationPermissionIfNeeded()
                                onUpdateAlertSettings { it.copy(dailyForecastNotification = enabled) }
                            }
                        )
                        SettingsRowDivider()

                        SettingsSwitchRow(
                            title = "Dự báo thời tiết hằng tuần",
                            subtitle = "Nhận dự báo thời tiết cho tuần tiếp theo vào mỗi Chủ Nhật.",
                            checked = alerts.weeklyForecastNotification,
                            testTag = "toggle_weekly_forecast_alert",
                            onCheckedChange = { enabled ->
                                if (enabled) onRequestNotificationPermissionIfNeeded()
                                onUpdateAlertSettings { it.copy(weeklyForecastNotification = enabled) }
                            }
                        )
                        SettingsRowDivider()

                        SettingsNavigationRow(
                            title = "Thông báo thời tiết theo thời gian thực",
                            trailingValue = if (alerts.realtimeNotificationEnabled) "Đang bật" else "",
                            testTag = "settings_realtime_notification_row",
                            onClick = onOpenRealtimeSettings
                        )
                    }
                }
            }

            // Section: Meteorological Units
            item(key = "section_units") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionLabel("Đơn vị đo khí tượng")
                    GlassWeatherCard(contentPadding = 0.dp) {
                        SettingsSelectorRow(
                            title = "Nhiệt độ",
                            valueText = if (units.tempUnit == TempUnit.C) "Độ C (°C)" else "Độ F (°F)",
                            testTag = "settings_temp_unit_row",
                            onClick = { activeDialog = SettingsPickerDialog.TEMP_UNIT }
                        )
                        SettingsRowDivider()

                        SettingsSelectorRow(
                            title = "Tốc độ gió",
                            valueText = if (units.windUnit == WindUnit.KMH) {
                                "Kilomet mỗi giờ (km/h)"
                            } else {
                                "Mét mỗi giây (m/s)"
                            },
                            testTag = "settings_wind_unit_row",
                            onClick = { activeDialog = SettingsPickerDialog.WIND_UNIT }
                        )
                        SettingsRowDivider()

                        SettingsSelectorRow(
                            title = "Áp suất không khí",
                            valueText = if (units.pressureUnit == PressureUnit.HPA) {
                                "Hectopascal (hPa)"
                            } else {
                                "Milimet thủy ngân (mmHg)"
                            },
                            testTag = "settings_pressure_unit_row",
                            onClick = { activeDialog = SettingsPickerDialog.PRESSURE_UNIT }
                        )
                    }
                }
            }

            // Section: Wireless OTA App Updates (No PC required)
            item(key = "section_wireless_app_update") {
                SettingsWirelessUpdateSection(
                    settings = uiState.appUpdateSettings,
                    updateState = uiState.appUpdateState,
                    onToggleAutoCheck = onToggleAutoAppUpdate,
                    onOpenChannelConfig = { activeDialog = SettingsPickerDialog.OTA_CHANNEL },
                    onCheckNow = onCheckAppUpdateNow,
                    onStartPlayUpdate = onStartPlayUpdate,
                    onCompletePlayUpdate = onCompletePlayUpdate,
                    onOpenWebRelease = onShowWebReleaseDetails
                )
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Dialogs for Update Interval, Rain Window & Unit Pickers
    when (activeDialog) {
        SettingsPickerDialog.UPDATE_INTERVAL -> {
            UpdateIntervalPickerDialog(
                initialMinutes = alerts.updateIntervalMinutes,
                onDismiss = { activeDialog = SettingsPickerDialog.NONE },
                onSave = { minutes ->
                    onUpdateIntervalMinutes(minutes)
                    activeDialog = SettingsPickerDialog.NONE
                }
            )
        }

        SettingsPickerDialog.RAIN_WINDOW -> {
            RainAlertScheduleDialog(
                initialEnabled = alerts.rainAlertEnabled,
                initialStartHour = alerts.rainAlertStartHour,
                initialEndHour = alerts.rainAlertEndHour,
                onDismiss = { activeDialog = SettingsPickerDialog.NONE },
                onSave = { enabled, startH, endH ->
                    if (enabled) onRequestNotificationPermissionIfNeeded()
                    onUpdateRainSchedule(enabled, startH, endH)
                    activeDialog = SettingsPickerDialog.NONE
                }
            )
        }

        SettingsPickerDialog.TEMP_UNIT -> {
            SingleChoiceSettingsDialog(
                title = "Đơn vị nhiệt độ",
                options = listOf("Độ C (°C)" to TempUnit.C, "Độ F (°F)" to TempUnit.F),
                selected = units.tempUnit,
                onSelect = {
                    onSelectTempUnit(it)
                    activeDialog = SettingsPickerDialog.NONE
                },
                onDismiss = { activeDialog = SettingsPickerDialog.NONE }
            )
        }

        SettingsPickerDialog.WIND_UNIT -> {
            SingleChoiceSettingsDialog(
                title = "Đơn vị tốc độ gió",
                options = listOf(
                    "Kilomet mỗi giờ (km/h)" to WindUnit.KMH,
                    "Mét mỗi giây (m/s)" to WindUnit.MS
                ),
                selected = units.windUnit,
                onSelect = {
                    onSelectWindUnit(it)
                    activeDialog = SettingsPickerDialog.NONE
                },
                onDismiss = { activeDialog = SettingsPickerDialog.NONE }
            )
        }

        SettingsPickerDialog.PRESSURE_UNIT -> {
            SingleChoiceSettingsDialog(
                title = "Đơn vị áp suất không khí",
                options = listOf(
                    "Hectopascal (hPa)" to PressureUnit.HPA,
                    "Milimet thủy ngân (mmHg)" to PressureUnit.MMHG
                ),
                selected = units.pressureUnit,
                onSelect = {
                    onSelectPressureUnit(it)
                    activeDialog = SettingsPickerDialog.NONE
                },
                onDismiss = { activeDialog = SettingsPickerDialog.NONE }
            )
        }

        SettingsPickerDialog.OTA_CHANNEL -> {
            OtaChannelConfigDialog(
                initialSettings = uiState.appUpdateSettings,
                onDismiss = { activeDialog = SettingsPickerDialog.NONE },
                onSave = { channel, repo, url ->
                    onSaveOtaChannelConfig(channel, repo, url)
                    activeDialog = SettingsPickerDialog.NONE
                }
            )
        }

        SettingsPickerDialog.NONE -> Unit
    }
}

@Composable
fun RealtimeNotificationScreen(
    uiState: WeatherUiState,
    onBack: () -> Unit,
    onToggleRealtimeNotification: (Boolean) -> Unit,
    onSelectFollowedCity: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val alerts = uiState.alertSettings
    var showCityPicker by remember { mutableStateOf(false) }

    val followedCityLabel = if (alerts.realtimeFollowedCityId == WeatherAlertSettings.FOLLOW_CURRENT_CITY) {
        "Thành phố hiện tại"
    } else {
        uiState.savedLocations.firstOrNull { it.id == alerts.realtimeFollowedCityId }?.name
            ?: "Thành phố hiện tại"
    }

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
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "top_bar") {
                SettingsTopBar(
                    title = "Thông báo thời tiết theo thời gian thực",
                    onBack = onBack
                )
            }

            item(key = "realtime_toggle_card") {
                GlassWeatherCard(contentPadding = 0.dp) {
                    SettingsSwitchRow(
                        title = "Thông báo thời tiết theo thời gian thực",
                        subtitle = "Hiển thị thông báo liên tục với cập nhật thời tiết theo thời gian thực.",
                        checked = alerts.realtimeNotificationEnabled,
                        testTag = "toggle_realtime_weather_notification",
                        onCheckedChange = onToggleRealtimeNotification
                    )
                }
            }

            item(key = "followed_city_card") {
                GlassWeatherCard(contentPadding = 0.dp) {
                    SettingsSelectorRow(
                        title = "Thành phố đã theo dõi",
                        valueText = followedCityLabel,
                        testTag = "realtime_followed_city_selector",
                        onClick = { showCityPicker = true }
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        val options = buildList {
            add("Thành phố hiện tại" to WeatherAlertSettings.FOLLOW_CURRENT_CITY)
            uiState.savedLocations.forEach { city ->
                add(city.name to city.id)
            }
        }
        SingleChoiceSettingsDialog(
            title = "Thành phố đã theo dõi",
            options = options,
            selected = alerts.realtimeFollowedCityId,
            onSelect = { cityId ->
                onSelectFollowedCity(cityId)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun SettingsTopBar(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpatialGlassIconOrb(
            onClick = onBack,
            visualSize = 42.dp,
            modifier = Modifier.testTag("settings_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = TextPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AutoFitSingleLineText(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            minFontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.09f),
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SkyCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    trailingValue: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AutoFitSingleLineText(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            minFontSize = 12.sp,
            modifier = Modifier.weight(1.3f)
        )
        if (trailingValue.isNotBlank()) {
            Spacer(modifier = Modifier.width(10.dp))
            AutoFitSingleLineText(
                text = trailingValue,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                minFontSize = 11.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.8f, fill = false)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsSelectorRow(
    title: String,
    valueText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AutoFitSingleLineText(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            minFontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        AutoFitSingleLineText(
            text = valueText,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            minFontSize = 11.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.15f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.UnfoldMore,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RainAlertScheduleDialog(
    initialEnabled: Boolean,
    initialStartHour: Int,
    initialEndHour: Int,
    onDismiss: () -> Unit,
    onSave: (Boolean, Int, Int) -> Unit
) {
    var enabled by remember { mutableStateOf(initialEnabled) }
    var startHour by remember { mutableIntStateOf(initialStartHour) }
    var endHour by remember { mutableIntStateOf(initialEndHour) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpatialGlassDialogSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Cảnh báo mưa",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bật cảnh báo mưa",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SkyCyan
                        )
                    )
                }

                if (enabled) {
                    HourStepperRow(
                        label = "Giờ bắt đầu",
                        hour = startHour,
                        onDecrease = { startHour = (startHour + 23) % 24 },
                        onIncrease = { startHour = (startHour + 1) % 24 }
                    )
                    HourStepperRow(
                        label = "Giờ kết thúc",
                        hour = endHour,
                        onDecrease = { endHour = (endHour + 23) % 24 },
                        onIncrease = { endHour = (endHour + 1) % 24 }
                    )
                    Text(
                        text = "Cảnh báo mưa sẽ hoạt động trong khung giờ ${startHour}:00 – ${endHour}:00.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(enabled, startHour, endHour) }) {
                Text("Lưu", color = SkyCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun HourStepperRow(
    label: String,
    hour: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .spatialGlassRecessedWell(cornerRadius = 16.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrease, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "Giảm giờ", tint = TextPrimary)
            }
            Text(
                text = "${hour}:00",
                style = MaterialTheme.typography.titleMedium,
                color = SolarAmber
            )
            IconButton(onClick = onIncrease, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Tăng giờ", tint = TextPrimary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UpdateIntervalPickerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var minutes by remember {
        mutableIntStateOf(
            initialMinutes.coerceIn(
                WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES,
                WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
            )
        )
    }
    val presets = listOf(5, 10, 15, 30, 60, 120)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpatialGlassDialogSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Tần suất cập nhật tự động",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Chọn thời gian tự động làm mới vị trí GPS và dự báo thời tiết cho ứng dụng & widget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = minutes == preset
                        FilterChip(
                            selected = selected,
                            onClick = { minutes = preset },
                            modifier = Modifier.testTag("interval_preset_${preset}m"),
                            label = {
                                Text(
                                    text = "$preset phút",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkyCyan,
                                selectedLabelColor = SkyMidnight,
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color.White.copy(alpha = 0.16f),
                                selectedBorderColor = SkyCyan
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .spatialGlassRecessedWell(cornerRadius = 16.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tùy chỉnh (phút)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                minutes = (minutes - 5).coerceAtLeast(
                                    WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("interval_decrease_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Giảm phút",
                                tint = TextPrimary
                            )
                        }
                        Text(
                            text = "${minutes}p",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SolarAmber
                        )
                        IconButton(
                            onClick = {
                                minutes = (minutes + 5).coerceAtMost(
                                    WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("interval_increase_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Tăng phút",
                                tint = TextPrimary
                            )
                        }
                    }
                }

                Text(
                    text = "Ứng dụng và widget sẽ tự động đồng bộ mỗi $minutes phút/lần (từ 5 đến 240 phút).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(minutes) },
                modifier = Modifier.testTag("interval_save_btn")
            ) {
                Text("Lưu", color = SkyCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun <T> SingleChoiceSettingsDialog(
    title: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpatialGlassDialogSurface,
        titleContentColor = TextPrimary,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { (label, value) ->
                    val isSelected = value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .spatialGlassRecessedWell(
                                cornerRadius = 14.dp,
                                accentGlow = SkyCyan,
                                selected = isSelected
                            )
                            .clickable { onSelect(value) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = SkyCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = TextSecondary)
            }
        }
    )
}
