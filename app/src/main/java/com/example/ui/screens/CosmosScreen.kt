package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.astro.PlanetaryAstronomyEngine
import com.example.model.DisasterType
import com.example.model.SensorTelemetry
import com.example.ui.components.MoonSkyTrackerCanvas
import com.example.ui.components.Planetary3DCanvas
import com.example.viewmodel.TodayUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CosmosScreen(
    uiState: TodayUiState,
    telemetry: SensorTelemetry,
    onRecenterGyro: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 0 = Solar System 3D, 1 = Earth & Moon 3D, 2 = Real-Time Moon Sky (GPS + Gyro)
    var viewMode by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    // Default 3.5 days/sec gives visible, smooth Keplerian planetary movement anchored to real J2000 UTC
    var timeScaleDaysPerSec by remember { mutableDoubleStateOf(3.5) }
    var simulatedInstant by remember { mutableStateOf(Instant.now()) }

    val moon = uiState.moonSkyPosition
    val simDateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy · hh:mm a", Locale.US) }
    val displayPlanets = remember(simulatedInstant, timeScaleDaysPerSec, uiState.planetaryBodies) {
        if (timeScaleDaysPerSec == 0.0) uiState.planetaryBodies
        else PlanetaryAstronomyEngine.computeSolarSystem(simulatedInstant)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF060810)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    ) {
                        if (viewMode == 2) {
                            MoonSkyTrackerCanvas(
                                moonPos = moon,
                                deviceAzimuthDeg = telemetry.compassHeadingDeg,
                                devicePitchDeg = telemetry.devicePitchDeg,
                                deviceRollDeg = telemetry.deviceRollDeg,
                                gyroX = telemetry.gyroX,
                                gyroY = telemetry.gyroY
                            )
                        } else {
                            Planetary3DCanvas(
                                planets = uiState.planetaryBodies,
                                earthRotationDeg = uiState.earthRotationDeg,
                                lunarAgeDays = uiState.daySpecialities.lunarAgeDays,
                                gyroYawDeg = telemetry.gyroYawDeg,
                                gyroPitchDeg = telemetry.gyroPitchDeg,
                                gyroRollDeg = telemetry.gyroRollDeg,
                                gravityX = telemetry.gravityX,
                                gravityY = telemetry.gravityY,
                                focusEarthMoon = viewMode == 1,
                                zoomScale = zoomScale,
                                timeScaleDaysPerSec = timeScaleDaysPerSec,
                                onSimulatedTimeUpdate = { simulatedInstant = it }
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = when (viewMode) {
                                        1 -> "Earth–Moon Live Gyroscope 3D"
                                        2 -> "Real-Time Moon Sky Place (GPS + Gyro)"
                                        else -> "Real-Time Keplerian 3D Orrery"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = if (viewMode == 2) {
                                        "Moon Az ${moon.azimuthDeg.roundToInt()}° ${moon.azimuthCardinal} · Alt ${moon.altitudeDeg.roundToInt()}° · Point phone to track"
                                    } else {
                                        val epochText = simulatedInstant.atZone(ZoneId.systemDefault()).format(simDateFmt)
                                        "$epochText · Pitch ${telemetry.gyroPitchDeg.roundToInt()}°"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }

                        if (viewMode != 2) {
                            FilledTonalButton(
                                onClick = onRecenterGyro,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .testTag("recenter_gyro_button")
                            ) {
                                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Recenter Gyro")
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = viewMode == 0,
                                onClick = {
                                    onPlayClick()
                                    viewMode = 0
                                },
                                label = { Text("Solar System") },
                                modifier = Modifier.testTag("mode_solar_system")
                            )
                            FilterChip(
                                selected = viewMode == 1,
                                onClick = {
                                    onPlayClick()
                                    viewMode = 1
                                },
                                label = { Text("Earth & Moon") },
                                modifier = Modifier.testTag("mode_earth_moon")
                            )
                            FilterChip(
                                selected = viewMode == 2,
                                onClick = {
                                    onPlayClick()
                                    viewMode = 2
                                },
                                label = { Text("Moon Place (GPS+Gyro)") },
                                modifier = Modifier.testTag("mode_moon_sky")
                            )
                        }

                        if (viewMode != 2) {
                            // Real-Time Keplerian Orbital Speed Controls
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0.0 to "1× True UTC",
                                    3.5 to "Live Orbit",
                                    15.0 to "15 d/s",
                                    90.0 to "3 mo/s"
                                ).forEach { (speed, label) ->
                                    FilterChip(
                                        selected = timeScaleDaysPerSec == speed,
                                        onClick = {
                                            onPlayClick()
                                            timeScaleDaysPerSec = speed
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("orbit_speed_${speed.toInt()}")
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Zoom", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                                Spacer(modifier = Modifier.width(10.dp))
                                Slider(
                                    value = zoomScale,
                                    onValueChange = { zoomScale = it },
                                    valueRange = 0.7f..1.45f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Real-Time Moon Place + Sky & Light Pollution Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Real-Time Moon Place & Sky Quality", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Sky Position (GPS): Azimuth ${"%.1f".format(moon.azimuthDeg)}° (${moon.azimuthCardinal}) · Altitude ${if (moon.altitudeDeg >= 0) "+" else ""}${"%.1f".format(moon.altitudeDeg)}°",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Phone Heading: ${telemetry.compassHeadingDeg.roundToInt()}° ${telemetry.compassCardinal} · Distance: ${moon.distanceKm} km",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Lunar Phase: ${moon.phaseName} · ${moon.illuminationPercent}% illuminated (Age ${"%.1f".format(moon.ageDays)} d)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Light Pollution: Bortle Class ${uiState.lightPollution.bortleClass} (${uiState.lightPollution.skyQualityLabel}) · SQM ${uiState.lightPollution.sqmMagArcsec2}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        item {
            Text(
                text = "Live Planetary Heliocentric Longitudes",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(displayPlanets) { planet ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(planet.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${planet.orbitAu} AU · Period ${planet.orbitalPeriodDays.roundToInt()} days",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val deg = ((Math.toDegrees(planet.angleRad) % 360.0) + 360.0) % 360.0
                    Text(
                        text = "${"%.2f".format(deg)}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        val asteroids = uiState.disasters.filter { it.type == DisasterType.ASTEROID }
        if (asteroids.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("☄️ Near-Earth Asteroid Tracker (JPL)", style = MaterialTheme.typography.titleMedium)
                        asteroids.forEach { ast ->
                            Text("${ast.title}: ${ast.description}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
