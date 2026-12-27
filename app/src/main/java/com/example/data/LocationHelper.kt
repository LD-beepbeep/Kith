package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val shortLabel: String = label
)

object LocationHelper {
    private const val NOMINATIM_MIN_INTERVAL_MS = 1_100L
    private val searchCache = android.util.LruCache<String, List<ResolvedLocation>>(64)
    @Volatile
    private var lastNominatimCallMs: Long = 0L

    @SuppressLint("MissingPermission")
    suspend fun fetchExactLocation(context: Context): Result<ResolvedLocation> =
        resolveLocationInternal(context, preferBalancedFirst = false)

    @SuppressLint("MissingPermission")
    suspend fun fetchAppOpenLocation(context: Context): Result<ResolvedLocation> =
        resolveLocationInternal(context, preferBalancedFirst = true)

    @SuppressLint("MissingPermission")
    private suspend fun resolveLocationInternal(
        context: Context,
        preferBalancedFirst: Boolean
    ): Result<ResolvedLocation> = withContext(Dispatchers.IO) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            suspend fun requestCurrent(priority: Int, timeoutMs: Long): Location? =
                withTimeoutOrNull(timeoutMs) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val cts = CancellationTokenSource()
                        cont.invokeOnCancellation { cts.cancel() }
                        client.getCurrentLocation(priority, cts.token)
                            .addOnSuccessListener { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
                }

            val location: Location? = if (preferBalancedFirst) {
                requestCurrent(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 4_500L)
                    ?: requestCurrent(Priority.PRIORITY_HIGH_ACCURACY, 4_000L)
            } else {
                requestCurrent(Priority.PRIORITY_HIGH_ACCURACY, 6_000L)
                    ?: requestCurrent(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 4_000L)
            } ?: withTimeoutOrNull(2_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    client.lastLocation
                        .addOnSuccessListener { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }

            if (location == null) {
                return@withContext Result.failure(
                    IllegalStateException("Location unavailable right now. Search for an address instead.")
                )
            }

            val label = withTimeoutOrNull(3_000L) {
                reverseGeocodeLabel(context, location.latitude, location.longitude)
            } ?: String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)

