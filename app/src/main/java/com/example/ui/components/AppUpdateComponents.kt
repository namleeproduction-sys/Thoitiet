package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.theme.CoralHeat
import com.example.ui.theme.MintDew
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpatialGlassDialogSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.update.AppUpdateChannel
import com.example.update.AppUpdateSettings
import com.example.update.AppUpdateUiState
import com.example.update.RemoteReleaseInfo
import com.example.update.UpdateUrlValidator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardUpdateBanner(
    updateState: AppUpdateUiState,
    dismissed: Boolean,
    onStartPlayUpdate: () -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onShowWebReleaseDetails: (RemoteReleaseInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = !dismissed && (
        updateState is AppUpdateUiState.PlayUpdateAvailable ||
            updateState is AppUpdateUiState.PlayDownloading ||
            updateState is AppUpdateUiState.PlayDownloadedReadyToInstall ||
            updateState is AppUpdateUiState.WebReleaseAvailable
        )
    val bannerAccent = if (updateState is AppUpdateUiState.PlayDownloadedReadyToInstall) MintDew else SkyCyan

    AnimatedVisibility(visible = visible, modifier = modifier) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .spatialGlassSurface(
                    cornerRadius = 22.dp,
                    highlightAccent = bannerAccent,
                    elevation = 14.dp,
                    elevated = true
                )
                .testTag("dashboard_update_banner")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpatialGlassIconBadge(
                        icon = when (updateState) {
                            is AppUpdateUiState.PlayDownloadedReadyToInstall -> Icons.Rounded.RestartAlt
                            is AppUpdateUiState.PlayDownloading -> Icons.Rounded.CloudDownload
                            else -> Icons.Rounded.SystemUpdate
                        },
                        tint = bannerAccent,
                        badgeSize = 32.dp,
                        iconSize = 18.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (updateState) {
                                is AppUpdateUiState.PlayUpdateAvailable ->
                                    "Có bản cập nhật mới (Build ${updateState.availableVersionCode})"
                                is AppUpdateUiState.PlayDownloading ->
                                    "Đang tải bản cập nhật không dây (${(updateState.progressFraction * 100).toInt()}%)"
                                is AppUpdateUiState.PlayDownloadedReadyToInstall ->
                                    "Đã tải xong bản cập nhật mới"
                                is AppUpdateUiState.WebReleaseAvailable ->
                                    "Có phiên bản mới ${updateState.release.versionName}"
                                else -> ""
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = when (updateState) {
                                is AppUpdateUiState.PlayUpdateAvailable ->
                                    "Tải và cài trực tiếp qua Google Play, không cần máy tính."
                                is AppUpdateUiState.PlayDownloading ->
                                    "Bạn vẫn có thể xem thời tiết bình thường trong lúc tải."
                                is AppUpdateUiState.PlayDownloadedReadyToInstall ->
                                    "Chạm để khởi động lại và hoàn tất cài đặt."
                                is AppUpdateUiState.WebReleaseAvailable ->
                                    "Phát hành qua ${updateState.release.sourceLabel}"
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (updateState !is AppUpdateUiState.PlayDownloading) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dismiss_update_banner_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Ẩn thông báo cập nhật",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                when (updateState) {
                    is AppUpdateUiState.PlayDownloading -> {
                        LinearProgressIndicator(
                            progress = { updateState.progressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = SkyCyan,
                            trackColor = Color.White.copy(alpha = 0.16f)
                        )
                    }
                    is AppUpdateUiState.PlayUpdateAvailable -> {
                        Button(
                            onClick = onStartPlayUpdate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("banner_start_play_update_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SkyCyan,
                                contentColor = SkyMidnight
                            )
                        ) {
                            Text("Cập nhật ngay", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    is AppUpdateUiState.PlayDownloadedReadyToInstall -> {
                        Button(
                            onClick = onCompletePlayUpdate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("banner_complete_play_update_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintDew,
                                contentColor = SkyMidnight
                            )
                        ) {
                            Text("Khởi động lại & cài đặt", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    is AppUpdateUiState.WebReleaseAvailable -> {
                        Button(
                            onClick = { onShowWebReleaseDetails(updateState.release) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("banner_open_web_release_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SkyCyan,
                                contentColor = SkyMidnight
                            )
                        ) {
                            Text("Xem & cập nhật không dây", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
fun SettingsWirelessUpdateSection(
    settings: AppUpdateSettings,
    updateState: AppUpdateUiState,
    onToggleAutoCheck: (Boolean) -> Unit,
    onOpenChannelConfig: () -> Unit,
    onCheckNow: () -> Unit,
    onStartPlayUpdate: () -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onOpenWebRelease: (RemoteReleaseInfo) -> Unit
) {
    val lastCheckedLabel = remember(settings.lastCheckedAtMillis) {
        if (settings.lastCheckedAtMillis <= 0L) {
            "Chưa kiểm tra"
        } else {
            val fmt = SimpleDateFormat("HH:mm · dd/MM", Locale.getDefault())
            fmt.format(Date(settings.lastCheckedAtMillis))
        }
    }

    val channelSummary = when (settings.channel) {
        AppUpdateChannel.AUTO -> when {
            settings.githubRepo.isNotBlank() -> "Tự động · GitHub"
            settings.customManifestUrl.isNotBlank() -> "Tự động · HTTPS"
            else -> "Tự động (Google Play)"
        }
        AppUpdateChannel.GOOGLE_PLAY -> "Google Play"
        AppUpdateChannel.GITHUB_RELEASES ->
            if (settings.githubRepo.isNotBlank()) settings.githubRepo else "Chưa gắn kho GitHub"
        AppUpdateChannel.CUSTOM_MANIFEST ->
            if (settings.customManifestUrl.isNotBlank()) "Đã cấu hình HTTPS" else "Chưa nhập liên kết"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Cập nhật ứng dụng không dây (OTA)",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        GlassWeatherCard(contentPadding = 0.dp) {
            // Current version + wireless update summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = SkyCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Kiểm tra gần nhất: $lastCheckedLabel · Không cần kết nối máy tính",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.09f),
                modifier = Modifier.padding(horizontal = 18.dp)
            )

            // Auto-check on launch toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleAutoCheck(!settings.autoCheckOnLaunch) }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tự động kiểm tra bản mới",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tự động dò bản cập nhật khi mở ứng dụng qua Google Play hoặc kênh OTA GitHub/HTTPS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Switch(
                    checked = settings.autoCheckOnLaunch,
                    onCheckedChange = onToggleAutoCheck,
                    modifier = Modifier.testTag("toggle_auto_app_update"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SkyCyan,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.16f)
                    )
                )
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.09f),
                modifier = Modifier.padding(horizontal = 18.dp)
            )

            // Channel & Source Configuration Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenChannelConfig() }
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("settings_ota_channel_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoFitSingleLineText(
                    text = "Kênh cập nhật không dây",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    minFontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                AutoFitSingleLineText(
                    text = channelSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SkyCyan,
                    minFontSize = 11.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.UnfoldMore,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.09f),
                modifier = Modifier.padding(horizontal = 18.dp)
            )

            // Live status feedback + Check/Update buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UpdateStatusInlineBox(updateState = updateState)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isChecking = updateState is AppUpdateUiState.Checking
                    OutlinedButton(
                        onClick = onCheckNow,
                        enabled = !isChecking && updateState !is AppUpdateUiState.PlayDownloading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_check_app_update"),
                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                color = SkyCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang kiểm tra...", fontSize = 13.sp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = SkyCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kiểm tra ngay", fontSize = 13.sp)
                        }
                    }

                    when (updateState) {
                        is AppUpdateUiState.PlayUpdateAvailable -> {
                            Button(
                                onClick = onStartPlayUpdate,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_install_play_update"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkyCyan,
                                    contentColor = SkyMidnight
                                )
                            ) {
                                Text("Tải ngay", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        is AppUpdateUiState.PlayDownloadedReadyToInstall -> {
                            Button(
                                onClick = onCompletePlayUpdate,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_restart_play_update"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintDew,
                                    contentColor = SkyMidnight
                                )
                            ) {
                                Text("Khởi động lại", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        is AppUpdateUiState.WebReleaseAvailable -> {
                            Button(
                                onClick = { onOpenWebRelease(updateState.release) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_open_release_update"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkyCyan,
                                    contentColor = SkyMidnight
                                )
                            ) {
                                Text("Cập nhật v${updateState.release.versionName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        is AppUpdateUiState.NeedsChannelSetup -> {
                            Button(
                                onClick = onOpenChannelConfig,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_setup_ota_channel"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SolarAmber,
                                    contentColor = SkyMidnight
                                )
                            ) {
                                Text("Thiết lập kênh", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusInlineBox(updateState: AppUpdateUiState) {
    when (updateState) {
        is AppUpdateUiState.Idle -> Unit
        is AppUpdateUiState.Checking -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Đang kết nối kiểm tra phiên bản mới nhất...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        is AppUpdateUiState.UpToDate -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintDew, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MintDew
                )
            }
        }
        is AppUpdateUiState.PlayUpdateAvailable -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Đã tìm thấy bản Build ${updateState.availableVersionCode} trên Google Play. Chạm \"Tải ngay\" để cập nhật không dây.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
        is AppUpdateUiState.PlayDownloading -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Đang tải bản cập nhật Google Play (${(updateState.progressFraction * 100).toInt()}%)...",
                    style = MaterialTheme.typography.bodySmall,
                    color = SkyCyan
                )
                LinearProgressIndicator(
                    progress = { updateState.progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = SkyCyan,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }
        }
        is AppUpdateUiState.PlayDownloadedReadyToInstall -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = MintDew, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Bản cập nhật đã tải xong! Nhấn \"Khởi động lại\" để hoàn tất cài đặt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MintDew
                )
            }
        }
        is AppUpdateUiState.WebReleaseAvailable -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Có phiên bản mới ${updateState.release.versionName} trên ${updateState.release.sourceLabel}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
        is AppUpdateUiState.NeedsChannelSetup -> {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarAmber
                )
            }
        }
        is AppUpdateUiState.Error -> {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CoralHeat, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralHeat
                )
            }
        }
    }
}

@Composable
fun OtaChannelConfigDialog(
    initialSettings: AppUpdateSettings,
    onDismiss: () -> Unit,
    onSave: (AppUpdateChannel, String, String) -> Unit
) {
    var selectedChannel by remember { mutableStateOf(initialSettings.channel) }
    var githubRepo by remember { mutableStateOf(initialSettings.githubRepo) }
    var customUrl by remember { mutableStateOf(initialSettings.customManifestUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpatialGlassDialogSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Cấu hình cập nhật không dây",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Chọn cách nhận bản cập nhật mới trực tiếp trên điện thoại mà không cần cắm cáp vào máy tính:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                AppUpdateChannel.entries.forEach { channel ->
                    val isSelected = selectedChannel == channel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .spatialGlassRecessedWell(
                                cornerRadius = 15.dp,
                                accentGlow = SkyCyan,
                                selected = isSelected
                            )
                            .clickable {
                                selectedChannel = channel
                                validationError = null
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("ota_channel_option_${channel.name.lowercase()}")
                    ) {
                        Text(
                            text = channel.labelVi,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) SkyCyan else TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = channel.descriptionVi,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                if (selectedChannel == AppUpdateChannel.AUTO || selectedChannel == AppUpdateChannel.GITHUB_RELEASES) {
                    OutlinedTextField(
                        value = githubRepo,
                        onValueChange = {
                            githubRepo = it
                            validationError = null
                        },
                        label = { Text("Kho GitHub Releases (owner/repo)") },
                        placeholder = { Text("vd: username/thoi-tiet-android") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ota_github_repo_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = SkyCyan,
                            unfocusedLabelColor = TextSecondary
                        )
                    )
                }

                if (selectedChannel == AppUpdateChannel.AUTO || selectedChannel == AppUpdateChannel.CUSTOM_MANIFEST) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = {
                            customUrl = it
                            validationError = null
                        },
                        label = { Text("Liên kết JSON phiên bản (HTTPS)") },
                        placeholder = { Text("https://domain.com/update.json") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ota_custom_url_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = SkyCyan,
                            unfocusedLabelColor = TextSecondary
                        )
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralHeat
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.06f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Tự động phát hành mỗi khi sửa/cập nhật:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SolarAmber
                        )
                        Text(
                            text = "• GitHub Releases tự động: Mỗi lần đẩy bản sửa hoặc tính năng mới lên GitHub, GitHub Actions sẽ tự tăng số phiên bản, build file APK cùng chữ ký và phát hành Release mới. Điện thoại tự kiểm tra khi mở app/chạy nền và thông báo tải 1 chạm.\n• Google Play: Tự tải và cài ngay trong ứng dụng nếu phát hành qua Play Internal Testing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("ota_config_save_btn"),
                onClick = {
                    val normalizedRepo = if (githubRepo.isBlank()) {
                        ""
                    } else {
                        UpdateUrlValidator.normalizeGitHubRepo(githubRepo) ?: run {
                            validationError = "Kho GitHub phải theo dạng owner/repo (không chứa ký tự đặc biệt)."
                            return@TextButton
                        }
                    }
                    val validatedUrl = if (customUrl.isBlank()) {
                        ""
                    } else {
                        UpdateUrlValidator.validatePublicHttpsUrl(customUrl) ?: run {
                            validationError = "Liên kết phải dùng giao thức https:// và tên miền công khai hợp lệ."
                            return@TextButton
                        }
                    }

                    if (selectedChannel == AppUpdateChannel.GITHUB_RELEASES && normalizedRepo.isBlank()) {
                        validationError = "Vui lòng nhập tên kho GitHub (vd: owner/repo)."
                        return@TextButton
                    }
                    if (selectedChannel == AppUpdateChannel.CUSTOM_MANIFEST && validatedUrl.isBlank()) {
                        validationError = "Vui lòng nhập đường dẫn JSON HTTPS hợp lệ."
                        return@TextButton
                    }

                    onSave(selectedChannel, normalizedRepo, validatedUrl)
                }
            ) {
                Text("Lưu & kiểm tra", color = SkyCyan, fontWeight = FontWeight.Bold)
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
fun WebReleaseDetailDialog(
    release: RemoteReleaseInfo,
    onOpenDownloadPage: () -> Unit,
    onSkipVersion: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpatialGlassDialogSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpatialGlassIconBadge(
                    icon = Icons.Rounded.SystemUpdate,
                    tint = SkyCyan,
                    badgeSize = 32.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = release.releaseTitle,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = buildString {
                        append("Phiên bản mới: v${release.versionName}")
                        if (release.versionCode != null) append(" (Build ${release.versionCode})")
                        if (release.publishedAtLabel.isNotBlank()) append(" · ${release.publishedAtLabel}")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MintDew
                )
                Text(
                    text = "Nguồn xác thực HTTPS: ${release.sourceLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.06f)
                ) {
                    Text(
                        text = release.changelog,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Text(
                    text = "Ứng dụng sẽ tải trực tiếp gói cài đặt APK qua liên kết HTTPS xác thực từ GitHub/máy chủ để bạn cập nhật đè ngay trên điện thoại mà không mất dữ liệu hay cần máy tính.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenDownloadPage,
                modifier = Modifier.testTag("dialog_open_release_link_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = SkyMidnight)
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tải & cập nhật ngay", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onSkipVersion) {
                    Text("Bỏ qua bản này", color = TextMuted)
                }
                TextButton(onClick = onDismiss) {
                    Text("Để sau", color = TextSecondary)
                }
            }
        }
    )
}
