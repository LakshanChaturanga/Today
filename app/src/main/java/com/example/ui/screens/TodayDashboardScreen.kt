package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AlertSeverity
import com.example.model.TrafficLevel
import com.example.model.UmbrellaStatus
import com.example.model.UserPreferences
import com.example.ui.components.Planetary3DCanvas
import com.example.ui.components.WeatherDioramaCanvas
import com.example.viewmodel.TodayUiState
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayDashboardScreen(
    uiState: TodayUiState,
    prefs: UserPreferences,
    isDarkTheme: Boolean,
    hardwareHumidity: Float?,
    gravityX: Float,
    gravityY: Float,
    onRequestLocationPermission: () -> Unit,
    onRefresh: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenCosmos: () -> Unit,
    onOpenAlerts: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")

    val tempDisplay = formatTemp(uiState.weather.temperatureC, prefs.useCelsius)
    val feelsDisplay = formatTemp(uiState.weather.feelsLikeC, prefs.useCelsius)
    val displayHumidity = hardwareHumidity?.roundToInt() ?: uiState.weather.humidityPercent

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Location permission prompt if needed
        if (!uiState.hasLocationPermission) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable Precision GPS",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "For hyper-accurate weather, road traffic, and smart departure alerts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = {
                                onPlayClick()
                                onRequestLocationPermission()
                            },
                            modifier = Modifier.testTag("enable_gps_button")
                        ) {
                            Text("Enable")
                        }
                    }
                }
            }
        }

        // 1. Minimalist Hero Clock + 3D Animated Weather Diorama
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                ) {
                    WeatherDioramaCanvas(
                        weatherType = uiState.weather.weatherType,
                        windSpeedKmh = uiState.weather.windSpeedKmh,
                        cloudCoverPercent = uiState.weather.cloudCoverPercent,
                        isDaylight = uiState.weather.isDaylight,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Gradient scrim for crisp legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.34f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.56f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Row: Location Pill + Refresh
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.38f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = uiState.weather.locationName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 210.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    onPlayClick()
                                    onRefresh()
                                },
                                modifier = Modifier.testTag("refresh_weather_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_data),
                                    tint = Color.White
                                )
                            }
                        }

                        // Center: Hyper-accurate Real-Time Clock & Date
                        Column {
                            Text(
                                text = uiState.now.format(timeFormatter),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 50.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White,
                                modifier = Modifier.testTag("live_clock_text")
                            )
                            Text(
                                text = "${uiState.now.format(dateFormatter)} · ${uiState.utcOffsetLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }

                        // Bottom Row: Temperature + Condition + Wind
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onPlayClick()
                                        onToggleUnit()
                                    }
                                    .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("temperature_unit_toggle")
                            ) {
                                Text(
                                    text = tempDisplay,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = uiState.weather.conditionLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Feels $feelsDisplay · Tap unit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.42f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Air,
                                        contentDescription = null,
                                        tint = Color(0xFF7DD3FC),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${uiState.weather.windSpeedKmh.roundToInt()} km/h",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Grab an Umbrella or Not Hero Pill
        item {
            val umbrellaNeeded = uiState.weather.umbrellaStatus == UmbrellaStatus.GRAB_UMBRELLA ||
                uiState.weather.umbrellaStatus == UmbrellaStatus.STRONG_WIND_RAINCOAT
            val pillBg by animateColorAsState(
                targetValue = when (uiState.weather.umbrellaStatus) {
                    UmbrellaStatus.GRAB_UMBRELLA -> MaterialTheme.colorScheme.primaryContainer
                    UmbrellaStatus.STRONG_WIND_RAINCOAT -> MaterialTheme.colorScheme.errorContainer
                    UmbrellaStatus.SUN_PROTECTION -> MaterialTheme.colorScheme.secondaryContainer
                    UmbrellaStatus.NO_UMBRELLA_NEEDED -> MaterialTheme.colorScheme.tertiaryContainer
                },
                label = "umbrellaBg"
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = pillBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("umbrella_advice_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (umbrellaNeeded) Icons.Rounded.Umbrella else Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (uiState.weather.umbrellaStatus) {
                                UmbrellaStatus.GRAB_UMBRELLA -> "Grab an Umbrella Today"
                                UmbrellaStatus.STRONG_WIND_RAINCOAT -> "Storm Wind · Raincoat Advised"
                                UmbrellaStatus.SUN_PROTECTION -> "High UV · Sun Protection"
                                UmbrellaStatus.NO_UMBRELLA_NEEDED -> "No Umbrella Needed"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = uiState.weather.umbrellaAdvice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // 3. Today's Hourly Mini-Timeline
        if (uiState.weather.hourly.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(uiState.weather.hourly) { pt ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(pt.hourLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatTemp(pt.tempC, prefs.useCelsius),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${pt.precipProb}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Mini Real-Time 3D Planetary Preview Card (Tap to open Cosmos)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onPlayClick()
                        onOpenCosmos()
                    }
                    .testTag("planetary_preview_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        Planetary3DCanvas(
                            planets = uiState.planetaryBodies,
                            earthRotationDeg = uiState.earthRotationDeg,
                            lunarAgeDays = uiState.daySpecialities.lunarAgeDays,
                            gravityX = gravityX,
                            gravityY = gravityY,
                            focusEarthMoon = false,
                            zoomScale = 0.95f
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Real-Time Planetary System",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Lunar Phase: ${uiState.daySpecialities.lunarPhaseName} (${uiState.daySpecialities.lunarIlluminationPercent}%)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Earth Rotation: ${uiState.earthRotationDeg.roundToInt()}° · Tap for 3D Orrery",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 5. Today Specialities, Sri Lankan Poya Day & Holidays
        item {
            val spec = uiState.daySpecialities
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_specialities_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Today Specialities & Poya Calendar", style = MaterialTheme.typography.titleLarge)
                    }

                    // Sri Lankan Poya Day Highlight
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (spec.isPoyaToday) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (spec.isPoyaToday) {
                                    "🌕 Today is ${spec.todayPoyaName}"
                                } else {
                                    "🌙 Sri Lankan Poya: ${spec.nextPoyaName}"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (spec.isPoyaToday) {
                                    "Full Moon Poya Public Holiday in Sri Lanka"
                                } else {
                                    "In ${spec.daysUntilNextPoya} days (${spec.nextPoyaDate})"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (spec.publicHolidays.isNotEmpty()) {
                        spec.publicHolidays.forEach { holiday ->
                            InfoChipRow(
                                icon = Icons.Rounded.Celebration,
                                label = "Holiday",
                                value = holiday
                            )
                        }
                    }

                    spec.internationalSpecialities.forEach { item ->
                        InfoChipRow(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "Observance",
                            value = item
                        )
                    }

                    InfoChipRow(
                        icon = Icons.Rounded.CalendarToday,
                        label = "Day ${spec.dayOfYear}/${spec.totalDaysInYear}",
                        value = "${spec.seasonLabel} · Sunrise ${uiState.weather.sunriseText} / Sunset ${uiState.weather.sunsetText}"
                    )
                    LinearProgressIndicator(
                        progress = { spec.dayOfYear.toFloat() / spec.totalDaysInYear.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        // 6. Road Traffic & Vehicle Context
        item {
            val traffic = uiState.traffic
            val trafficColor = when (traffic.congestionLevel) {
                TrafficLevel.FREE_FLOW -> MaterialTheme.colorScheme.tertiary
                TrafficLevel.MODERATE -> MaterialTheme.colorScheme.secondary
                TrafficLevel.HEAVY -> MaterialTheme.colorScheme.error
                TrafficLevel.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("road_traffic_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = trafficColor.copy(alpha = 0.16f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (traffic.isInVehicle) Icons.Rounded.DirectionsCar else Icons.Rounded.Traffic,
                                contentDescription = null,
                                tint = trafficColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (traffic.isInVehicle) {
                                "Vehicle Mode · ${traffic.congestionLevel.label}"
                            } else {
                                "Road & Traffic · ${traffic.roadName}"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = traffic.advisoryText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${traffic.currentSpeedKmh.roundToInt()} km/h",
                        style = MaterialTheme.typography.labelMedium,
                        color = trafficColor
                    )
                }
            }
        }

        // 7. Air Pollution, Light Pollution & Atmosphere Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = "Air Pollution",
                    value = "AQI ${uiState.airPollution.usAqi}",
                    subtitle = "${uiState.airPollution.category} · PM2.5 ${"%.1f".format(uiState.airPollution.pm25)}",
                    accent = if (uiState.airPollution.usAqi <= 50) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Light Pollution",
                    value = "Bortle ${uiState.lightPollution.bortleClass}",
                    subtitle = "SQM ${uiState.lightPollution.sqmMagArcsec2} · ${uiState.lightPollution.artificialGlowPercent}% glow",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = "Humidity",
                    value = "$displayHumidity%",
                    subtitle = "Dew Point ${formatTemp(uiState.weather.dewPointC, prefs.useCelsius)}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "UV & Visibility",
                    value = "UV ${"%.1f".format(uiState.weather.uvIndex)}",
                    subtitle = "${"%.1f".format(uiState.weather.visibilityKm)} km · ${uiState.weather.pressureHpa.roundToInt()} hPa",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 8. Disaster Watch Summary Strip
        item {
            val topDisaster = uiState.disasters.firstOrNull()
            val hasEmergency = uiState.disasters.any { it.severity == AlertSeverity.EMERGENCY }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (hasEmergency) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onPlayClick()
                        onOpenAlerts()
                    }
                    .testTag("disaster_summary_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (hasEmergency) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topDisaster?.let { "${it.type.emoji} ${it.title}" } ?: "Natural Disaster Monitor Clear",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = topDisaster?.description ?: "Tracking Tsunami, Hurricane, Thunder, Asteroid & Seismic feeds.",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            onPlayClick()
                            onOpenAlerts()
                        }
                    ) {
                        Text("Alerts")
                    }
                }
            }
        }

        // Creator Attribution Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Today · ${stringResource(R.string.creator_credit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InfoChipRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$label: $value",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun formatTemp(tempC: Double, useCelsius: Boolean): String {
    return if (useCelsius) {
        "${tempC.roundToInt()}°C"
    } else {
        "${((tempC * 9.0 / 5.0) + 32.0).roundToInt()}°F"
    }
}
