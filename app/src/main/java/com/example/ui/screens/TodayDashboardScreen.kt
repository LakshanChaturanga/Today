package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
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
import com.example.model.SensorTelemetry
import com.example.model.TrafficLevel
import com.example.model.UmbrellaStatus
import com.example.model.UserPreferences
import com.example.ui.components.MoonSkyTrackerCanvas
import com.example.ui.components.Planetary3DCanvas
import com.example.ui.components.WeatherDioramaCanvas
import com.example.viewmodel.TodayUiState
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayDashboardScreen(
    uiState: TodayUiState,
    prefs: UserPreferences,
    telemetry: SensorTelemetry,
    isDarkTheme: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRefresh: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenCosmos: () -> Unit,
    onOpenAlerts: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val time12Formatter = DateTimeFormatter.ofPattern("hh:mm:ss", Locale.US)
    val amPmFormatter = DateTimeFormatter.ofPattern("a", Locale.US)
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.US)

    val tempDisplay = formatTemp(uiState.weather.temperatureC, prefs.useCelsius)
    val feelsDisplay = formatTemp(uiState.weather.feelsLikeC, prefs.useCelsius)
    val displayHumidity = telemetry.hardwareHumidityPercent?.roundToInt() ?: uiState.weather.humidityPercent

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                                text = "For live weather, Moon sky tracking, road traffic, and smart departure alerts.",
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

        // 1. Hero 12-Hour AM/PM Clock + 3D Animated Weather Diorama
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
                        .height(312.dp)
                ) {
                    WeatherDioramaCanvas(
                        weatherType = uiState.weather.weatherType,
                        windSpeedKmh = uiState.weather.windSpeedKmh,
                        cloudCoverPercent = uiState.weather.cloudCoverPercent,
                        isDaylight = uiState.weather.isDaylight,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.36f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.58f)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.40f)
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

                        // 12-Hour Time with explicit AM / PM badge
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = uiState.now.format(time12Formatter),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 46.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.testTag("live_clock_text")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF38BDF8).copy(alpha = 0.28f),
                                    border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.65f)),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    Text(
                                        text = uiState.now.format(amPmFormatter).uppercase(Locale.US),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                            .testTag("live_clock_ampm")
                                    )
                                }
                            }
                            Text(
                                text = "${uiState.now.format(dateFormatter)} · ${uiState.utcOffsetLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }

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

        // 2. Grab an Umbrella or Not Pill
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

        // 3. Elevated, High-Clarity TODAY SPECIALITIES Card (Poya, Holidays, Observances, Season)
        item {
            val spec = uiState.daySpecialities
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_specialities_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Today's Specialities",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Day ${spec.dayOfYear}/${spec.totalDaysInYear}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Prominent Sri Lankan Poya Day Spotlight
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (spec.isPoyaToday) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (spec.isPoyaToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (spec.isPoyaToday) "🌕" else "🌙",
                                fontSize = 26.sp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (spec.isPoyaToday) {
                                        "SRI LANKAN POYA DAY · ${spec.todayPoyaName}"
                                    } else {
                                        "Next Sri Lankan Poya · ${spec.nextPoyaName}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (spec.isPoyaToday) {
                                        "Full Moon Public Holiday · Lunar Illumination ${spec.lunarIlluminationPercent}%"
                                    } else {
                                        "In ${spec.daysUntilNextPoya} days (${spec.nextPoyaDate}) · Now ${spec.lunarPhaseName} (${spec.lunarIlluminationPercent}%)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Clear Holiday & International Day Badges
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        spec.publicHolidays.forEach { holiday ->
                            SpecialityBadge(
                                icon = Icons.Rounded.Celebration,
                                text = holiday,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        spec.internationalSpecialities.forEach { item ->
                            SpecialityBadge(
                                icon = Icons.Rounded.AutoAwesome,
                                text = item,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        SpecialityBadge(
                            icon = Icons.Rounded.CalendarToday,
                            text = spec.seasonLabel,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Clear Daylight Sunrise -> Sunset & Year Progress
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sunrise ${uiState.weather.sunriseText}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Sunset ${uiState.weather.sunsetText}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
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

        // 4. Real-Time Moon Place (GPS + Gyroscope) & Planetary Preview Card
        item {
            val moon = uiState.moonSkyPosition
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
                    .testTag("moon_gps_gyro_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(106.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        MoonSkyTrackerCanvas(
                            moonPos = moon,
                            deviceAzimuthDeg = telemetry.compassHeadingDeg,
                            devicePitchDeg = telemetry.devicePitchDeg,
                            deviceRollDeg = telemetry.deviceRollDeg,
                            gyroX = telemetry.gyroX,
                            gyroY = telemetry.gyroY
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Real-Time Moon Place",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${moon.azimuthDeg.roundToInt()}° ${moon.azimuthCardinal} · Alt ${if (moon.altitudeDeg >= 0) "+" else ""}${moon.altitudeDeg.roundToInt()}°",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (moon.isAboveHorizon) "Visible Above Horizon · ${moon.phaseName}" else "Below Horizon · ${moon.phaseName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "GPS + Gyro Active · Tap for 3D Solar System",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // 5. Gyroscope-Synced Mini 3D Planetary Preview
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
                            .size(96.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        Planetary3DCanvas(
                            planets = uiState.planetaryBodies,
                            earthRotationDeg = uiState.earthRotationDeg,
                            lunarAgeDays = uiState.daySpecialities.lunarAgeDays,
                            gyroYawDeg = telemetry.gyroYawDeg,
                            gyroPitchDeg = telemetry.gyroPitchDeg,
                            gyroRollDeg = telemetry.gyroRollDeg,
                            gravityX = telemetry.gravityX,
                            gravityY = telemetry.gravityY,
                            focusEarthMoon = false,
                            zoomScale = 0.95f
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "3D Planetary System (Gyro)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tilt/rotate phone to orbit · Earth ${uiState.earthRotationDeg.roundToInt()}°",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pitch ${telemetry.gyroPitchDeg.roundToInt()}° · Yaw ${telemetry.gyroYawDeg.roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 6. Hourly 12-Hour AM/PM Mini-Timeline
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

        // 7. Road Traffic & Vehicle Context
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

        // 8. Air Pollution, Light Pollution, Humidity & UV Metrics Grid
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

        // 9. Disaster Watch Summary Strip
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
private fun SpecialityBadge(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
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
