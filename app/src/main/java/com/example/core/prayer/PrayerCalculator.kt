// core/prayer/PrayerCalculator.kt
package com.example.core.prayer

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Standard solar-position prayer-time algorithm (same family as the widely used PrayTimes.org method).
 * Double is allowed here ONLY because this is astronomy, never money (§0 rule 8).
 */
object PrayerCalculator {

    fun compute(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zone: ZoneId,
        method: CalcMethod = CalcMethod.KARACHI,
        madhab: AsrMadhab = AsrMadhab.HANAFI,
        adjustments: PrayerAdjustments = PrayerAdjustments.NONE
    ): PrayerDay {
        require(latitude in -90.0..90.0) { "latitude out of range" }
        require(longitude in -180.0..180.0) { "longitude out of range" }

        val tzHours = zone.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        // initial guesses (hours); two refinement passes are enough (error < 1 second)
        var fajr = 5.0; var sunrise = 6.0; var dhuhr = 12.0; var asr = 13.0; var maghrib = 18.0; var isha = 18.0
        repeat(2) {
            val nFajr = sunAngleTime(jd, latitude, method.fajrAngle, fajr / 24.0, ccw = true)
            val nSunrise = sunAngleTime(jd, latitude, 0.833, sunrise / 24.0, ccw = true)
            val nDhuhr = midDay(jd, dhuhr / 24.0)
            val nAsr = asrTime(jd, latitude, madhab.factor, asr / 24.0)
            val nMaghrib = sunAngleTime(jd, latitude, 0.833, maghrib / 24.0, ccw = false)
            val nIsha = method.ishaAngle?.let { sunAngleTime(jd, latitude, it, isha / 24.0, ccw = false) } ?: Double.NaN
            fajr = nFajr; sunrise = nSunrise; dhuhr = nDhuhr; asr = nAsr; maghrib = nMaghrib; isha = nIsha
        }
        method.ishaAfterMaghribMin?.let { isha = maghrib + it / 60.0 }

        val out = LinkedHashMap<Prayer, Int>()
        fun put(p: Prayer, h: Double) {
            if (h.isNaN()) return
            val local = fix(h + tzHours - longitude / 15.0, 24.0)
            val minute = floor(local * 60.0 + 0.5).toInt() + adjustments.forPrayer(p)
            out[p] = Math.floorMod(minute, 1440)
        }
        put(Prayer.FAJR, fajr); put(Prayer.SUNRISE, sunrise); put(Prayer.DHUHR, dhuhr)
        put(Prayer.ASR, asr); put(Prayer.MAGHRIB, maghrib); put(Prayer.ISHA, isha)
        return PrayerDay(date, out)
    }

    // ---- astronomy helpers -------------------------------------------------------------

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year; var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun fix(a: Double, b: Double): Double {
        val r = a - b * floor(a / b)
        return if (r < 0) r + b else r
    }

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x))
    private fun darccos(x: Double) = Math.toDegrees(acos(x))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))

    /** returns Pair(declination in degrees, equation of time in hours) */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = fix(darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0, 24.0)
        val eqt = q / 15.0 - ra
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun midDay(jd: Double, t: Double): Double = fix(12.0 - sunPosition(jd + t).second, 24.0)

    /** time (hours, before timezone/longitude correction) when the sun is `angle` degrees below the horizon; NaN if it never is */
    private fun sunAngleTime(jd: Double, lat: Double, angle: Double, t: Double, ccw: Boolean): Double {
        if (t.isNaN()) return Double.NaN
        val decl = sunPosition(jd + t).first
        val arg = (-dsin(angle) - dsin(lat) * dsin(decl)) / (dcos(lat) * dcos(decl))
        if (arg < -1.0 || arg > 1.0) return Double.NaN
        val v = darccos(arg) / 15.0
        return midDay(jd, t) + if (ccw) -v else v
    }

    private fun asrTime(jd: Double, lat: Double, factor: Int, t: Double): Double {
        if (t.isNaN()) return Double.NaN
        val decl = sunPosition(jd + t).first
        val angle = -darccot(factor + dtan(abs(lat - decl)))
        return sunAngleTime(jd, lat, angle, t, ccw = false)
    }
}
