package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.SolarThemeResolver
import com.example.ui.WeatherViewModel
import com.example.ui.components.AtmosphericWeatherBackdrop
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.WebReleaseDetailDialog
import com.example.ui.components.spatialGlassSurface
import com.example.ui.screens.LocationsScreen
import com.example.ui.screens.RealtimeNotificationScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherDashboardScreen
import com.example.ui.screens.WidgetAndSettingsScreen
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyMidnight
import com.example.ui.theme.SpatialGlassDockSurface
import com.example.ui.theme.SpatialGlassShadow
import com.example.ui.theme.SpatialGlassSpecBottom
import com.example.ui.theme.SpatialGlassSpecTop
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.ThoiTietVNTheme
import com.example.ui.theme.WeatherPalette
import com.example.update.RemoteReleaseInfo
import com.example.widget.DynamicAppIconManager
import com.example.widget.WidgetWeatherBackdropRenderer
import java.util.Calendar

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    WEATHER(R.string.nav_weather, Icons.Rounded.WbSunny, Icons.Outlined.WbSunny, "nav_weather_tab"),
    LOCATIONS(R.string.nav_locations, Icons.Rounded.LocationOn, Icons.Outlined.LocationOn, "nav_locations_tab"),
    WIDGET(R.string.nav_widget, Icons.Rounded.Widgets, Icons.Outlined.Widgets, "nav_widget_tab")
}

private enum class SettingsRoute {
    NONE,
    MAIN,
    REALTIME_NOTIFICATION
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            ThoiTietVNTheme {
                ThoiTietVNApp()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        DynamicAppIconManager.applyPendingOnAppBackground(applicationContext)
    }
}

