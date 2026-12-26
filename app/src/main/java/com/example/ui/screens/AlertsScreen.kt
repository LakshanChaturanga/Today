package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlertSeverity
import com.example.model.DisasterAlert
import com.example.model.DisasterType
import com.example.model.UserPreferences
import com.example.viewmodel.TodayUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsScreen(
    uiState: TodayUiState,
    prefs: UserPreferences,
    activeEmergency: DisasterAlert?,
    onToggleDarkMode: () -> Unit,
    onToggleTempUnit: () -> Unit,
    onToggleClickSounds: () -> Unit,
    onToggleAutoDeparture: () -> Unit,
    onToggleDisasterAlarm: () -> Unit,
    onTriggerDisasterDrill: (DisasterType) -> Unit,
    onSilenceAlarm: () -> Unit,
    onSendTestDeparture: (String) -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Emergency Natural Disaster Siren Panel
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (activeEmergency != null) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    if (activeEmergency != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Emergency Disaster Siren", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Plays the high-priority emergency alarm sound & posts disaster details for Tsunami, Hurricane, Heavy Thundering, Asteroid, Heavy Rain, or Earthquake.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (activeEmergency != null) {
                        Button(
                            onClick = onSilenceAlarm,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("silence_alarm_button")
                        ) {
                            Icon(Icons.Rounded.VolumeOff, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SILENCE EMERGENCY ALARM")
                        }
                    }

                    Text("Test Emergency Siren & Notification:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            DisasterType.TSUNAMI,
                            DisasterType.HURRICANE,
                            DisasterType.THUNDERSTORM,
                            DisasterType.ASTEROID,
                            DisasterType.HEAVY_RAIN,
                            DisasterType.EARTHQUAKE
                        ).forEach { type ->
                            OutlinedButton(
                                onClick = { onTriggerDisasterDrill(type) },
                                modifier = Modifier.testTag("drill_${type.name.lowercase()}")
                            ) {
                                Text("${type.emoji} ${type.label.substringBefore(" ")}")
                            }
                        }
                    }
                }
            }
        }

        // 2. Smart Home-Departure Outdoor Notification System
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Smart Departure Alerts", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Automatically notifies you when stepping outside Home (${prefs.homeLocationName}): \"Grab an umbrella\" on rainy days, \"Drink more water today\" on hot days, and \"Stay Safe 🥰\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onSendTestDeparture("rain") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_rain_notif")
                        ) {
                            Text("Test Rain Alert ☔")
                        }
                        FilledTonalButton(
                            onClick = { onSendTestDeparture("hot") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_hot_notif")
                        ) {
                            Text("Test Heat Alert 💧")
                        }
                    }
                }
            }
        }

        // 3. App Preferences (Dark Mode, Units, Click Sounds, Monitors)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Preferences & Controls", style = MaterialTheme.typography.titleLarge)

                    ToggleRow(
                        title = "Dark Mode",
                        subtitle = if (prefs.darkMode) "Obsidian Cosmos Dark Theme ON" else "Crisp Daylight Light Theme",
                        checked = prefs.darkMode,
                        onCheckedChange = { onToggleDarkMode() },
                        tag = "switch_dark_mode"
                    )
                    ToggleRow(
                        title = "Celsius (°C) Units",
                        subtitle = if (prefs.useCelsius) "Showing °C" else "Showing °F",
                        checked = prefs.useCelsius,
                        onCheckedChange = { onToggleTempUnit() },
                        tag = "switch_celsius"
                    )
                    ToggleRow(
                        title = "Minimalist Click Sounds",
                        subtitle = "Crisp low-latency tap audio feedback",
                        checked = prefs.clickSoundsEnabled,
                        onCheckedChange = { onToggleClickSounds() },
                        tag = "switch_click_sounds"
                    )
                    ToggleRow(
                        title = "Outside-Home Weather Alerts",
                        subtitle = "Auto umbrella & hydration Stay Safe notifications",
                        checked = prefs.autoDepartureAlerts,
                        onCheckedChange = { onToggleAutoDeparture() },
                        tag = "switch_departure_alerts"
                    )
                    ToggleRow(
                        title = "Auto Disaster Siren",
                        subtitle = "Sound alarm automatically for nearby emergencies",
                        checked = prefs.disasterAlarmEnabled,
                        onCheckedChange = { onToggleDisasterAlarm() },
                        tag = "switch_disaster_alarm"
                    )
                }
            }
        }

        // 4. Live Global & Nearby Natural Disasters Feed
        item {
            Text(
                text = "Live Natural Disaster Feed (${uiState.disasters.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (uiState.disasters.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No active severe hazards detected in live feeds right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.disasters) { alert ->
                val isEmergency = alert.severity == AlertSeverity.EMERGENCY
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isEmergency) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isEmergency) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${alert.type.emoji} ${alert.title}",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = alert.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = alert.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        alert.distanceKm?.let { km ->
                            Text(
                                text = "Distance: ${km.roundToInt()} km",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Creator Attribution
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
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
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
