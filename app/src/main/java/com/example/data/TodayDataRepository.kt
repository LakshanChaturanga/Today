package com.example.data

import com.example.astro.PlanetaryAstronomyEngine
import com.example.location.OptimizedGpsTracker
import com.example.model.AirPollutionData
import com.example.model.AlertSeverity
import com.example.model.DisasterAlert
import com.example.model.DisasterType
import com.example.model.HourlyForecastPoint
import com.example.model.TrafficInfo
import com.example.model.TrafficLevel
import com.example.model.UmbrellaStatus
import com.example.model.WeatherData
import com.example.model.WeatherType
import com.example.network.NetworkModule
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class LiveEnvironmentBundle(
    val weather: WeatherData,
    val airPollution: AirPollutionData,
    val disasters: List<DisasterAlert>,
    val apiHolidaysToday: List<String>
)

class TodayDataRepository {

    suspend fun fetchLiveEnvironment(
        lat: Double,
        lon: Double,
        placeName: String,
        countryCode: String
    ): LiveEnvironmentBundle = coroutineScope {
        val weatherDeferred = async {
            runCatching { NetworkModule.weatherApi.getForecast(lat, lon) }.getOrNull()
        }
        val airDeferred = async {
            runCatching { NetworkModule.airQualityApi.getAirQuality(lat, lon) }.getOrNull()
        }
        val quakesDeferred = async {
            val url = "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&limit=15&minmagnitude=3.5"
            runCatching { NetworkModule.disasterFeedApi.getEarthquakes(url) }.getOrNull()
        }
        val eonetDeferred = async {
            val url = "https://eonet.gsfc.nasa.gov/api/v3/events?status=open&limit=15"
            runCatching { NetworkModule.disasterFeedApi.getEonetEvents(url) }.getOrNull()
        }
        val asteroidDeferred = async {
            val todayStr = LocalDate.now().toString()
            val url = "https://ssd-api.jpl.nasa.gov/cad.api?dist-max=0.05&date-min=$todayStr&sort=dist"
            runCatching { NetworkModule.disasterFeedApi.getAsteroidApproaches(url) }.getOrNull()
        }
        val holidaysDeferred = async {
            val year = LocalDate.now().year
            val code = countryCode.ifBlank { "LK" }
            val url = "https://date.nager.at/api/v3/PublicHolidays/$year/$code"
            runCatching { NetworkModule.disasterFeedApi.getPublicHolidays(url) }.getOrNull()
        }

        val weatherDto = weatherDeferred.await()
        val airDto = airDeferred.await()
        val quakesDto = quakesDeferred.await()
        val eonetDto = eonetDeferred.await()
        val asteroidDto = asteroidDeferred.await()
        val holidaysDto = holidaysDeferred.await()

        val weather = parseWeather(weatherDto, placeName, countryCode)
        val air = parseAirQuality(airDto)
        val disasters = buildDisasterAlerts(lat, lon, weather, quakesDto, eonetDto, asteroidDto)

        val todayIso = LocalDate.now().toString()
        val apiHolidays = holidaysDto
            ?.filter { it.date == todayIso }
            ?.map { it.localName.ifBlank { it.name } }
            ?: emptyList()

        LiveEnvironmentBundle(
            weather = weather,
            airPollution = air,
            disasters = disasters,
            apiHolidaysToday = apiHolidays
        )
    }

