// core/prayer/Qibla.kt
package com.example.core.prayer

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object Qibla {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262

    /** Initial great-circle bearing in degrees clockwise from true north, 0..360. */
    fun bearingDegrees(lat: Double, lng: Double): Double {
        val p = Math.toRadians(lat)
        val kLat = Math.toRadians(KAABA_LAT)
        val dl = Math.toRadians(KAABA_LNG - lng)
        val y = sin(dl)
        val x = cos(p) * tan(kLat) - sin(p) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** 8-point compass key: "N","NE","E","SE","S","SW","W","NW" */
    fun cardinal(deg: Double): String {
        val names = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        return names[(((deg + 22.5) % 360.0) / 45.0).toInt()]
    }

    fun distanceKm(lat: Double, lng: Double): Int {
        val r = 6371.0
        val p1 = Math.toRadians(lat); val p2 = Math.toRadians(KAABA_LAT)
        val dp = p2 - p1; val dl = Math.toRadians(KAABA_LNG - lng)
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return (2 * r * asin(sqrt(a))).toInt()
    }
}
