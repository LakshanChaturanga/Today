package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GeocodedPlace(
    val displayName: String,
    val countryCode: String,
    val thoroughfare: String?
)

class OptimizedGpsTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    fun locationUpdatesFlow(): Flow<Location> = callbackFlow {
        // Emit last known location immediately for instant UX
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                trySend(loc)
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(2000L)
            .setMaxUpdateDelayMillis(8000L)
            .setMinUpdateDistanceMeters(3f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener {
                // Keep flow open even if provider temporarily unavailable
            }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): GeocodedPlace {
        if (!Geocoder.isPresent()) {
            return GeocodedPlace("Lat ${"%.3f".format(lat)}, Lon ${"%.3f".format(lon)}", "LK", null)
        }
        val geocoder = Geocoder(context, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                try {
                    geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            cont.resume(parseAddress(addresses.firstOrNull(), lat, lon))
                        }

                        override fun onError(errorMessage: String?) {
                            cont.resume(GeocodedPlace("Lat ${"%.3f".format(lat)}, Lon ${"%.3f".format(lon)}", "LK", null))
                        }
                    })
                } catch (_: Exception) {
                    cont.resume(GeocodedPlace("Lat ${"%.3f".format(lat)}, Lon ${"%.3f".format(lon)}", "LK", null))
                }
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocation(lat, lon, 1)
                parseAddress(list?.firstOrNull(), lat, lon)
            } catch (_: Exception) {
                GeocodedPlace("Lat ${"%.3f".format(lat)}, Lon ${"%.3f".format(lon)}", "LK", null)
            }
        }
    }

    private fun parseAddress(address: Address?, lat: Double, lon: Double): GeocodedPlace {
        if (address == null) {
            return GeocodedPlace("Lat ${"%.3f".format(lat)}, Lon ${"%.3f".format(lon)}", "LK", null)
        }
        val locality = address.locality ?: address.subAdminArea ?: address.adminArea
        val country = address.countryName
        val label = listOfNotNull(locality, country).distinct().joinToString(", ")
            .ifBlank { "Lat ${"%.3f".format(lat)}, Lon ${"%.3f".format(lon)}" }
        val countryCode = address.countryCode?.uppercase() ?: "LK"
        return GeocodedPlace(
            displayName = label,
            countryCode = countryCode,
            thoroughfare = address.thoroughfare
        )
    }

    companion object {
        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }
    }
}