    suspend fun queryRoadTraffic(
        lat: Double,
        lon: Double,
        speedMps: Float,
        geocodedThoroughfare: String?
    ): TrafficInfo {
        val speedKmh = (speedMps * 3.6).coerceAtLeast(0.0)
        val isInVehicle = speedKmh >= 16.0
        val overpassQuery = "[out:json][timeout:6];way(around:45,$lat,$lon)[\"highway\"];out tags 3;"
        val encoded = URLEncoder.encode(overpassQuery, StandardCharsets.UTF_8.name())
        val overpassUrl = "https://overpass-api.de/api/interpreter?data=$encoded"

        val elements = runCatching {
            NetworkModule.disasterFeedApi.queryNearbyRoads(overpassUrl).elements
        }.getOrNull().orEmpty()

        val bestWay = elements.firstOrNull { !it.tags.isNullOrEmpty() }?.tags
        val highwayType = bestWay?.get("highway")
        val osmRoadName = bestWay?.get("name") ?: bestWay?.get("ref")
        val maxSpeedTag = bestWay?.get("maxspeed")?.filter { it.isDigit() }?.toIntOrNull()

        val roadName = osmRoadName ?: geocodedThoroughfare ?: if (highwayType != null) {
            "${highwayType.replace('_', ' ').replaceFirstChar { it.uppercase() }} Road"
        } else {
            "Off-road / Local Area"
        }

        val isOnRoad = highwayType != null || !geocodedThoroughfare.isNullOrBlank()
        val expectedLimit = maxSpeedTag ?: when (highwayType) {
            "motorway", "trunk" -> 100
            "primary" -> 70
            "secondary" -> 60
            "tertiary" -> 50
            "residential", "service" -> 35
            else -> 50
        }

        val (trafficLevel, advisory) = when {
            !isOnRoad -> TrafficLevel.UNKNOWN to "Not currently detected on a major mapped road."
            !isInVehicle && speedKmh < 5.0 -> TrafficLevel.FREE_FLOW to "On $roadName · Stationary or pedestrian pace."
            !isInVehicle -> TrafficLevel.MODERATE to "Slow movement (${"%.0f".format(speedKmh)} km/h) on $roadName."
            speedKmh >= expectedLimit * 0.72 -> TrafficLevel.FREE_FLOW to "Vehicle moving smoothly at ${"%.0f".format(speedKmh)} km/h on $roadName."
            speedKmh >= expectedLimit * 0.35 -> TrafficLevel.MODERATE to "Moderate traffic slowdown (${"%.0f".format(speedKmh)}/$expectedLimit km/h) on $roadName."
            else -> TrafficLevel.HEAVY to "Heavy traffic congestion (${"%.0f".format(speedKmh)} km/h vs $expectedLimit km/h limit) on $roadName."
        }

        return TrafficInfo(
            isOnRoad = isOnRoad,
            isInVehicle = isInVehicle,
            roadName = roadName,
            roadClass = highwayType?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: "Local",
            speedLimitKmh = expectedLimit,
            currentSpeedKmh = speedKmh,
            congestionLevel = trafficLevel,
            advisoryText = advisory
        )
    }

