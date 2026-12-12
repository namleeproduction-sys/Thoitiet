package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.example.data.LocationFetchResult
import com.example.data.VietnamCitiesCatalog
import com.example.data.WeatherRepository
import com.example.model.FullWeatherReport
import com.example.model.PressureUnit
import com.example.model.TempUnit
import com.example.model.VietnamLocation
import com.example.model.VietnamRegion
import com.example.model.WeatherAlertSettings
import com.example.model.WeatherUnits
import com.example.model.WidgetDisplayConfig
import com.example.model.WidgetMetricType
import com.example.model.WindUnit
import com.example.notifications.WeatherNotificationManager
import com.example.update.AppUpdateChannel
import com.example.update.AppUpdateSettings
import com.example.update.AppUpdateUiState
import com.example.update.PlayCheckOutcome
import com.example.update.PlayInAppUpdateController
import com.example.update.RemoteCheckResult
import com.example.update.RemoteReleaseChecker
import com.example.widget.DynamicAppIconManager
import com.example.widget.WeatherAppWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class WeatherUiState(
    val report: FullWeatherReport? = null,
    val activeLocation: VietnamLocation = VietnamCitiesCatalog.defaultLocation,
    val savedLocations: List<VietnamLocation> = VietnamCitiesCatalog.defaultSavedCities,
    val cityPreviews: Map<String, Pair<Double, Int>> = emptyMap(),
    val units: WeatherUnits = WeatherUnits(),
    val widgetConfig: WidgetDisplayConfig = WidgetDisplayConfig(),
    val alertSettings: WeatherAlertSettings = WeatherAlertSettings(),
    val appUpdateSettings: AppUpdateSettings = AppUpdateSettings(),
    val appUpdateState: AppUpdateUiState = AppUpdateUiState.Idle,
    val updateBannerDismissed: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLocatingGps: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val gpsMessage: String? = null,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val searchResults: List<VietnamLocation> = emptyList(),
    val isSearching: Boolean = false,
    val selectedRegion: VietnamRegion = VietnamRegion.ALL
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository(application.applicationContext)
    private val notificationManager = WeatherNotificationManager(application.applicationContext)
    private val playUpdateController = PlayInAppUpdateController(
        context = application.applicationContext,
        onDownloadProgress = { progress ->
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateUiState.PlayDownloading(progress),
                    updateBannerDismissed = false
                )
            }
        },
        onDownloadedReady = {
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateUiState.PlayDownloadedReadyToInstall,
                    updateBannerDismissed = false
                )
            }
        },
        onInstallFailed = { message ->
            _uiState.update {
                it.copy(appUpdateState = AppUpdateUiState.Error(message))
            }
        }
    )

    private val _uiState = MutableStateFlow(
        WeatherUiState(
            hasLocationPermission = repository.locationTracker.hasLocationPermission(),
            hasNotificationPermission = notificationManager.hasNotificationPermission()
        )
    )
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var autoMoveJob: Job? = null
    private var periodicSyncJob: Job? = null
    private var updateCheckJob: Job? = null
    private var activePeriodicIntervalMinutes: Int = -1
    private var hasAutoCheckedUpdates: Boolean = false

    init {
        observePreferences()
        bootstrapInitialWeather()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            repository.preferencesStore.savedLocationsFlow.collect { saved ->
                _uiState.update { it.copy(savedLocations = saved) }
                refreshSavedCityPreviews(saved)
            }
        }
        viewModelScope.launch {
            repository.preferencesStore.unitsFlow.collect { units ->
                _uiState.update { it.copy(units = units) }
                syncRealtimeNotificationIfEnabled()
            }
        }
        viewModelScope.launch {
            repository.preferencesStore.widgetConfigFlow.collect { cfg ->
                _uiState.update { it.copy(widgetConfig = cfg) }
            }
        }
        viewModelScope.launch {
            repository.preferencesStore.alertSettingsFlow.collect { alerts ->
                _uiState.update { it.copy(alertSettings = alerts) }
                updateAutoMoveLocationObserver(alerts.autoLocateOnMove, alerts.updateIntervalMinutes)
                schedulePeriodicSyncLoop(alerts.updateIntervalMinutes)
                syncRealtimeNotificationIfEnabled()
            }
        }
        viewModelScope.launch {
            repository.preferencesStore.appUpdateSettingsFlow.collect { updateCfg ->
                _uiState.update { it.copy(appUpdateSettings = updateCfg) }
                if (!hasAutoCheckedUpdates) {
                    hasAutoCheckedUpdates = true
                    if (updateCfg.autoCheckOnLaunch) {
                        checkForAppUpdates(userInitiated = false)
                    }
                }
            }
        }
    }

    private fun bootstrapInitialWeather() {
        viewModelScope.launch {
            val cached = repository.preferencesStore.getCachedReport()
            val savedActive = repository.preferencesStore.getActiveLocation()
            if (cached != null) {
                _uiState.update {
                    it.copy(
                        report = cached,
                        activeLocation = cached.location,
                        isLoading = false
                    )
                }
                DynamicAppIconManager.stageForWeather(
                    context = getApplication(),
                    weatherCode = cached.current.weatherCode,
                    isDay = cached.current.isDay,
                    sunriseTime = cached.solar.sunriseTimeLabel,
                    sunsetTime = cached.solar.sunsetTimeLabel
                )
            } else {
                _uiState.update { it.copy(activeLocation = savedActive) }
            }

            if (repository.locationTracker.hasLocationPermission()) {
                locateWithAccurateGps(silentFallback = true, fallbackLocation = savedActive)
            } else {
                loadWeatherFor(savedActive, showFullLoader = cached == null)
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
        if (granted) {
            val alerts = _uiState.value.alertSettings
            updateAutoMoveLocationObserver(alerts.autoLocateOnMove, alerts.updateIntervalMinutes)
            locateWithAccurateGps(silentFallback = false, fallbackLocation = _uiState.value.activeLocation)
        } else {
            _uiState.update {
                it.copy(
                    isLocatingGps = false,
                    gpsMessage = "Bạn chưa cấp quyền vị trí. Bạn vẫn có thể chọn bất kỳ tỉnh thành Việt Nam nào trong mục Địa điểm."
                )
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasNotificationPermission = granted) }
        if (granted) {
            syncRealtimeNotificationIfEnabled()
        } else {
            _uiState.update {
                it.copy(
                    gpsMessage = "Cần cấp quyền thông báo để hiển thị thời tiết theo thời gian thực và cảnh báo mưa."
                )
            }
        }
    }

    private fun updateAutoMoveLocationObserver(enabled: Boolean, intervalMinutes: Int) {
        autoMoveJob?.cancel()
        autoMoveJob = null
        if (!enabled || !repository.locationTracker.hasLocationPermission()) return

        val safeIntervalMs = intervalMinutes.coerceIn(
            WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES,
            WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
        ) * 60_000L

        autoMoveJob = viewModelScope.launch {
            repository.locationTracker.observeSignificantLocationMoves(
                minDistanceMeters = 600f,
                intervalMillis = safeIntervalMs
            ).collect { movedLocation ->
                val prev = _uiState.value.activeLocation
                val movedKm = VietnamCitiesCatalog.haversineKm(
                    prev.latitude,
                    prev.longitude,
                    movedLocation.latitude,
                    movedLocation.longitude
                )
                val areaChanged = !prev.name.equals(movedLocation.name, ignoreCase = true) ||
                    !prev.adminArea.equals(movedLocation.adminArea, ignoreCase = true)
                if (movedKm >= 0.6 || areaChanged) {
                    _uiState.update {
                        it.copy(
                            activeLocation = movedLocation,
                            gpsMessage = "Đã tự động chuyển sang khu vực mới: ${movedLocation.name}"
                        )
                    }
                    loadWeatherFor(movedLocation, showFullLoader = false)
                }
            }
        }
    }

    private fun schedulePeriodicSyncLoop(intervalMinutes: Int) {
        val safeMinutes = intervalMinutes.coerceIn(
            WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES,
            WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
        )
        if (safeMinutes == activePeriodicIntervalMinutes && periodicSyncJob?.isActive == true) {
            return
        }
        activePeriodicIntervalMinutes = safeMinutes
        periodicSyncJob?.cancel()
        periodicSyncJob = viewModelScope.launch {
            val intervalMs = safeMinutes * 60_000L
            while (isActive) {
                delay(intervalMs)
                val alerts = _uiState.value.alertSettings
                if (alerts.autoLocateOnMove && repository.locationTracker.hasLocationPermission()) {
                    locateWithAccurateGps(silentFallback = true)
                } else {
                    loadWeatherFor(_uiState.value.activeLocation, showFullLoader = false)
                }
            }
        }
    }

    fun locateWithAccurateGps(
        silentFallback: Boolean = false,
        fallbackLocation: VietnamLocation = _uiState.value.activeLocation
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLocatingGps = true,
                    gpsMessage = null,
                    errorMessage = null
                )
            }
            when (val result = repository.locationTracker.getAccurateCurrentLocation()) {
                is LocationFetchResult.Success -> {
                    val loc = result.location
                    val accText = loc.accuracyMeters?.let { " (±${it.toInt()}m)" }.orEmpty()
                    _uiState.update {
                        it.copy(
                            isLocatingGps = false,
                            hasLocationPermission = true,
                            activeLocation = loc,
                            gpsMessage = "Đã định vị chính xác: ${loc.name}$accText"
                        )
                    }
                    loadWeatherFor(loc, showFullLoader = _uiState.value.report == null)
                }
                is LocationFetchResult.PermissionDenied -> {
                    _uiState.update {
                        it.copy(
                            isLocatingGps = false,
                            hasLocationPermission = false,
                            gpsMessage = if (silentFallback) null else "Cần quyền truy cập vị trí để định vị GPS chuẩn xác."
                        )
                    }
                    if (_uiState.value.report == null) {
                        loadWeatherFor(fallbackLocation, showFullLoader = true)
                    }
                }
                is LocationFetchResult.GpsDisabled -> {
                    _uiState.update {
                        it.copy(
                            isLocatingGps = false,
                            gpsMessage = if (silentFallback) null else "Dịch vụ GPS đang tắt. Hãy bật Vị trí (Location) trong cài đặt điện thoại."
                        )
                    }
                    if (_uiState.value.report == null) {
                        loadWeatherFor(fallbackLocation, showFullLoader = true)
                    }
                }
                is LocationFetchResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLocatingGps = false,
                            gpsMessage = if (silentFallback) null else result.message
                        )
                    }
                    if (_uiState.value.report == null) {
                        loadWeatherFor(fallbackLocation, showFullLoader = true)
                    }
                }
            }
        }
    }

    fun refreshWeather() {
        val current = _uiState.value.activeLocation
        if (current.isGps && repository.locationTracker.hasLocationPermission()) {
            locateWithAccurateGps(silentFallback = false, fallbackLocation = current)
        } else {
            loadWeatherFor(current, showFullLoader = false)
        }
    }

    fun selectLocation(location: VietnamLocation) {
        _uiState.update {
            it.copy(
                activeLocation = location,
                gpsMessage = null,
                errorMessage = null
            )
        }
        loadWeatherFor(location, showFullLoader = _uiState.value.report == null)
    }

    private fun loadWeatherFor(location: VietnamLocation, showFullLoader: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = showFullLoader,
                    isRefreshing = !showFullLoader,
                    errorMessage = null
                )
            }
            val result = repository.fetchFullWeather(location)
            result.onSuccess { report ->
                _uiState.update { state ->
                    val updatedPreviews = state.cityPreviews.toMutableMap().apply {
                        put(location.id, report.current.temperatureC to report.current.weatherCode)
                    }
                    state.copy(
                        report = report,
                        activeLocation = location,
                        cityPreviews = updatedPreviews,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null
                    )
                }
                val currentState = _uiState.value
                repository.preferencesStore.flushAllForWidgetSync(
                    report = report,
                    units = currentState.units,
                    config = currentState.widgetConfig
                )
                DynamicAppIconManager.stageForWeather(
                    context = getApplication(),
                    weatherCode = report.current.weatherCode,
                    isDay = report.current.isDay,
                    sunriseTime = report.solar.sunriseTimeLabel,
                    sunsetTime = report.solar.sunsetTimeLabel
                )
                WeatherAppWidgetProvider.updateAllWidgets(getApplication())
                WeatherAppWidgetProvider.ensureBackgroundSyncScheduled(getApplication())
                notificationManager.evaluateAndDispatchAlerts(
                    report = report,
                    settings = currentState.alertSettings,
                    units = currentState.units
                )
                syncRealtimeNotificationIfEnabled()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Không thể tải dữ liệu thời tiết. Vui lòng kiểm tra kết nối mạng (${err.localizedMessage ?: "Lỗi mạng"})."
                    )
                }
            }
        }
    }

    private fun refreshSavedCityPreviews(locations: List<VietnamLocation>) {
        viewModelScope.launch {
            locations.forEach { loc ->
                if (!_uiState.value.cityPreviews.containsKey(loc.id)) {
                    launch {
                        val preview = repository.fetchCityPreviewTemp(loc)
                        if (preview != null) {
                            _uiState.update { state ->
                                state.copy(cityPreviews = state.cityPreviews + (loc.id to preview))
                            }
                        }
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            delay(320L)
            val results = repository.searchLocations(query)
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun selectRegion(region: VietnamRegion) {
        _uiState.update { it.copy(selectedRegion = region) }
    }

    fun addSavedLocation(location: VietnamLocation) {
        val current = _uiState.value.savedLocations
        if (current.any { it.id == location.id || it.name.equals(location.name, ignoreCase = true) }) {
            return
        }
        val updated = listOf(location.copy(isGps = false)) + current
        viewModelScope.launch {
            repository.preferencesStore.saveSavedLocations(updated)
        }
    }

    fun removeSavedLocation(locationId: String) {
        val current = _uiState.value.savedLocations
        if (current.size <= 1) return
        val updated = current.filterNot { it.id == locationId }
        viewModelScope.launch {
            repository.preferencesStore.saveSavedLocations(updated)
        }
    }

    fun updateTempUnit(unit: TempUnit) {
        val updated = _uiState.value.units.copy(tempUnit = unit)
        saveUnitsAndRefreshWidget(updated)
    }

    fun updateWindUnit(unit: WindUnit) {
        val updated = _uiState.value.units.copy(windUnit = unit)
        saveUnitsAndRefreshWidget(updated)
    }

    fun updatePressureUnit(unit: PressureUnit) {
        val updated = _uiState.value.units.copy(pressureUnit = unit)
        saveUnitsAndRefreshWidget(updated)
    }

    private fun saveUnitsAndRefreshWidget(updated: WeatherUnits) {
        _uiState.update { it.copy(units = updated) }
        val state = _uiState.value
        repository.preferencesStore.flushAllForWidgetSync(state.report, updated, state.widgetConfig)
        WeatherAppWidgetProvider.updateAllWidgets(getApplication())
        viewModelScope.launch {
            repository.preferencesStore.saveUnits(updated)
            WeatherAppWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun updateWidgetConfig(transform: (WidgetDisplayConfig) -> WidgetDisplayConfig) {
        val updated = transform(_uiState.value.widgetConfig)
        _uiState.update { it.copy(widgetConfig = updated) }
        val state = _uiState.value
        repository.preferencesStore.flushAllForWidgetSync(state.report, state.units, updated)
        WeatherAppWidgetProvider.updateAllWidgets(getApplication())
        viewModelScope.launch {
            repository.preferencesStore.saveWidgetConfig(updated)
            WeatherAppWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun toggleWidgetMetric(metric: WidgetMetricType) {
        updateWidgetConfig { cfg ->
            val current = cfg.selectedMetrics.toMutableList()
            if (current.contains(metric)) {
                if (current.size > 1) {
                    current.remove(metric)
                }
            } else {
                if (current.size >= 4) {
                    current.removeAt(0)
                }
                current.add(metric)
            }
            cfg.copy(selectedMetrics = current)
        }
    }

    fun resetWidgetConfig() {
        updateWidgetConfig { WidgetDisplayConfig() }
    }

    fun updateAlertSettings(transform: (WeatherAlertSettings) -> WeatherAlertSettings) {
        val updated = transform(_uiState.value.alertSettings)
        _uiState.update { it.copy(alertSettings = updated) }
        viewModelScope.launch {
            repository.preferencesStore.saveAlertSettings(updated)
            updateAutoMoveLocationObserver(updated.autoLocateOnMove, updated.updateIntervalMinutes)
            schedulePeriodicSyncLoop(updated.updateIntervalMinutes)
            WeatherAppWidgetProvider.syncAutoUpdateAlarm(getApplication())
            syncRealtimeNotificationIfEnabled()
        }
    }

    fun setAutoLocateOnMove(enabled: Boolean) {
        updateAlertSettings { it.copy(autoLocateOnMove = enabled) }
        if (enabled && repository.locationTracker.hasLocationPermission()) {
            locateWithAccurateGps(silentFallback = true)
        }
    }

    fun setUpdateIntervalMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(
            WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES,
            WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
        )
        updateAlertSettings { it.copy(updateIntervalMinutes = safeMinutes) }
        _uiState.update {
            it.copy(gpsMessage = "Đã đặt lịch cập nhật vị trí & dự báo mỗi $safeMinutes phút/lần.")
        }
    }

    fun setRainAlertSchedule(enabled: Boolean, startHour: Int, endHour: Int) {
        updateAlertSettings {
            it.copy(
                rainAlertEnabled = enabled,
                rainAlertStartHour = startHour.coerceIn(0, 23),
                rainAlertEndHour = endHour.coerceIn(0, 23)
            )
        }
    }

    fun setRealtimeNotificationEnabled(enabled: Boolean) {
        updateAlertSettings { it.copy(realtimeNotificationEnabled = enabled) }
        if (!enabled) {
            notificationManager.cancelRealtimeNotification()
        }
    }

    fun setRealtimeFollowedCity(cityId: String) {
        updateAlertSettings { it.copy(realtimeFollowedCityId = cityId) }
    }

    private fun syncRealtimeNotificationIfEnabled() {
        val state = _uiState.value
        val alerts = state.alertSettings
        if (!alerts.realtimeNotificationEnabled) {
            notificationManager.cancelRealtimeNotification()
            return
        }
        if (!notificationManager.hasNotificationPermission()) return

        val followedId = alerts.realtimeFollowedCityId
        val activeReport = state.report
        if (followedId == WeatherAlertSettings.FOLLOW_CURRENT_CITY) {
            if (activeReport != null) {
                notificationManager.showOrUpdateRealtimeNotification(activeReport, state.units)
            }
        } else {
            val targetCity = state.savedLocations.firstOrNull { it.id == followedId }
            if (targetCity == null || activeReport?.location?.id == targetCity.id) {
                if (activeReport != null) {
                    notificationManager.showOrUpdateRealtimeNotification(activeReport, state.units)
                }
            } else {
                viewModelScope.launch {
                    val res = repository.fetchFullWeather(targetCity)
                    res.onSuccess { followedReport ->
                        notificationManager.showOrUpdateRealtimeNotification(followedReport, _uiState.value.units)
                    }
                }
            }
        }
    }

    fun onAppResumed() {
        val state = _uiState.value
        repository.preferencesStore.flushAllForWidgetSync(
            report = state.report,
            units = state.units,
            config = state.widgetConfig
        )
        state.report?.let { currentReport ->
            DynamicAppIconManager.stageForWeather(
                context = getApplication(),
                weatherCode = currentReport.current.weatherCode,
                isDay = currentReport.current.isDay,
                sunriseTime = currentReport.solar.sunriseTimeLabel,
                sunsetTime = currentReport.solar.sunsetTimeLabel
            )
        }
        WeatherAppWidgetProvider.updateAllWidgets(getApplication())
        WeatherAppWidgetProvider.ensureBackgroundSyncScheduled(getApplication())

        val updateCfg = state.appUpdateSettings
        val elapsedSinceCheck = System.currentTimeMillis() - updateCfg.lastCheckedAtMillis
        if (updateCfg.autoCheckOnLaunch && elapsedSinceCheck >= 15 * 60_000L) {
            checkForAppUpdates(userInitiated = false)
        }
    }

    fun syncWidgetsNow() {
        val state = _uiState.value
        repository.preferencesStore.flushAllForWidgetSync(
            report = state.report,
            units = state.units,
            config = state.widgetConfig
        )
        val pinnedCount = WeatherAppWidgetProvider.updateAllWidgets(getApplication())

        // Also fetch fresh weather in the background so pinned widgets immediately get latest data
        viewModelScope.launch {
            val activeLoc = _uiState.value.activeLocation
            val result = repository.fetchFullWeather(activeLoc)
            result.onSuccess { freshReport ->
                val latestState = _uiState.value
                _uiState.update { it.copy(report = freshReport) }
                repository.preferencesStore.flushAllForWidgetSync(
                    report = freshReport,
                    units = latestState.units,
                    config = latestState.widgetConfig
                )
                DynamicAppIconManager.stageForWeather(
                    context = getApplication(),
                    weatherCode = freshReport.current.weatherCode,
                    isDay = freshReport.current.isDay,
                    sunriseTime = freshReport.solar.sunriseTimeLabel,
                    sunsetTime = freshReport.solar.sunsetTimeLabel
                )
                WeatherAppWidgetProvider.updateAllWidgets(getApplication())
                WeatherAppWidgetProvider.ensureBackgroundSyncScheduled(getApplication())
                syncRealtimeNotificationIfEnabled()
            }
        }

        val message = if (pinnedCount > 0) {
            "Đã đồng bộ dữ liệu và giao diện mới nhất lên $pinnedCount widget ngoài màn hình chính."
        } else {
            "Đã lưu cấu hình widget mới nhất. Hãy gắn widget ra màn hình chính để xem trực tiếp."
        }
        _uiState.update { it.copy(gpsMessage = message) }
    }

    fun checkForAppUpdates(userInitiated: Boolean) {
        updateCheckJob?.cancel()
        updateCheckJob = viewModelScope.launch {
            val settings = _uiState.value.appUpdateSettings
            if (userInitiated) {
                _uiState.update {
                    it.copy(
                        appUpdateState = AppUpdateUiState.Checking,
                        updateBannerDismissed = false
                    )
                }
            }

            val newState = resolveAppUpdateState(settings, userInitiated)
            val nowMillis = System.currentTimeMillis()
            val updatedSettings = settings.copy(lastCheckedAtMillis = nowMillis)
            repository.preferencesStore.saveAppUpdateSettings(updatedSettings)

            _uiState.update { current ->
                // During background auto-check, don't clutter UI with UpToDate/NeedsSetup/Error
                val finalState = if (!userInitiated && (
                        newState is AppUpdateUiState.UpToDate ||
                            newState is AppUpdateUiState.NeedsChannelSetup ||
                            newState is AppUpdateUiState.Error
                        )
                ) {
                    if (current.appUpdateState is AppUpdateUiState.Checking) AppUpdateUiState.Idle else current.appUpdateState
                } else {
                    newState
                }
                val dismissed = when (finalState) {
                    is AppUpdateUiState.WebReleaseAvailable ->
                        !userInitiated && finalState.release.versionName == settings.skippedVersionTag
                    else -> false
                }
                current.copy(
                    appUpdateSettings = updatedSettings,
                    appUpdateState = finalState,
                    updateBannerDismissed = dismissed
                )
            }
        }
    }

    private suspend fun resolveAppUpdateState(
        settings: AppUpdateSettings,
        userInitiated: Boolean
    ): AppUpdateUiState {
        return when (settings.channel) {
            AppUpdateChannel.GOOGLE_PLAY -> checkGooglePlayOnly()
            AppUpdateChannel.GITHUB_RELEASES -> checkGitHubChannel(settings)
            AppUpdateChannel.CUSTOM_MANIFEST -> checkCustomManifestChannel(settings)
            AppUpdateChannel.AUTO -> {
                when (val playResult = playUpdateController.checkForUpdate()) {
                    is PlayCheckOutcome.AlreadyDownloaded -> AppUpdateUiState.PlayDownloadedReadyToInstall
                    is PlayCheckOutcome.Available -> AppUpdateUiState.PlayUpdateAvailable(
                        availableVersionCode = playResult.availableVersionCode,
                        isImmediateRecommended = playResult.isImmediateRecommended
                    )
                    is PlayCheckOutcome.UpToDate -> {
                        if (settings.hasRemoteOtaSource) {
                            checkConfiguredRemoteOta(settings)
                        } else {
                            AppUpdateUiState.UpToDate(
                                "Ứng dụng đang ở phiên bản mới nhất (v${BuildConfig.VERSION_NAME} · Google Play)."
                            )
                        }
                    }
                    is PlayCheckOutcome.Unavailable -> {
                        if (settings.hasRemoteOtaSource) {
                            checkConfiguredRemoteOta(settings)
                        } else if (userInitiated) {
                            AppUpdateUiState.NeedsChannelSetup(
                                "Thiết bị đang chạy bản cài ngoài Google Play. Hãy gắn kho GitHub Releases hoặc liên kết JSON HTTPS trong \"Kênh cập nhật không dây\" để nhận bản mới tự động không cần PC."
                            )
                        } else {
                            AppUpdateUiState.Idle
                        }
                    }
                }
            }
        }
    }

    private suspend fun checkGooglePlayOnly(): AppUpdateUiState {
        return when (val playResult = playUpdateController.checkForUpdate()) {
            is PlayCheckOutcome.AlreadyDownloaded -> AppUpdateUiState.PlayDownloadedReadyToInstall
            is PlayCheckOutcome.Available -> AppUpdateUiState.PlayUpdateAvailable(
                availableVersionCode = playResult.availableVersionCode,
                isImmediateRecommended = playResult.isImmediateRecommended
            )
            is PlayCheckOutcome.UpToDate -> AppUpdateUiState.UpToDate(
                "Bạn đang dùng phiên bản mới nhất trên Google Play (v${BuildConfig.VERSION_NAME})."
            )
            is PlayCheckOutcome.Unavailable -> AppUpdateUiState.NeedsChannelSetup(
                "Ứng dụng chưa được cài từ Google Play. Bạn có thể chuyển sang kênh Tự động hoặc GitHub Releases để cập nhật không dây."
            )
        }
    }

    private suspend fun checkConfiguredRemoteOta(settings: AppUpdateSettings): AppUpdateUiState {
        return when {
            settings.githubRepo.isNotBlank() -> checkGitHubChannel(settings)
            settings.customManifestUrl.isNotBlank() -> checkCustomManifestChannel(settings)
            else -> AppUpdateUiState.NeedsChannelSetup(
                "Vui lòng thiết lập kho GitHub Releases hoặc liên kết JSON HTTPS để kiểm tra bản cập nhật."
            )
        }
    }

    private suspend fun checkGitHubChannel(settings: AppUpdateSettings): AppUpdateUiState {
        if (settings.githubRepo.isBlank()) {
            return AppUpdateUiState.NeedsChannelSetup(
                "Chưa nhập kho GitHub Releases (vd: username/thoi-tiet-android)."
            )
        }
        return when (val res = RemoteReleaseChecker.checkGitHubRelease(settings.githubRepo)) {
            is RemoteCheckResult.UpdateFound -> AppUpdateUiState.WebReleaseAvailable(res.release)
            is RemoteCheckResult.AlreadyUpToDate -> AppUpdateUiState.UpToDate(
                "Bạn đang dùng phiên bản mới nhất (v${res.currentVersionLabel}) trên ${res.sourceLabel}."
            )
            is RemoteCheckResult.Failure -> AppUpdateUiState.Error(res.message)
        }
    }

    private suspend fun checkCustomManifestChannel(settings: AppUpdateSettings): AppUpdateUiState {
        if (settings.customManifestUrl.isBlank()) {
            return AppUpdateUiState.NeedsChannelSetup(
                "Chưa nhập đường dẫn JSON HTTPS kiểm tra phiên bản."
            )
        }
        return when (val res = RemoteReleaseChecker.checkCustomManifest(settings.customManifestUrl)) {
            is RemoteCheckResult.UpdateFound -> AppUpdateUiState.WebReleaseAvailable(res.release)
            is RemoteCheckResult.AlreadyUpToDate -> AppUpdateUiState.UpToDate(
                "Bạn đang dùng phiên bản mới nhất (v${res.currentVersionLabel}) trên ${res.sourceLabel}."
            )
            is RemoteCheckResult.Failure -> AppUpdateUiState.Error(res.message)
        }
    }

    fun startPlayInAppUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val state = _uiState.value.appUpdateState
        val preferImmediate = (state as? AppUpdateUiState.PlayUpdateAvailable)?.isImmediateRecommended == true
        val launched = playUpdateController.startUpdateFlow(
            launcher = launcher,
            preferImmediate = preferImmediate
        )
        if (!launched) {
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateUiState.Error(
                        "Không thể khởi chạy luồng cập nhật Google Play lúc này. Hãy thử kiểm tra lại."
                    )
                )
            }
        }
    }

    fun resumeStalledPlayUpdateIfNeeded(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        playUpdateController.resumeStalledUpdateIfNeeded(launcher)
    }

    fun completePlayFlexibleUpdate() {
        playUpdateController.completeFlexibleUpdate()
    }

    fun openVerifiedWebReleaseUrl(url: String) {
        val result = RemoteReleaseChecker.openVerifiedReleaseLink(getApplication(), url)
        result.onFailure {
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateUiState.Error(
                        "Không tìm thấy trình duyệt hợp lệ hoặc đường dẫn cập nhật không an toàn."
                    )
                )
            }
        }
    }

    fun setAutoCheckUpdatesOnLaunch(enabled: Boolean) {
        val updated = _uiState.value.appUpdateSettings.copy(autoCheckOnLaunch = enabled)
        _uiState.update { it.copy(appUpdateSettings = updated) }
        viewModelScope.launch {
            repository.preferencesStore.saveAppUpdateSettings(updated)
        }
    }

    fun saveOtaChannelConfig(
        channel: AppUpdateChannel,
        githubRepo: String,
        customManifestUrl: String
    ) {
        val updated = _uiState.value.appUpdateSettings.copy(
            channel = channel,
            githubRepo = githubRepo,
            customManifestUrl = customManifestUrl,
            skippedVersionTag = ""
        )
        _uiState.update { it.copy(appUpdateSettings = updated) }
        viewModelScope.launch {
            repository.preferencesStore.saveAppUpdateSettings(updated)
            checkForAppUpdates(userInitiated = true)
        }
    }

    fun skipRemoteVersion(versionTag: String) {
        val updated = _uiState.value.appUpdateSettings.copy(skippedVersionTag = versionTag)
        _uiState.update {
            it.copy(
                appUpdateSettings = updated,
                updateBannerDismissed = true
            )
        }
        viewModelScope.launch {
            repository.preferencesStore.saveAppUpdateSettings(updated)
        }
    }

    fun dismissUpdateBanner() {
        _uiState.update { it.copy(updateBannerDismissed = true) }
    }

    fun clearStatusMessages() {
        _uiState.update { it.copy(gpsMessage = null, errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        playUpdateController.unregisterListener()
    }
}
