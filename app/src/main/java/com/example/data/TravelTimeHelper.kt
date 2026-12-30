package com.example.data

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object TravelTimeHelper {

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return r * c
    }

    fun estimateMinutes(km: Double, mode: String): Int {
        val speedKmh = when (mode.uppercase()) {
            "WALK" -> 4.8
            "BIKE" -> 15.0
            else -> 36.0 // DRIVE / city average
        }
        return ((km / speedKmh) * 60.0).roundToInt().coerceAtLeast(1)
    }

    fun modeLabel(mode: String): String = when (mode.uppercase()) {
        "WALK" -> "walk"
        "BIKE" -> "bike"
        else -> "drive"
    }

    fun formatEta(lat1: Double, lng1: Double, lat2: Double, lng2: Double, mode: String): String {
        val km = distanceKm(lat1, lng1, lat2, lng2)
        val mins = estimateMinutes(km, mode)
        val label = modeLabel(mode)
        return if (mins >= 60) {
            val h = mins / 60
            val m = mins % 60
            if (m == 0) "${h}h $label" else "${h}h ${m}m $label"
        } else {
            "${mins} min $label"
        }
    }

    fun formatDistance(km: Double): String =
        if (km < 1.0) "${(km * 1000).roundToInt()} m" else String.format(java.util.Locale.US, "%.1f km", km)

    fun buildOnMyWayMessage(eventTitle: String, etaText: String?): String =
        if (!etaText.isNullOrBlank()) "On my way to $eventTitle · ETA $etaText"
        else "On my way to $eventTitle"
}

fun buildOnMyWayMessage(eventTitle: String, etaText: String?): String =
    TravelTimeHelper.buildOnMyWayMessage(eventTitle, etaText)