            Result.success(
                ResolvedLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    label = label,
                    shortLabel = label
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Keep alias for existing callers
    suspend fun fetchCoarseLocation(context: Context): Result<ResolvedLocation> =
        fetchExactLocation(context)

    suspend fun searchLocations(
        context: Context,
        query: String,
        limit: Int = 8
    ): List<ResolvedLocation> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val cacheKey = "${trimmed.lowercase(Locale.US)}|$limit"
        synchronized(searchCache) {
            searchCache.get(cacheKey)?.let { return@withContext it }
        }

        // 1. OpenStreetMap Nominatim with polite 1 req/sec throttle
        val now = System.currentTimeMillis()
        val nominatimResults = if (now - lastNominatimCallMs >= NOMINATIM_MIN_INTERVAL_MS) {
            lastNominatimCallMs = now
            runCatching { queryNominatim(trimmed, limit) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        if (nominatimResults.isNotEmpty()) {
            synchronized(searchCache) { searchCache.put(cacheKey, nominatimResults) }
            return@withContext nominatimResults
        }

        // 2. Fallback to Android Geocoder
        val fallback = runCatching { queryAndroidGeocoder(context, trimmed, limit) }.getOrDefault(emptyList())
        if (fallback.isNotEmpty()) {
            synchronized(searchCache) { searchCache.put(cacheKey, fallback) }
        }
        fallback
    }

    suspend fun geocodeSingle(context: Context, address: String): ResolvedLocation? {
        val trimmed = address.trim()
        if (trimmed.length < 2) return null
        return searchLocations(context, trimmed, limit = 1).firstOrNull()
    }

    private fun queryNominatim(query: String, limit: Int): List<ResolvedLocation> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=$limit&q=$encoded")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 6000
            setRequestProperty("User-Agent", "KithFriendApp/1.0 (Android)")
            setRequestProperty("Accept-Language", Locale.getDefault().language.ifBlank { "en" })
        }
        return try {
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(body)
            val results = mutableListOf<ResolvedLocation>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                val displayName = obj.optString("display_name").take(140)
                val addr = obj.optJSONObject("address")
                val shortLabel = if (addr != null) {
                    val road = listOfNotNull(
                        addr.optString("road").takeIf { it.isNotBlank() },
                        addr.optString("house_number").takeIf { it.isNotBlank() }
                    ).joinToString(" ")
                    val city = addr.optString("city")
                        .ifBlank { addr.optString("town") }
                        .ifBlank { addr.optString("village") }
                        .ifBlank { addr.optString("municipality") }
                        .ifBlank { addr.optString("suburb") }
                    val country = addr.optString("country")
                    listOfNotNull(
                        road.takeIf { it.isNotBlank() } ?: obj.optString("name").takeIf { it.isNotBlank() },
                        city.takeIf { it.isNotBlank() },
                        country.takeIf { it.isNotBlank() }
                    ).distinct().joinToString(", ")
                } else {
                    displayName.split(",").take(3).joinToString(",").trim()
                }
                if (shortLabel.isNotBlank() || displayName.isNotBlank()) {
                    results += ResolvedLocation(
                        latitude = lat,
                        longitude = lon,
                        label = shortLabel.ifBlank { displayName },
                        shortLabel = displayName.ifBlank { shortLabel }
                    )
                }
            }
            results.distinctBy { "${it.label}|${"%.4f".format(Locale.US, it.latitude)}" }
        } finally {
            conn.disconnect()
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun queryAndroidGeocoder(
        context: Context,
        query: String,
        limit: Int
    ): List<ResolvedLocation> {
        if (!Geocoder.isPresent()) return emptyList()
        val geocoder = Geocoder(context, Locale.getDefault())
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocationName(query, limit) { list ->
                    if (cont.isActive) cont.resume(list)
                }
            }
        } else {
            geocoder.getFromLocationName(query, limit) ?: emptyList()
        }
        return addresses.mapNotNull { addr ->
            val street = listOfNotNull(addr.thoroughfare, addr.subThoroughfare).joinToString(" ").trim()
            val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
            val fullLine = (0..addr.maxAddressLineIndex)
                .mapNotNull { idx -> addr.getAddressLine(idx) }
                .joinToString(", ")
                .trim()
            val label = listOfNotNull(
                street.takeIf { it.isNotBlank() } ?: addr.featureName?.takeIf { it.isNotBlank() },
                city?.takeIf { it.isNotBlank() },
                addr.countryName?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(", ").ifBlank { fullLine }
            if (label.isBlank()) null
            else ResolvedLocation(
                latitude = addr.latitude,
                longitude = addr.longitude,
                label = label.take(140),
                shortLabel = fullLine.ifBlank { label }.take(160)
            )
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeLabel(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String {
        if (!Geocoder.isPresent()) {
            return String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
        }
        val geocoder = Geocoder(context, Locale.getDefault())
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val street = listOfNotNull(addr?.thoroughfare, addr?.subThoroughfare).joinToString(" ").trim()
                        val text = listOfNotNull(
                            street.takeIf { it.isNotBlank() } ?: addr?.subLocality,
                            addr?.locality ?: addr?.adminArea
                        ).distinct().joinToString(", ")
                        if (cont.isActive) {
                            cont.resume(
                                text.ifBlank {
                                    String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
                                }
                            )
                        }
                    }
                }
            } else {
                val addr = geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                val street = listOfNotNull(addr?.thoroughfare, addr?.subThoroughfare).joinToString(" ").trim()
                val text = listOfNotNull(
                    street.takeIf { it.isNotBlank() } ?: addr?.subLocality,
                    addr?.locality ?: addr?.adminArea
                ).distinct().joinToString(", ")
                text.ifBlank {
                    String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
                }
            }
        }.getOrElse {
            String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
        }
    }

    fun openInMapsApp(context: Context, latitude: Double?, longitude: Double?, label: String) {
        val uri = if (latitude != null && longitude != null) {
            Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(label)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
