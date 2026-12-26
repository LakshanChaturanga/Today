package com.example.sensors

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import com.example.model.HardwareSensorItem
import com.example.model.SensorTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt
import kotlin.math.sqrt

class DeviceSensorEngine(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val _telemetry = MutableStateFlow(SensorTelemetry())
    val telemetry: StateFlow<SensorTelemetry> = _telemetry.asStateFlow()

    private val gravityValues = FloatArray(3)
    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private var hasGravity = false
    private var hasAccel = false
    private var hasMag = false

    private val rotationMatrix = FloatArray(9)
    private val rvRotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    // Integrated Gyroscope orientation (degrees)
    private var lastGyroTimestampNs = 0L
    private var integratedYawDeg = 0f
    private var integratedPitchDeg = 26f
    private var integratedRollDeg = 0f

    private var isListening = false

    fun start() {
        if (isListening) return
        isListening = true
        lastGyroTimestampNs = 0L

        val allSensors = sensorManager.getSensorList(Sensor.TYPE_ALL)
        val hasGyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
        val hasGrav = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY) != null

        val sensorItems = allSensors.distinctBy { it.name to it.type }.map { sensor ->
            HardwareSensorItem(
                name = sensor.name,
                typeName = sensorTypeLabel(sensor.type),
                vendor = sensor.vendor,
                resolution = "%.4f".format(sensor.resolution),
                liveSummary = "Max: ${sensor.maximumRange} · ${sensor.power} mA"
            )
        }

        val batteryTemp = readBatteryTempC()

        _telemetry.update {
            it.copy(
                hasGyroscope = hasGyro,
                hasGravitySensor = hasGrav,
                batteryTempC = batteryTemp,
                allHardwareSensors = sensorItems
            )
        }

        val typesToRegister = listOf(
            Sensor.TYPE_GYROSCOPE to SensorManager.SENSOR_DELAY_GAME,
            Sensor.TYPE_ROTATION_VECTOR to SensorManager.SENSOR_DELAY_GAME,
            Sensor.TYPE_GRAVITY to SensorManager.SENSOR_DELAY_GAME,
            Sensor.TYPE_ACCELEROMETER to SensorManager.SENSOR_DELAY_UI,
            Sensor.TYPE_MAGNETIC_FIELD to SensorManager.SENSOR_DELAY_UI,
            Sensor.TYPE_PRESSURE to SensorManager.SENSOR_DELAY_NORMAL,
            Sensor.TYPE_RELATIVE_HUMIDITY to SensorManager.SENSOR_DELAY_NORMAL,
            Sensor.TYPE_AMBIENT_TEMPERATURE to SensorManager.SENSOR_DELAY_NORMAL,
            Sensor.TYPE_LIGHT to SensorManager.SENSOR_DELAY_UI,
            Sensor.TYPE_PROXIMITY to SensorManager.SENSOR_DELAY_UI,
            Sensor.TYPE_STEP_COUNTER to SensorManager.SENSOR_DELAY_NORMAL
        )

        for ((type, rate) in typesToRegister) {
            sensorManager.getDefaultSensor(type)?.let { sensor ->
                sensorManager.registerListener(this, sensor, rate)
            }
        }
    }

    fun stop() {
        if (!isListening) return
        isListening = false
        lastGyroTimestampNs = 0L
        sensorManager.unregisterListener(this)
    }

    fun recenterGyro() {
        integratedYawDeg = 0f
        integratedPitchDeg = 26f
        integratedRollDeg = 0f
        _telemetry.update {
            it.copy(
                gyroYawDeg = integratedYawDeg,
                gyroPitchDeg = integratedPitchDeg,
                gyroRollDeg = integratedRollDeg
            )
        }
    }

    fun updateLocationTelemetry(
        lat: Double,
        lon: Double,
        accuracyM: Float,
        altitudeM: Double,
        speedMps: Float,
        bearingDeg: Float,
        provider: String
    ) {
        _telemetry.update {
            it.copy(
                latitude = lat,
                longitude = lon,
                gpsAccuracyMeters = accuracyM,
                gpsAltitudeMeters = altitudeM,
                speedMps = speedMps,
                bearingDeg = bearingDeg,
                locationProvider = provider,
                hasGpsFix = true,
                batteryTempC = readBatteryTempC()
            )
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                val gx = event.values[0]
                val gy = event.values[1]
                val gz = event.values[2]
                if (lastGyroTimestampNs != 0L) {
                    val dtSec = ((event.timestamp - lastGyroTimestampNs) * 1e-9f).coerceIn(0f, 0.1f)
                    // Deadband tiny sensor noise < 0.015 rad/s for rock-steady minimal display
                    val dx = if (kotlin.math.abs(gx) > 0.015f) Math.toDegrees((gx * dtSec).toDouble()).toFloat() else 0f
                    val dy = if (kotlin.math.abs(gy) > 0.015f) Math.toDegrees((gy * dtSec).toDouble()).toFloat() else 0f
                    val dz = if (kotlin.math.abs(gz) > 0.015f) Math.toDegrees((gz * dtSec).toDouble()).toFloat() else 0f

                    integratedPitchDeg = (integratedPitchDeg - dx).coerceIn(-80f, 85f)
                    integratedYawDeg = (integratedYawDeg + dy) % 360f
                    integratedRollDeg = (integratedRollDeg + dz).coerceIn(-60f, 60f)
                }
                lastGyroTimestampNs = event.timestamp
                _telemetry.update {
                    it.copy(
                        gyroX = gx,
                        gyroY = gy,
                        gyroZ = gz,
                        gyroYawDeg = integratedYawDeg,
                        gyroPitchDeg = integratedPitchDeg,
                        gyroRollDeg = integratedRollDeg,
                        hasGyroscope = true
                    )
                }
            }

            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rvRotationMatrix, event.values)
                SensorManager.getOrientation(rvRotationMatrix, orientationAngles)
                val azimuth = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
                // Pitch in device upright orientation: -90° = vertical upright, 0° = flat on table
                val pitchUpDeg = (-Math.toDegrees(orientationAngles[1].toDouble())).toFloat()
                val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

                _telemetry.update {
                    it.copy(
                        compassHeadingDeg = azimuth,
                        compassCardinal = cardinalDirection(azimuth),
                        devicePitchDeg = pitchUpDeg,
                        deviceRollDeg = rollDeg
                    )
                }
            }

            Sensor.TYPE_GRAVITY -> {
                System.arraycopy(event.values, 0, gravityValues, 0, 3)
                hasGravity = true
                val mag = sqrt(
                    event.values[0] * event.values[0] +
                        event.values[1] * event.values[1] +
                        event.values[2] * event.values[2]
                )
                _telemetry.update {
                    it.copy(
                        gravityX = event.values[0],
                        gravityY = event.values[1],
                        gravityZ = event.values[2],
                        gravityMagnitude = mag,
                        hasGravitySensor = true
                    )
                }
                updateCompassFallback()
            }

            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, accelValues, 0, 3)
                hasAccel = true
                val totalMag = sqrt(
                    event.values[0] * event.values[0] +
                        event.values[1] * event.values[1] +
                        event.values[2] * event.values[2]
                )
                _telemetry.update {
                    it.copy(
                        accelX = event.values[0],
                        accelY = event.values[1],
                        accelZ = event.values[2],
                        accelGForce = totalMag / SensorManager.GRAVITY_EARTH
                    )
                }
                if (!hasGravity) {
                    updateCompassFallback()
                }
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magValues, 0, 3)
                hasMag = true
                _telemetry.update {
                    it.copy(
                        magX = event.values[0],
                        magY = event.values[1],
                        magZ = event.values[2]
                    )
                }
                updateCompassFallback()
            }

            Sensor.TYPE_PRESSURE -> {
                val hpa = event.values[0]
                val baroAlt = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, hpa).toDouble()
                _telemetry.update {
                    it.copy(
                        pressureHpa = hpa,
                        barometricAltitudeMeters = baroAlt
                    )
                }
            }

            Sensor.TYPE_RELATIVE_HUMIDITY -> {
                _telemetry.update { it.copy(hardwareHumidityPercent = event.values[0]) }
            }

            Sensor.TYPE_AMBIENT_TEMPERATURE -> {
                _telemetry.update { it.copy(hardwareAmbientTempC = event.values[0]) }
            }

            Sensor.TYPE_LIGHT -> {
                _telemetry.update { it.copy(ambientLightLux = event.values[0]) }
            }

            Sensor.TYPE_PROXIMITY -> {
                _telemetry.update { it.copy(proximityCm = event.values[0]) }
            }

            Sensor.TYPE_STEP_COUNTER -> {
                _telemetry.update { it.copy(stepCount = event.values[0]) }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun updateCompassFallback() {
        val baseAccel = if (hasGravity) gravityValues else if (hasAccel) accelValues else return
        if (!hasMag) return
        if (SensorManager.getRotationMatrix(rotationMatrix, null, baseAccel, magValues)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val azimuthDeg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
            val pitchUpDeg = (-Math.toDegrees(orientationAngles[1].toDouble())).toFloat()
            val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
            _telemetry.update {
                it.copy(
                    compassHeadingDeg = azimuthDeg,
                    compassCardinal = cardinalDirection(azimuthDeg),
                    devicePitchDeg = pitchUpDeg,
                    deviceRollDeg = rollDeg
                )
            }
        }
    }

    private fun readBatteryTempC(): Float? {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        return if (tenths != Int.MIN_VALUE) tenths / 10f else null
    }

    private fun cardinalDirection(deg: Float): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = ((deg / 45f).roundToInt()) % 8
        return dirs[idx]
    }

    private fun sensorTypeLabel(type: Int): String = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_LIGHT -> "Ambient Light"
        Sensor.TYPE_PRESSURE -> "Barometer"
        Sensor.TYPE_PROXIMITY -> "Proximity"
        Sensor.TYPE_GRAVITY -> "Gravity"
        Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Accel"
        Sensor.TYPE_ROTATION_VECTOR -> "Rotation Vector"
        Sensor.TYPE_RELATIVE_HUMIDITY -> "Humidity"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient Temp"
        Sensor.TYPE_STEP_COUNTER -> "Step Counter"
        Sensor.TYPE_STEP_DETECTOR -> "Step Detector"
        Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game Rotation"
        Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant Motion"
        else -> "Sensor #$type"
    }
}