    private fun parseWeather(
        dto: com.example.network.OpenMeteoResponse?,
        placeName: String,
        countryCode: String
    ): WeatherData {
        val current = dto?.current ?: return WeatherData(
            locationName = placeName,
            countryCode = countryCode,
            isLiveSynced = false
        )

        val temp = current.temperature2m ?: 26.0
        val feels = current.apparentTemperature ?: temp
        val humidity = current.relativeHumidity2m ?: 70
        val isDay = (current.isDay ?: 1) == 1
        val precip = current.precipitation ?: 0.0
        val wmo = current.weatherCode ?: 1
        val clouds = current.cloudCover ?: 25
        val pressure = current.surfacePressure ?: 1012.0
        val windSpeed = current.windSpeed10m ?: 10.0
        val windDir = current.windDirection10m ?: 0
        val windGust = current.windGusts10m ?: windSpeed

        val nowHourPrefix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH"))
        val hourlyTimes = dto.hourly?.time.orEmpty()
        val currentIdx = hourlyTimes.indexOfFirst { it.startsWith(nowHourPrefix) }.coerceAtLeast(0)

        val dewPoint = dto.hourly?.dewPoint2m?.getOrNull(currentIdx) ?: (temp - ((100 - humidity) / 5.0))
        val uvIndex = dto.hourly?.uvIndex?.getOrNull(currentIdx) ?: if (isDay) 5.0 else 0.0
        val visMeters = dto.hourly?.visibility?.getOrNull(currentIdx) ?: 15000.0

        val next6Prob = (0..5).mapNotNull { offset ->
            dto.hourly?.precipitationProbability?.getOrNull(currentIdx + offset)
        }.maxOrNull() ?: if (precip > 0.1) 80 else 15

        val twelveHourFmt = DateTimeFormatter.ofPattern("h:mm a")
        val hourlyHourFmt = DateTimeFormatter.ofPattern("h a")

        val hourlyPoints = (1..8).mapNotNull { offset ->
            val idx = currentIdx + offset
            val timeStr = hourlyTimes.getOrNull(idx) ?: return@mapNotNull null
            val hourLabel = runCatching {
                LocalDateTime.parse(timeStr).format(hourlyHourFmt)
            }.getOrElse { timeStr.substringAfter('T').take(5) }
            HourlyForecastPoint(
                hourLabel = hourLabel,
                tempC = dto.hourly?.temperature2m?.getOrNull(idx) ?: temp,
                precipProb = dto.hourly?.precipitationProbability?.getOrNull(idx) ?: 0,
                wmoCode = dto.hourly?.weatherCode?.getOrNull(idx) ?: wmo
            )
        }

        val sunrise = dto.daily?.sunrise?.firstOrNull()?.let { raw ->
            runCatching { LocalDateTime.parse(raw).format(twelveHourFmt) }.getOrNull()
        } ?: "6:15 AM"
        val sunset = dto.daily?.sunset?.firstOrNull()?.let { raw ->
            runCatching { LocalDateTime.parse(raw).format(twelveHourFmt) }.getOrNull()
        } ?: "6:05 PM"

        val weatherType = mapWmoToWeatherType(wmo, isDay, windSpeed, precip)
        val conditionLabel = mapWmoToLabel(wmo, windSpeed)

        val (umbrellaStatus, umbrellaAdvice) = computeUmbrellaAdvice(
            weatherType = weatherType,
            rainProb = next6Prob,
            precipMm = precip,
            windSpeedKmh = windSpeed,
            uvIndex = uvIndex
        )

        return WeatherData(
            locationName = placeName,
            countryCode = countryCode,
            temperatureC = temp,
            feelsLikeC = feels,
            humidityPercent = humidity,
            dewPointC = dewPoint,
            pressureHpa = pressure,
            windSpeedKmh = windSpeed,
            windDirectionDeg = windDir,
            windGustKmh = windGust,
            cloudCoverPercent = clouds,
            precipitationMm = precip,
            rainProbabilityPercent = next6Prob,
            wmoCode = wmo,
            conditionLabel = conditionLabel,
            weatherType = weatherType,
            uvIndex = uvIndex,
            visibilityKm = visMeters / 1000.0,
            sunriseText = sunrise,
            sunsetText = sunset,
            isDaylight = isDay,
            umbrellaStatus = umbrellaStatus,
            umbrellaAdvice = umbrellaAdvice,
            hourly = hourlyPoints,
            updatedAtEpochMs = System.currentTimeMillis(),
            isLiveSynced = true
        )
    }

    private fun parseAirQuality(dto: com.example.network.AirQualityResponse?): AirPollutionData {
        val cur = dto?.current ?: return AirPollutionData()
        val aqi = cur.usAqi ?: 25
        val category = when {
            aqi <= 50 -> "Good"
            aqi <= 100 -> "Moderate"
            aqi <= 150 -> "Sensitive Groups"
            aqi <= 200 -> "Unhealthy"
            aqi <= 300 -> "Very Unhealthy"
            else -> "Hazardous"
        }
        return AirPollutionData(
            usAqi = aqi,
            euAqi = cur.europeanAqi ?: aqi,
            pm25 = cur.pm2_5 ?: 0.0,
            pm10 = cur.pm10 ?: 0.0,
            no2 = cur.nitrogenDioxide ?: 0.0,
            o3 = cur.ozone ?: 0.0,
            so2 = cur.sulphurDioxide ?: 0.0,
            co = cur.carbonMonoxide ?: 0.0,
            dust = cur.dust ?: 0.0,
            category = category
        )
    }

