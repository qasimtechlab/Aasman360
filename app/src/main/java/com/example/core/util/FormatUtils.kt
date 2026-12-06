package com.example.core.util

import com.example.core.preferences.DistanceUnit
import com.example.core.preferences.TempUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object FormatUtils {
    fun formatTemp(tempC: Double, unit: TempUnit): String {
        return if (unit == TempUnit.CELSIUS) {
            "${tempC.roundToInt()}°C"
        } else {
            val f = tempC * 9.0 / 5.0 + 32.0
            "${f.roundToInt()}°F"
        }
    }

    fun formatDistanceKm(km: Double, unit: DistanceUnit): String {
        return if (unit == DistanceUnit.METRIC) {
            String.format(Locale.US, "%.1f km", km)
        } else {
            String.format(Locale.US, "%.1f mi", km * 0.621371)
        }
    }

    fun formatSpeedKmS(kmS: Double, unit: DistanceUnit): String {
        return if (unit == DistanceUnit.METRIC) {
            String.format(Locale.US, "%.2f km/s", kmS)
        } else {
            String.format(Locale.US, "%.0f mph", kmS * 2236.94)
        }
    }

    fun formatWindKmh(kmh: Double, unit: DistanceUnit): String {
        return if (unit == DistanceUnit.METRIC) {
            String.format(Locale.US, "%.0f km/h", kmh)
        } else {
            String.format(Locale.US, "%.0f mph", kmh * 0.621371)
        }
    }

    fun formatAircraftAltitude(feet: Int?, isOnGround: Boolean, unit: DistanceUnit): String {
        if (isOnGround) return "On Ground"
        if (feet == null) return "Unavailable"
        return if (unit == DistanceUnit.METRIC) {
            val meters = (feet * 0.3048).roundToInt()
            "$meters m ($feet ft)"
        } else {
            "$feet ft"
        }
    }

    fun formatAircraftSpeed(knots: Double?, unit: DistanceUnit): String {
        if (knots == null) return "Unavailable"
        return if (unit == DistanceUnit.METRIC) {
            val kmh = (knots * 1.852).roundToInt()
            "$kmh km/h (${knots.roundToInt()} kt)"
        } else {
            "${knots.roundToInt()} kt"
        }
    }

    fun formatLocalTime(millis: Long, use24h: Boolean): String {
        val pattern = if (use24h) "HH:mm:ss" else "hh:mm:ss a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }

    fun formatShortTime(millis: Long, use24h: Boolean): String {
        val pattern = if (use24h) "HH:mm" else "hh:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }

    fun formatUtcTime(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }

    fun formatTimestampDate(millis: Long, use24h: Boolean): String {
        val pattern = if (use24h) "MMM dd, HH:mm" else "MMM dd, hh:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }

    fun azimuthToCompass(azDeg: Double): String {
        val dirs = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val idx = (((azDeg % 360.0 + 360.0) % 360.0) / 22.5 + 0.5).toInt() % 16
        return dirs[idx]
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
