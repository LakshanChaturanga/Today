package com.example.alerts

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.IBinder
import android.os.VibrationEffect
import android.os.VibratorManager
import com.example.R
import com.example.model.AlertSeverity
import com.example.model.DisasterAlert
import com.example.model.DisasterType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DisasterAlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var previousAlarmVolume: Int? = null
    private var audioManager: AudioManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SILENCE_ALARM -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_TRIGGER_ALARM, null -> {
                val typeName = intent?.getStringExtra(EXTRA_TYPE) ?: DisasterType.TSUNAMI.name
                val disasterType = runCatching { DisasterType.valueOf(typeName) }.getOrDefault(DisasterType.TSUNAMI)
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: disasterType.label
                val description = intent?.getStringExtra(EXTRA_DESC) ?: "Take immediate protective action."
                val source = intent?.getStringExtra(EXTRA_SOURCE) ?: "Today Emergency System"
                val distance = intent?.getDoubleExtra(EXTRA_DISTANCE_KM, -1.0)?.takeIf { it >= 0.0 }
                val isSimulated = intent?.getBooleanExtra(EXTRA_SIMULATED, false) ?: false

                val alert = DisasterAlert(
                    id = "active_alarm_${System.currentTimeMillis()}",
                    type = disasterType,
                    title = title,
                    description = description,
                    severity = AlertSeverity.EMERGENCY,
                    distanceKm = distance,
                    source = source,
                    timestampMs = System.currentTimeMillis(),
                    isSimulatedTest = isSimulated
                )

                _activeEmergencyAlert.value = alert
                val notification = NotificationHelper.buildDisasterEmergencyNotification(this, alert)
                startForeground(NotificationHelper.NOTIF_ID_DISASTER_ALARM, notification)

                startAlarmAudio()
                startEmergencyVibration()
            }
        }
        return START_NOT_STICKY
    }

    private fun startAlarmAudio() {
        stopAlarmAudioOnly()
        audioManager = getSystemService(AudioManager::class.java)
        audioManager?.let { am ->
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            previousAlarmVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            // Boost alarm stream to 85% for clear audibility without distortion
            am.setStreamVolume(AudioManager.STREAM_ALARM, (maxVol * 0.85f).toInt().coerceAtLeast(1), 0)
        }

        try {
            val afd = resources.openRawResourceFd(R.raw.disaster_alarm) ?: return
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            // Safe fallback in headless unit test environments
        }
    }

    private fun startEmergencyVibration() {
        runCatching {
            val vm = getSystemService(VibratorManager::class.java)
            val pattern = longArrayOf(0, 450, 200, 450, 200, 700, 350)
            val effect = VibrationEffect.createWaveform(pattern, 0)
            vm?.defaultVibrator?.vibrate(effect)
        }
    }

    private fun stopAlarmAudioOnly() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
        previousAlarmVolume?.let { prev ->
            runCatching { audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0) }
        }
        previousAlarmVolume = null
    }

    private fun stopAlarmAndSelf() {
        stopAlarmAudioOnly()
        runCatching {
            getSystemService(VibratorManager::class.java)?.defaultVibrator?.cancel()
        }
        _activeEmergencyAlert.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAlarmAudioOnly()
        runCatching {
            getSystemService(VibratorManager::class.java)?.defaultVibrator?.cancel()
        }
        _activeEmergencyAlert.value = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.alerts.ACTION_TRIGGER_ALARM"
        const val ACTION_SILENCE_ALARM = "com.example.alerts.ACTION_SILENCE_ALARM"
        private const val EXTRA_TYPE = "extra_type"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_DESC = "extra_desc"
        private const val EXTRA_SOURCE = "extra_source"
        private const val EXTRA_DISTANCE_KM = "extra_distance_km"
        private const val EXTRA_SIMULATED = "extra_simulated"

        private val _activeEmergencyAlert = MutableStateFlow<DisasterAlert?>(null)
        val activeEmergencyAlert: StateFlow<DisasterAlert?> = _activeEmergencyAlert.asStateFlow()

        fun trigger(context: Context, alert: DisasterAlert) {
            val intent = Intent(context, DisasterAlarmService::class.java).apply {
                action = ACTION_TRIGGER_ALARM
                putExtra(EXTRA_TYPE, alert.type.name)
                putExtra(EXTRA_TITLE, alert.title)
                putExtra(EXTRA_DESC, alert.description)
                putExtra(EXTRA_SOURCE, alert.source)
                putExtra(EXTRA_DISTANCE_KM, alert.distanceKm ?: -1.0)
                putExtra(EXTRA_SIMULATED, alert.isSimulatedTest)
            }
            context.startForegroundService(intent)
        }

        fun silence(context: Context) {
            val intent = Intent(context, DisasterAlarmService::class.java).apply {
                action = ACTION_SILENCE_ALARM
            }
            context.startService(intent)
        }
    }
}