    private fun buildDisasterAlerts(
        lat: Double,
        lon: Double,
        weather: WeatherData,
        quakes: com.example.network.UsgsEarthquakeResponse?,
        eonet: com.example.network.EonetResponse?,
        asteroids: com.example.network.JplCadResponse?
    ): List<DisasterAlert> {
        val alerts = mutableListOf<DisasterAlert>()

        // 1. Local severe weather hazards
        if (weather.weatherType == WeatherType.THUNDERSTORM) {
            alerts += DisasterAlert(
                id = "local_thunder",
                type = DisasterType.THUNDERSTORM,
                title = "Active Thunderstorm Alert",
                description = "Severe thundering detected near ${weather.locationName}. Seek shelter indoors.",
                severity = AlertSeverity.EMERGENCY,
                distanceKm = 0.0,
                source = "Open-Meteo WMO",
                timestampMs = System.currentTimeMillis()
            )
        } else if (weather.weatherType == WeatherType.HEAVY_RAIN || weather.precipitationMm >= 8.0) {
            alerts += DisasterAlert(
                id = "local_heavy_rain",
                type = DisasterType.HEAVY_RAIN,
                title = "Heavy Rain & Flash Flood Risk",
                description = "${"%.1f".format(weather.precipitationMm)} mm precipitation right now. Drive with caution.",
                severity = AlertSeverity.WARNING,
                distanceKm = 0.0,
                source = "Open-Meteo WMO",
                timestampMs = System.currentTimeMillis()
            )
        }
        if (weather.windGustKmh >= 62.0) {
            alerts += DisasterAlert(
                id = "local_cyclone_wind",
                type = DisasterType.HURRICANE,
                title = "Gale / Cyclone Wind Warning",
                description = "Wind gusts reaching ${weather.windGustKmh.roundToInt()} km/h.",
                severity = AlertSeverity.EMERGENCY,
                distanceKm = 0.0,
                source = "Open-Meteo Wind",
                timestampMs = System.currentTimeMillis()
            )
        }

        // 2. USGS Earthquakes & Tsunami triggers
        quakes?.features?.forEach { feature ->
            val props = feature.properties ?: return@forEach
            val coords = feature.geometry?.coordinates ?: return@forEach
            if (coords.size < 2) return@forEach
            val eqLon = coords[0]
            val eqLat = coords[1]
            val distKm = OptimizedGpsTracker.distanceMeters(lat, lon, eqLat, eqLon) / 1000.0
            val mag = props.mag ?: 0.0
            val hasTsunami = (props.tsunami ?: 0) == 1

            if (hasTsunami) {
                alerts += DisasterAlert(
                    id = "tsunami_${feature.id}",
                    type = DisasterType.TSUNAMI,
                    title = "Tsunami Watch: M${"%.1f".format(mag)}",
                    description = "${props.place ?: "Oceanic Epicenter"} (${distKm.roundToInt()} km away)",
                    severity = if (distKm < 1500.0) AlertSeverity.EMERGENCY else AlertSeverity.WARNING,
                    distanceKm = distKm,
                    source = "USGS / Tsunami",
                    timestampMs = props.time ?: System.currentTimeMillis()
                )
            } else if (mag >= 4.5 || distKm < 600.0) {
                val sev = if (mag >= 5.5 && distKm < 350.0) AlertSeverity.EMERGENCY else AlertSeverity.WATCH
                alerts += DisasterAlert(
                    id = "eq_${feature.id}",
                    type = DisasterType.EARTHQUAKE,
                    title = "M${"%.1f".format(mag)} Earthquake",
                    description = "${props.place ?: "Detected Seismic Event"} · ${distKm.roundToInt()} km away",
                    severity = sev,
                    distanceKm = distKm,
                    source = "USGS Seismic",
                    timestampMs = props.time ?: System.currentTimeMillis()
                )
            }
        }

        // 3. NASA EONET Storms / Wildfires
        eonet?.events?.take(6)?.forEach { ev ->
            val catId = ev.categories.firstOrNull()?.id ?: ""
            val type = when (catId) {
                "severeStorms" -> DisasterType.HURRICANE
                "wildfires" -> DisasterType.WILDFIRE
                "floods" -> DisasterType.HEAVY_RAIN
                else -> DisasterType.HURRICANE
            }
            alerts += DisasterAlert(
                id = "eonet_${ev.id}",
                type = type,
                title = ev.title,
                description = "Active ${ev.categories.firstOrNull()?.title ?: "Natural"} event tracked by NASA Earth Observatory.",
                severity = AlertSeverity.WATCH,
                distanceKm = null,
                source = "NASA EONET",
                timestampMs = System.currentTimeMillis()
            )
        }

        // 4. JPL Close-Approach Asteroids
        asteroids?.data?.firstOrNull()?.let { row ->
            val name = row.getOrNull(0) ?: "NEO"
            val date = row.getOrNull(3) ?: "Soon"
            val distAu = row.getOrNull(4)?.toDoubleOrNull() ?: 0.05
            val lunarDist = distAu * 389.17
            alerts += DisasterAlert(
                id = "jpl_$name",
                type = DisasterType.ASTEROID,
                title = "Near-Earth Asteroid $name",
                description = "Closest approach $date at ${"%.1f".format(lunarDist)} Lunar Distances.",
                severity = if (lunarDist < 1.0) AlertSeverity.WARNING else AlertSeverity.WATCH,
                distanceKm = distAu * 149597870.7,
                source = "NASA JPL CAD",
                timestampMs = Instant.now().toEpochMilli()
            )
        }

        return alerts.take(12)
    }

