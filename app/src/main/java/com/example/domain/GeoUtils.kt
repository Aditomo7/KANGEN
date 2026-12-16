package com.example.domain

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

data class GeoPoint(val lat: Double, val lon: Double)

data class CameraTarget(val center: GeoPoint, val zoom: Float)

object GeoUtils {

    private const val EARTH_RADIUS_KM = 6371.0088

    fun haversineDistanceKm(a: GeoPoint, b: GeoPoint): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val sinHalfLat = sin(dLat / 2.0)
        val sinHalfLon = sin(dLon / 2.0)
        val h = sinHalfLat * sinHalfLat + cos(lat1) * cos(lat2) * sinHalfLon * sinHalfLon
        val c = 2.0 * atan2(sqrt(h), sqrt((1.0 - h).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    fun formatDistanceKm(km: Double): String = when {
        km < 1.0 -> "${(km * 1000.0).roundToInt()} m"
        km < 10.0 -> String.format(Locale.US, "%.2f km", km)
        km < 100.0 -> String.format(Locale.US, "%.1f km", km)
        else -> String.format(Locale.US, "%,.0f km", km)
    }

    fun formatAccuracyMeters(meters: Double?): String {
        if (meters == null) return "—"
        return when {
            meters < 20.0 -> "Akurat (±${meters.roundToInt()} m)"
            meters < 100.0 -> "Baik (±${meters.roundToInt()} m)"
            meters < 1000.0 -> "Perkiraan (±${meters.roundToInt()} m)"
            else -> "Area luas (±${String.format(Locale.US, "%.1f", meters / 1000.0)} km)"
        }
    }

    fun formatRelativeTimeId(timestamp: Timestamp?, nowMs: Long = System.currentTimeMillis()): String {
        if (timestamp == null) return "Belum diperbarui"
        val diffMs = (nowMs - timestamp.toDate().time).coerceAtLeast(0L)
        val sec = diffMs / 1000L
        val min = sec / 60L
        val hr = min / 60L
        val days = hr / 24L
        return when {
            sec < 25L -> "Baru saja"
            sec < 60L -> "$sec dtk lalu"
            min < 60L -> "$min mnt lalu"
            hr < 24L -> "$hr jam lalu"
            days < 7L -> "$days hari lalu"
            else -> SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(timestamp.toDate())
        }
    }

    fun formatDateId(epochMs: Long?): String {
        if (epochMs == null || epochMs <= 0L) return "Belum diatur"
        return SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(Date(epochMs))
    }

    fun formatShortDateTimeId(timestamp: Timestamp?): String {
        if (timestamp == null) return "Baru saja"
        return SimpleDateFormat("dd MMM · HH:mm", Locale("id", "ID")).format(timestamp.toDate())
    }

    fun formatLocalClock(timeZoneId: String?, nowMs: Long = System.currentTimeMillis()): String {
        val tz = if (!timeZoneId.isNullOrBlank()) {
            java.util.TimeZone.getTimeZone(timeZoneId)
        } else {
            java.util.TimeZone.getDefault()
        }
        val fmt = SimpleDateFormat("HH:mm", Locale("id", "ID")).apply {
            timeZone = tz
        }
        val shortZone = tz.getDisplayName(false, java.util.TimeZone.SHORT, Locale("id", "ID"))
            .take(6)
        return "${fmt.format(Date(nowMs))} $shortZone"
    }

    fun formatTimeZoneDiff(partnerTimeZoneId: String?, nowMs: Long = System.currentTimeMillis()): String {
        if (partnerTimeZoneId.isNullOrBlank()) return "Zona sama"
        val myTz = java.util.TimeZone.getDefault()
        val otherTz = java.util.TimeZone.getTimeZone(partnerTimeZoneId)
        val diffHours = (otherTz.getOffset(nowMs) - myTz.getOffset(nowMs)) / 3_600_000.0
        return when {
            abs(diffHours) < 0.1 -> "Zona sama"
            diffHours > 0 -> "+${if (diffHours % 1.0 == 0.0) diffHours.toInt().toString() else String.format(Locale.US, "%.1f", diffHours)} jam"
            else -> "${if (diffHours % 1.0 == 0.0) diffHours.toInt().toString() else String.format(Locale.US, "%.1f", diffHours)} jam"
        }
    }

    // Web Mercator fractional tile coordinates for zoom level z
    fun latLonToWorldPixel(lat: Double, lon: Double, zoom: Double, tileSize: Double = 256.0): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
        val scale = tileSize * 2.0.pow(zoom)
        val x = (lon + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return x to y
    }

    fun worldPixelToLatLon(px: Double, py: Double, zoom: Double, tileSize: Double = 256.0): GeoPoint {
        val scale = tileSize * 2.0.pow(zoom)
        val lon = ((px / scale) * 360.0 - 180.0).coerceIn(-180.0, 180.0)
        val n = PI - 2.0 * PI * (py / scale)
        val lat = Math.toDegrees(atan(sinh(n))).coerceIn(-85.05112878, 85.05112878)
        return GeoPoint(lat, lon)
    }

    fun metersPerPixel(lat: Double, zoom: Double): Double {
        return 156543.03392 * cos(Math.toRadians(lat)) / 2.0.pow(zoom)
    }

    fun computeFitCamera(a: GeoPoint, b: GeoPoint): CameraTarget {
        val midLat = (a.lat + b.lat) / 2.0
        val midLon = (a.lon + b.lon) / 2.0
        val dLat = abs(a.lat - b.lat)
        val dLon = abs(a.lon - b.lon)
        val maxSpan = maxOf(dLat, dLon)
        val zoom = when {
            maxSpan < 0.005 -> 15.0f
            maxSpan < 0.02 -> 13.5f
            maxSpan < 0.08 -> 11.5f
            maxSpan < 0.3 -> 9.8f
            maxSpan < 1.2 -> 8.0f
            maxSpan < 4.5 -> 6.3f
            maxSpan < 14.0 -> 4.7f
            maxSpan < 35.0 -> 3.5f
            else -> 2.4f
        }
        return CameraTarget(GeoPoint(midLat, midLon), zoom)
    }
}
