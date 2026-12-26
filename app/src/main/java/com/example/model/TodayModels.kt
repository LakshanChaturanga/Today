package com.example.model

import java.time.LocalDate

enum class WeatherType {
    CLEAR_SUNNY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    RAIN,
    HEAVY_RAIN,
    THUNDERSTORM,
    WINDY
}

enum class UmbrellaStatus {
    GRAB_UMBRELLA,
    STRONG_WIND_RAINCOAT,
    SUN_PROTECTION,
    NO_UMBRELLA_NEEDED
}

enum class DisasterType(val label: String, val emoji: String) {
    TSUNAMI("Tsunami Warning", "🌊"),
    HURRICANE("Hurricane / Cyclone", "🌀"),
    THUNDERSTORM("Severe Thundering", "⛈️"),
    ASTEROID("Asteroid Close Approach", "☄️"),
    HEAVY_RAIN("Extreme Heavy Rain", "🌧️"),
    EARTHQUAKE("Earthquake Alert", "🌋"),
    WILDFIRE("Wildfire Hazard", "🔥")
}

enum class AlertSeverity {
    WATCH,
    WARNING,
    EMERGENCY
}

enum class TrafficLevel(val label: String) {
    FREE_FLOW("Free Flow"),
    MODERATE("Moderate Traffic"),
    HEAVY("Heavy Congestion"),
    UNKNOWN("Monitoring")
}

data class HourlyForecastPoint(
    val hourLabel: String,
    val tempC: Double,
    val precipProb: Int,
    val wmoCode: Int
)

data class WeatherData(
    val locationName: String = "Locating...",
    val countryCode: String = "LK",
    val temperatureC: Double = 26.0,
    val feelsLikeC: Double = 27.0,
    val humidityPercent: Int = 72,
    val dewPointC: Double = 20.5,
    val pressureHpa: Double = 1012.0,
    val windSpeedKmh: Double = 14.0,
    val windDirectionDeg: Int = 210,
    val windGustKmh: Double = 22.0,
    val cloudCoverPercent: Int = 28,
    val precipitationMm: Double = 0.0,
    val rainProbabilityPercent: Int = 15,
    val wmoCode: Int = 1,
    val conditionLabel: String = "Mostly Clear",
    val weatherType: WeatherType = WeatherType.PARTLY_CLOUDY,
    val uvIndex: Double = 5.2,
    val visibilityKm: Double = 16.0,
    val sunriseText: String = "06:18 AM",
    val sunsetText: String = "06:04 PM",
    val isDaylight: Boolean = true,
    val umbrellaStatus: UmbrellaStatus = UmbrellaStatus.NO_UMBRELLA_NEEDED,
    val umbrellaAdvice: String = "Clear skies expected. No umbrella needed.",
    val hourly: List<HourlyForecastPoint> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
    val isLiveSynced: Boolean = false
)

data class AirPollutionData(
    val usAqi: Int = 28,
    val euAqi: Int = 22,
    val pm25: Double = 7.4,
    val pm10: Double = 14.2,
    val no2: Double = 6.1,
    val o3: Double = 42.0,
    val so2: Double = 1.8,
    val co: Double = 210.0,
    val dust: Double = 4.0,
    val category: String = "Good"
)

data class LightPollutionData(
    val bortleClass: Int = 4,
    val sqmMagArcsec2: Double = 20.6,
    val skyQualityLabel: String = "Suburban / Rural Transition",
    val artificialGlowPercent: Int = 28,
    val moonIlluminationPercent: Int = 50,
    val stargazingCondition: String = "Good visibility above 35°"
)

data class DisasterAlert(
    val id: String,
    val type: DisasterType,
    val title: String,
    val description: String,
    val severity: AlertSeverity,
    val distanceKm: Double? = null,
    val source: String,
    val timestampMs: Long,
    val isSimulatedTest: Boolean = false
)

