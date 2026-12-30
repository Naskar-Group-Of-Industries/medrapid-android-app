package com.rapidmed.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ExactGpsFix(
    val point: LatLngPoint,
    val accuracyMeters: Float
)

object LocationHelper {

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    /**
     * Fetches a fresh high-accuracy GPS fix using Google Play Services FusedLocationProviderClient,
     * falling back to active single update and LocationManager if needed.
     */
    @SuppressLint("MissingPermission")
    fun requestExactLocation(
        context: Context,
        onFix: (ExactGpsFix) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isLocationEnabled(context)) {
            onError("GPS_OFF")
            return
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc: Location? ->
                if (loc != null) {
                    onFix(ExactGpsFix(LatLngPoint(loc.latitude, loc.longitude), loc.accuracy))
                } else {
                    // Request one fresh live update when cache is cold
                    requestSingleLiveUpdate(context, onFix, onError)
                }
            }
            .addOnFailureListener {
                requestSingleLiveUpdate(context, onFix, onError)
            }
    }

    @SuppressLint("MissingPermission")
    private fun requestSingleLiveUpdate(
        context: Context,
        onFix: (ExactGpsFix) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1500L)
                .setMinUpdateIntervalMillis(800L)
                .setMaxUpdates(1)
                .setDurationMillis(10000L)
                .build()

            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    fusedClient.removeLocationUpdates(this)
                    val loc = result.lastLocation
                    if (loc != null) {
                        onFix(ExactGpsFix(LatLngPoint(loc.latitude, loc.longitude), loc.accuracy))
                    } else {
                        fallbackLocationManager(context, onFix, onError)
                    }
                }
            }
            fusedClient.requestLocationUpdates(req, callback, Looper.getMainLooper())
        } catch (_: Exception) {
            fallbackLocationManager(context, onFix, onError)
        }
    }

    @SuppressLint("MissingPermission")
    private fun fallbackLocationManager(
        context: Context,
        onFix: (ExactGpsFix) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val best = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .mapNotNull { provider ->
                    try {
                        lm.getLastKnownLocation(provider)
                    } catch (_: Exception) {
                        null
                    }
                }
                .minByOrNull { it.accuracy }

            if (best != null) {
                onFix(ExactGpsFix(LatLngPoint(best.latitude, best.longitude), best.accuracy))
            } else {
                onError("Unable to lock GPS signal. Step near a window or tap 'Pick on Map'.")
            }
        } catch (_: Exception) {
            onError("Unable to read GPS. Tap 'Pick on Map' to pin your exact street.")
        }
    }

    /**
     * Starts continuous high-accuracy location tracking while the map is open.
     * Returns a stop function to cleanly unregister when leaving the screen.
     */
    @SuppressLint("MissingPermission")
    fun startLiveTracking(
        context: Context,
        onUpdate: (ExactGpsFix) -> Unit
    ): () -> Unit {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
            .setMinUpdateIntervalMillis(2500L)
            .setMinUpdateDistanceMeters(5f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                onUpdate(ExactGpsFix(LatLngPoint(loc.latitude, loc.longitude), loc.accuracy))
            }
        }

        return try {
            fusedClient.requestLocationUpdates(req, callback, Looper.getMainLooper())
            { fusedClient.removeLocationUpdates(callback) }
        } catch (_: Exception) {
            {}
        }
    }

    /**
     * Reverse geocodes coordinates into a human-readable street / neighborhood address.
     */
    suspend fun reverseGeocodeAddress(context: Context, point: LatLngPoint): String =
        withContext(Dispatchers.IO) {
            // 1. Try built-in Android Geocoder first (fast & native)
            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val results = geocoder.getFromLocation(point.lat, point.lon, 1)
                    if (!results.isNullOrEmpty()) {
                        val a = results[0]
                        val parts = listOfNotNull(
                            a.featureName?.takeIf { it.length > 2 && !it.all { c -> c.isDigit() } },
                            a.thoroughfare,
                            a.subLocality,
                            a.locality
                        ).distinct()
                        if (parts.isNotEmpty()) {
                            return@withContext parts.take(3).joinToString(", ")
                        }
                        val fullLine = a.getAddressLine(0)
                        if (!fullLine.isNullOrBlank()) {
                            return@withContext fullLine.split(",").take(3).joinToString(", ").trim()
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall through to Nominatim
            }

            // 2. Fallback to free OpenStreetMap Nominatim
            try {
                val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${point.lat}&lon=${point.lon}"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", "RapidMedApp/5.0 (${SupportConfig.SUPPORT_EMAIL})")
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    val json = JSONObject(body)
                    val addr = json.optJSONObject("address")
                    if (addr != null) {
                        val parts = listOf(
                            addr.optString("road"),
                            addr.optString("suburb"),
                            addr.optString("village"),
                            addr.optString("town"),
                            addr.optString("city")
                        ).filter { it.isNotBlank() }.distinct()
                        if (parts.isNotEmpty()) {
                            return@withContext parts.take(3).joinToString(", ")
                        }
                    }
                    val display = json.optString("display_name")
                    if (display.isNotBlank()) {
                        return@withContext display.split(",").take(2).joinToString(", ").trim()
                    }
                } else {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                // Final coordinate fallback
            }

            "Pinned (${String.format(Locale.US, "%.4f", point.lat)}, ${String.format(Locale.US, "%.4f", point.lon)})"
        }
}
