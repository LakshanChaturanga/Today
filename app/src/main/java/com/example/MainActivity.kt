package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.DisasterAlert
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.CosmosScreen
import com.example.ui.screens.SensorsScreen
import com.example.ui.screens.TodayDashboardScreen
import com.example.ui.theme.TodayTheme
import com.example.viewmodel.TodayViewModel

private const val ROUTE_TODAY = "today"
private const val ROUTE_COSMOS = "cosmos"
private const val ROUTE_SENSORS = "sensors"
private const val ROUTE_ALERTS = "alerts"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TodayViewModel = viewModel()
            TodayAppRoot(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayAppRoot(viewModel: TodayViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val telemetry by viewModel.sensorTelemetry.collectAsStateWithLifecycle()
    val activeEmergency by viewModel.activeEmergencyAlert.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    fun checkPermissions() {
        val hasLoc = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        viewModel.onPermissionsUpdated(hasLocation = hasLoc, hasNotification = hasNotif)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        checkPermissions()
    }

    LaunchedEffect(Unit) {
        checkPermissions()
        permissionLauncher.launch(requiredPermissions)
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TODAY

    val destinations = remember {
        listOf(
            NavDestination(ROUTE_TODAY, R.string.nav_today, Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
            NavDestination(ROUTE_COSMOS, R.string.nav_cosmos, Icons.Rounded.Public, Icons.Outlined.Public),
            NavDestination(ROUTE_SENSORS, R.string.nav_sensors, Icons.Rounded.Sensors, Icons.Outlined.Sensors),
            NavDestination(ROUTE_ALERTS, R.string.nav_alerts, Icons.Rounded.Notifications, Icons.Outlined.Notifications)
        )
    }

    fun navigateTo(route: String) {
        viewModel.soundEngine.playClick()
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    TodayTheme(darkTheme = prefs.darkMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { viewModel.toggleClickSounds() },
                                modifier = Modifier.testTag("topbar_sound_toggle")
                            ) {
                                Icon(
                                    imageVector = if (prefs.clickSoundsEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = stringResource(R.string.cd_toggle_sound)
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleDarkMode() },
                                modifier = Modifier.testTag("topbar_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (prefs.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = stringResource(R.string.cd_toggle_theme)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Active Emergency Natural Disaster Banner with 1-tap Silence
                        AnimatedVisibility(visible = activeEmergency != null) {
                            activeEmergency?.let { emergency ->
                                EmergencyBanner(
                                    alert = emergency,
                                    onSilence = { viewModel.silenceEmergencyAlarm() }
                                )
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_TODAY,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            composable(ROUTE_TODAY) {
                                TodayDashboardScreen(
                                    uiState = uiState,
                                    prefs = prefs,
                                    isDarkTheme = prefs.darkMode,
                                    hardwareHumidity = telemetry.hardwareHumidityPercent,
                                    gravityX = telemetry.gravityX,
                                    gravityY = telemetry.gravityY,
                                    onRequestLocationPermission = { permissionLauncher.launch(requiredPermissions) },
                                    onRefresh = { viewModel.refreshEnvironment(force = true) },
                                    onToggleUnit = { viewModel.toggleTemperatureUnit() },
                                    onOpenCosmos = { navigateTo(ROUTE_COSMOS) },
                                    onOpenAlerts = { navigateTo(ROUTE_ALERTS) },
                                    onPlayClick = { viewModel.soundEngine.playClick() }
                                )
                            }
                            composable(ROUTE_COSMOS) {
                                CosmosScreen(
                                    uiState = uiState,
                                    gravityX = telemetry.gravityX,
                                    gravityY = telemetry.gravityY,
                                    onPlayClick = { viewModel.soundEngine.playClick() }
                                )
                            }
                            composable(ROUTE_SENSORS) {
                                SensorsScreen(
                                    telemetry = telemetry,
                                    uiState = uiState,
                                    prefs = prefs,
                                    onSetCurrentAsHome = { viewModel.setCurrentAsHome() },
                                    onPlayClick = { viewModel.soundEngine.playClick() }
                                )
                            }
                            composable(ROUTE_ALERTS) {
                                AlertsScreen(
                                    uiState = uiState,
                                    prefs = prefs,
                                    activeEmergency = activeEmergency,
                                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                                    onToggleTempUnit = { viewModel.toggleTemperatureUnit() },
                                    onToggleClickSounds = { viewModel.toggleClickSounds() },
                                    onToggleAutoDeparture = { viewModel.toggleAutoDepartureAlerts() },
                                    onToggleDisasterAlarm = { viewModel.toggleDisasterAlarmEnabled() },
                                    onTriggerDisasterDrill = { viewModel.triggerDisasterAlarmDrill(it) },
                                    onSilenceAlarm = { viewModel.silenceEmergencyAlarm() },
                                    onSendTestDeparture = { viewModel.sendTestSmartDepartureNotification(it) },
                                    onPlayClick = { viewModel.soundEngine.playClick() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmergencyBanner(
    alert: DisasterAlert,
    onSilence: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(Icons.Rounded.Warning, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${alert.type.emoji} ${alert.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = alert.description,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onSilence,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.testTag("banner_silence_alarm")
            ) {
                Text("SILENCE")
            }
        }
    }
}
