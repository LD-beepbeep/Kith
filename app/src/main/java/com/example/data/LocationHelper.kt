package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String
)

object LocationHelper {
    @SuppressLint("MissingPermission")
    suspend fun fetchCoarseLocation(context: Context): Result<ResolvedLocation> =
        withContext(Dispatchers.IO) {
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                val location = suspendCancellableCoroutine { cont ->
                    cont.invokeOnCancellation { cts.cancel() }
                    client.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        cts.token
                    ).addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }.addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                }

                if (location == null) {
                    return@withContext Result.failure(
                        IllegalStateException("Location unavailable right now. Try entering a spot manually.")
                    )
                }

                val label = reverseGeocodeLabel(context, location.latitude, location.longitude)
                Result.success(
                    ResolvedLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        label = label
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeLabel(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String {
        if (!Geocoder.isPresent()) {
            return String.format(Locale.US, "%.3f, %.3f", latitude, longitude)
        }
        val geocoder = Geocoder(context, Locale.getDefault())
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val text = listOfNotNull(
                            addr?.subLocality,
                            addr?.locality ?: addr?.adminArea
                        ).distinct().joinToString(", ")
                        if (cont.isActive) {
                            cont.resume(
                                text.ifBlank {
                                    String.format(Locale.US, "%.3f, %.3f", latitude, longitude)
                                }
                            )
                        }
                    }
                }
            } else {
                val addr = geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                val text = listOfNotNull(
                    addr?.subLocality,
                    addr?.locality ?: addr?.adminArea
                ).distinct().joinToString(", ")
                text.ifBlank {
                    String.format(Locale.US, "%.3f, %.3f", latitude, longitude)
                }
            }
        }.getOrElse {
            String.format(Locale.US, "%.3f, %.3f", latitude, longitude)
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
