package com.example.widget

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.example.data.WeatherPreferencesStore
import com.example.model.SolarThemeResolver
import java.util.Calendar

enum class WeatherAppIconVariant(
    val fullClassName: String,
    val isDefaultInManifest: Boolean = false
) {
    PARTLY_CLOUDY("com.example.LauncherPartlyCloudy", isDefaultInManifest = true),
    SUNNY("com.example.LauncherSunny"),
    CLOUDY("com.example.LauncherCloudy"),
    RAIN("com.example.LauncherRain"),
    STORM("com.example.LauncherStorm"),
    NIGHT_CLEAR("com.example.LauncherNightClear"),
    NIGHT_CLOUDY("com.example.LauncherNightCloudy")
}

object DynamicAppIconManager {
    private const val TAG = "DynamicAppIconManager"
    private const val PREFS_NAME = "thoi_tiet_dynamic_icon_prefs"
    private const val KEY_DESIRED_VARIANT = "desired_icon_variant"
    private const val KEY_LAST_APPLIED_VARIANT = "last_applied_icon_variant"

    /**
     * Resolves the exact real-time app icon variant from WMO weather code, day/night flag,
     * and optional real-time sunrise/sunset clock bounds.
     */
    fun resolveVariant(
        weatherCode: Int,
        isDay: Boolean,
        sunriseTime: String? = null,
        sunsetTime: String? = null,
        useLiveSolarClock: Boolean = false
    ): WeatherAppIconVariant {
        val effectiveIsDay = if (useLiveSolarClock && !sunriseTime.isNullOrBlank() && !sunsetTime.isNullOrBlank()) {
            val cal = Calendar.getInstance()
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val sunriseMinutes = SolarThemeResolver.parseMinutesOfDay(
                sunriseTime,
                SolarThemeResolver.DEFAULT_SUNRISE_MINUTES
            )
            val sunsetMinutes = SolarThemeResolver.parseMinutesOfDay(
                sunsetTime,
                SolarThemeResolver.DEFAULT_SUNSET_MINUTES
            )
            nowMinutes in sunriseMinutes until sunsetMinutes
        } else {
            isDay
        }

        return when {
            weatherCode in listOf(95, 96, 99) -> WeatherAppIconVariant.STORM
            weatherCode in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82) -> WeatherAppIconVariant.RAIN
            !effectiveIsDay && weatherCode in listOf(0, 1) -> WeatherAppIconVariant.NIGHT_CLEAR
            !effectiveIsDay -> WeatherAppIconVariant.NIGHT_CLOUDY
            weatherCode == 0 -> WeatherAppIconVariant.SUNNY
            weatherCode in listOf(1, 2) -> WeatherAppIconVariant.PARTLY_CLOUDY
            weatherCode in listOf(3, 45, 48) -> WeatherAppIconVariant.CLOUDY
            else -> WeatherAppIconVariant.PARTLY_CLOUDY
        }
    }

    /**
     * Stages the desired icon while the app is in foreground so switching occurs cleanly
     * when the user leaves the app (onStop) without killing or flickering the active Activity.
     */
    fun stageForWeather(
        context: Context,
        weatherCode: Int,
        isDay: Boolean,
        sunriseTime: String? = null,
        sunsetTime: String? = null
    ) {
        val appCtx = context.applicationContext
        val variant = resolveVariant(
            weatherCode = weatherCode,
            isDay = isDay,
            sunriseTime = sunriseTime,
            sunsetTime = sunsetTime,
            useLiveSolarClock = false
        )
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DESIRED_VARIANT, variant.name)
            .apply()
    }

    /**
     * Applies any staged weather icon change right when MainActivity moves to background (onStop).
     * Also cross-checks the latest persisted weather snapshot against the live sunrise/sunset clock.
     */
    fun applyPendingOnAppBackground(context: Context) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stagedName = prefs.getString(KEY_DESIRED_VARIANT, null)
        val stagedVariant = stagedName?.let { name ->
            WeatherAppIconVariant.entries.firstOrNull { it.name == name }
        }

        val target = stagedVariant ?: run {
            val snapshot = WeatherPreferencesStore(appCtx).readWidgetSnapshotSync() ?: return
            resolveVariant(
                weatherCode = snapshot.weatherCode,
                isDay = snapshot.isDay,
                sunriseTime = snapshot.sunriseTime,
                sunsetTime = snapshot.sunsetTime,
                useLiveSolarClock = true
            )
        }
        applyVariantNow(appCtx, target)
    }

    /**
     * Immediately switches the launcher icon from background jobs (AlarmManager / Widget refresh).
     */
    fun syncImmediatelyForWeather(
        context: Context,
        weatherCode: Int,
        isDay: Boolean,
        sunriseTime: String? = null,
        sunsetTime: String? = null,
        useLiveSolarClock: Boolean = false
    ) {
        val appCtx = context.applicationContext
        val variant = resolveVariant(
            weatherCode = weatherCode,
            isDay = isDay,
            sunriseTime = sunriseTime,
            sunsetTime = sunsetTime,
            useLiveSolarClock = useLiveSolarClock
        )
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DESIRED_VARIANT, variant.name)
            .apply()
        applyVariantNow(appCtx, variant)
    }

    /**
     * Re-evaluates the latest stored weather snapshot using the current clock (for sunrise/sunset ticks).
     */
    fun syncImmediatelyFromLatestSnapshot(context: Context) {
        val appCtx = context.applicationContext
        val snapshot = WeatherPreferencesStore(appCtx).readWidgetSnapshotSync() ?: return
        syncImmediatelyForWeather(
            context = appCtx,
            weatherCode = snapshot.weatherCode,
            isDay = snapshot.isDay,
            sunriseTime = snapshot.sunriseTime,
            sunsetTime = snapshot.sunsetTime,
            useLiveSolarClock = true
        )
    }

    private fun applyVariantNow(context: Context, target: WeatherAppIconVariant) {
        val appCtx = context.applicationContext
        val pm = appCtx.packageManager
        val pkgName = appCtx.packageName

        try {
            // Check if target is already the sole effectively-enabled launcher alias
            val targetAlreadySoleActive = WeatherAppIconVariant.entries.all { candidate ->
                val state = pm.getComponentEnabledSetting(ComponentName(pkgName, candidate.fullClassName))
                val isEffectivelyEnabled = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && candidate.isDefaultInManifest)
                if (candidate == target) isEffectivelyEnabled else !isEffectivelyEnabled
            }
            if (targetAlreadySoleActive) {
                appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_APPLIED_VARIANT, target.name)
                    .apply()
                return
            }

            // Step 1: Enable the target alias FIRST so the launcher never sees 0 enabled icons
            val targetCn = ComponentName(pkgName, target.fullClassName)
            pm.setComponentEnabledSetting(
                targetCn,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            // Step 2: Explicitly disable every other alias (including the manifest-default alias)
            for (candidate in WeatherAppIconVariant.entries) {
                if (candidate == target) continue
                val cn = ComponentName(pkgName, candidate.fullClassName)
                val currentState = pm.getComponentEnabledSetting(cn)
                if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        cn,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }

            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_APPLIED_VARIANT, target.name)
                .apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to switch dynamic launcher icon to ${target.name}", e)
        }
    }
}
