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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DisasterType
import com.example.ui.components.Planetary3DCanvas
import com.example.viewmodel.TodayUiState
import kotlin.math.roundToInt

@Composable
fun CosmosScreen(
    uiState: TodayUiState,
    gravityX: Float,
    gravityY: Float,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focusEarthMoon by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }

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
                        Planetary3DCanvas(
                            planets = uiState.planetaryBodies,
                            earthRotationDeg = uiState.earthRotationDeg,
                            lunarAgeDays = uiState.daySpecialities.lunarAgeDays,
                            gravityX = gravityX,
                            gravityY = gravityY,
                            focusEarthMoon = focusEarthMoon,
                            zoomScale = zoomScale
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.48f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = if (focusEarthMoon) "Earth-Moon Live Rotation" else "J2000 Real-Time Solar System",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Drag to orbit · Tilt phone for 3D parallax",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !focusEarthMoon,
                                onClick = {
                                    onPlayClick()
                                    focusEarthMoon = false
                                },
                                label = { Text("Solar System") },
                                modifier = Modifier.testTag("mode_solar_system")
                            )
                            FilterChip(
                                selected = focusEarthMoon,
                                onClick = {
                                    onPlayClick()
                                    focusEarthMoon = true
                                },
                                label = { Text("Earth & Moon") },
                                modifier = Modifier.testTag("mode_earth_moon")
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = zoomScale,
                            onValueChange = { zoomScale = it },
                            valueRange = 0.7f..1.45f,
                            modifier = Modifier.width(105.dp)
                        )
                    }
                }
            }
        }

        // Lunar & Light Pollution Sky Quality Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sky, Moon & Light Pollution", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Lunar Phase: ${uiState.daySpecialities.lunarPhaseName} · ${uiState.daySpecialities.lunarIlluminationPercent}% illuminated (Age ${"%.1f".format(uiState.daySpecialities.lunarAgeDays)} d)",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Light Pollution: Bortle Class ${uiState.lightPollution.bortleClass} (${uiState.lightPollution.skyQualityLabel}) · SQM ${uiState.lightPollution.sqmMagArcsec2} mag/arcsec²",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Stargazing: ${uiState.lightPollution.stargazingCondition}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Live Planetary Positions Table
        item {
            Text(
                text = "Live Planetary Heliocentric Longitudes",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(uiState.planetaryBodies) { planet ->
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

        // Near-Earth Asteroids from JPL CAD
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