@Composable
fun ThoiTietVNApp(
    viewModel: WeatherViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.WEATHER) }
    var settingsRoute by rememberSaveable { mutableStateOf(SettingsRoute.NONE) }
    var releaseDialogInfo by remember { mutableStateOf<RemoteReleaseInfo?>(null) }

    val playUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { _ ->
        // InstallStateUpdatedListener handles download progress and completion automatically
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
                viewModel.resumeStalledPlayUpdateIfNeeded(playUpdateLauncher)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    val requestAccurateGps: () -> Unit = {
        if (uiState.hasLocationPermission) {
            viewModel.locateWithAccurateGps(silentFallback = false)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val requestNotificationPermissionIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Handle back button gracefully from secondary tabs back to Weather dashboard
    BackHandler(enabled = settingsRoute == SettingsRoute.NONE && currentTab != AppTab.WEATHER) {
        currentTab = AppTab.WEATHER
    }

    val currentCode = uiState.report?.current?.weatherCode ?: 1
    val isDay = uiState.report?.current?.isDay ?: true
    val targetSkyColors = WeatherPalette.skyGradient(currentCode, isDay)
    val animatedSkyTop by animateColorAsState(
        targetValue = targetSkyColors.getOrElse(0) { Color(0xFF1F6FEB) },
        animationSpec = tween(durationMillis = 700),
        label = "sky_top"
    )
    val animatedSkyMid by animateColorAsState(
        targetValue = targetSkyColors.getOrElse(1) { Color(0xFF388BFD) },
        animationSpec = tween(durationMillis = 700),
        label = "sky_mid"
    )
    val animatedSkyBot by animateColorAsState(
        targetValue = targetSkyColors.getOrElse(2) { Color(0xFF6CB6FF) },
        animationSpec = tween(durationMillis = 700),
        label = "sky_bot"
    )
    val skyColors = listOf(animatedSkyTop, animatedSkyMid, animatedSkyBot)
    val nowMinutes = remember(uiState.report?.updatedAtMillis) {
        val cal = Calendar.getInstance()
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }
    val sunriseMinutes = SolarThemeResolver.parseMinutesOfDay(
        uiState.report?.solar?.sunriseTimeLabel,
        SolarThemeResolver.DEFAULT_SUNRISE_MINUTES
    )
    val sunsetMinutes = SolarThemeResolver.parseMinutesOfDay(
        uiState.report?.solar?.sunsetTimeLabel,
        SolarThemeResolver.DEFAULT_SUNSET_MINUTES
    )
    val solarTheme = SolarThemeResolver.resolveRealtimeTheme(nowMinutes, sunriseMinutes, sunsetMinutes)
    val backdropEffect = WidgetWeatherBackdropRenderer.resolveEffect(currentCode, isDay)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(skyColors))
    ) {
        AnimatedVisibility(
            visible = settingsRoute == SettingsRoute.NONE && currentTab == AppTab.WEATHER,
            enter = fadeIn(tween(durationMillis = 350)),
            exit = fadeOut(tween(durationMillis = 250))
        ) {
            AtmosphericWeatherBackdrop(
                effect = backdropEffect,
                solarTheme = solarTheme,
                isFullScreen = true,
                modifier = Modifier.fillMaxSize()
            )
        }

        when (settingsRoute) {
            SettingsRoute.MAIN -> {
                SettingsScreen(
                    uiState = uiState,
                    onBack = { settingsRoute = SettingsRoute.NONE },
                    onOpenRealtimeSettings = { settingsRoute = SettingsRoute.REALTIME_NOTIFICATION },
                    onToggleAutoLocateOnMove = { enabled ->
                        if (enabled && !uiState.hasLocationPermission) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                        viewModel.setAutoLocateOnMove(enabled)
                    },
                    onUpdateIntervalMinutes = { minutes ->
                        viewModel.setUpdateIntervalMinutes(minutes)
                    },
                    onUpdateRainSchedule = { enabled, startH, endH ->
                        viewModel.setRainAlertSchedule(enabled, startH, endH)
                    },
                    onUpdateAlertSettings = { viewModel.updateAlertSettings(it) },
                    onRequestNotificationPermissionIfNeeded = requestNotificationPermissionIfNeeded,
                    onSelectTempUnit = { viewModel.updateTempUnit(it) },
                    onSelectWindUnit = { viewModel.updateWindUnit(it) },
                    onSelectPressureUnit = { viewModel.updatePressureUnit(it) },
                    onToggleAutoAppUpdate = { viewModel.setAutoCheckUpdatesOnLaunch(it) },
                    onSaveOtaChannelConfig = { channel, repo, url ->
                        viewModel.saveOtaChannelConfig(channel, repo, url)
                    },
                    onCheckAppUpdateNow = { viewModel.checkForAppUpdates(userInitiated = true) },
                    onStartPlayUpdate = { viewModel.startPlayInAppUpdate(playUpdateLauncher) },
                    onCompletePlayUpdate = { viewModel.completePlayFlexibleUpdate() },
                    onShowWebReleaseDetails = { releaseDialogInfo = it },
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }

            SettingsRoute.REALTIME_NOTIFICATION -> {
                RealtimeNotificationScreen(
                    uiState = uiState,
                    onBack = { settingsRoute = SettingsRoute.MAIN },
                    onToggleRealtimeNotification = { enabled ->
                        if (enabled) requestNotificationPermissionIfNeeded()
                        viewModel.setRealtimeNotificationEnabled(enabled)
                    },
                    onSelectFollowedCity = { cityId ->
                        viewModel.setRealtimeFollowedCity(cityId)
                    },
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }

            SettingsRoute.NONE -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 680.dp

                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            NavigationRail(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(start = 10.dp, top = 8.dp, bottom = 12.dp)
                                    .spatialGlassSurface(
                                        cornerRadius = 28.dp,
                                        elevation = 16.dp,
                                        elevated = true
                                    ),
                                containerColor = Color.Transparent,
                                contentColor = TextPrimary
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag(tab.testTag),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            AutoFitSingleLineText(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) TextPrimary else TextMuted,
                                                minFontSize = 9.sp
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = SkyMidnight,
                                            selectedTextColor = TextPrimary,
                                            indicatorColor = SkyCyan,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        )
                                    )
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                ActiveTabContent(
                                    currentTab = currentTab,
                                    uiState = uiState,
                                    onRequestGps = requestAccurateGps,
                                    onSwitchTab = { currentTab = it },
                                    onOpenSettings = { settingsRoute = SettingsRoute.MAIN },
                                    onStartPlayUpdate = { viewModel.startPlayInAppUpdate(playUpdateLauncher) },
                                    onCompletePlayUpdate = { viewModel.completePlayFlexibleUpdate() },
                                    onShowWebReleaseDetails = { releaseDialogInfo = it },
                                    viewModel = viewModel
                                )
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                SpatialGlassBottomDock(
                                    currentTab = currentTab,
                                    onSelectTab = { currentTab = it }
                                )
                            }
                        ) { innerPadding ->
                            ActiveTabContent(
                                currentTab = currentTab,
                                uiState = uiState,
                                onRequestGps = requestAccurateGps,
                                onSwitchTab = { currentTab = it },
                                onOpenSettings = { settingsRoute = SettingsRoute.MAIN },
                                onStartPlayUpdate = { viewModel.startPlayInAppUpdate(playUpdateLauncher) },
                                onCompletePlayUpdate = { viewModel.completePlayFlexibleUpdate() },
                                onShowWebReleaseDetails = { releaseDialogInfo = it },
                                viewModel = viewModel,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }

        val activeRelease = releaseDialogInfo
        if (activeRelease != null) {
            WebReleaseDetailDialog(
                release = activeRelease,
                onOpenDownloadPage = {
                    viewModel.openVerifiedWebReleaseUrl(activeRelease.releasePageUrl)
                    releaseDialogInfo = null
                },
                onSkipVersion = {
                    viewModel.skipRemoteVersion(activeRelease.versionName)
                    releaseDialogInfo = null
                },
                onDismiss = { releaseDialogInfo = null }
            )
        }
    }
}

@Composable
private fun ActiveTabContent(
    currentTab: AppTab,
    uiState: com.example.ui.WeatherUiState,
    onRequestGps: () -> Unit,
    onSwitchTab: (AppTab) -> Unit,
    onOpenSettings: () -> Unit,
    onStartPlayUpdate: () -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onShowWebReleaseDetails: (RemoteReleaseInfo) -> Unit,
    viewModel: WeatherViewModel,
    modifier: Modifier = Modifier
) {
    when (currentTab) {
        AppTab.WEATHER -> WeatherDashboardScreen(
            uiState = uiState,
            onRequestGps = onRequestGps,
            onRefresh = { viewModel.refreshWeather() },
            onOpenLocations = { onSwitchTab(AppTab.LOCATIONS) },
            onOpenSettings = onOpenSettings,
            onDismissMessage = { viewModel.clearStatusMessages() },
            onStartPlayUpdate = onStartPlayUpdate,
            onCompletePlayUpdate = onCompletePlayUpdate,
            onShowWebReleaseDetails = onShowWebReleaseDetails,
            onDismissUpdateBanner = { viewModel.dismissUpdateBanner() },
            modifier = modifier
        )

        AppTab.LOCATIONS -> LocationsScreen(
            uiState = uiState,
            onRequestGps = {
                onRequestGps()
                onSwitchTab(AppTab.WEATHER)
            },
            onSelectLocation = { loc ->
                viewModel.selectLocation(loc)
                onSwitchTab(AppTab.WEATHER)
            },
            onSaveLocation = { viewModel.addSavedLocation(it) },
            onRemoveLocation = { viewModel.removeSavedLocation(it) },
            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
            onRegionSelect = { viewModel.selectRegion(it) },
            modifier = modifier
        )

        AppTab.WIDGET -> WidgetAndSettingsScreen(
            uiState = uiState,
            onSyncWidget = { viewModel.syncWidgetsNow() },
            onUpdateWidgetConfig = { viewModel.updateWidgetConfig(it) },
            onToggleWidgetMetric = { viewModel.toggleWidgetMetric(it) },
            onResetWidgetConfig = { viewModel.resetWidgetConfig() },
            modifier = modifier
        )
    }
}

@Composable
private fun SpatialGlassBottomDock(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val dockShape = RoundedCornerShape(30.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = SpatialGlassShadow,
                    spotColor = SkyCyan.copy(alpha = 0.25f)
                )
                .clip(dockShape)
                .drawBehind {
                    val corner = CornerRadius(30.dp.toPx(), 30.dp.toPx())
                    // Deep translucent refractive glass base
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC0D2340),
                                SpatialGlassDockSurface,
                                Color(0xDD071426)
                            )
                        ),
                        cornerRadius = corner
                    )
                    // Upper volumetric frost sheen
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color.White.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.55f
                        ),
                        cornerRadius = corner
                    )
                }
                .drawWithContent {
                    drawContent()
                    val strokePx = 1.2.dp.toPx()
                    val corner = CornerRadius(30.dp.toPx() - strokePx / 2f, 30.dp.toPx() - strokePx / 2f)
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                SpatialGlassSpecTop,
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.10f),
                                SpatialGlassSpecBottom
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = corner,
                        style = Stroke(width = strokePx)
                    )
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val itemShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(itemShape)
                        .then(
                            if (selected) {
                                Modifier
                                    .drawBehind {
                                        val r = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    SkyCyan.copy(alpha = 0.42f),
                                                    SkyCyan.copy(alpha = 0.18f)
                                                )
                                            ),
                                            cornerRadius = r
                                        )
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.34f),
                                                    Color.Transparent
                                                ),
                                                startY = 0f,
                                                endY = size.height * 0.48f
                                            ),
                                            cornerRadius = r
                                        )
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        val strokePx = 1.dp.toPx()
                                        drawRoundRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.72f),
                                                    SkyCyan.copy(alpha = 0.70f),
                                                    SkyCyan.copy(alpha = 0.25f)
                                                ),
                                                start = Offset(0f, 0f),
                                                end = Offset(size.width, size.height)
                                            ),
                                            topLeft = Offset(strokePx / 2f, strokePx / 2f),
                                            size = Size(size.width - strokePx, size.height - strokePx),
                                            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                                            style = Stroke(width = strokePx)
                                        )
                                    }
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(tab.labelRes),
                        tint = if (selected) TextPrimary else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AutoFitSingleLineText(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) TextPrimary else TextMuted,
                        minFontSize = 9.sp
                    )
                }
            }
        }
    }
}

