package com.example.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TodayApplication
import com.example.alerts.DisasterAlarmService
import com.example.alerts.NotificationHelper
import com.example.astro.PlanetaryAstronomyEngine
import com.example.data.TodayDataRepository
import com.example.location.LocationMonitorService
import com.example.location.OptimizedGpsTracker
import com.example.model.AirPollutionData
import com.example.model.AlertSeverity
import com.example.model.DaySpecialities
import com.example.model.DisasterAlert
import com.example.model.DisasterType
import com.example.model.LightPollutionData
import com.example.model.MoonSkyPosition
import com.example.model.PlanetaryBodyState
import com.example.model.SensorTelemetry
import com.example.model.TrafficInfo
import com.example.model.UserPreferences
import com.example.model.WeatherData
import com.example.sensors.DeviceSensorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class TodayUiState(
    val now: ZonedDateTime = ZonedDateTime.now(),
    val utcOffsetLabel: String = "UTC",
    val weather: WeatherData = WeatherData(),
    val airPollution: AirPollutionData = AirPollutionData(),
    val lightPollution: LightPollutionData = LightPollutionData(),
    val daySpecialities: DaySpecialities = PlanetaryAstronomyEngine.computeDaySpecialities(),
    val planetaryBodies: List<PlanetaryBodyState> = PlanetaryAstronomyEngine.computeSolarSystem(Instant.now()),
    val moonSkyPosition: MoonSkyPosition = PlanetaryAstronomyEngine.computeMoonSkyPosition(Instant.now(), 6.9271, 79.8612),
    val earthRotationDeg: Double = PlanetaryAstronomyEngine.earthRotationAngleDeg(Instant.now()),
    val disasters: List<DisasterAlert> = emptyList(),
    val traffic: TrafficInfo = TrafficInfo(),
    val homeDistanceMeters: Double? = null,
    val isOutsideHome: Boolean = false,
    val isLoading: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val statusMessage: String? = null
)

class TodayViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as TodayApplication
    private val prefsRepo = app.preferencesRepository
    val soundEngine = app.soundEngine
    private val repository = TodayDataRepository()
    private val sensorEngine = DeviceSensorEngine(application)
    private val gpsTracker = OptimizedGpsTracker(application)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val sensorTelemetry: StateFlow<SensorTelemetry> = sensorEngine.telemetry

    val activeEmergencyAlert: StateFlow<DisasterAlert?> = DisasterAlarmService.activeEmergencyAlert

    private val _uiState = MutableStateFlow(TodayUiState())
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    private var gpsJob: Job? = null
    private var clockJob: Job? = null
    private var lastApiFetchMs = 0L
    private var lastFetchedLat = 6.9271
    private var lastFetchedLon = 79.8612
    private var lastPlaceName = "Colombo, Sri Lanka"
    private var lastCountryCode = "LK"
    private var lastThoroughfare: String? = null
    private val triggeredDisasterIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            preferences.collectLatest { prefs ->
                soundEngine.isEnabled = prefs.clickSoundsEnabled
                applyMasterPowerState(prefs.isAppRunning)
                updateHomeDistance()
            }
        }
    }

    private fun applyMasterPowerState(running: Boolean) {
        if (running) {
            sensorEngine.start()
            startClockLoop()
            if (_uiState.value.hasLocationPermission && gpsJob == null) {
                startGpsTracking()
            }
            if (!_uiState.value.weather.isLiveSynced) {
                refreshEnvironment(force = true)
            }
        } else {
            clockJob?.cancel()
            clockJob = null
            gpsJob?.cancel()
            gpsJob = null
            sensorEngine.stop()
            LocationMonitorService.stop(app)
            if (activeEmergencyAlert.value != null) {
                DisasterAlarmService.silence(app)
            }
        }
    }

    private fun startClockLoop() {
        if (clockJob?.isActive == true) return
        clockJob = viewModelScope.launch {
            while (true) {
                val nowZdt = ZonedDateTime.now(ZoneId.systemDefault())
                val instant = nowZdt.toInstant()
                val tel = sensorTelemetry.value
                val lat = if (tel.hasGpsFix) tel.latitude else lastFetchedLat
                val lon = if (tel.hasGpsFix) tel.longitude else lastFetchedLon

                _uiState.update { state ->
                    state.copy(
                        now = nowZdt,
                        utcOffsetLabel = PlanetaryAstronomyEngine.formatZoneOffset(nowZdt.zone, instant),
                        planetaryBodies = PlanetaryAstronomyEngine.computeSolarSystem(instant),
                        moonSkyPosition = PlanetaryAstronomyEngine.computeMoonSkyPosition(instant, lat, lon),
                        earthRotationDeg = PlanetaryAstronomyEngine.earthRotationAngleDeg(instant)
                    )
                }
                delay(1000L)
            }
        }
    }

    fun onPermissionsUpdated(hasLocation: Boolean, hasNotification: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = hasLocation) }
        val running = preferences.value.isAppRunning
        if (running && hasLocation && gpsJob == null) {
            startGpsTracking()
        }
        if (running && hasLocation && hasNotification && preferences.value.autoDepartureAlerts && preferences.value.homeLatitude != null) {
            LocationMonitorService.start(app)
        }
    }

    private fun startGpsTracking() {
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch(Dispatchers.IO) {
            gpsTracker.locationUpdatesFlow().collectLatest { loc ->
                if (preferences.value.isAppRunning) {
                    handleNewLocation(loc)
                }
            }
        }
    }

    private suspend fun handleNewLocation(loc: Location) {
        sensorEngine.updateLocationTelemetry(
            lat = loc.latitude,
            lon = loc.longitude,
            accuracyM = loc.accuracy,
            altitudeM = loc.altitude,
            speedMps = loc.speed,
            bearingDeg = loc.bearing,
            provider = loc.provider ?: "Fused GPS"
        )

        val prefs = preferences.value
        val place = gpsTracker.reverseGeocode(loc.latitude, loc.longitude)
        lastPlaceName = place.displayName
        lastCountryCode = place.countryCode
        lastThoroughfare = place.thoroughfare

        if (prefs.homeLatitude == null) {
            prefsRepo.setHomeLocation(loc.latitude, loc.longitude, place.displayName)
        }

        val movedMeters = OptimizedGpsTracker.distanceMeters(
            loc.latitude, loc.longitude, lastFetchedLat, lastFetchedLon
        )
        val elapsedMs = System.currentTimeMillis() - lastApiFetchMs

        if (movedMeters > 350.0 || elapsedMs > 180_000L || !_uiState.value.weather.isLiveSynced) {
            lastFetchedLat = loc.latitude
            lastFetchedLon = loc.longitude
            fetchAndApplyEnvironment(loc.latitude, loc.longitude, place.displayName, place.countryCode)
        }

        val traffic = repository.queryRoadTraffic(
            lat = loc.latitude,
            lon = loc.longitude,
            speedMps = loc.speed,
            geocodedThoroughfare = place.thoroughfare
        )
        _uiState.update {
            it.copy(
                traffic = traffic,
                moonSkyPosition = PlanetaryAstronomyEngine.computeMoonSkyPosition(Instant.now(), loc.latitude, loc.longitude)
            )
        }
        updateHomeDistance()
        evaluateDepartureAlert()
    }

    fun refreshEnvironment(force: Boolean = true) {
        if (!preferences.value.isAppRunning) return
        if (!force && System.currentTimeMillis() - lastApiFetchMs < 20_000L) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            val tel = sensorTelemetry.value
            val lat = if (tel.hasGpsFix) tel.latitude else lastFetchedLat
            val lon = if (tel.hasGpsFix) tel.longitude else lastFetchedLon
            val place = gpsTracker.reverseGeocode(lat, lon)
            lastPlaceName = place.displayName
            lastCountryCode = place.countryCode
            lastThoroughfare = place.thoroughfare
            fetchAndApplyEnvironment(lat, lon, place.displayName, place.countryCode)

            val traffic = repository.queryRoadTraffic(lat, lon, tel.speedMps, place.thoroughfare)
            _uiState.update { it.copy(traffic = traffic, isLoading = false) }
        }
    }

    private suspend fun fetchAndApplyEnvironment(
        lat: Double,
        lon: Double,
        placeName: String,
        countryCode: String
    ) {
        lastApiFetchMs = System.currentTimeMillis()
        val bundle = repository.fetchLiveEnvironment(lat, lon, placeName, countryCode)
        val nowInstant = Instant.now()
        val specialities = PlanetaryAstronomyEngine.computeDaySpecialities(
            date = LocalDate.now(),
            instant = nowInstant,
            apiHolidays = bundle.apiHolidaysToday,
            latitude = lat
        )
        val lightPollution = PlanetaryAstronomyEngine.computeLightPollution(
            locationName = placeName,
            cloudCoverPercent = bundle.weather.cloudCoverPercent,
            moonIlluminationPercent = specialities.lunarIlluminationPercent,
            isDaylight = bundle.weather.isDaylight
        )
        val moonSky = PlanetaryAstronomyEngine.computeMoonSkyPosition(nowInstant, lat, lon)

        _uiState.update {
            it.copy(
                weather = bundle.weather,
                airPollution = bundle.airPollution,
                lightPollution = lightPollution,
                daySpecialities = specialities,
                moonSkyPosition = moonSky,
                disasters = bundle.disasters,
                isLoading = false
            )
        }

        if (preferences.value.isAppRunning && preferences.value.disasterAlarmEnabled) {
            val emergency = bundle.disasters.firstOrNull {
                it.severity == AlertSeverity.EMERGENCY && !triggeredDisasterIds.contains(it.id)
            }
            if (emergency != null) {
                triggeredDisasterIds.add(emergency.id)
                DisasterAlarmService.trigger(app, emergency)
            }
        }
    }

    private fun updateHomeDistance() {
        val prefs = preferences.value
        val tel = sensorTelemetry.value
        val homeLat = prefs.homeLatitude
        val homeLon = prefs.homeLongitude
        if (homeLat != null && homeLon != null && tel.hasGpsFix) {
            val dist = OptimizedGpsTracker.distanceMeters(tel.latitude, tel.longitude, homeLat, homeLon)
            _uiState.update {
                it.copy(
                    homeDistanceMeters = dist,
                    isOutsideHome = dist > 150.0
                )
            }
        } else {
            _uiState.update { it.copy(homeDistanceMeters = null, isOutsideHome = false) }
        }
    }

    private suspend fun evaluateDepartureAlert() {
        val prefs = preferences.value
        if (!prefs.isAppRunning || !prefs.autoDepartureAlerts) return
        val isOutside = _uiState.value.isOutsideHome
        val cooldownDone = System.currentTimeMillis() - prefs.lastDepartureAlertEpochMs > 3 * 60 * 60 * 1000L
        if (isOutside && cooldownDone) {
            val msg = NotificationHelper.buildSmartDepartureMessage(_uiState.value.weather, prefs.useCelsius)
            if (msg != null) {
                NotificationHelper.showSmartDepartureNotification(app, msg.first, msg.second)
                prefsRepo.recordDepartureAlertSent(System.currentTimeMillis())
            }
        }
    }

    fun toggleAppRunning() {
        viewModelScope.launch {
            val next = !preferences.value.isAppRunning
            soundEngine.playToggle(next)
            prefsRepo.setAppRunning(next)
        }
    }

    fun recenterGyro() {
        soundEngine.playClick()
        sensorEngine.recenterGyro()
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            val next = !preferences.value.darkMode
            soundEngine.playToggle(next)
            prefsRepo.setDarkMode(next)
        }
    }

    fun toggleTemperatureUnit() {
        viewModelScope.launch {
            val next = !preferences.value.useCelsius
            soundEngine.playToggle(next)
            prefsRepo.setUseCelsius(next)
        }
    }

    fun toggleClickSounds() {
        viewModelScope.launch {
            val next = !preferences.value.clickSoundsEnabled
            prefsRepo.setClickSoundsEnabled(next)
            if (next) {
                soundEngine.isEnabled = true
                soundEngine.playToggle(true)
            }
        }
    }

    fun toggleAutoDepartureAlerts() {
        viewModelScope.launch {
            val next = !preferences.value.autoDepartureAlerts
            soundEngine.playToggle(next)
            prefsRepo.setAutoDepartureAlerts(next)
            if (preferences.value.isAppRunning && _uiState.value.hasLocationPermission) {
                if (next) LocationMonitorService.start(app) else LocationMonitorService.stop(app)
            }
        }
    }

    fun toggleDisasterAlarmEnabled() {
        viewModelScope.launch {
            val next = !preferences.value.disasterAlarmEnabled
            soundEngine.playToggle(next)
            prefsRepo.setDisasterAlarmEnabled(next)
        }
    }

    fun setCurrentAsHome() {
        viewModelScope.launch {
            soundEngine.playChime()
            val tel = sensorTelemetry.value
            val lat = if (tel.hasGpsFix) tel.latitude else lastFetchedLat
            val lon = if (tel.hasGpsFix) tel.longitude else lastFetchedLon
            prefsRepo.setHomeLocation(lat, lon, _uiState.value.weather.locationName)
            _uiState.update {
                it.copy(statusMessage = "Home set to ${_uiState.value.weather.locationName}")
            }
            delay(2500)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    fun sendTestSmartDepartureNotification(kind: String) {
        soundEngine.playChime()
        val loc = _uiState.value.weather.locationName
        val (title, body) = when (kind) {
            "rain" -> "Grab an umbrella ☔" to "Heavy rain forecast outside in $loc. Stay Safe 🥰"
            else -> "Drink more water today 💧" to "High temperature advisory outside in $loc. Stay Safe 🥰"
        }
        NotificationHelper.showSmartDepartureNotification(app, title, body)
        _uiState.update { it.copy(statusMessage = "Sent: $title") }
        viewModelScope.launch {
            delay(2500)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    fun triggerDisasterAlarmDrill(type: DisasterType) {
        soundEngine.playClick()
        val loc = _uiState.value.weather.locationName
        val desc = when (type) {
            DisasterType.TSUNAMI -> "Coastal Tsunami Emergency near $loc. Move immediately to higher ground!"
            DisasterType.HURRICANE -> "Severe Cyclone / Hurricane winds approaching $loc. Shelter in interior room."
            DisasterType.THUNDERSTORM -> "Extreme lightning & severe thundering overhead in $loc. Unplug & stay indoors."
            DisasterType.ASTEROID -> "Critical Near-Earth Asteroid trajectory alert. Follow civil defense guidance."
            DisasterType.HEAVY_RAIN -> "Extreme cloudburst & flash-flood alert in $loc. Avoid low-lying roads."
            DisasterType.EARTHQUAKE -> "Strong seismic shockwave detected near $loc. Drop, Cover, and Hold On!"
            DisasterType.WILDFIRE -> "Rapid wildfire spread advisory near $loc. Prepare evacuation route."
        }
        val alert = DisasterAlert(
            id = "drill_${type.name}_${System.currentTimeMillis()}",
            type = type,
            title = "${type.label} — EMERGENCY",
            description = desc,
            severity = AlertSeverity.EMERGENCY,
            distanceKm = 12.0,
            source = "Today Emergency Drill",
            timestampMs = System.currentTimeMillis(),
            isSimulatedTest = true
        )
        DisasterAlarmService.trigger(app, alert)
    }

    fun silenceEmergencyAlarm() {
        soundEngine.playClick()
        DisasterAlarmService.silence(app)
    }

    override fun onCleared() {
        sensorEngine.stop()
        super.onCleared()
    }
}
