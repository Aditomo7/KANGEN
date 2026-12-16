package com.example.domain

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class DeviceLocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double
)

data class LocationSearchResult(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

object LocationTracker {

    private val geoHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_1_1))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Detects the default Android Emulator virtual GPS coordinate (Googleplex, Mountain View, CA).
     */
    fun isLikelyEmulatorDefaultGps(lat: Double, lon: Double): Boolean {
        val distKm = GeoUtils.haversineDistanceKm(
            GeoPoint(lat, lon),
            GeoPoint(37.4219983, -122.084)
        )
        return distKm < 3.0
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchFreshCurrentFix(context: Context): DeviceLocationFix? {
        if (!hasLocationPermission(context)) return null
        val fusedClient = LocationServices.getFusedLocationProviderClient(context.applicationContext)
        val cts = CancellationTokenSource()
        val req = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
            .setMaxUpdateAgeMillis(5_000L)
            .setDurationMillis(8_000L)
            .build()

        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(req, cts.token)
                .addOnSuccessListener { loc ->
                    if (cont.isActive) {
                        cont.resume(
                            loc?.let {
                                DeviceLocationFix(
                                    latitude = it.latitude,
                                    longitude = it.longitude,
                                    accuracyMeters = it.accuracy.toDouble()
                                )
                            }
                        )
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }

    @SuppressLint("MissingPermission")
    fun observeDeviceLocation(context: Context): Flow<DeviceLocationFix> = callbackFlow {
        if (!hasLocationPermission(context)) {
            close()
            return@callbackFlow
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context.applicationContext)
        val cts = CancellationTokenSource()

        // Request an immediate fresh high-accuracy fix (avoids stale lastLocation!)
        val currentReq = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
            .setMaxUpdateAgeMillis(5_000L)
            .build()

        fusedClient.getCurrentLocation(currentReq, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    trySend(
                        DeviceLocationFix(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            accuracyMeters = location.accuracy.toDouble()
                        )
                    )
                }
            }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4_000L)
            .setMinUpdateIntervalMillis(2_500L)
            .setMinUpdateDistanceMeters(5f)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(
                    DeviceLocationFix(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracyMeters = loc.accuracy.toDouble()
                    )
                )
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener { error ->
                close(error)
            }

        awaitClose {
            cts.cancel()
            fusedClient.removeLocationUpdates(callback)
        }
    }

    /**
     * Reverse-geocodes coordinates into a clean human-readable area/city name using
     * Android Geocoder first, with OpenStreetMap Nominatim fallback.
     */
    suspend fun reverseGeocodeLabel(context: Context, lat: Double, lon: Double): String? =
        withContext(Dispatchers.IO) {
            // 1. Try Android platform Geocoder
            if (Geocoder.isPresent()) {
                try {
                    val geocoder = Geocoder(context, Locale("id", "ID"))
                    val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(lat, lon, 1) { list ->
                                if (cont.isActive) cont.resume(list.firstOrNull())
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                    }
                    if (addr != null) {
                        val parts = listOfNotNull(
                            addr.subLocality?.takeIf { it.isNotBlank() },
                            addr.locality?.takeIf { it.isNotBlank() }
                                ?: addr.subAdminArea?.takeIf { it.isNotBlank() },
                            addr.adminArea?.takeIf { it.isNotBlank() }
                        ).distinct().take(2)
                        if (parts.isNotEmpty()) return@withContext parts.joinToString(", ")
                    }
                } catch (_: Exception) {
                    // Fallback to Nominatim below
                }
            }

            // 2. Fallback: OpenStreetMap Nominatim reverse geocoding (zero API key)
            try {
                val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&accept-language=id"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "KANGEN-LDR-Android/1.0 (https://kangen.app)")
                    .build()
                geoHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string() ?: return@use
                        val obj = JSONObject(body)
                        val address = obj.optJSONObject("address")
                        if (address != null) {
                            val primary = address.optString("suburb").ifBlank {
                                address.optString("city_district").ifBlank {
                                    address.optString("village").ifBlank {
                                        address.optString("town").ifBlank {
                                            address.optString("city")
                                        }
                                    }
                                }
                            }
                            val secondary = address.optString("city").ifBlank {
                                address.optString("county").ifBlank {
                                    address.optString("state")
                                }
                            }
                            val parts = listOf(primary, secondary)
                                .filter { it.isNotBlank() }
                                .distinct()
                            if (parts.isNotEmpty()) return@withContext parts.joinToString(", ")
                        }
                        val display = obj.optString("display_name")
                        if (display.isNotBlank()) {
                            return@withContext display.split(",").take(2).joinToString(",").trim()
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep null -> caller falls back to coordinate string
            }
            null
        }

    /**
     * Real place/city search via OpenStreetMap Nominatim + Android Geocoder fallback.
     */
    suspend fun searchLocations(context: Context, query: String): List<LocationSearchResult> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext emptyList()
            val results = mutableListOf<LocationSearchResult>()

            // 1. OpenStreetMap Nominatim real geocoding search (free, zero API key)
            try {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&limit=6&accept-language=id"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "KANGEN-LDR-Android/1.0 (https://kangen.app)")
                    .build()
                geoHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string() ?: "[]"
                        val arr = JSONArray(body)
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val lat = item.optString("lat").toDoubleOrNull() ?: continue
                            val lon = item.optString("lon").toDoubleOrNull() ?: continue
                            val displayName = item.optString("display_name").trim()
                            val name = item.optString("name").trim()
                                .ifBlank { displayName.substringBefore(",").trim() }
                            val sub = displayName.substringAfter(",", "").trim()
                            results.add(
                                LocationSearchResult(
                                    title = name.ifBlank { trimmed },
                                    subtitle = sub.ifBlank { String.format(Locale.US, "%.4f, %.4f", lat, lon) },
                                    latitude = lat,
                                    longitude = lon
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // Fallback to Android Geocoder below
            }

            if (results.isNotEmpty()) return@withContext results

            // 2. Fallback: Android Geocoder
            if (Geocoder.isPresent()) {
                try {
                    val geocoder = Geocoder(context, Locale("id", "ID"))
                    val addrs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocationName(trimmed, 5) { list ->
                                if (cont.isActive) cont.resume(list)
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocationName(trimmed, 5).orEmpty()
                    }
                    addrs.forEach { a ->
                        val title = a.featureName?.takeIf { it.isNotBlank() }
                            ?: a.locality?.takeIf { it.isNotBlank() }
                            ?: trimmed
                        val subtitle = listOfNotNull(
                            a.locality,
                            a.adminArea,
                            a.countryName
                        ).distinct().joinToString(", ")
                        results.add(
                            LocationSearchResult(
                                title = title,
                                subtitle = subtitle,
                                latitude = a.latitude,
                                longitude = a.longitude
                            )
                        )
                    }
                } catch (_: Exception) {
                    // Fallback to built-in real city directory matches below
                }
            }

            if (results.isNotEmpty()) return@withContext results

            // 3. Offline fallback: match against real Indonesian & global city coordinates in WorldMapBasemap
            com.example.ui.map.WorldMapBasemap.cities
                .filter { it.name.contains(trimmed, ignoreCase = true) }
                .map { city ->
                    LocationSearchResult(
                        title = city.name,
                        subtitle = String.format(Locale.US, "%.4f, %.4f", city.point.lat, city.point.lon),
                        latitude = city.point.lat,
                        longitude = city.point.lon
                    )
                }
        }
}
