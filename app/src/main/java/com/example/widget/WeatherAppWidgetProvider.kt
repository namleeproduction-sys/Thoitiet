package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.LocationFetchResult
import com.example.data.VietnamCitiesCatalog
import com.example.data.WeatherPreferencesStore
import com.example.data.WeatherRepository
import com.example.model.SolarThemeResolver
import com.example.model.WeatherAlertSettings
import com.example.model.WeatherInterpreter
import com.example.model.WeatherUnits
import com.example.model.WidgetDisplayConfig
import com.example.model.WidgetMetricType
import com.example.model.WidgetThemeStyle
import com.example.model.WidgetWeatherSnapshot
import com.example.notifications.WeatherNotificationManager
import com.example.update.AppUpdateChannel
import com.example.update.RemoteCheckResult
import com.example.update.RemoteReleaseChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.Locale

class WeatherAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val appCtx = context.applicationContext
        val store = WeatherPreferencesStore(appCtx)
        val snapshot = store.readWidgetSnapshotSync()
        for (widgetId in appWidgetIds) {
            renderWidget(appCtx, appWidgetManager, widgetId)
        }
        syncSolarThemeAlarm(appCtx, snapshot)
        syncAutoUpdateAlarm(appCtx)
        refreshWidgetDataAsync(appCtx)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        renderWidget(context.applicationContext, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        // Keep background periodic & sunrise/sunset alarms active so the real-time weather app icon keeps updating
        ensureBackgroundSyncScheduled(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appCtx = context.applicationContext
        when (intent.action) {
            ACTION_AUTO_UPDATE_TICK -> {
                syncAutoUpdateAlarm(appCtx)
                refreshWidgetDataAsync(appCtx)
            }
            ACTION_THEME_TICK -> {
                DynamicAppIconManager.syncImmediatelyFromLatestSnapshot(appCtx)
                updateAllWidgets(appCtx)
                val snapshot = WeatherPreferencesStore(appCtx).readWidgetSnapshotSync()
                syncSolarThemeAlarm(appCtx, snapshot)
            }
            ACTION_WIDGET_PINNED -> {
                updateAllWidgets(appCtx)
                refreshWidgetDataAsync(appCtx)
            }
        }
    }

    private fun refreshWidgetDataAsync(context: Context) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val appCtx = context.applicationContext
                val repo = WeatherRepository(appCtx)
                val storedLocation = repo.preferencesStore.getActiveLocation()
                val autoLocate = repo.preferencesStore.readAutoLocateOnMoveSync()
                val location = if (autoLocate && repo.locationTracker.hasLocationPermission()) {
                    val gpsResult = withTimeoutOrNull(4500L) {
                        repo.locationTracker.getAccurateCurrentLocation()
                    }
                    if (gpsResult is LocationFetchResult.Success) {
                        repo.preferencesStore.saveActiveLocation(gpsResult.location)
                        gpsResult.location
                    } else {
                        storedLocation
                    }
                } else {
                    storedLocation
                }
                val res = repo.fetchFullWeather(location)
                val report = res.getOrNull()
                if (report != null) {
                    val units = repo.preferencesStore.readUnitsSync()
                    val config = repo.preferencesStore.readWidgetConfigSync()
                    repo.preferencesStore.flushAllForWidgetSync(report, units, config)
                    DynamicAppIconManager.syncImmediatelyForWeather(
                        context = appCtx,
                        weatherCode = report.current.weatherCode,
                        isDay = report.current.isDay,
                        sunriseTime = report.solar.sunriseTimeLabel,
                        sunsetTime = report.solar.sunsetTimeLabel,
                        useLiveSolarClock = false
                    )
                }
                checkRemoteAppUpdateInBackground(appCtx, repo)
            } catch (_: Exception) {
                // Keep showing latest cached snapshot if offline
            } finally {
                val appCtx = context.applicationContext
                updateAllWidgets(appCtx)
                ensureBackgroundSyncScheduled(appCtx)
                pendingResult.finish()
            }
        }
    }

    private suspend fun checkRemoteAppUpdateInBackground(context: Context, repo: WeatherRepository) {
        val settings = repo.preferencesStore.readAppUpdateSettingsSync()
        if (!settings.autoCheckOnLaunch || !settings.hasRemoteOtaSource) return
        val nowMillis = System.currentTimeMillis()
        if (nowMillis - settings.lastCheckedAtMillis < BACKGROUND_UPDATE_CHECK_INTERVAL_MS) return

        val checkResult = when (settings.channel) {
            AppUpdateChannel.GITHUB_RELEASES -> RemoteReleaseChecker.checkGitHubRelease(settings.githubRepo)
            AppUpdateChannel.CUSTOM_MANIFEST -> RemoteReleaseChecker.checkCustomManifest(settings.customManifestUrl)
            AppUpdateChannel.AUTO -> when {
                settings.githubRepo.isNotBlank() -> RemoteReleaseChecker.checkGitHubRelease(settings.githubRepo)
                settings.customManifestUrl.isNotBlank() -> RemoteReleaseChecker.checkCustomManifest(settings.customManifestUrl)
                else -> return
            }
            AppUpdateChannel.GOOGLE_PLAY -> return
        }

        var updatedSettings = settings.copy(lastCheckedAtMillis = nowMillis)
        if (checkResult is RemoteCheckResult.UpdateFound) {
            val release = checkResult.release
            if (release.versionName != settings.skippedVersionTag &&
                release.versionName != settings.lastNotifiedVersionTag
            ) {
                WeatherNotificationManager(context).notifyAppUpdateAvailable(release)
                updatedSettings = updatedSettings.copy(lastNotifiedVersionTag = release.versionName)
            }
        }
        repo.preferencesStore.saveAppUpdateSettings(updatedSettings)
    }

    companion object {
        private const val BACKGROUND_UPDATE_CHECK_INTERVAL_MS = 30 * 60_000L
        const val ACTION_AUTO_UPDATE_TICK = "com.example.widget.ACTION_AUTO_UPDATE_TICK"
        const val ACTION_THEME_TICK = "com.example.widget.ACTION_THEME_TICK"
        const val ACTION_WIDGET_PINNED = "com.example.widget.ACTION_WIDGET_PINNED"

        private const val REQ_CODE_OPEN_APP = 100
        private const val REQ_CODE_THEME_TICK = 102
        private const val REQ_CODE_PINNED_CALLBACK = 103
        private const val REQ_CODE_AUTO_UPDATE_TICK = 104

        fun createPinnedCallbackPendingIntent(context: Context): PendingIntent {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, WeatherAppWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_PINNED
            }
            return PendingIntent.getBroadcast(
                appCtx,
                REQ_CODE_PINNED_CALLBACK,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun getPinnedWidgetCount(context: Context): Int {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val component = ComponentName(appCtx, WeatherAppWidgetProvider::class.java)
            return manager.getAppWidgetIds(component).size
        }

        fun ensureBackgroundSyncScheduled(context: Context) {
            val appCtx = context.applicationContext
            val snapshot = WeatherPreferencesStore(appCtx).readWidgetSnapshotSync()
            syncSolarThemeAlarm(appCtx, snapshot)
            syncAutoUpdateAlarm(appCtx)
        }

        fun updateAllWidgets(context: Context): Int {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val component = ComponentName(appCtx, WeatherAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            val snapshot = WeatherPreferencesStore(appCtx).readWidgetSnapshotSync()

            if (ids.isEmpty()) {
                syncSolarThemeAlarm(appCtx, snapshot)
                syncAutoUpdateAlarm(appCtx)
                return 0
            }

            for (id in ids) {
                renderWidget(appCtx, manager, id)
            }
            syncSolarThemeAlarm(appCtx, snapshot)
            syncAutoUpdateAlarm(appCtx)
            return ids.size
        }

        fun syncAutoUpdateAlarm(context: Context) {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intervalMinutes = WeatherPreferencesStore(appCtx).readUpdateIntervalMinutesSync()
                .coerceIn(
                    WeatherAlertSettings.MIN_UPDATE_INTERVAL_MINUTES,
                    WeatherAlertSettings.MAX_UPDATE_INTERVAL_MINUTES
                )
            val nextTriggerMillis = System.currentTimeMillis() + intervalMinutes * 60_000L
            val pendingIntent = autoUpdatePendingIntent(appCtx)
            alarmManager.cancel(pendingIntent)
            alarmManager.set(AlarmManager.RTC, nextTriggerMillis, pendingIntent)
        }

        fun cancelAutoUpdateAlarm(context: Context) {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(autoUpdatePendingIntent(appCtx))
        }

        private fun autoUpdatePendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, WeatherAppWidgetProvider::class.java).apply {
                action = ACTION_AUTO_UPDATE_TICK
            }
            return PendingIntent.getBroadcast(
                context,
                REQ_CODE_AUTO_UPDATE_TICK,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun syncSolarThemeAlarm(context: Context, snapshot: WidgetWeatherSnapshot?) {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val sunriseMins = SolarThemeResolver.parseMinutesOfDay(
                snapshot?.sunriseTime,
                SolarThemeResolver.DEFAULT_SUNRISE_MINUTES
            )
            val sunsetMins = SolarThemeResolver.parseMinutesOfDay(
                snapshot?.sunsetTime,
                SolarThemeResolver.DEFAULT_SUNSET_MINUTES
            )
            val nextTriggerMillis = computeNextSolarTransitionMillis(sunriseMins, sunsetMins)
            val pendingIntent = themeTickPendingIntent(appCtx)
            alarmManager.cancel(pendingIntent)
            // Use inexact set() to comply with Play Policy without SCHEDULE_EXACT_ALARM
            alarmManager.set(AlarmManager.RTC, nextTriggerMillis, pendingIntent)
        }

        fun cancelThemeScheduleAlarm(context: Context) {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(themeTickPendingIntent(appCtx))
        }

        private fun themeTickPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, WeatherAppWidgetProvider::class.java).apply {
                action = ACTION_THEME_TICK
            }
            return PendingIntent.getBroadcast(
                context,
                REQ_CODE_THEME_TICK,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun computeNextSolarTransitionMillis(sunriseMins: Int, sunsetMins: Int): Long {
            val now = Calendar.getInstance()
            val nowMillis = now.timeInMillis
            val targetMinutes = SolarThemeResolver.transitionMinutesOfDay(sunriseMins, sunsetMins)

            var earliestFuture = Long.MAX_VALUE
            for (totalMin in targetMinutes) {
                val h = totalMin / 60
                val m = totalMin % 60
                val candidate = (now.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 5)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= nowMillis) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                if (candidate.timeInMillis < earliestFuture) {
                    earliestFuture = candidate.timeInMillis
                }
            }
            return if (earliestFuture == Long.MAX_VALUE) nowMillis + 3_600_000L else earliestFuture
        }

        private fun renderWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            overrideOptions: Bundle? = null
        ) {
            val store = WeatherPreferencesStore(context)
            val snapshot = store.readWidgetSnapshotSync()
            val units = store.readUnitsSync()
            val config = store.readWidgetConfigSync()
            val options = overrideOptions ?: appWidgetManager.getAppWidgetOptions(appWidgetId)

            // Android 12+ (API 31+): supply exact per-size RemoteViews for every launcher dimension
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val sizes = readAppWidgetSizes(options)
                if (!sizes.isNullOrEmpty()) {
                    val sizeMap = LinkedHashMap<SizeF, RemoteViews>(sizes.size)
                    for (size in sizes) {
                        val w = if (size.width > 0f) size.width else 280f
                        val h = if (size.height > 0f) size.height else 128f
                        sizeMap[size] = buildRemoteViewsForSize(
                            context = context,
                            widthDp = w,
                            heightDp = h,
                            snapshot = snapshot,
                            units = units,
                            config = config
                        )
                    }
                    appWidgetManager.updateAppWidget(appWidgetId, RemoteViews(sizeMap))
                    return
                }
            }

            // Fallback for Android 7–11 or OEM launchers that omit OPTION_APPWIDGET_SIZES
            val (widthDp, heightDp) = resolveSingleWidgetSizeDp(context, options)
            val views = buildRemoteViewsForSize(
                context = context,
                widthDp = widthDp,
                heightDp = heightDp,
                snapshot = snapshot,
                units = units,
                config = config
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        @Suppress("DEPRECATION")
        private fun readAppWidgetSizes(options: Bundle): List<SizeF>? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
            } else {
                options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            }
        }

        private fun resolveSingleWidgetSizeDp(context: Context, options: Bundle): Pair<Float, Float> {
            val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)

            val widthDp = when {
                isLandscape && maxW > 0 -> maxW.toFloat()
                minW > 0 -> minW.toFloat()
                maxW > 0 -> maxW.toFloat()
                else -> 288f
            }
            // Conservatively bound height so OEM launchers (ColorOS/MIUI/OneUI) never clip the bottom row
            val heightDp = when {
                isLandscape && minH > 0 -> minH.toFloat()
                minH > 0 && maxH > 0 -> minOf(maxH, (minH * 1.18f).toInt()).toFloat()
                minH > 0 -> minH.toFloat()
                maxH > 0 -> maxH.toFloat()
                else -> 128f
            }
            return widthDp to heightDp
        }

        private fun buildRemoteViewsForSize(
            context: Context,
            widthDp: Float,
            heightDp: Float,
            snapshot: WidgetWeatherSnapshot?,
            units: WeatherUnits,
            config: WidgetDisplayConfig
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            val density = context.resources.displayMetrics.density

            // Reserve 6% vertical safety margin for OEM rounded-corner clipping & launcher frame insets
            val safeHeightDp = (heightDp * 0.94f).coerceAtLeast(64f)
            val safeWidthDp = widthDp.coerceAtLeast(160f)

            val wantsMetrics = config.showMetricsRow && config.selectedMetrics.isNotEmpty()
            val wantsFooter = if (snapshot != null) {
                config.showHighLow || config.showSunriseSunset
            } else {
                true
            }

            // Ultra-short 4x1 resize protection: hide optional rows only when height < 82dp
            val isUltraShort = safeHeightDp < 82f
            val showMetrics = wantsMetrics && !isUltraShort
            val showFooter = wantsFooter && safeHeightDp >= 78f

            val activeRowCount = 2 + (if (showMetrics) 1 else 0) + (if (showFooter) 1 else 0)
            val layout = computeResponsiveLayout(
                widthDp = safeWidthDp,
                heightDp = safeHeightDp,
                activeRowCount = activeRowCount
            )

            // Apply adaptive container padding
            val padHPx = (layout.padHDp * density).toInt()
            val padVPx = (layout.padVDp * density).toInt()
            views.setViewPadding(R.id.widget_content_container, padHPx, padVPx, padHPx, padVPx)

            // Use COMPLEX_UNIT_DIP calibrated to widget height/width so system font-size settings never clip
            views.setTextViewTextSize(R.id.widget_location, TypedValue.COMPLEX_UNIT_DIP, layout.locDp)
            views.setTextViewTextSize(R.id.widget_condition, TypedValue.COMPLEX_UNIT_DIP, layout.condDp)
            views.setTextViewTextSize(R.id.widget_temp, TypedValue.COMPLEX_UNIT_DIP, layout.tempDp)
            views.setTextViewTextSize(R.id.widget_aqi_summary, TypedValue.COMPLEX_UNIT_DIP, layout.aqiDp)
            views.setTextViewTextSize(R.id.widget_footer_summary, TypedValue.COMPLEX_UNIT_DIP, layout.footerDp)
            views.setTextViewTextSize(R.id.widget_solar_times, TypedValue.COMPLEX_UNIT_DIP, layout.footerDp)

            // Automatically resolve sky background in real time from sunrise to sunset + animated weather effect
            val nowCal = Calendar.getInstance()
            val nowMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
            val sunriseMinutes = SolarThemeResolver.parseMinutesOfDay(
                snapshot?.sunriseTime,
                SolarThemeResolver.DEFAULT_SUNRISE_MINUTES
            )
            val sunsetMinutes = SolarThemeResolver.parseMinutesOfDay(
                snapshot?.sunsetTime,
                SolarThemeResolver.DEFAULT_SUNSET_MINUTES
            )
            val resolvedTheme = SolarThemeResolver.resolveRealtimeTheme(
                nowMinutes = nowMinutes,
                sunriseMinutes = sunriseMinutes,
                sunsetMinutes = sunsetMinutes
            )
            val effectiveCode = snapshot?.weatherCode ?: 2
            val effectiveIsDay = snapshot?.isDay ?: (resolvedTheme != WidgetThemeStyle.OCEAN_NIGHT)
            val effect = WidgetWeatherBackdropRenderer.resolveEffect(effectiveCode, effectiveIsDay)
            val bgRes = WidgetWeatherBackdropRenderer.resolveBackgroundDrawableRes(resolvedTheme, effect)
            views.setImageViewResource(R.id.widget_bg_image, bgRes)

            val activeFxId = WidgetWeatherBackdropRenderer.resolveAnimationProgressBarId(effect)
            WidgetWeatherBackdropRenderer.allAnimationProgressBarIds.forEach { fxId ->
                views.setViewVisibility(
                    fxId,
                    if (fxId == activeFxId) View.VISIBLE else View.GONE
                )
            }

            // Open app on root tap
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                REQ_CODE_OPEN_APP,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)
            views.setViewVisibility(
                R.id.widget_condition,
                if (config.showConditionText) View.VISIBLE else View.GONE
            )

            // Bind weather data or placeholder
            if (snapshot != null) {
                bindSnapshot(
                    views = views,
                    s = snapshot,
                    units = units,
                    config = config,
                    layout = layout,
                    density = density,
                    showMetrics = showMetrics,
                    showFooter = showFooter
                )
            } else {
                views.setTextViewText(R.id.widget_location, VietnamCitiesCatalog.defaultLocation.name)
                views.setTextViewText(R.id.widget_condition, "Đang đồng bộ thời tiết")
                views.setTextViewText(R.id.widget_temp, "--°")
                views.setTextViewText(
                    R.id.widget_aqi_summary,
                    if (layout.compactAqiPrefix) "AQI: --" else "Chất lượng không khí: --"
                )
                views.setViewVisibility(
                    R.id.widget_aqi_summary,
                    if (config.showAqiSummary) View.VISIBLE else View.GONE
                )
                bindMetricSlots(views, null, units, config, layout, density, showMetrics)
                views.setViewVisibility(R.id.widget_spacer_2, if (showMetrics) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_spacer_3, if (showFooter) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_footer_row, if (showFooter) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.widget_footer_summary, "Thời tiết · Đang chờ dữ liệu")
                views.setViewVisibility(R.id.widget_footer_summary, View.VISIBLE)
                views.setTextViewText(R.id.widget_solar_times, "☀ 05:45–18:00")
                views.setViewVisibility(
                    R.id.widget_solar_times,
                    if (config.showSunriseSunset) View.VISIBLE else View.GONE
                )
                views.setImageViewResource(R.id.widget_weather_icon, R.drawable.ic_widget_partly_cloudy)
            }

            return views
        }

        private fun computeResponsiveLayout(
            widthDp: Float,
            heightDp: Float,
            activeRowCount: Int
        ): ResponsiveWidgetMetrics {
            val isNarrow = widthDp < 230f
            val isCompactWidth = widthDp < 276f
            val isWide = widthDp >= 320f

            val maxMetricSlots = when {
                widthDp < 200f -> 2
                widthDp < 236f -> 3
                else -> 4
            }

            // Height density buckets account for both available height AND how many rows are visible
            val effectivePerRow = heightDp / activeRowCount.coerceAtLeast(2)
            val isTightHeight = (activeRowCount >= 4 && heightDp < 126f) || effectivePerRow < 30f
            val isStandard4x2 = !isTightHeight && ((activeRowCount >= 4 && heightDp < 156f) || effectivePerRow < 39f)

            val padHDp = when {
                isNarrow -> 8f
                isCompactWidth -> 10f
                isWide -> 13f
                else -> 11f
            }
            val padVDp = when {
                isTightHeight -> 5f
                isStandard4x2 -> 7f
                else -> 10f
            }

            val locDp = when {
                isNarrow || isTightHeight -> 12.5f
                isStandard4x2 -> 14f
                else -> 15.5f
            }
            val condDp = when {
                isNarrow || isTightHeight -> 10.5f
                isStandard4x2 -> 11.5f
                else -> 13f
            }
            val tempDp = when {
                activeRowCount >= 4 && heightDp < 114f -> 23f
                activeRowCount >= 4 && heightDp < 130f -> 26f
                activeRowCount >= 4 && heightDp < 152f -> 29f
                activeRowCount == 3 && heightDp < 118f -> 28f
                activeRowCount == 3 && heightDp < 148f -> 33f
                activeRowCount <= 2 -> if (heightDp < 110f) 32f else 40f
                else -> 34f
            }
            val aqiDp = when {
                isNarrow || isTightHeight -> 10f
                isCompactWidth || isStandard4x2 -> 11.2f
                else -> 12.5f
            }
            val metricLabelDp = when {
                isNarrow || isTightHeight -> 8f
                isStandard4x2 -> 8.5f
                else -> 9.5f
            }
            val metricValueDp = when {
                isNarrow || isTightHeight -> 9.5f
                isStandard4x2 -> 10.5f
                else -> 11.5f
            }
            val chipPadVDp = when {
                isTightHeight -> 2f
                isStandard4x2 -> 3f
                else -> 4.5f
            }
            val chipPadHDp = if (isCompactWidth) 2f else 3.5f
            val footerDp = when {
                isNarrow || isTightHeight -> 8.8f
                isStandard4x2 -> 9.5f
                else -> 10.5f
            }

            return ResponsiveWidgetMetrics(
                padHDp = padHDp,
                padVDp = padVDp,
                locDp = locDp,
                condDp = condDp,
                tempDp = tempDp,
                aqiDp = aqiDp,
                metricLabelDp = metricLabelDp,
                metricValueDp = metricValueDp,
                chipPadHDp = chipPadHDp,
                chipPadVDp = chipPadVDp,
                footerDp = footerDp,
                maxMetricSlots = maxMetricSlots,
                compactAqiPrefix = widthDp < 272f,
                shortCondition = widthDp < 245f
            )
        }

        private fun bindSnapshot(
            views: RemoteViews,
            s: WidgetWeatherSnapshot,
            units: WeatherUnits,
            config: WidgetDisplayConfig,
            layout: ResponsiveWidgetMetrics,
            density: Float,
            showMetrics: Boolean,
            showFooter: Boolean
        ) {
            views.setTextViewText(R.id.widget_location, s.locationName)
            val conditionText = if (layout.shortCondition) {
                WeatherInterpreter.weatherShortVi(s.weatherCode, s.isDay)
            } else {
                WeatherInterpreter.weatherDescriptionVi(s.weatherCode, s.isDay)
            }
            views.setTextViewText(R.id.widget_condition, conditionText)
            views.setTextViewText(
                R.id.widget_temp,
                WeatherInterpreter.formatTemp(s.temperatureC, units.tempUnit)
            )
            views.setImageViewResource(R.id.widget_weather_icon, widgetIconRes(s.weatherCode, s.isDay))

            // Air Quality Summary right-aligned next to current temperature
            val aqiCategory = WeatherInterpreter.aqiCategoryVi(s.usAqi)
            val aqiLabel = if (layout.compactAqiPrefix) {
                "AQI: ${s.usAqi} · $aqiCategory"
            } else {
                "Chất lượng không khí: ${s.usAqi} · $aqiCategory"
            }
            views.setTextViewText(R.id.widget_aqi_summary, aqiLabel)
            views.setViewVisibility(
                R.id.widget_aqi_summary,
                if (config.showAqiSummary) View.VISIBLE else View.GONE
            )

            // Optional custom metric slots
            bindMetricSlots(views, s, units, config, layout, density, showMetrics)

            // Optional footer row: High/Low (left) + Sunrise-Sunset (right)
            val highLowText = if (config.showHighLow) {
                val high = WeatherInterpreter.formatTemp(s.tempMaxC, units.tempUnit)
                val low = WeatherInterpreter.formatTemp(s.tempMinC, units.tempUnit)
                "C:$high · T:$low"
            } else {
                ""
            }
            val showHighLow = highLowText.isNotEmpty()
            val showSolar = config.showSunriseSunset
            val renderFooter = showFooter && (showHighLow || showSolar)

            views.setViewVisibility(R.id.widget_spacer_2, if (showMetrics) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_spacer_3, if (renderFooter) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_footer_row, if (renderFooter) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_footer_summary, if (showHighLow) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_solar_times, if (showSolar) View.VISIBLE else View.GONE)

            if (showHighLow) {
                views.setTextViewText(R.id.widget_footer_summary, highLowText)
            }
            views.setTextViewText(R.id.widget_solar_times, "☀ ${s.sunriseTime}–${s.sunsetTime}")
        }

        private fun bindMetricSlots(
            views: RemoteViews,
            s: WidgetWeatherSnapshot?,
            units: WeatherUnits,
            config: WidgetDisplayConfig,
            layout: ResponsiveWidgetMetrics,
            density: Float,
            visible: Boolean
        ) {
            val metrics = config.selectedMetrics.take(layout.maxMetricSlots)
            if (!visible || metrics.isEmpty()) {
                views.setViewVisibility(R.id.widget_metrics_row, View.GONE)
                return
            }
            views.setViewVisibility(R.id.widget_metrics_row, View.VISIBLE)

            val chipPadHPx = (layout.chipPadHDp * density).toInt()
            val chipPadVPx = (layout.chipPadVDp * density).toInt()

            val slots = listOf(
                Triple(R.id.widget_metric_slot_1, R.id.widget_metric_label_1, R.id.widget_metric_value_1),
                Triple(R.id.widget_metric_slot_2, R.id.widget_metric_label_2, R.id.widget_metric_value_2),
                Triple(R.id.widget_metric_slot_3, R.id.widget_metric_label_3, R.id.widget_metric_value_3),
                Triple(R.id.widget_metric_slot_4, R.id.widget_metric_label_4, R.id.widget_metric_value_4)
            )

            slots.forEachIndexed { index, (slotId, labelId, valueId) ->
                val metric = metrics.getOrNull(index)
                if (metric == null) {
                    views.setViewVisibility(slotId, View.GONE)
                } else {
                    views.setViewVisibility(slotId, View.VISIBLE)
                    views.setViewPadding(slotId, chipPadHPx, chipPadVPx, chipPadHPx, chipPadVPx)
                    views.setTextViewTextSize(labelId, TypedValue.COMPLEX_UNIT_DIP, layout.metricLabelDp)
                    views.setTextViewTextSize(valueId, TypedValue.COMPLEX_UNIT_DIP, layout.metricValueDp)
                    views.setTextViewText(labelId, metric.shortLabel)
                    val (valText, valColor) = formatMetricForWidget(metric, s, units)
                    views.setTextViewText(valueId, valText)
                    views.setTextColor(valueId, valColor)
                }
            }
        }

        private fun formatMetricForWidget(
            metric: WidgetMetricType,
            s: WidgetWeatherSnapshot?,
            units: WeatherUnits
        ): Pair<String, Int> {
            if (s == null) return "--" to Color.parseColor("#FFFFFF")
            return when (metric) {
                WidgetMetricType.FEELS_LIKE ->
                    WeatherInterpreter.formatTemp(s.apparentTemperatureC, units.tempUnit) to Color.parseColor("#FFC145")
                WidgetMetricType.UV ->
                    String.format(Locale.US, "%.1f", s.uvIndex) to uvColorInt(s.uvIndex)
                WidgetMetricType.HUMIDITY ->
                    "${s.humidityPercent}%" to Color.parseColor("#7DD3FC")
                WidgetMetricType.AQI ->
                    "${s.usAqi}" to aqiColorInt(s.usAqi)
                WidgetMetricType.WIND ->
                    WeatherInterpreter.formatWind(s.windSpeedKmh, units.windUnit) to Color.parseColor("#5CE1B8")
                WidgetMetricType.PRESSURE ->
                    WeatherInterpreter.formatPressure(s.pressureMslHpa, units.pressureUnit) to Color.parseColor("#FFD166")
                WidgetMetricType.VISIBILITY ->
                    WeatherInterpreter.formatVisibilityKm(s.visibilityMeters) to Color.parseColor("#7DD3FC")
            }
        }

        private fun widgetIconRes(code: Int, isDay: Boolean): Int = when {
            code in listOf(95, 96, 99) -> R.drawable.ic_widget_storm
            code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82) -> R.drawable.ic_widget_rain
            !isDay && code in listOf(0, 1) -> R.drawable.ic_widget_night
            !isDay -> R.drawable.ic_widget_night_cloudy
            code == 0 -> R.drawable.ic_widget_sun
            code in listOf(1, 2) -> R.drawable.ic_widget_partly_cloudy
            code in listOf(3, 45, 48) -> R.drawable.ic_widget_cloud
            else -> R.drawable.ic_widget_partly_cloudy
        }

        private fun uvColorInt(uv: Double): Int = when {
            uv < 3.0 -> Color.parseColor("#4ADE80")
            uv < 6.0 -> Color.parseColor("#FACC15")
            uv < 8.0 -> Color.parseColor("#FB923C")
            uv < 11.0 -> Color.parseColor("#F87171")
            else -> Color.parseColor("#C084FC")
        }

        private fun aqiColorInt(aqi: Int): Int = when {
            aqi <= 50 -> Color.parseColor("#34D399")
            aqi <= 100 -> Color.parseColor("#FBBF24")
            aqi <= 150 -> Color.parseColor("#FB923C")
            aqi <= 200 -> Color.parseColor("#F87171")
            aqi <= 300 -> Color.parseColor("#C084FC")
            else -> Color.parseColor("#E11D48")
        }

        private data class ResponsiveWidgetMetrics(
            val padHDp: Float,
            val padVDp: Float,
            val locDp: Float,
            val condDp: Float,
            val tempDp: Float,
            val aqiDp: Float,
            val metricLabelDp: Float,
            val metricValueDp: Float,
            val chipPadHDp: Float,
            val chipPadVDp: Float,
            val footerDp: Float,
            val maxMetricSlots: Int,
            val compactAqiPrefix: Boolean,
            val shortCondition: Boolean
        )
    }
}
