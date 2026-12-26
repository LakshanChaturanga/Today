package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit

// --- Open-Meteo Forecast DTOs ---
@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val current: CurrentWeatherDto? = null,
    val hourly: HourlyWeatherDto? = null,
    val daily: DailyWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int? = null,
    @Json(name = "apparent_temperature") val apparentTemperature: Double? = null,
    @Json(name = "is_day") val isDay: Int? = null,
    val precipitation: Double? = null,
    val rain: Double? = null,
    val showers: Double? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
    @Json(name = "cloud_cover") val cloudCover: Int? = null,
    @Json(name = "surface_pressure") val surfacePressure: Double? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null,
    @Json(name = "wind_direction_10m") val windDirection10m: Int? = null,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double? = null
)

@JsonClass(generateAdapter = true)
data class HourlyWeatherDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m") val temperature2m: List<Double?> = emptyList(),
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int?> = emptyList(),
    @Json(name = "dew_point_2m") val dewPoint2m: List<Double?> = emptyList(),
    @Json(name = "uv_index") val uvIndex: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList()
)

// --- Open-Meteo Air Quality DTOs ---
@JsonClass(generateAdapter = true)
data class AirQualityResponse(
    val current: CurrentAirQualityDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentAirQualityDto(
    @Json(name = "us_aqi") val usAqi: Int? = null,
    @Json(name = "european_aqi") val europeanAqi: Int? = null,
    val pm2_5: Double? = null,
    val pm10: Double? = null,
    @Json(name = "nitrogen_dioxide") val nitrogenDioxide: Double? = null,
    val ozone: Double? = null,
    @Json(name = "sulphur_dioxide") val sulphurDioxide: Double? = null,
    @Json(name = "carbon_monoxide") val carbonMonoxide: Double? = null,
    val dust: Double? = null
)

// --- USGS Earthquakes DTOs ---
@JsonClass(generateAdapter = true)
data class UsgsEarthquakeResponse(
    val features: List<UsgsFeature> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UsgsFeature(
    val id: String = "",
    val properties: UsgsProperties? = null,
    val geometry: UsgsGeometry? = null
)

@JsonClass(generateAdapter = true)
data class UsgsProperties(
    val mag: Double? = null,
    val place: String? = null,
    val time: Long? = null,
    val tsunami: Int? = null,
    val title: String? = null
)

@JsonClass(generateAdapter = true)
data class UsgsGeometry(
    val coordinates: List<Double> = emptyList()
)

// --- NASA EONET Natural Events DTOs ---
@JsonClass(generateAdapter = true)
data class EonetResponse(
    val events: List<EonetEvent> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EonetEvent(
    val id: String = "",
    val title: String = "",
    val categories: List<EonetCategory> = emptyList(),
    val geometry: List<EonetGeometry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EonetCategory(
    val id: String = "",
    val title: String = ""
)

@JsonClass(generateAdapter = true)
data class EonetGeometry(
    val date: String = "",
    val coordinates: List<Any> = emptyList()
)

// --- JPL Close Approach Asteroids DTOs ---
@JsonClass(generateAdapter = true)
data class JplCadResponse(
    val count: String? = null,
    val data: List<List<String?>>? = null
)

// --- Nager.Date Public Holidays DTO ---
@JsonClass(generateAdapter = true)
data class PublicHolidayDto(
    val date: String = "",
    val localName: String = "",
    val name: String = ""
)

// --- OSM Overpass Road DTOs ---
@JsonClass(generateAdapter = true)
data class OverpassResponse(
    val elements: List<OverpassElement> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OverpassElement(
    val id: Long = 0L,
    val tags: Map<String, String>? = null
)

interface WeatherApiService {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,rain,showers,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
        @Query("hourly") hourly: String = "temperature_2m,precipitation_probability,weather_code,dew_point_2m,uv_index,visibility",
        @Query("daily") daily: String = "sunrise,sunset",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 2
    ): OpenMeteoResponse
}

interface AirQualityApiService {
    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "us_aqi,european_aqi,pm2_5,pm10,nitrogen_dioxide,ozone,sulphur_dioxide,carbon_monoxide,dust"
    ): AirQualityResponse
}

interface DisasterFeedApiService {
    @GET
    suspend fun getEarthquakes(@Url url: String): UsgsEarthquakeResponse

    @GET
    suspend fun getEonetEvents(@Url url: String): EonetResponse

    @GET
    suspend fun getAsteroidApproaches(@Url url: String): JplCadResponse

    @GET
    suspend fun getPublicHolidays(@Url url: String): List<PublicHolidayDto>

    @GET
    suspend fun queryNearbyRoads(@Url url: String): OverpassResponse
}

object NetworkModule {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val weatherApi: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApiService::class.java)
    }

    val airQualityApi: AirQualityApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://air-quality-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AirQualityApiService::class.java)
    }

    val disasterFeedApi: DisasterFeedApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://earthquake.usgs.gov/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DisasterFeedApiService::class.java)
    }
}
