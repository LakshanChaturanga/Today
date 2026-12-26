package com.example

import com.example.alerts.NotificationHelper
import com.example.astro.PlanetaryAstronomyEngine
import com.example.model.WeatherData
import com.example.model.WeatherType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TodayCoreUnitTest {

    @Test
    fun planetarySolarSystem_computesAllEightPlanets() {
        val planets = PlanetaryAstronomyEngine.computeSolarSystem(Instant.now())
        assertEquals(8, planets.size)
        assertTrue(planets.any { it.name == "Earth" })
        assertTrue(planets.any { it.name == "Saturn" && it.hasRing })
    }

    @Test
    fun sriLankanPoyaDay_detectsExactPoyaAndNextPoya() {
        val poyaDate = LocalDate.of(2026, 5, 1)
        val specOnPoya = PlanetaryAstronomyEngine.computeDaySpecialities(date = poyaDate)
        assertTrue(specOnPoya.isPoyaToday)
        assertEquals("Vesak Full Moon Poya", specOnPoya.todayPoyaName)

        val nonPoyaDate = LocalDate.of(2026, 12, 26)
        val specAfterPoya = PlanetaryAstronomyEngine.computeDaySpecialities(date = nonPoyaDate)
        assertFalse(specAfterPoya.isPoyaToday)
        assertEquals("Duruthu Full Moon Poya", specAfterPoya.nextPoyaName)
        assertTrue(specAfterPoya.daysUntilNextPoya > 0)
    }

    @Test
    fun smartDepartureMessage_generatesRainAndHotStaySafeMessages() {
        val rainyWeather = WeatherData(
            locationName = "Colombo",
            temperatureC = 25.0,
            feelsLikeC = 26.0,
            rainProbabilityPercent = 80,
            weatherType = WeatherType.RAIN
        )
        val rainMsg = NotificationHelper.buildSmartDepartureMessage(rainyWeather, useCelsius = true)
        assertNotNull(rainMsg)
        assertTrue(rainMsg!!.first.contains("Grab an umbrella", ignoreCase = true))
        assertTrue(rainMsg.second.contains("Stay Safe 🥰"))

        val hotWeather = WeatherData(
            locationName = "Kandy",
            temperatureC = 34.0,
            feelsLikeC = 36.0,
            rainProbabilityPercent = 5,
            weatherType = WeatherType.CLEAR_SUNNY
        )
        val hotMsg = NotificationHelper.buildSmartDepartureMessage(hotWeather, useCelsius = true)
        assertNotNull(hotMsg)
        assertTrue(hotMsg!!.first.contains("Drink more water today", ignoreCase = true))
        assertTrue(hotMsg.second.contains("Stay Safe 🥰"))
    }

    @Test
    fun moonSkyPosition_computesValidAzimuthAndAltitude() {
        val moon = PlanetaryAstronomyEngine.computeMoonSkyPosition(
            instant = Instant.now(),
            latitudeDeg = 6.9271,
            longitudeDeg = 79.8612
        )
        assertTrue(moon.azimuthDeg in 0.0..360.0)
        assertTrue(moon.altitudeDeg in -90.0..90.0)
        assertTrue(moon.distanceKm in 350000..410000)
        assertTrue(moon.azimuthCardinal.isNotBlank())
    }
}
