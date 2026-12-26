package com.example.alerts

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.DisasterAlert
import com.example.model.WeatherData
import com.example.model.WeatherType
import kotlin.math.roundToInt

object NotificationHelper {

    const val CHANNEL_SMART_DEPARTURE = "today_smart_departure"
    const val CHANNEL_DISASTER_EMERGENCY = "today_disaster_emergency"
    const val CHANNEL_GPS_MONITOR = "today_gps_monitor"

    private const val NOTIF_ID_DEPARTURE = 1001
    const val NOTIF_ID_DISASTER_ALARM = 2001
    const val NOTIF_ID_GPS_MONITOR = 3001

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val departureChannel = NotificationChannel(
            CHANNEL_SMART_DEPARTURE,
            "Smart Outdoor & Weather Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Automatic umbrella, hydration, and Stay Safe alerts when leaving home."
            enableVibration(true)
        }

        val emergencyChannel = NotificationChannel(
            CHANNEL_DISASTER_EMERGENCY,
            "Natural Disaster Emergency Alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Critical alerts for Tsunami, Hurricane, Thunder, Asteroid, Heavy Rain, and Earthquakes."
            enableVibration(true)
            setSound(null, null) // Managed directly by DisasterAlarmService on USAGE_ALARM stream
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val monitorChannel = NotificationChannel(
            CHANNEL_GPS_MONITOR,
            "Background Location & Traffic Guard",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps home-departure weather alerts and road traffic detection active."
        }

        manager.createNotificationChannel(departureChannel)
        manager.createNotificationChannel(emergencyChannel)
        manager.createNotificationChannel(monitorChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildSmartDepartureMessage(weather: WeatherData, useCelsius: Boolean): Pair<String, String>? {
        val isRainyOrHeavy = weather.weatherType == WeatherType.RAIN ||
            weather.weatherType == WeatherType.HEAVY_RAIN ||
            weather.weatherType == WeatherType.THUNDERSTORM ||
            weather.rainProbabilityPercent >= 45 ||
            weather.precipitationMm >= 0.2

        val isHotDay = weather.temperatureC >= 30.0 || weather.feelsLikeC >= 32.0
        val tempStr = if (useCelsius) {
            "${weather.temperatureC.roundToInt()}°C"
        } else {
            "${((weather.temperatureC * 9 / 5) + 32).roundToInt()}°F"
        }

        return when {
            isRainyOrHeavy && isHotDay -> {
                "Grab an umbrella & stay hydrated ☔💧" to
                    "Rain (${weather.rainProbabilityPercent}%) and $tempStr outside in ${weather.locationName}. Drink more water today & Stay Safe 🥰"
            }
            isRainyOrHeavy -> {
                "Grab an umbrella ☔" to
                    "${weather.conditionLabel} (${weather.rainProbabilityPercent}% rain chance) outside in ${weather.locationName}. Stay Safe 🥰"
            }
            isHotDay -> {
                "Drink more water today 💧" to
                    "It's warm outside ($tempStr, feels like ${weather.feelsLikeC.roundToInt()}°C) in ${weather.locationName}. Stay Safe 🥰"
            }
            weather.windGustKmh >= 40.0 -> {
                "Windy Weather Outside 🌬️" to
                    "Strong gusts (${weather.windGustKmh.roundToInt()} km/h) in ${weather.locationName}. Stay Safe 🥰"
            }
            else -> null
        }
    }

    fun showSmartDepartureNotification(
        context: Context,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_SMART_DEPARTURE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DEPARTURE, notification)
        }
    }

    fun buildDisasterEmergencyNotification(
        context: Context,
        alert: DisasterAlert
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val silenceIntent = Intent(context, DisasterAlarmService::class.java).apply {
            action = DisasterAlarmService.ACTION_SILENCE_ALARM
        }
        val pendingSilence = PendingIntent.getService(
            context,
            202,
            silenceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val distNote = alert.distanceKm?.let { " · ${it.roundToInt()} km away" } ?: ""
        val fullMessage = "${alert.type.emoji} ${alert.title}$distNote\n${alert.description}\nSource: ${alert.source} · Stay Safe!"

        return NotificationCompat.Builder(context, CHANNEL_DISASTER_EMERGENCY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("EMERGENCY ALARM: ${alert.type.label}")
            .setContentText("${alert.title}$distNote — ${alert.description}")
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullMessage))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingOpen)
            .addAction(0, "SILENCE ALARM", pendingSilence)
            .build()
    }

    fun buildGpsMonitorNotification(context: Context, statusText: String): Notification {
        val openIntent = Intent(context, MainActivity::class.java)
        val pendingOpen = PendingIntent.getActivity(
            context,
            301,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_GPS_MONITOR)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Today · Live Weather & Road Guard")
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(pendingOpen)
            .build()
    }
}
