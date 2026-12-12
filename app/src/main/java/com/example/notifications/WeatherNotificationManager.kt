package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.FullWeatherReport
import com.example.model.WeatherAlertSettings
import com.example.model.WeatherInterpreter
import com.example.model.WeatherUnits
import com.example.update.RemoteReleaseInfo
import java.util.Calendar
import java.util.Locale

class WeatherNotificationManager(private val context: Context) {

    private var lastAlertSignature: String? = null

    init {
        ensureChannels()
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val realtimeChannel = NotificationChannel(
            CHANNEL_REALTIME,
            "Thời tiết theo thời gian thực",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Hiển thị thông báo liên tục với nhiệt độ và chất lượng không khí trực tiếp."
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Cảnh báo & Dự báo thời tiết",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Cảnh báo mưa, thời tiết khắc nghiệt, thông báo chuyến đi và dự báo hằng ngày."
        }

        manager.createNotificationChannel(realtimeChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    fun showOrUpdateRealtimeNotification(report: FullWeatherReport, units: WeatherUnits) {
        if (!hasNotificationPermission()) return

        val cur = report.current
        val temp = WeatherInterpreter.formatTemp(cur.temperatureC, units.tempUnit, includeUnit = true)
        val feels = WeatherInterpreter.formatTemp(cur.apparentTemperatureC, units.tempUnit)
        val cond = WeatherInterpreter.weatherDescriptionVi(cur.weatherCode, cur.isDay)
        val aqi = report.airQuality.usAqi
        val aqiLabel = WeatherInterpreter.aqiCategoryVi(aqi)

        val title = "$temp · ${report.location.name} · $cond"
        val body = "Cảm nhận $feels · UV ${String.format(Locale.US, "%.1f", cur.uvIndex)} · Độ ẩm ${cur.humidityPercent}% · AQI $aqi ($aqiLabel)"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REALTIME)
            .setSmallIcon(R.drawable.ic_widget_sun)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REALTIME, notification)
        }
    }

    fun cancelRealtimeNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_REALTIME)
        }
    }

    fun evaluateAndDispatchAlerts(
        report: FullWeatherReport,
        settings: WeatherAlertSettings,
        units: WeatherUnits
    ) {
        if (!hasNotificationPermission()) return

        val cur = report.current
        val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        // 1. Severe weather alert check
        if (settings.severeWeatherAlert) {
            val severeReason = when {
                cur.weatherCode in listOf(95, 96, 99) -> "Đang có mưa dông kèm sấm sét"
                cur.weatherCode in listOf(65, 82) -> "Cảnh báo mưa rất to"
                cur.windGustsKmh >= 45.0 -> "Gió giật mạnh ${WeatherInterpreter.formatWind(cur.windGustsKmh, units.windUnit)}"
                cur.uvIndex >= 11.0 -> "Chỉ số UV cực kỳ cao (${String.format(Locale.US, "%.1f", cur.uvIndex)})"
                report.airQuality.usAqi >= 151 -> "Chất lượng không khí xấu (AQI ${report.airQuality.usAqi})"
                else -> null
            }
            if (severeReason != null) {
                val sig = "severe_${report.location.id}_${nowHour}_$severeReason"
                if (sig != lastAlertSignature) {
                    lastAlertSignature = sig
                    postAlert(
                        id = NOTIFICATION_ID_SEVERE,
                        title = "Cảnh báo thời tiết · ${report.location.name}",
                        message = "$severeReason. Hãy chú ý an toàn khi di chuyển ngoài trời."
                    )
                }
            }
        }

        // 2. Rain alert within configured hours
        if (settings.rainAlertEnabled && isHourInWindow(nowHour, settings.rainAlertStartHour, settings.rainAlertEndHour)) {
            val upcomingRain = report.hourly.take(3).maxOfOrNull { it.precipitationProbability } ?: 0
            val rainingNow = cur.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)
            if (rainingNow || upcomingRain >= 60) {
                val sig = "rain_${report.location.id}_$nowHour"
                if (sig != lastAlertSignature) {
                    lastAlertSignature = sig
                    val msg = if (rainingNow) {
                        "Hiện đang có mưa tại ${report.location.name}. Nhớ mang theo áo mưa hoặc ô."
                    } else {
                        "Khả năng mưa $upcomingRain% trong vài giờ tới tại ${report.location.name}."
                    }
                    postAlert(
                        id = NOTIFICATION_ID_RAIN,
                        title = "Cảnh báo mưa · ${report.location.name}",
                        message = msg
                    )
                }
            }
        }
    }

    private fun isHourInWindow(hour: Int, start: Int, end: Int): Boolean {
        return if (start <= end) {
            hour in start..end
        } else {
            hour >= start || hour <= end
        }
    }

    fun notifyAppUpdateAvailable(release: RemoteReleaseInfo) {
        if (!hasNotificationPermission()) return
        val buildPart = release.versionCode?.let { " (Build $it)" }.orEmpty()
        postAlert(
            id = NOTIFICATION_ID_APP_UPDATE,
            title = "Có bản cập nhật mới v${release.versionName}$buildPart",
            message = "Bản cập nhật từ ${release.sourceLabel} đã sẵn sàng. Chạm để tải và cài đặt ngay trên điện thoại."
        )
    }

    private fun postAlert(id: Int, title: String, message: String) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_widget_rain)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    companion object {
        private const val CHANNEL_REALTIME = "thoitiet_vn_realtime"
        private const val CHANNEL_ALERTS = "thoitiet_vn_alerts"
        private const val NOTIFICATION_ID_REALTIME = 4101
        private const val NOTIFICATION_ID_RAIN = 4102
        private const val NOTIFICATION_ID_SEVERE = 4103
        private const val NOTIFICATION_ID_APP_UPDATE = 4104
    }
}
