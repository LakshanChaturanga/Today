package com.example.location

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.TodayApplication
import com.example.alerts.NotificationHelper
import com.example.data.TodayDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LocationMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private val repository = TodayDataRepository()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(
            NotificationHelper.NOTIF_ID_GPS_MONITOR,
            NotificationHelper.buildGpsMonitorNotification(this, "Monitoring home departure & severe weather")
        )

        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val app = application as TodayApplication
            val tracker = OptimizedGpsTracker(this@LocationMonitorService)
            tracker.locationUpdatesFlow().collectLatest { loc ->
                val prefs = app.preferencesRepository.preferencesFlow.first()
                val homeLat = prefs.homeLatitude ?: return@collectLatest
                val homeLon = prefs.homeLongitude ?: return@collectLatest
                if (!prefs.autoDepartureAlerts) return@collectLatest

                val distM = OptimizedGpsTracker.distanceMeters(loc.latitude, loc.longitude, homeLat, homeLon)
                val cooldownElapsed = System.currentTimeMillis() - prefs.lastDepartureAlertEpochMs > 3 * 60 * 60 * 1000L

                if (distM > 150.0 && cooldownElapsed) {
                    val place = tracker.reverseGeocode(loc.latitude, loc.longitude)
                    val bundle = repository.fetchLiveEnvironment(loc.latitude, loc.longitude, place.displayName, place.countryCode)
                    val msg = NotificationHelper.buildSmartDepartureMessage(bundle.weather, prefs.useCelsius)
                    if (msg != null) {
                        NotificationHelper.showSmartDepartureNotification(this@LocationMonitorService, msg.first, msg.second)
                        app.preferencesRepository.recordDepartureAlertSent(System.currentTimeMillis())
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.location.ACTION_START_MONITOR"
        const val ACTION_STOP = "com.example.location.ACTION_STOP_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, LocationMonitorService::class.java).apply {
                action = ACTION_START
            }
            runCatching { context.startForegroundService(intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocationMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
