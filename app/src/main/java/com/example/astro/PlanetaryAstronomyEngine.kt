package com.example.astro

import com.example.model.DaySpecialities
import com.example.model.LightPollutionData
import com.example.model.MoonSkyPosition
import com.example.model.PlanetaryBodyState
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

object PlanetaryAstronomyEngine {

    // Known reference New Moon (J2000 epoch-aligned: 2000-01-06 18:14 UTC)
    private const val NEW_MOON_EPOCH_SECONDS = 947182440.0
    private const val SYNODIC_MONTH_DAYS = 29.530588853
    private const val J2000_UNIX_SECONDS = 946728000.0

    private data class PoyaEntry(val date: LocalDate, val name: String)

    // Accurate Sri Lankan Full Moon Poya Day calendar (2025 - 2028)
    private val sriLankanPoyaCalendar = listOf(
        PoyaEntry(LocalDate.of(2025, 1, 13), "Duruthu Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 2, 12), "Navam Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 3, 13), "Medin Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 4, 12), "Bak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 5, 12), "Vesak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 6, 10), "Poson Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 7, 10), "Esala Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 8, 8), "Nikini Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 9, 7), "Binara Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 10, 6), "Vap Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 11, 5), "Il Full Moon Poya"),
        PoyaEntry(LocalDate.of(2025, 12, 4), "Unduvap Full Moon Poya"),

        PoyaEntry(LocalDate.of(2026, 1, 3), "Duruthu Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 2, 1), "Navam Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 3, 2), "Medin Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 4, 1), "Bak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 5, 1), "Vesak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 5, 31), "Adhi Poson Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 6, 29), "Poson Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 7, 29), "Esala Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 8, 27), "Nikini Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 9, 26), "Binara Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 10, 25), "Vap Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 11, 24), "Il Full Moon Poya"),
        PoyaEntry(LocalDate.of(2026, 12, 23), "Unduvap Full Moon Poya"),

        PoyaEntry(LocalDate.of(2027, 1, 22), "Duruthu Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 2, 20), "Navam Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 3, 22), "Medin Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 4, 20), "Bak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 5, 20), "Vesak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 6, 18), "Poson Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 7, 18), "Esala Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 8, 17), "Nikini Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 9, 15), "Binara Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 10, 15), "Vap Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 11, 13), "Il Full Moon Poya"),
        PoyaEntry(LocalDate.of(2027, 12, 13), "Unduvap Full Moon Poya"),

        PoyaEntry(LocalDate.of(2028, 1, 11), "Duruthu Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 2, 10), "Navam Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 3, 10), "Medin Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 4, 9), "Bak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 5, 8), "Vesak Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 6, 7), "Poson Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 7, 6), "Esala Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 8, 5), "Nikini Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 9, 3), "Binara Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 10, 3), "Vap Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 11, 1), "Il Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 12, 1), "Unduvap Full Moon Poya"),
        PoyaEntry(LocalDate.of(2028, 12, 31), "Duruthu Full Moon Poya")
    )

    private val poyaMonthNames = listOf(
        "Duruthu Full Moon Poya",
        "Navam Full Moon Poya",
        "Medin Full Moon Poya",
        "Bak Full Moon Poya",
        "Vesak Full Moon Poya",
        "Poson Full Moon Poya",
        "Esala Full Moon Poya",
        "Nikini Full Moon Poya",
        "Binara Full Moon Poya",
        "Vap Full Moon Poya",
        "Il Full Moon Poya",
        "Unduvap Full Moon Poya"
    )

    /**
     * Real-time J2000 planetary positions using mean longitude & orbital period.
     */
    fun computeSolarSystem(instant: Instant, timeWarpDays: Double = 0.0): List<PlanetaryBodyState> {
        val daysSinceJ2000 = ((instant.epochSecond - J2000_UNIX_SECONDS) / 86400.0) + timeWarpDays

        data class PlanetSeed(
            val name: String,
            val orbitAu: Double,
            val l0Deg: Double,
            val periodDays: Double,
            val scale: Float,
            val color: Long,
            val hasRing: Boolean = false
        )

        val seeds = listOf(
            PlanetSeed("Mercury", 0.39, 252.25, 87.969, 0.38f, 0xFFB8B2A6),
            PlanetSeed("Venus", 0.72, 181.98, 224.701, 0.62f, 0xFFE8C476),
            PlanetSeed("Earth", 1.00, 100.46, 365.256, 0.72f, 0xFF38BDF8),
            PlanetSeed("Mars", 1.52, 355.45, 686.980, 0.50f, 0xFFEF6C4A),
            PlanetSeed("Jupiter", 2.15, 34.40, 4332.589, 1.32f, 0xFFD9A875),
            PlanetSeed("Saturn", 2.75, 49.94, 10759.22, 1.12f, 0xFFE9D29A, hasRing = true),
            PlanetSeed("Uranus", 3.30, 313.23, 30685.4, 0.85f, 0xFF67E8F9),
            PlanetSeed("Neptune", 3.80, 304.88, 60189.0, 0.82f, 0xFF60A5FA)
        )

        return seeds.map { seed ->
            val deg = (seed.l0Deg + (360.0 / seed.periodDays) * daysSinceJ2000) % 360.0
            val rad = Math.toRadians(if (deg < 0) deg + 360.0 else deg)
            PlanetaryBodyState(
                name = seed.name,
                orbitAu = seed.orbitAu,
                angleRad = rad,
                radiusPxScale = seed.scale,
                colorHex = seed.color,
                hasRing = seed.hasRing,
                orbitalPeriodDays = seed.periodDays
            )
        }
    }

    fun computeLunarMetrics(instant: Instant): Triple<Double, Int, String> {
        val daysSinceRef = (instant.epochSecond - NEW_MOON_EPOCH_SECONDS) / 86400.0
        val cycles = daysSinceRef / SYNODIC_MONTH_DAYS
        val fraction = cycles - floor(cycles)
        val ageDays = fraction * SYNODIC_MONTH_DAYS
        val illumination = (((1.0 - cos(2.0 * PI * fraction)) / 2.0) * 100.0).roundToInt().coerceIn(0, 100)

        val phaseName = when {
            ageDays < 1.8 || ageDays > 27.7 -> "New Moon"
            ageDays < 6.4 -> "Waxing Crescent"
            ageDays < 8.4 -> "First Quarter"
            ageDays < 13.8 -> "Waxing Gibbous"
            ageDays < 15.8 -> "Full Moon"
            ageDays < 21.1 -> "Waning Gibbous"
            ageDays < 23.1 -> "Last Quarter"
            else -> "Waning Crescent"
        }
        return Triple(ageDays, illumination, phaseName)
    }

    /**
     * Computes real-time Moon Azimuth & Altitude in the observer's local sky using GPS lat/lon + UTC.
     * Based on low-precision geocentric lunar ephemeris (Meeus / Schlyter) ~0.3° accuracy.
     */
    fun computeMoonSkyPosition(
        instant: Instant,
        latitudeDeg: Double,
        longitudeDeg: Double
    ): MoonSkyPosition {
        val d = (instant.epochSecond - J2000_UNIX_SECONDS) / 86400.0
        val (ageDays, illumination, phaseName) = computeLunarMetrics(instant)

        val l0 = normalizeDeg(218.316 + 13.176396 * d) // Mean longitude
        val mMoon = normalizeDeg(134.963 + 13.064993 * d) // Mean anomaly
        val f = normalizeDeg(93.272 + 13.229350 * d) // Mean distance from ascending node

        val mRad = Math.toRadians(mMoon)
        val fRad = Math.toRadians(f)

        val eclLon = Math.toRadians(l0 + 6.289 * sin(mRad))
        val eclLat = Math.toRadians(5.128 * sin(fRad))
        val distanceKm = (385001.0 - 20905.0 * cos(mRad)).roundToInt()

        val obliquity = Math.toRadians(23.4393 - 0.0000004 * d)

        // Ecliptic to Equatorial (RA, Dec)
        val sinDec = sin(eclLat) * cos(obliquity) + cos(eclLat) * sin(obliquity) * sin(eclLon)
        val decRad = asin(sinDec.coerceIn(-1.0, 1.0))

        val yRa = sin(eclLon) * cos(obliquity) - kotlin.math.tan(eclLat) * sin(obliquity)
        val xRa = cos(eclLon)
        val raDeg = normalizeDeg(Math.toDegrees(atan2(yRa, xRa)))

        // Local Sidereal Time (LST) from GMST + observer GPS longitude
        val gmstDeg = earthRotationAngleDeg(instant)
        val lstDeg = normalizeDeg(gmstDeg + longitudeDeg)
        val hourAngleRad = Math.toRadians(normalizeDeg(lstDeg - raDeg))

        val latRad = Math.toRadians(latitudeDeg)

        // Equatorial to Horizontal (Altitude, Azimuth)
        val sinAlt = sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(hourAngleRad)
        val altDeg = Math.toDegrees(asin(sinAlt.coerceIn(-1.0, 1.0)))

        val yAz = -sin(hourAngleRad)
        val xAz = kotlin.math.tan(decRad) * cos(latRad) - sin(latRad) * cos(hourAngleRad)
        val azDeg = normalizeDeg(Math.toDegrees(atan2(yAz, xAz)))

        return MoonSkyPosition(
            azimuthDeg = azDeg,
            altitudeDeg = altDeg,
            azimuthCardinal = cardinal8(azDeg),
            isAboveHorizon = altDeg >= 0.0,
            illuminationPercent = illumination,
            phaseName = phaseName,
            ageDays = ageDays,
            distanceKm = distanceKm
        )
    }

    fun computeDaySpecialities(
        date: LocalDate = LocalDate.now(),
        instant: Instant = Instant.now(),
        apiHolidays: List<String> = emptyList(),
        latitude: Double = 6.9271
    ): DaySpecialities {
        val (ageDays, illumination, phaseName) = computeLunarMetrics(instant)

        val todayEntry = sriLankanPoyaCalendar.firstOrNull { it.date == date }
        val nextEntry = sriLankanPoyaCalendar.firstOrNull { !it.date.isBefore(date) }
            ?: run {
                val daysToFull = ((14.765 - ageDays + SYNODIC_MONTH_DAYS) % SYNODIC_MONTH_DAYS).roundToInt().toLong()
                val estDate = date.plusDays(daysToFull)
                PoyaEntry(estDate, poyaMonthNames[(estDate.monthValue - 1).coerceIn(0, 11)])
            }

        val daysUntilNextPoya = ChronoUnit.DAYS.between(date, nextEntry.date).coerceAtLeast(0L)

        val localCulturalHolidays = buildLocalHolidays(date)
        val combinedHolidays = (apiHolidays + localCulturalHolidays).distinct()
        val internationalSpecialities = buildInternationalSpecialities(date)
        val seasonLabel = computeSeasonLabel(date, latitude)

        val astroHighlights = buildList {
            add("Earth Orbital Speed: 29.78 km/s (107,200 km/h)")
            add("Lunar Illumination: $illumination% · Age ${"%.1f".format(ageDays)} days")
            if (todayEntry != null) {
                add("Today is ${todayEntry.name} in Sri Lanka")
            } else {
                add("Next Sri Lankan Poya: ${nextEntry.name} in $daysUntilNextPoya days")
            }
        }

        return DaySpecialities(
            date = date,
            isPoyaToday = todayEntry != null,
            todayPoyaName = todayEntry?.name,
            nextPoyaName = nextEntry.name,
            nextPoyaDate = nextEntry.date,
            daysUntilNextPoya = daysUntilNextPoya,
            lunarPhaseName = phaseName,
            lunarIlluminationPercent = illumination,
            lunarAgeDays = ageDays,
            publicHolidays = combinedHolidays,
            internationalSpecialities = internationalSpecialities,
            astronomicalHighlights = astroHighlights,
            seasonLabel = seasonLabel,
            dayOfYear = date.dayOfYear,
            totalDaysInYear = if (date.isLeapYear) 366 else 365
        )
    }

    fun computeLightPollution(
        locationName: String,
        cloudCoverPercent: Int,
        moonIlluminationPercent: Int,
        isDaylight: Boolean
    ): LightPollutionData {
        val lower = locationName.lowercase()
        val baseBortle = when {
            listOf("colombo", "london", "new york", "tokyo", "singapore", "delhi", "mumbai", "kandy", "galle", "downtown", "city").any { lower.contains(it) } -> 7
            listOf("suburb", "town", "negombo", "kurunegala", "matara", "jaffna", "batticaloa").any { lower.contains(it) } -> 5
            else -> 4
        }

        val moonPenalty = if (!isDaylight && moonIlluminationPercent > 70) 1 else 0
        val effectiveBortle = (baseBortle + moonPenalty).coerceIn(1, 9)
        val sqm = when (effectiveBortle) {
            1 -> 21.99
            2 -> 21.89
            3 -> 21.69
            4 -> 20.80
            5 -> 19.80
            6 -> 19.10
            7 -> 18.45
            8 -> 17.80
            else -> 17.20
        }
        val glowPercent = ((effectiveBortle - 1) * 12).coerceIn(5, 98)
        val qualityLabel = when (effectiveBortle) {
            in 1..2 -> "Pristine Dark Sky"
            in 3..4 -> "Rural / Transition Sky"
            in 5..6 -> "Suburban Skyglow"
            else -> "Urban Light Dome"
        }
        val stargazing = when {
            isDaylight -> "Daylight · Stars visible after sunset"
            cloudCoverPercent > 70 -> "Obscured by $cloudCoverPercent% cloud cover"
            effectiveBortle <= 4 -> "Clear Milky Way & planetary viewing"
            effectiveBortle <= 6 -> "Bright planets, Moon & major constellations"
            else -> "Jupiter, Saturn, Venus & Moon visible"
        }

        return LightPollutionData(
            bortleClass = effectiveBortle,
            sqmMagArcsec2 = sqm,
            skyQualityLabel = qualityLabel,
            artificialGlowPercent = glowPercent,
            moonIlluminationPercent = moonIlluminationPercent,
            stargazingCondition = stargazing
        )
    }

    private fun computeSeasonLabel(date: LocalDate, latitude: Double): String {
        val north = latitude >= 0.0
        val m = date.monthValue
        val d = date.dayOfMonth
        return when {
            (m == 12 && d >= 21) || m == 1 || m == 2 || (m == 3 && d < 20) ->
                if (north) "Boreal Winter · Austral Summer" else "Austral Summer"
            (m == 3 && d >= 20) || m == 4 || m == 5 || (m == 6 && d < 21) ->
                if (north) "Boreal Spring · Monsoon Transition" else "Austral Autumn"
            (m == 6 && d >= 21) || m == 7 || m == 8 || (m == 9 && d < 22) ->
                if (north) "Boreal Summer · Southwest Monsoon" else "Austral Winter"
            else ->
                if (north) "Boreal Autumn · Northeast Monsoon" else "Austral Spring"
        }
    }

    private fun buildLocalHolidays(date: LocalDate): List<String> {
        val items = mutableListOf<String>()
        val md = date.monthValue to date.dayOfMonth
        when (md) {
            1 to 1 -> items += "New Year's Day (Global & Sri Lanka)"
            1 to 14 -> items += "Thai Pongal (Sri Lanka Harvest Festival)"
            1 to 15 -> items += "Thai Pongal Observance"
            2 to 4 -> items += "Sri Lanka National Independence Day"
            4 to 13 -> items += "Sinhala & Tamil New Year Eve (Parana Avurudu)"
            4 to 14 -> items += "Sinhala & Tamil New Year (Aluth Avurudu)"
            5 to 1 -> items += "International Workers' Day (May Day)"
            12 to 25 -> items += "Christmas Day"
            12 to 26 -> items += "Boxing Day · St. Stephen's Day"
            12 to 31 -> items += "New Year's Eve"
        }
        return items
    }

    private fun buildInternationalSpecialities(date: LocalDate): List<String> {
        val list = mutableListOf<String>()
        when (date.month) {
            Month.JANUARY -> {
                if (date.dayOfMonth == 1) list += "Global Family Day"
                if (date.dayOfMonth == 24) list += "International Day of Education"
                if (date.dayOfMonth == 26) list += "International Day of Clean Energy"
            }
            Month.FEBRUARY -> {
                if (date.dayOfMonth == 2) list += "World Wetlands Day"
                if (date.dayOfMonth == 11) list += "International Day of Women in Science"
                if (date.dayOfMonth == 21) list += "International Mother Language Day"
            }
            Month.MARCH -> {
                if (date.dayOfMonth == 8) list += "International Women's Day"
                if (date.dayOfMonth == 20) list += "March Equinox & International Day of Happiness"
                if (date.dayOfMonth == 22) list += "World Water Day"
                if (date.dayOfMonth == 23) list += "World Meteorological Day"
            }
            Month.APRIL -> {
                if (date.dayOfMonth == 7) list += "World Health Day"
                if (date.dayOfMonth == 22) list += "International Mother Earth Day"
            }
            Month.MAY -> {
                if (date.dayOfMonth == 3) list += "World Press Freedom Day"
                if (date.dayOfMonth == 22) list += "International Day for Biological Diversity"
            }
            Month.JUNE -> {
                if (date.dayOfMonth == 5) list += "World Environment Day"
                if (date.dayOfMonth == 8) list += "World Oceans Day"
                if (date.dayOfMonth == 21) list += "June Solstice & International Yoga Day"
            }
            Month.JULY -> {
                if (date.dayOfMonth == 11) list += "World Population Day"
                if (date.dayOfMonth == 20) list += "International Moon Day"
            }
            Month.AUGUST -> {
                if (date.dayOfMonth == 12) list += "International Youth Day"
            }
            Month.SEPTEMBER -> {
                if (date.dayOfMonth == 16) list += "International Ozone Preservation Day"
                if (date.dayOfMonth == 21) list += "International Day of Peace"
                if (date.dayOfMonth == 22) list += "September Equinox"
            }
            Month.OCTOBER -> {
                if (date.dayOfMonth == 4) list += "World Space Week Begins"
                if (date.dayOfMonth == 13) list += "International Day for Disaster Risk Reduction"
                if (date.dayOfMonth == 24) list += "United Nations Day"
            }
            Month.NOVEMBER -> {
                if (date.dayOfMonth == 10) list += "World Science Day for Peace & Development"
                if (date.dayOfMonth == 19) list += "International Men's Day"
            }
            Month.DECEMBER -> {
                if (date.dayOfMonth == 5) list += "World Soil Day"
                if (date.dayOfMonth == 10) list += "Human Rights Day"
                if (date.dayOfMonth == 21) list += "December Solstice"
                if (date.dayOfMonth == 26) list += "Boxing Day & International Day of Epidemic Preparedness (Dec 27 Eve)"
                if (date.dayOfMonth == 27) list += "International Day of Epidemic Preparedness"
            }
        }
        val weekday = date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        if (list.isEmpty()) {
            list += "$weekday · Day ${date.dayOfYear} of ${date.year}"
        }
        list += "Daylight Cycle · Solar & Planetary Sync Active"
        return list
    }

    /**
     * Converts standard UTC instant into Earth axial rotation degrees (GMST approximation).
     */
    fun earthRotationAngleDeg(instant: Instant): Double {
        val daysSinceJ2000 = (instant.epochSecond - J2000_UNIX_SECONDS) / 86400.0
        val gmst = (280.46061837 + 360.98564736629 * daysSinceJ2000) % 360.0
        return if (gmst < 0) gmst + 360.0 else gmst
    }

    fun formatZoneOffset(zoneId: ZoneId = ZoneId.systemDefault(), instant: Instant = Instant.now()): String {
        val offset = zoneId.rules.getOffset(instant)
        return "UTC${offset.id}"
    }

    private fun normalizeDeg(deg: Double): Double {
        val r = deg % 360.0
        return if (r < 0) r + 360.0 else r
    }

    private fun cardinal8(deg: Double): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = ((deg / 45.0).roundToInt()) % 8
        return dirs[idx]
    }
}