data class TrafficInfo(
    val isOnRoad: Boolean = false,
    val isInVehicle: Boolean = false,
    val roadName: String = "Acquiring road context...",
    val roadClass: String = "Local",
    val speedLimitKmh: Int = 50,
    val currentSpeedKmh: Double = 0.0,
    val congestionLevel: TrafficLevel = TrafficLevel.UNKNOWN,
    val advisoryText: String = "Stationary or pedestrian speed."
)

data class PlanetaryBodyState(
    val name: String,
    val orbitAu: Double,
    val angleRad: Double,
    val radiusPxScale: Float,
    val colorHex: Long,
    val hasRing: Boolean = false,
    val orbitalPeriodDays: Double
)

data class MoonSkyPosition(
    val azimuthDeg: Double = 110.0,
    val altitudeDeg: Double = 32.0,
    val azimuthCardinal: String = "ESE",
    val isAboveHorizon: Boolean = true,
    val illuminationPercent: Int = 82,
    val phaseName: String = "Waning Gibbous",
    val ageDays: Double = 17.5,
    val distanceKm: Int = 384400
)

data class DaySpecialities(
    val date: LocalDate = LocalDate.now(),
    val isPoyaToday: Boolean = false,
    val todayPoyaName: String? = null,
    val nextPoyaName: String = "Duruthu Full Moon Poya",
    val nextPoyaDate: LocalDate = LocalDate.now(),
    val daysUntilNextPoya: Long = 10,
    val lunarPhaseName: String = "Waning Gibbous",
    val lunarIlluminationPercent: Int = 82,
    val lunarAgeDays: Double = 17.5,
    val publicHolidays: List<String> = emptyList(),
    val internationalSpecialities: List<String> = emptyList(),
    val astronomicalHighlights: List<String> = emptyList(),
    val seasonLabel: String = "Solstice Season",
    val dayOfYear: Int = 1,
    val totalDaysInYear: Int = 365
)

data class HardwareSensorItem(
    val name: String,
    val typeName: String,
    val vendor: String,
    val resolution: String,
    val liveSummary: String
)

data class SensorTelemetry(
    val latitude: Double = 6.9271,
    val longitude: Double = 79.8612,
    val gpsAccuracyMeters: Float = 0f,
    val gpsAltitudeMeters: Double = 0.0,
    val barometricAltitudeMeters: Double? = null,
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f,
    val locationProvider: String = "Initializing GPS",
    val hasGpsFix: Boolean = false,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val gyroYawDeg: Float = 0f,
    val gyroPitchDeg: Float = 26f,
    val gyroRollDeg: Float = 0f,
    val devicePitchDeg: Float = 0f,
    val deviceRollDeg: Float = 0f,
    val hasGyroscope: Boolean = false,
    val gravityX: Float = 0f,
    val gravityY: Float = 9.81f,
    val gravityZ: Float = 0f,
    val gravityMagnitude: Float = 9.81f,
    val hasGravitySensor: Boolean = false,
    val accelX: Float = 0f,
    val accelY: Float = 9.81f,
    val accelZ: Float = 0f,
    val accelGForce: Float = 1.0f,
    val magX: Float = 0f,
    val magY: Float = 0f,
    val magZ: Float = 0f,
    val compassHeadingDeg: Float = 0f,
    val compassCardinal: String = "N",
    val pressureHpa: Float? = null,
    val hardwareHumidityPercent: Float? = null,
    val hardwareAmbientTempC: Float? = null,
    val ambientLightLux: Float? = null,
    val proximityCm: Float? = null,
    val stepCount: Float? = null,
    val batteryTempC: Float? = null,
    val allHardwareSensors: List<HardwareSensorItem> = emptyList()
)

data class UserPreferences(
    val isAppRunning: Boolean = true,
    val darkMode: Boolean = true,
    val useCelsius: Boolean = true,
    val clickSoundsEnabled: Boolean = true,
    val autoDepartureAlerts: Boolean = true,
    val disasterAlarmEnabled: Boolean = true,
    val homeLatitude: Double? = null,
    val homeLongitude: Double? = null,
    val homeLocationName: String = "Not Set",
    val lastDepartureAlertEpochMs: Long = 0L
)