    private fun mapWmoToWeatherType(wmo: Int, isDay: Boolean, windKmh: Double, precipMm: Double): WeatherType {
        return when {
            wmo in 95..99 -> WeatherType.THUNDERSTORM
            wmo in listOf(65, 67, 81, 82) || precipMm >= 5.0 -> WeatherType.HEAVY_RAIN
            wmo in listOf(51, 53, 55, 56, 57, 61, 63, 66, 80) || precipMm > 0.2 -> WeatherType.RAIN
            windKmh >= 38.0 -> WeatherType.WINDY
            wmo in listOf(3, 45, 48) -> WeatherType.CLOUDY
            wmo in listOf(1, 2) -> WeatherType.PARTLY_CLOUDY
            else -> if (isDay) WeatherType.CLEAR_SUNNY else WeatherType.CLEAR_NIGHT
        }
    }

    private fun mapWmoToLabel(wmo: Int, windKmh: Double): String = when {
        wmo == 0 -> if (windKmh >= 35) "Clear & Windy" else "Clear Sky"
        wmo == 1 -> "Mainly Clear"
        wmo == 2 -> "Partly Cloudy"
        wmo == 3 -> "Overcast Clouds"
        wmo in 45..48 -> "Mist & Fog"
        wmo in 51..57 -> "Light Drizzle"
        wmo in 61..63 -> "Steady Rain"
        wmo == 65 || wmo == 82 -> "Heavy Rain"
        wmo in 80..81 -> "Rain Showers"
        wmo in 95..99 -> "Thunderstorm"
        else -> "Variable Sky"
    }

    private fun computeUmbrellaAdvice(
        weatherType: WeatherType,
        rainProb: Int,
        precipMm: Double,
        windSpeedKmh: Double,
        uvIndex: Double
    ): Pair<UmbrellaStatus, String> {
        return when {
            weatherType == WeatherType.THUNDERSTORM ->
                UmbrellaStatus.STRONG_WIND_RAINCOAT to "Storm & lightning risk! Wear a raincoat & stay indoors."
            (weatherType == WeatherType.HEAVY_RAIN || weatherType == WeatherType.RAIN || rainProb >= 55 || precipMm > 0.2) && windSpeedKmh >= 38.0 ->
                UmbrellaStatus.STRONG_WIND_RAINCOAT to "Rain + high wind (${windSpeedKmh.roundToInt()} km/h) — raincoat recommended over umbrella."
            weatherType == WeatherType.HEAVY_RAIN || weatherType == WeatherType.RAIN || rainProb >= 45 || precipMm > 0.2 ->
                UmbrellaStatus.GRAB_UMBRELLA to "Grab an umbrella today ($rainProb% rain chance)."
            uvIndex >= 6.5 ->
                UmbrellaStatus.SUN_PROTECTION to "No rain expected — grab sunglasses or UV umbrella (UV ${"%.1f".format(uvIndex)})."
            else ->
                UmbrellaStatus.NO_UMBRELLA_NEEDED to "No umbrella needed today ($rainProb% rain chance)."
        }
    }
}
