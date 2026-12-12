package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.api.WeatherNetworkClient
import com.example.model.FullWeatherReport
import com.example.model.VietnamLocation
import com.example.model.WeatherAlertSettings
import com.example.model.WeatherUnits
import com.example.model.WidgetDisplayConfig
import com.example.model.WidgetWeatherSnapshot
import com.example.update.AppUpdateSettings
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.weatherDataStore by preferencesDataStore(name = "thoitiet_vn_prefs")

class WeatherPreferencesStore(private val context: Context) {

    private val moshi = WeatherNetworkClient.moshi
    private val locationAdapter = moshi.adapter(VietnamLocation::class.java)
    private val locationListType = Types.newParameterizedType(List::class.java, VietnamLocation::class.java)
    private val locationListAdapter = moshi.adapter<List<VietnamLocation>>(locationListType)
    private val unitsAdapter = moshi.adapter(WeatherUnits::class.java)
    private val reportAdapter = moshi.adapter(FullWeatherReport::class.java)
    private val widgetSnapshotAdapter = moshi.adapter(WidgetWeatherSnapshot::class.java)
    private val widgetConfigAdapter = moshi.adapter(WidgetDisplayConfig::class.java)
    private val alertSettingsAdapter = moshi.adapter(WeatherAlertSettings::class.java)
    private val appUpdateSettingsAdapter = moshi.adapter(AppUpdateSettings::class.java)

