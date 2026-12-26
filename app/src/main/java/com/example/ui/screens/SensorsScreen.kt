package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SensorTelemetry
import com.example.model.UserPreferences
import com.example.ui.components.GyroGravity3DCanvas
import com.example.viewmodel.TodayUiState
import kotlin.math.roundToInt

@Composable
fun SensorsScreen(
    telemetry: SensorTelemetry,
    uiState: TodayUiState,
    prefs: UserPreferences,
    onSetCurrentAsHome: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveHumidity = telemetry.hardwareHumidityPercent?.let {
        "${"%.1f".format(it)}% (HW)"
    } ?: "${uiState.weather.humidityPercent}% (Met)"

    val effectiveTemp = telemetry.hardwareAmbientTempC?.let {
        "${"%.1f".format(it)}°C (HW)"
    } ?: "${formatTemp(uiState.weather.temperatureC, prefs.useCelsius)} (Loc)"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live 3D Gyroscope & Gravity Attitude Visualizer
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(126.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        GyroGravity3DCanvas(
                            gravityX = telemetry.gravityX,
                            gravityY = telemetry.gravityY,
                            gravityZ = telemetry.gravityZ,
                            gyroX = telemetry.gyroX,
                            gyroY = telemetry.gyroY,
                            gyroZ = telemetry.gyroZ,
                            accentColor = MaterialTheme.colorScheme.primary,
                            surfaceColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Gyroscope & Gravity 3D", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Gravity: ${"%.2f".format(telemetry.gravityMagnitude)} m/s²",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "GVec: X ${"%.2f".format(telemetry.gravityX)} · Y ${"%.2f".format(telemetry.gravityY)} · Z ${"%.2f".format(telemetry.gravityZ)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Gyro: X ${"%.2f".format(telemetry.gyroX)} · Y ${"%.2f".format(telemetry.gyroY)} · Z ${"%.2f".format(telemetry.gyroZ)} rad/s",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 2. Optimized GPS, Altitude & Home Pinning
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Precision GPS & Altitude", style = MaterialTheme.typography.titleLarge)
                    }

                    SensorRow("Coordinates", "${"%.5f".format(telemetry.latitude)}, ${"%.5f".format(telemetry.longitude)}")
                    SensorRow("GPS Accuracy", if (telemetry.hasGpsFix) "±${"%.1f".format(telemetry.gpsAccuracyMeters)} m (${telemetry.locationProvider})" else "Waiting for fix")
                    SensorRow("GPS Altitude", "${"%.1f".format(telemetry.gpsAltitudeMeters)} m above sea level")
                    SensorRow(
                        "Barometric Altitude",
                        telemetry.barometricAltitudeMeters?.let { "${"%.1f".format(it)} m (${"%.1f".format(telemetry.pressureHpa)} hPa)" }
                            ?: "No barometer · Met ${uiState.weather.pressureHpa.roundToInt()} hPa"
                    )
                    SensorRow("Ground Speed", "${"%.1f".format(telemetry.speedMps * 3.6)} km/h · Bearing ${telemetry.bearingDeg.roundToInt()}°")
                    SensorRow(
                        "Home Geofence",
                        uiState.homeDistanceMeters?.let { d ->
                            val fmt = if (d >= 1000) "${"%.2f".format(d / 1000.0)} km" else "${d.roundToInt()} m"
                            "${prefs.homeLocationName} ($fmt away)"
                        } ?: prefs.homeLocationName
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onPlayClick()
                            onSetCurrentAsHome()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("set_home_location_button")
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pin Current Location as Home")
                    }
                }
            }
        }

        // 3. Atmosphere, Compass & Motion Telemetry
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Environment & Motion Sensors", style = MaterialTheme.typography.titleLarge)
                    }
                    SensorRow("Relative Humidity", effectiveHumidity)
                    SensorRow("Temperature", effectiveTemp)
                    SensorRow("Compass Heading", "${telemetry.compassHeadingDeg.roundToInt()}° ${telemetry.compassCardinal}")
                    SensorRow("Magnetometer", "X ${"%.1f".format(telemetry.magX)} · Y ${"%.1f".format(telemetry.magY)} · Z ${"%.1f".format(telemetry.magZ)} µT")
                    SensorRow("Accelerometer", "${"%.2f".format(telemetry.accelGForce)} G (${"%.2f".format(telemetry.accelX)}, ${"%.2f".format(telemetry.accelY)}, ${"%.2f".format(telemetry.accelZ)})")
                    SensorRow("Ambient Light", telemetry.ambientLightLux?.let { "${"%.1f".format(it)} lx" } ?: "Not available")
                    SensorRow("Proximity", telemetry.proximityCm?.let { "${"%.1f".format(it)} cm" } ?: "Not available")
                    SensorRow("Step Counter", telemetry.stepCount?.let { "${it.roundToInt()} steps" } ?: "Not available")
                    SensorRow("Battery Thermal", telemetry.batteryTempC?.let { "${"%.1f".format(it)} °C" } ?: "Not available")
                }
            }
        }

        // 4. Road & Vehicle Telemetry Details
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Road Traffic Sensor Fusion", style = MaterialTheme.typography.titleMedium)
                    }
                    SensorRow("Detected Road", "${uiState.traffic.roadName} (${uiState.traffic.roadClass})")
                    SensorRow("Vehicle Speed", "${"%.1f".format(uiState.traffic.currentSpeedKmh)} km/h / Limit ${uiState.traffic.speedLimitKmh} km/h")
                    SensorRow("Traffic State", uiState.traffic.congestionLevel.label)
                }
            }
        }

        // 5. All Physical Hardware Sensors Detected on Device
        item {
            Text(
                text = "Hardware Sensors Detected (${telemetry.allHardwareSensors.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(telemetry.allHardwareSensors) { sensor ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sensor.typeName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${sensor.name} · ${sensor.vendor}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = sensor.liveSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SensorRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