    private val widgetPrefs by lazy {
        context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)
    }

    val savedLocationsFlow: Flow<List<VietnamLocation>> = context.weatherDataStore.data.map { prefs ->
        val raw = prefs[KEY_SAVED_LOCATIONS]
        if (raw.isNullOrBlank()) {
            VietnamCitiesCatalog.defaultSavedCities
        } else {
            runCatching { locationListAdapter.fromJson(raw) }.getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.map { VietnamAdminMerger.normalizeStoredLocation(it) }
                ?: VietnamCitiesCatalog.defaultSavedCities
        }
    }

    val unitsFlow: Flow<WeatherUnits> = context.weatherDataStore.data.map { prefs ->
        val raw = prefs[KEY_UNITS]
        if (raw.isNullOrBlank()) {
            WeatherUnits()
        } else {
            runCatching { unitsAdapter.fromJson(raw) }.getOrNull() ?: WeatherUnits()
        }
    }

    val widgetConfigFlow: Flow<WidgetDisplayConfig> = context.weatherDataStore.data.map { prefs ->
        val raw = prefs[KEY_WIDGET_CONFIG]
        if (raw.isNullOrBlank()) {
            WidgetDisplayConfig()
        } else {
            runCatching { widgetConfigAdapter.fromJson(raw) }.getOrNull() ?: WidgetDisplayConfig()
        }
    }

    val alertSettingsFlow: Flow<WeatherAlertSettings> = context.weatherDataStore.data.map { prefs ->
        val raw = prefs[KEY_ALERT_SETTINGS]
        if (raw.isNullOrBlank()) {
            WeatherAlertSettings()
        } else {
            runCatching { alertSettingsAdapter.fromJson(raw) }.getOrNull() ?: WeatherAlertSettings()
        }
    }

    val appUpdateSettingsFlow: Flow<AppUpdateSettings> = context.weatherDataStore.data.map { prefs ->
        val raw = prefs[KEY_APP_UPDATE_SETTINGS]
        val parsed = if (raw.isNullOrBlank()) {
            AppUpdateSettings()
        } else {
            runCatching { appUpdateSettingsAdapter.fromJson(raw) }.getOrNull() ?: AppUpdateSettings()
        }
        applyBuiltInRepoDefault(parsed)
    }

    suspend fun getActiveLocation(): VietnamLocation {
        val raw = context.weatherDataStore.data.first()[KEY_ACTIVE_LOCATION]
        return if (raw.isNullOrBlank()) {
            VietnamCitiesCatalog.defaultLocation
        } else {
            runCatching { locationAdapter.fromJson(raw) }.getOrNull()
                ?.let { VietnamAdminMerger.normalizeStoredLocation(it) }
                ?: VietnamCitiesCatalog.defaultLocation
        }
    }

    suspend fun saveActiveLocation(location: VietnamLocation) {
        context.weatherDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_LOCATION] = locationAdapter.toJson(location)
        }
    }

    suspend fun saveSavedLocations(locations: List<VietnamLocation>) {
        context.weatherDataStore.edit { prefs ->
            prefs[KEY_SAVED_LOCATIONS] = locationListAdapter.toJson(locations)
        }
    }

    suspend fun saveUnits(units: WeatherUnits) {
        val json = unitsAdapter.toJson(units)
        context.weatherDataStore.edit { prefs ->
            prefs[KEY_UNITS] = json
        }
        widgetPrefs.edit().putString(WIDGET_KEY_UNITS, json).commit()
    }

    suspend fun saveWidgetConfig(config: WidgetDisplayConfig) {
        val json = widgetConfigAdapter.toJson(config)
        context.weatherDataStore.edit { prefs ->
            prefs[KEY_WIDGET_CONFIG] = json
        }
        widgetPrefs.edit().putString(WIDGET_KEY_CONFIG, json).commit()
    }

    suspend fun saveAlertSettings(settings: WeatherAlertSettings) {
        val json = alertSettingsAdapter.toJson(settings)
        context.weatherDataStore.edit { prefs ->
            prefs[KEY_ALERT_SETTINGS] = json
        }
        widgetPrefs.edit()
            .putBoolean(WIDGET_KEY_AUTO_LOCATE, settings.autoLocateOnMove)
            .putInt(
                WIDGET_KEY_UPDATE_INTERVAL_MINUTES,
                settings.updateIntervalMinutes.coerceIn(
                    WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES,
                    WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
                )
            )
            .commit()
    }

    suspend fun getAlertSettings(): WeatherAlertSettings {
        val raw = context.weatherDataStore.data.first()[KEY_ALERT_SETTINGS]
        if (raw.isNullOrBlank()) return WeatherAlertSettings()
        return runCatching { alertSettingsAdapter.fromJson(raw) }.getOrNull() ?: WeatherAlertSettings()
    }

    suspend fun saveAppUpdateSettings(settings: AppUpdateSettings) {
        val normalized = applyBuiltInRepoDefault(settings)
        val json = appUpdateSettingsAdapter.toJson(normalized)
        context.weatherDataStore.edit { prefs ->
            prefs[KEY_APP_UPDATE_SETTINGS] = json
        }
        widgetPrefs.edit().putString(WIDGET_KEY_APP_UPDATE_SETTINGS, json).commit()
    }

    fun readAppUpdateSettingsSync(): AppUpdateSettings {
        val raw = widgetPrefs.getString(WIDGET_KEY_APP_UPDATE_SETTINGS, null)
        val parsed = if (raw.isNullOrBlank()) {
            AppUpdateSettings()
        } else {
            runCatching { appUpdateSettingsAdapter.fromJson(raw) }.getOrNull() ?: AppUpdateSettings()
        }
        return applyBuiltInRepoDefault(parsed)
    }

    private fun applyBuiltInRepoDefault(settings: AppUpdateSettings): AppUpdateSettings {
        val builtInRepo = BuildConfig.DEFAULT_GITHUB_REPO.trim()
        return if (settings.githubRepo.isBlank() && builtInRepo.isNotBlank()) {
            settings.copy(githubRepo = builtInRepo)
        } else {
            settings
        }
    }

    suspend fun getCachedReport(): FullWeatherReport? {
        val raw = context.weatherDataStore.data.first()[KEY_CACHED_REPORT]
        if (raw.isNullOrBlank()) return null
        return runCatching { reportAdapter.fromJson(raw) }.getOrNull()?.let { cached ->
            cached.copy(location = VietnamAdminMerger.normalizeStoredLocation(cached.location))
        }
    }

    suspend fun saveCachedReport(report: FullWeatherReport) {
        context.weatherDataStore.edit { prefs ->
            prefs[KEY_CACHED_REPORT] = reportAdapter.toJson(report)
        }
        saveWidgetSnapshotSync(buildWidgetSnapshot(report))
    }

    fun flushAllForWidgetSync(
        report: FullWeatherReport?,
        units: WeatherUnits,
        config: WidgetDisplayConfig
    ) {
        val editor = widgetPrefs.edit()
            .putString(WIDGET_KEY_UNITS, unitsAdapter.toJson(units))
            .putString(WIDGET_KEY_CONFIG, widgetConfigAdapter.toJson(config))

        if (report != null) {
            editor.putString(WIDGET_KEY_SNAPSHOT, widgetSnapshotAdapter.toJson(buildWidgetSnapshot(report)))
        }
        editor.commit()
    }

    fun buildWidgetSnapshot(report: FullWeatherReport): WidgetWeatherSnapshot {
        val today = report.daily.firstOrNull()
        return WidgetWeatherSnapshot(
            locationName = report.location.name,
            adminArea = report.location.displaySubtitle,
            latitude = report.location.latitude,
            longitude = report.location.longitude,
            temperatureC = report.current.temperatureC,
            apparentTemperatureC = report.current.apparentTemperatureC,
            tempMaxC = today?.tempMaxC ?: report.current.temperatureC,
            tempMinC = today?.tempMinC ?: report.current.temperatureC,
            weatherCode = report.current.weatherCode,
            isDay = report.current.isDay,
            humidityPercent = report.current.humidityPercent,
            windSpeedKmh = report.current.windSpeedKmh,
            pressureMslHpa = report.current.pressureMslHpa,
            visibilityMeters = report.current.visibilityMeters,
            uvIndex = report.current.uvIndex,
            usAqi = report.airQuality.usAqi,
            sunriseTime = report.solar.sunriseTimeLabel,
            sunsetTime = report.solar.sunsetTimeLabel,
            updatedTimeLabel = report.updatedTimeLabel,
            isGps = report.location.isGps
        )
    }

    fun saveWidgetSnapshotSync(snapshot: WidgetWeatherSnapshot) {
        widgetPrefs.edit()
            .putString(WIDGET_KEY_SNAPSHOT, widgetSnapshotAdapter.toJson(snapshot))
            .commit()
    }

    fun readWidgetSnapshotSync(): WidgetWeatherSnapshot? {
        val raw = widgetPrefs.getString(WIDGET_KEY_SNAPSHOT, null) ?: return null
        return runCatching { widgetSnapshotAdapter.fromJson(raw) }.getOrNull()
    }

    fun readUnitsSync(): WeatherUnits {
        val raw = widgetPrefs.getString(WIDGET_KEY_UNITS, null) ?: return WeatherUnits()
        return runCatching { unitsAdapter.fromJson(raw) }.getOrNull() ?: WeatherUnits()
    }

    fun readWidgetConfigSync(): WidgetDisplayConfig {
        val raw = widgetPrefs.getString(WIDGET_KEY_CONFIG, null) ?: return WidgetDisplayConfig()
        return runCatching { widgetConfigAdapter.fromJson(raw) }.getOrNull() ?: WidgetDisplayConfig()
    }

    fun readAutoLocateOnMoveSync(): Boolean {
        return widgetPrefs.getBoolean(WIDGET_KEY_AUTO_LOCATE, true)
    }

    fun readUpdateIntervalMinutesSync(): Int {
        return widgetPrefs.getInt(
            WIDGET_KEY_UPDATE_INTERVAL_MINUTES,
            WeatherAlertSettings.DEFAULT_UPDATE_INTERVAL_MINUTES
        ).coerceIn(
            WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES,
            WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
        )
    }

    companion object {
        private val KEY_ACTIVE_LOCATION = stringPreferencesKey("active_location")
        private val KEY_SAVED_LOCATIONS = stringPreferencesKey("saved_locations")
        private val KEY_UNITS = stringPreferencesKey("weather_units")
        private val KEY_WIDGET_CONFIG = stringPreferencesKey("widget_display_config")
        private val KEY_ALERT_SETTINGS = stringPreferencesKey("weather_alert_settings")
        private val KEY_APP_UPDATE_SETTINGS = stringPreferencesKey("app_update_settings")
        private val KEY_CACHED_REPORT = stringPreferencesKey("cached_report")
        private const val WIDGET_PREFS_NAME = "thoitiet_vn_widget_cache"
        private const val WIDGET_KEY_SNAPSHOT = "widget_snapshot"
        private const val WIDGET_KEY_UNITS = "widget_units"
        private const val WIDGET_KEY_CONFIG = "widget_config"
        private const val WIDGET_KEY_AUTO_LOCATE = "auto_locate_on_move"
        private const val WIDGET_KEY_UPDATE_INTERVAL_MINUTES = "update_interval_minutes"
        private const val WIDGET_KEY_APP_UPDATE_SETTINGS = "app_update_settings"
    }
}
