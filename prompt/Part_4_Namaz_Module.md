# Hisaab Do Bhai — Spec v5.1 — Part 4 of 8: Namaz (Prayer) Module with Mosque Name and Jamaat Time

**Sections in this file:** §12 · **Use it for:** Phase 3 (namaz module) · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

**Rules digest (full text: Part 1 §0 — these never change):** one phase per response; inspect the real repo before editing and use its real package; output COMPLETE files; never invent APIs (substitute the nearest stable one and note it in `brain.md`, keep the feature); no stubs, no dead buttons, no fake data; money is `Long` paisa; multi-record writes in one `withTransaction`; no INTERNET permission, no analytics/cloud/SMS/location; never destroy user data (no destructive migration); all text in `strings.xml`; build after every file group and never claim a build/test passed unless you saw it pass. Priority when rules conflict: correct accounting → preserve data → privacy → working features → accessibility → polish → extras.

**Where things live (section numbers are kept from the single-file spec, so cross-references like "§12.6" point to the file below):**

| Part | File | Sections | Used in phase |
|---|---|---|---|
| 1 | `Part_1_Rules_Diagnosis_Decisions.md` | §0–4 rules, state, diagnosis, decisions, devices | 0 |
| 2 | `Part_2_Design_System_Components.md` | §5–6 design tokens, components, motion | 2 |
| 3 | `Part_3_Navigation_Screens_Performance.md` | §7–11 navigation, screens, icons, performance, accessibility | 2, 4, 5, 8 |
| 4 | `Part_4_Namaz_Module.md` | §12 prayer times + mosques | 3 |
| 5 | `Part_5_Widgets_and_Data_Layer.md` | §13–14 widgets, database v6 | 1, 6 |
| 6 | `Part_6_Finance_Hardening_and_Build.md` | §15–16 finance fixes, manifest, build | 1, 5, 6, 7, 9 |
| 7 | `Part_7_Improvement_Pack.md` | §21 new features | 10a, 10b |
| 8 | `Part_8_Tests_Phases_Prompts.md` | §17–20, appendices | every gate |

**Paste this into Google AI Studio for this part** (after the one-time master prompt in Part 8 §19.1):
```
Read Part_4_Namaz_Module.md (attached/in the project) completely. Read Part 4 (section 12) and Part 5 section 14.2/14.3 for the tables. Do Phase 3: core/prayer with tests matching the reference table in 12.2 (never edit expected values), repository, ViewModel, Prayer screen with mosque name + jamaat time on every row, mosque editor, city picker, settings, week sheet, Qibla, alarms/notifications/workers/receivers, Next-Prayer card on Home. Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

---

## 12. Namaz (Prayer) Times Module — with Mosque Name + Jamaat Time on Every Row

**What the owner asked for:** "namaz times so that when I forget which prayer time is when it will be helpful. I also need to add the time and the mosque name every time, so that I know which mosque the time is being played for."

**How this spec answers it (non-negotiable behaviours):**
1. The app **calculates** the five daily prayer start times (plus sunrise) on the phone, offline, for the owner's city.
2. The owner can add **one or more mosques**, each with its own **jamaat time** per prayer (fixed clock time, or "N minutes after the prayer starts"), with an *effective-from* date so winter/summer timetable changes are kept.
3. **Every place that shows a prayer time also shows the mosque name next to the jamaat time**: Prayer screen rows, the Next-Prayer card on Home, notifications, and all prayer widgets. If no mosque time exists the UI shows a tappable **"Add mosque time"**, never a blank (D-07).
4. A single engine (`PrayerEngine`, §12.7) produces every number the UI, notifications and widgets show, so they can never disagree.

### 12.1 Scope and honesty rules
* Calculated times are **estimates** from astronomy + the chosen method. Mosques publish their own timetables; the app never claims its calculated start time is the mosque's time. The screen footer always says: *"Calculated estimate for <city> using <method>. Your mosque's timetable may differ — adjust minutes in Prayer settings or set your mosque's jamaat time."*
* **No location permission**, no GPS, no network. The owner picks a city from a built-in list or types coordinates (§12.3).
* **No azan audio is bundled** (the model cannot create audio files). Notifications use the normal system notification sound/vibration which the owner controls per channel. Do not add an "Azan sound" setting. (Listed in Appendix C as a possible future addition.)
* **No compass/sensor Qibla.** §12.11 shows a calculated bearing only.
* **Hijri date** uses the Umm al-Qura calendar from `java.time`; Pakistan often differs by 1–2 days, so there is a −2…+2 day offset setting.
* Prayer data is **not financial**, so prayer widgets and notifications show full details even when finance widgets are masked (D-09).
* Reminders for jamaat follow the **primary mosque only** (to avoid several notifications for one prayer).

### 12.2 Calculation engine (pure Kotlin, no Android imports) — `core/prayer/`

Files: `PrayerModels.kt`, `PrayerCalculator.kt`, `Qibla.kt`. These must compile and be unit-tested on the JVM.

```kotlin
// core/prayer/PrayerModels.kt
package com.example.core.prayer

import java.time.LocalDate

enum class Prayer(val key: String, val canHaveJamaat: Boolean = true, val hasStart: Boolean = true) {
    FAJR("FAJR"),
    SUNRISE("SUNRISE", canHaveJamaat = false),
    DHUHR("DHUHR"),
    ASR("ASR"),
    MAGHRIB("MAGHRIB"),
    ISHA("ISHA"),
    JUMUAH("JUMUAH", hasStart = false);          // jamaat-only slot used on Fridays in place of Dhuhr

    companion object {
        val daily: List<Prayer> = listOf(FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA)
        val fard: List<Prayer> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
        private val byKey = entries.associateBy { it.key }
        fun fromKey(key: String): Prayer? = byKey[key]
    }
}

enum class CalcMethod(val key: String, val label: String, val fajrAngle: Double, val ishaAngle: Double?, val ishaAfterMaghribMin: Int? = null) {
    KARACHI("karachi", "University of Islamic Sciences, Karachi", 18.0, 18.0),
    MWL("mwl", "Muslim World League", 18.0, 17.0),
    ISNA("isna", "ISNA (North America)", 15.0, 15.0),
    EGYPT("egypt", "Egyptian General Authority of Survey", 19.5, 17.5),
    MAKKAH("makkah", "Umm al-Qura, Makkah", 18.5, null, 90);

    companion object { fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: KARACHI }
}

enum class AsrMadhab(val key: String, val factor: Int, val label: String) {
    HANAFI("hanafi", 2, "Hanafi (shadow = 2× object)"),
    SHAFI("shafi", 1, "Shafi / Maliki / Hanbali (shadow = 1× object)");

    companion object { fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: HANAFI }
}

/** Minutes added to the calculated start time of each prayer (can be negative). */
data class PrayerAdjustments(
    val fajr: Int = 0, val sunrise: Int = 0, val dhuhr: Int = 0,
    val asr: Int = 0, val maghrib: Int = 0, val isha: Int = 0
) {
    fun forPrayer(p: Prayer): Int = when (p) {
        Prayer.FAJR -> fajr; Prayer.SUNRISE -> sunrise; Prayer.DHUHR, Prayer.JUMUAH -> dhuhr
        Prayer.ASR -> asr; Prayer.MAGHRIB -> maghrib; Prayer.ISHA -> isha
    }
    companion object { val NONE = PrayerAdjustments(); const val MAX_ABS = 60 }
}

/** minutes = minute-of-day (0..1439) of each START time. A prayer is absent if it cannot be computed (extreme latitudes). */
data class PrayerDay(val date: LocalDate, val minutes: Map<Prayer, Int>)
```

```kotlin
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
```

```kotlin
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
```

**Reference values (computed with an independent Python port of this algorithm; use them as unit-test expectations with ±2 minute tolerance — they are for the Karachi method, Hanafi Asr, zone `Asia/Karachi`, no adjustments):**

| City (lat, lng) | Date | Fajr | Sunrise | Dhuhr | Asr | Maghrib | Isha |
|---|---|---|---|---|---|---|---|
| Karachi (24.8607, 67.0011) | 2026-10-27 | 05:19 | 06:36 | 12:16 | 16:19 | 17:55 | 19:12 |
| Karachi | 2026-06-21 | 04:14 | 05:43 | 12:34 | 17:16 | 19:24 | 20:53 |
| Karachi | 2026-12-21 | 05:51 | 07:12 | 12:30 | 16:12 | 17:48 | 19:09 |
| Lahore (31.5204, 74.3587) | 2026-10-27 | 04:53 | 06:14 | 11:46 | 15:40 | 17:18 | 18:40 |
| Lahore | 2026-06-21 | 03:19 | 04:58 | 12:04 | 17:01 | 19:11 | 20:50 |
| Islamabad (33.6844, 73.0479) | 2026-10-27 | 04:58 | 06:22 | 11:52 | 15:42 | 17:21 | 18:44 |
| Quetta (30.1798, 66.9750) | 2026-10-27 | 05:22 | 06:42 | 12:16 | 16:12 | 17:49 | 19:10 |

Qibla bearing (° from true north) and distance: Karachi **267.7°, ≈2,800 km**; Lahore **260.4°, ≈3,598 km**; Islamabad **255.9°, ≈3,528 km** (tolerance ±0.5° and ±15 km).

> **Instruction to the implementing model:** if your Kotlin output differs from this table by more than 2 minutes, the bug is in your code (typical causes: radians/degrees mix-up, longitude sign, timezone offset not applied, `fix()` implemented as plain `%`). **Do not edit the expected values to make the test pass.** Do not "improve" the algorithm.

### 12.3 City list and manual coordinates — `core/prayer/PrayerCities.kt`

This is *configuration data* (allowed by §0 rule 6). Coordinates are approximate city centres; neighbouring areas differ by roughly ≤1–2 minutes. The picker also offers **"Enter coordinates manually"** (latitude −90…90, longitude −180…180, decimal point, both required) and a visible note "Times for areas far from the city centre can differ by a few minutes".

```kotlin
// core/prayer/PrayerCities.kt
package com.example.core.prayer

data class City(val key: String, val en: String, val ur: String, val lat: Double, val lng: Double)

object PrayerCities {
    val all: List<City> = listOf(
        City("karachi", "Karachi", "کراچی", 24.8607, 67.0011),
        City("lahore", "Lahore", "لاہور", 31.5204, 74.3587),
        City("islamabad", "Islamabad", "اسلام آباد", 33.6844, 73.0479),
        City("rawalpindi", "Rawalpindi", "راولپنڈی", 33.5651, 73.0169),
        City("faisalabad", "Faisalabad", "فیصل آباد", 31.4504, 73.1350),
        City("multan", "Multan", "ملتان", 30.1575, 71.5249),
        City("hyderabad", "Hyderabad", "حیدرآباد", 25.3960, 68.3578),
        City("peshawar", "Peshawar", "پشاور", 34.0151, 71.5249),
        City("quetta", "Quetta", "کوئٹہ", 30.1798, 66.9750),
        City("gujranwala", "Gujranwala", "گوجرانوالہ", 32.1877, 74.1945),
        City("sialkot", "Sialkot", "سیالکوٹ", 32.4945, 74.5229),
        City("bahawalpur", "Bahawalpur", "بہاولپور", 29.3544, 71.6911),
        City("sargodha", "Sargodha", "سرگودھا", 32.0740, 72.6861),
        City("sukkur", "Sukkur", "سکھر", 27.7052, 68.8574),
        City("larkana", "Larkana", "لاڑکانہ", 27.5590, 68.2123),
        City("nawabshah", "Nawabshah (Shaheed Benazirabad)", "نواب شاہ", 26.2442, 68.4100),
        City("mirpurkhas", "Mirpur Khas", "میرپور خاص", 25.5276, 69.0159),
        City("abbottabad", "Abbottabad", "ایبٹ آباد", 34.1558, 73.2194),
        City("mardan", "Mardan", "مردان", 34.1989, 72.0231),
        City("mingora", "Mingora (Swat)", "مینگورہ", 34.7717, 72.3600),
        City("kohat", "Kohat", "کوہاٹ", 33.5869, 71.4414),
        City("bannu", "Bannu", "بنوں", 32.9889, 70.6056),
        City("gilgit", "Gilgit", "گلگت", 35.9208, 74.3080),
        City("muzaffarabad", "Muzaffarabad", "مظفرآباد", 34.3700, 73.4711),
        City("jhelum", "Jhelum", "جہلم", 32.9405, 73.7276),
        City("gujrat", "Gujrat", "گجرات", 32.5742, 74.0754),
        City("sheikhupura", "Sheikhupura", "شیخوپورہ", 31.7167, 73.9850),
        City("kasur", "Kasur", "قصور", 31.1187, 74.4500),
        City("sahiwal", "Sahiwal", "ساہیوال", 30.6682, 73.1114),
        City("okara", "Okara", "اوکاڑہ", 30.8138, 73.4534),
        City("rahimyarkhan", "Rahim Yar Khan", "رحیم یار خان", 28.4202, 70.2952),
        City("dgkhan", "Dera Ghazi Khan", "ڈیرہ غازی خان", 30.0489, 70.6455),
        City("khuzdar", "Khuzdar", "خضدار", 27.8000, 66.6167),
        City("turbat", "Turbat", "تربت", 26.0012, 63.0544),
        City("gwadar", "Gwadar", "گوادر", 25.1216, 62.3254),
        // outside Pakistan (for travel / family abroad)
        City("makkah", "Makkah", "مکہ مکرمہ", 21.3891, 39.8579),
        City("madinah", "Madinah", "مدینہ منورہ", 24.5247, 39.5692),
        City("dubai", "Dubai", "دبئی", 25.2048, 55.2708),
        City("riyadh", "Riyadh", "ریاض", 24.7136, 46.6753)
    )
    fun byKey(key: String?) = all.firstOrNull { it.key == key }
}
```
The time zone is **always the phone's current zone** (`ZoneId.systemDefault()`), never stored per city, so travelling or a system time-zone change just works (alarms are rebuilt on `ACTION_TIMEZONE_CHANGED`, §12.8).

### 12.4 Hijri date helper — `core/prayer/HijriDate.kt`

```kotlin
// core/prayer/HijriDate.kt
package com.example.core.prayer

object HijriFormatter {
    private val months = listOf("Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Awwal",
        "Jumada al-Thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah")

    /** e.g. "<day> <month name> <year> AH"; offsetDays clamps to -2..2. Requires API 26+ (or core library desugaring). */
    fun format(date: java.time.LocalDate, offsetDays: Int): String {
        val h = java.time.chrono.HijrahDate.from(date.plusDays(offsetDays.coerceIn(-2, 2).toLong()))
        val day = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        val month = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
        val year = h.get(java.time.temporal.ChronoField.YEAR)
        return "$day ${months[month - 1]} $year AH"
    }
}
```
(Month names live in `strings.xml` as a `string-array` `hijri_months` in the real app; the list above shows the order. A unit test checks that `format()` returns a month from the list and a year between 1400 and 1600 for 2026-10-27, and that offset +1 gives the next day's value.)

### 12.5 Bilingual names (string resources) and UI helpers

`res/values/strings.xml` (apostrophes must be escaped as `\'`):
```xml
<string name="prayer_fajr_en">Fajr</string>            <string name="prayer_fajr_ur">فجر</string>
<string name="prayer_sunrise_en">Sunrise</string>      <string name="prayer_sunrise_ur">طلوعِ آفتاب</string>
<string name="prayer_dhuhr_en">Dhuhr</string>          <string name="prayer_dhuhr_ur">ظہر</string>
<string name="prayer_asr_en">Asr</string>              <string name="prayer_asr_ur">عصر</string>
<string name="prayer_maghrib_en">Maghrib</string>      <string name="prayer_maghrib_ur">مغرب</string>
<string name="prayer_isha_en">Isha</string>            <string name="prayer_isha_ur">عشاء</string>
<string name="prayer_jumuah_en">Jumu\'ah</string>      <string name="prayer_jumuah_ur">جمعہ</string>
<string name="prayer_screen_title">Namaz Times</string>
<string name="prayer_screen_title_ur">نماز کے اوقات</string>
<string name="prayer_starts">Starts</string>
<string name="prayer_jamaat">Jamaat</string>
<string name="prayer_add_mosque_time">Add mosque time</string>
<string name="prayer_now">Now</string>
<string name="prayer_next">Next</string>
<string name="prayer_passed">Passed</string>
<string name="prayer_no_prayer_now">No prayer now (after sunrise)</string>
<string name="prayer_setup_cta">See namaz times — choose your city</string>
<string name="prayer_disclaimer">Calculated estimate for %1$s using %2$s. Your mosque\'s timetable may differ — adjust minutes in Prayer settings or set your mosque\'s jamaat time.</string>
<string name="prayer_event_starts">%1$s starts</string>
<string name="prayer_event_jamaat">%1$s jamaat</string>
<string name="countdown_h_m">in %1$d h %2$d min</string>
<string name="countdown_m">in %1$d min</string>
<string name="countdown_now">now</string>
```
UI mapper (`ui/prayer/PrayerUi.kt`):
```kotlin
@StringRes fun Prayer.enRes() = when (this) { Prayer.FAJR -> R.string.prayer_fajr_en; Prayer.SUNRISE -> R.string.prayer_sunrise_en; Prayer.DHUHR -> R.string.prayer_dhuhr_en; Prayer.ASR -> R.string.prayer_asr_en; Prayer.MAGHRIB -> R.string.prayer_maghrib_en; Prayer.ISHA -> R.string.prayer_isha_en; Prayer.JUMUAH -> R.string.prayer_jumuah_en }
@StringRes fun Prayer.urRes() = when (this) { /* same mapping with _ur */ }

@Composable
fun PrayerName(prayer: Prayer, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(stringResource(prayer.enRes()), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(prayer.urRes()), style = MaterialTheme.typography.titleSmall.copy(lineHeight = 26.sp),
            color = HisaabTheme.colors.inkSecondary)
    }
}

/** Formats minute-of-day using the owner's choice (system / 12h / 24h). */
fun formatMinute(minuteOfDay: Int, mode: TimeFormatMode, context: Context): String {
    val t = java.time.LocalTime.of(Math.floorMod(minuteOfDay, 1440) / 60, Math.floorMod(minuteOfDay, 1440) % 60)
    val use24 = when (mode) { TimeFormatMode.H24 -> true; TimeFormatMode.H12 -> false; TimeFormatMode.SYSTEM -> android.text.format.DateFormat.is24HourFormat(context) }
    return t.format(java.time.format.DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", java.util.Locale.getDefault()))
}
enum class TimeFormatMode { SYSTEM, H12, H24 }
```

### 12.6 Mosques and jamaat times — data, rules, editor

**Tables (added in DB v6, §14.2):** `mosque`, `mosque_jamaat`. Jamaat timings are *rules with an effective-from date*: the rule in force for a date is the one with the **latest `effectiveFromEpochDay ≤ that date`** for that `(mosque, prayer)`. This lets the owner enter "winter timings from 1 Nov" while old dates keep old timings.

```kotlin
// core/prayer/PrayerConfig.kt
package com.example.core.prayer

enum class JamaatMode { FIXED, AFTER_START }

data class MosqueInfo(val id: Long, val name: String, val isPrimary: Boolean, val archived: Boolean)
data class JamaatRule(
    val mosqueId: Long, val prayer: Prayer, val mode: JamaatMode,
    val fixedMinute: Int?, val offsetMinutes: Int?, val effectiveFromEpochDay: Long
)
data class ResolvedJamaat(val mosqueId: Long, val mosqueName: String, val minuteOfDay: Int, val isPrimary: Boolean)

data class PrayerConfig(
    val latitude: Double, val longitude: Double,
    val method: CalcMethod, val madhab: AsrMadhab, val adjustments: PrayerAdjustments
)
```

```kotlin
// core/prayer/JamaatResolver.kt
package com.example.core.prayer

import java.time.LocalDate

object JamaatResolver {
    /**
     * Returns the jamaat time of every non-archived mosque for `prayer` on `date`, primary first.
     * On Fridays the DHUHR slot uses the mosque's JUMUAH rule when it has one, otherwise its DHUHR rule.
     * AFTER_START rules need the calculated start minute; if it is missing the rule yields nothing.
     */
    fun resolve(date: LocalDate, prayer: Prayer, startMinute: Int?, mosques: List<MosqueInfo>, rules: List<JamaatRule>): List<ResolvedJamaat> {
        if (!prayer.canHaveJamaat) return emptyList()
        val friday = date.dayOfWeek == java.time.DayOfWeek.FRIDAY
        val day = date.toEpochDay()
        val slots = if (prayer == Prayer.DHUHR && friday) listOf(Prayer.JUMUAH, Prayer.DHUHR) else listOf(prayer)
        return mosques.filter { !it.archived }.mapNotNull { m ->
            var rule: JamaatRule? = null
            for (slot in slots) {
                rule = rules.filter { it.mosqueId == m.id && it.prayer == slot && it.effectiveFromEpochDay <= day }
                    .maxByOrNull { it.effectiveFromEpochDay }
                if (rule != null) break
            }
            val r = rule ?: return@mapNotNull null
            val minute = when (r.mode) {
                JamaatMode.FIXED -> r.fixedMinute
                JamaatMode.AFTER_START -> if (startMinute != null && r.offsetMinutes != null) startMinute + r.offsetMinutes else null
            } ?: return@mapNotNull null
            ResolvedJamaat(m.id, m.name, Math.floorMod(minute, 1440), m.isPrimary)
        }.sortedWith(compareByDescending<ResolvedJamaat> { it.isPrimary }.thenBy { it.minuteOfDay }.thenBy { it.mosqueName.lowercase() })
    }
}
```

**Mosque editor sheet (`MosqueEditorSheet`, a `HisaabSheet`):**
* Fields: **Mosque name** (required, 2–60 characters, trimmed, unique ignoring case among non-archived mosques; Urdu or English), **Area / locality** (optional, ≤ 60), **Primary mosque** switch (exactly one primary; turning one on turns the others off; the first mosque created is primary automatically).
* **Timings block** — one row per **Fajr, Dhuhr, Asr, Maghrib, Isha, Jumu'ah**, each with a mode switch **Fixed time / After start** and a value: fixed → Material3 `TimePicker` in a dialog (respecting 12/24 h setting); after-start → number stepper 0–180 minutes ("Maghrib jamaat 5 min after sunset"). Empty row = no jamaat time set for that prayer. Jumu'ah row label "Jumu'ah (Friday, replaces Dhuhr)".
* **"These timings apply from"** date (default today; can be a future date). Saving writes one `mosque_jamaat` row per filled prayer with that effective date, **replacing** any existing row with the same `(mosqueId, prayer, effectiveFromEpochDay)`; rows with other dates are kept (history).
* Validation (inline messages): name required/unique; fixed minute 0–1439; offset 0–180. **Warning, not an error:** a fixed jamaat earlier than the calculated start of that prayer today ("earlier than the calculated start 5:19 AM — check your mosque's time").
* Buttons: **Save mosque**, **Cancel**; for an existing mosque also **Archive mosque** (hides it everywhere, keeps data) and **Delete permanently** (confirm dialog; cascades its jamaat rows). Archiving/deleting the primary mosque asks which mosque becomes primary (or none).
* After saving: snackbar "Mosque timings saved" + `haptics.confirm()`, prayer alarms are re-planned (§12.8) and widgets refreshed (§13.5).

**Mosque list** (on the Prayer screen and in Settings → Prayer & Mosques): card per mosque — name, area, "Primary" chip, and a compact table of its current jamaat times (Fajr … Isha, Jumu'ah) for today's date. Actions: Edit, Make primary. On Expanded width this is a list–detail pane (§7.2).

### 12.7 Timeline, "next event", and the single engine

```kotlin
// core/prayer/PrayerEngine.kt
package com.example.core.prayer

import java.time.*

enum class EventKind { START, JAMAAT }
enum class RowState { PAST, CURRENT, NEXT, UPCOMING }

data class PrayerEvent(val prayer: Prayer, val kind: EventKind, val at: LocalDateTime, val mosque: ResolvedJamaat?)

data class PrayerRow(
    val prayer: Prayer,              // FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA
    val displayPrayer: Prayer,       // JUMUAH instead of DHUHR on Fridays (label only)
    val startMinute: Int?,           // null = could not be computed
    val jamaats: List<ResolvedJamaat>,   // primary first; may be empty
    val state: RowState
)

data class PrayerSnapshot(
    val date: LocalDate,
    val now: LocalDateTime,
    val rows: List<PrayerRow>,
    val current: Prayer?,            // the prayer whose time we are in (ISHA until Fajr; SUNRISE between sunrise and Dhuhr)
    val next: PrayerEvent?,          // earliest START or JAMAAT event strictly after `now` (today or tomorrow)
    val following: PrayerEvent?      // the one after `next`
)

object PrayerEngine {

    fun build(now: LocalDateTime, zone: ZoneId, config: PrayerConfig, mosques: List<MosqueInfo>, rules: List<JamaatRule>): PrayerSnapshot {
        val today = now.toLocalDate()
        val days = listOf(today, today.plusDays(1)).map { d ->
            PrayerCalculator.compute(d, config.latitude, config.longitude, zone, config.method, config.madhab, config.adjustments)
        }
        val events = (days.flatMap { eventsFor(it, mosques, rules) }).sortedBy { it.at }
        val future = events.filter { it.at.isAfter(now) }
        val next = future.firstOrNull()
        val following = future.getOrNull(1)

        val todayDay = days[0]
        val starts = Prayer.daily.mapNotNull { p -> todayDay.minutes[p]?.let { p to startDateTime(todayDay, p, it) } }
        val lastStart = starts.filter { !it.second.isAfter(now) }.maxByOrNull { it.second }?.first
        val current = lastStart ?: if (starts.isNotEmpty()) Prayer.ISHA else null   // before today's Fajr → last night's Isha

        val nextStartPrayer = future.firstOrNull { it.kind == EventKind.START }?.prayer
        val friday = today.dayOfWeek == DayOfWeek.FRIDAY
        val rows = Prayer.daily.map { p ->
            val start = todayDay.minutes[p]
            val state = when {
                p == current -> RowState.CURRENT
                p == nextStartPrayer && todayDay.minutes[p] != null -> RowState.NEXT
                start != null && !startDateTime(todayDay, p, start).isAfter(now) -> RowState.PAST
                else -> RowState.UPCOMING
            }
            PrayerRow(
                prayer = p,
                displayPrayer = if (p == Prayer.DHUHR && friday) Prayer.JUMUAH else p,
                startMinute = start,
                jamaats = JamaatResolver.resolve(today, p, start, mosques, rules),
                state = state
            )
        }
        return PrayerSnapshot(today, now, rows, current, next, following)
    }

    /** Isha earlier than Maghrib in minute-of-day means it falls after midnight (extreme latitudes only). */
    internal fun startDateTime(day: PrayerDay, p: Prayer, minute: Int): LocalDateTime {
        var dt = day.date.atStartOfDay().plusMinutes(minute.toLong())
        if (p == Prayer.ISHA) {
            val maghrib = day.minutes[Prayer.MAGHRIB]
            if (maghrib != null && minute < maghrib) dt = dt.plusDays(1)
        }
        return dt
    }

    internal fun eventsFor(day: PrayerDay, mosques: List<MosqueInfo>, rules: List<JamaatRule>): List<PrayerEvent> {
        val out = ArrayList<PrayerEvent>()
        for (p in Prayer.daily) {
            val start = day.minutes[p] ?: continue
            out += PrayerEvent(p, EventKind.START, startDateTime(day, p, start), null)
            if (p.canHaveJamaat) {
                for (j in JamaatResolver.resolve(day.date, p, start, mosques, rules)) {
                    var at = day.date.atStartOfDay().plusMinutes(j.minuteOfDay.toLong())
                    if (p == Prayer.ISHA && j.minuteOfDay < (day.minutes[Prayer.MAGHRIB] ?: 0)) at = at.plusDays(1)
                    out += PrayerEvent(p, EventKind.JAMAAT, at, j)
                }
            }
        }
        return out
    }
}
```
Tests that **must** exist for the engine (§17): before Fajr → current = ISHA and next = Fajr START; between sunrise and Dhuhr → current = SUNRISE; Friday DHUHR row has `displayPrayer = JUMUAH`; a jamaat 15 minutes after Asr start is returned as the *next* event when `now` is between Asr start and that jamaat; with two mosques the primary is first in `jamaats`; an `AFTER_START` rule follows the adjusted start time; a rule with a future `effectiveFromEpochDay` is ignored today and used on that date.

**NextPrayerCard (Home §8.2 item 3, Prayer screen top, Expanded rail header)** — what it shows:
* Label line: `"<Prayer> jamaat"` or `"<Prayer> starts"` (kind of the next event) + countdown (`in 1 h 12 min`, recomputed every minute with `produceState` + `delay` aligned to the next minute boundary; the countdown pauses when the screen is not resumed).
* Big time (`AmountStyle.hero`-like, tabular).
* **Mosque chip** (mosque icon + name, `maxLines = 1`, ellipsis) when the next event is a jamaat. When the next event is a START and a primary-mosque jamaat exists for that prayer, a second line shows `Jamaat 5:15 PM · <Mosque name>`; if none: a tappable **Add mosque time** chip (opens `MosqueEditorSheet` prefilled for that prayer).
* Background: vertical gradient from `prayer` colour to a darker shade of itself (tokens exist in §5.1; derive the darker shade with `lerp(color, Color.Black, 0.35f)` inside `ui/theme`), faint crescent motif at 6 % alpha (Canvas), corner radius 28 dp; on AMOLED use `HisaabAmoled.prayer` tinted at 22 % over black so it is not a bright slab.
* If prayer is not configured: the call to action "See namaz times — choose your city" with a **Set up** button that opens the city picker.

```kotlin
// ui/prayer/NextPrayerCard.kt  (reference)
data class NextEventUi(
    val prayer: Prayer, val kind: EventKind, val timeText: String,
    val mosqueName: String?, val countdown: String,
    val primaryJamaatLine: String?           // "Jamaat 5:15 PM · Masjid Bilal" when kind == START
)

@Composable
fun NextPrayerCard(ui: NextEventUi?, onSetup: () -> Unit, onOpen: () -> Unit, onAddMosqueTime: (Prayer) -> Unit, modifier: Modifier = Modifier) {
    val c = HisaabTheme.colors
    val shape = RoundedCornerShape(Radius.xl)
    ClayCard(modifier.fillMaxWidth(), onClick = if (ui == null) onSetup else onOpen, color = c.prayer.copy(alpha = if (c.isDark) 0.22f else 1f), contentPadding = PaddingValues(Space.l)) {
        if (ui == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Icon(painterResource(R.drawable.ic_mosque), null, tint = Color.White, modifier = Modifier.size(32.dp))
                Text(stringResource(R.string.prayer_setup_cta), style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
            }
        } else {
            val label = stringResource(if (ui.kind == EventKind.JAMAAT) R.string.prayer_event_jamaat else R.string.prayer_event_starts, stringResource(ui.prayer.enRes()))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            Text(ui.timeText, style = AmountStyle.hero, color = Color.White, maxLines = 1)
            Text(ui.countdown, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(Space.s))
            when {
                ui.mosqueName != null -> MosqueChip(ui.mosqueName)
                ui.primaryJamaatLine != null -> Text(ui.primaryJamaatLine, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else -> AssistChip(onClick = { onAddMosqueTime(ui.prayer) }, label = { Text(stringResource(R.string.prayer_add_mosque_time)) })
            }
        }
    }
}
```
(`Color.White` is allowed on the prayer card only because it sits on the saturated prayer colour; verify contrast in the contrast test with the actual blended colours.)

### 12.8 Reminders: alarms, notifications, reboot recovery

**Settings (all stored via the settings store, §14.5):** `Prayer reminders` master switch (default OFF), `Remind at start` (default ON when enabled), `Minutes before start` (0, 5, 10, 15; default 0), `Remind before jamaat` (default ON), `Minutes before jamaat` (0, 5, 10, 15, 30; default 15), per-prayer switches (Fajr, Dhuhr/Jumu'ah, Asr, Maghrib, Isha ON; Sunrise OFF), `Exact reminders` (default OFF).

**Turning reminders ON:** on API 33+ request `POST_NOTIFICATIONS` first via `rememberLauncherForActivityResult(RequestPermission())`. If denied: switch returns to OFF and an inline message explains + a button **Open notification settings** (`Settings.ACTION_APP_NOTIFICATION_SETTINGS`). **Exact reminders** switch: only visible on API 31+; when turned on and `AlarmManager.canScheduleExactAlarms()` is false, open `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` and keep the switch OFF until the user returns with permission. The app **must work fully without exact alarms**; the screen says "Without exact reminders, Android may delay a notification by a few minutes when battery saver is on."

**Planner (pure Kotlin, unit-tested)** — `core/prayer/PrayerAlarmPlanner.kt`:
```kotlin
// core/prayer/PrayerAlarmPlanner.kt
package com.example.core.prayer

import java.time.*

data class PlannedAlarm(
    val requestCode: Int, val triggerAt: LocalDateTime,
    val prayer: Prayer, val displayPrayer: Prayer, val kind: EventKind,
    val eventAt: LocalDateTime, val mosqueName: String?, val leadMinutes: Int
)

data class ReminderSettings(
    val enabled: Boolean, val atStart: Boolean, val startLeadMin: Int,
    val beforeJamaat: Boolean, val jamaatLeadMin: Int, val prayers: Set<Prayer>
)

object PrayerAlarmPlanner {
    /** Plans alarms for events in the next ~48 hours (today + tomorrow + day after), earliest first, max 60. */
    fun plan(now: LocalDateTime, zone: ZoneId, config: PrayerConfig, mosques: List<MosqueInfo>, rules: List<JamaatRule>, s: ReminderSettings): List<PlannedAlarm> {
        if (!s.enabled) return emptyList()
        val today = now.toLocalDate()
        val out = ArrayList<PlannedAlarm>()
        for (offset in 0L..2L) {
            val date = today.plusDays(offset)
            val day = PrayerCalculator.compute(date, config.latitude, config.longitude, zone, config.method, config.madhab, config.adjustments)
            val friday = date.dayOfWeek == DayOfWeek.FRIDAY
            for (ev in PrayerEngine.eventsFor(day, mosques, rules)) {
                if (ev.prayer !in s.prayers) continue
                val display = if (ev.prayer == Prayer.DHUHR && friday) Prayer.JUMUAH else ev.prayer
                when (ev.kind) {
                    EventKind.START -> if (s.atStart) addIfFuture(out, now, ev, display, s.startLeadMin, date)
                    EventKind.JAMAAT -> if (s.beforeJamaat && ev.mosque?.isPrimary == true) addIfFuture(out, now, ev, display, s.jamaatLeadMin, date)
                }
            }
        }
        return out.sortedBy { it.triggerAt }.take(60)
    }

    private fun addIfFuture(out: MutableList<PlannedAlarm>, now: LocalDateTime, ev: PrayerEvent, display: Prayer, lead: Int, date: LocalDate) {
        val trigger = ev.at.minusMinutes(lead.toLong())
        if (!trigger.isAfter(now.plusSeconds(5))) return
        val code = (date.toEpochDay().toInt() % 20000) * 100 + ev.prayer.ordinal * 10 + (if (ev.kind == EventKind.START) 0 else 1)
        out += PlannedAlarm(code, trigger, ev.prayer, display, ev.kind, ev.at, ev.mosque?.mosqueName, lead)
    }
}
```
`PrayerEngine.eventsFor` is `internal` (same module as the planner); make it public only if the planner moves to another module. Tests: reminders off → empty; Fajr/Dhuhr/Asr/Maghrib/Isha START alarms exist for tomorrow; Sunrise absent unless enabled; jamaat alarm only for the **primary** mosque and at `jamaat − lead`; past triggers are dropped; request codes are unique within a plan.

**Scheduler (Android) — `core/prayer/android/PrayerAlarmScheduler.kt`:**
```kotlin
class PrayerAlarmScheduler(private val context: Context) {
    private val am = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("prayer_alarm_codes", Context.MODE_PRIVATE)   // internal bookkeeping only, no user data

    fun apply(plan: List<PlannedAlarm>, zone: ZoneId, exact: Boolean) {
        cancelAll()
        val canExact = exact && Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms() || (exact && Build.VERSION.SDK_INT < 31)
        val codes = HashSet<String>()
        for (a in plan) {
            val pi = pendingIntent(a.requestCode, a)
            val at = a.triggerAt.atZone(zone).toInstant().toEpochMilli()
            try {
                if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } catch (se: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
            codes += a.requestCode.toString()
        }
        prefs.edit().putStringSet("codes", codes).apply()
    }

    fun cancelAll() {
        prefs.getStringSet("codes", emptySet())?.forEach { c ->
            am.cancel(pendingIntent(c.toInt(), null))
        }
        prefs.edit().remove("codes").apply()
    }

    private fun pendingIntent(code: Int, a: PlannedAlarm?): PendingIntent {
        val i = Intent(context, PrayerAlarmReceiver::class.java).setAction(PrayerAlarmReceiver.ACTION)
        a?.let {
            i.putExtra("prayer", it.displayPrayer.key).putExtra("kind", it.kind.name)
                .putExtra("eventAtMillis", it.eventAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .putExtra("mosque", it.mosqueName).putExtra("lead", it.leadMinutes)
        }
        return PendingIntent.getBroadcast(context, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
```
**Receivers/workers** (all in `core/prayer/android/`):
* `PrayerAlarmReceiver` (`exported="false"`): reads extras, builds a notification on channel `prayer_reminders` (importance HIGH), **title** = `"<Prayer English> · <Urdu>"`, **text** = for START: `"<Prayer> time has started — 5:19 AM"` (+ `" · Jamaat 5:45 AM — <Mosque>"` is **not** added here; the START text stays simple), for JAMAAT: `"<Prayer> jamaat at 5:45 AM — <Mosque name>"` (and `"in 15 min"` when `lead > 0`). Tapping opens `MainActivity` with `hisaab://prayer`. Notification id = request code. Posts only if `NotificationManagerCompat.areNotificationsEnabled()`. Then enqueues the reschedule worker (unique name `prayer-reschedule`, `ExistingWorkPolicy.REPLACE`).
* `PrayerRescheduleWorker : CoroutineWorker` — loads prayer settings + mosques + jamaat rules from Room (off the main thread), runs `PrayerAlarmPlanner.plan`, calls `PrayerAlarmScheduler.apply`, then asks `HisaabWidgets.refreshAll(context)` (§13.5).
* `PrayerTopUpWorker` — `PeriodicWorkRequest` every **12 hours** (unique name `prayer-topup`, `ExistingPeriodicWorkPolicy.KEEP`) that enqueues the same reschedule (keeps the 48 h window filled even if the phone was never rebooted).
* `SystemEventReceiver` (`exported="true"` because it listens to protected system broadcasts; it only enqueues the reschedule worker): actions `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, `TIME_SET`.
* **When to enqueue a reschedule:** app start (after first frame), any prayer/mosque setting change, mosque saved/archived/deleted, system event above, alarm fired.
* `NotificationChannels.create(context)` (called from `Application.onCreate` — cheap): channels `prayer_reminders` ("Namaz reminders", HIGH) and `finance_reminders` ("Bills & dues", DEFAULT, lock-screen visibility PRIVATE). Prayer notifications are not secret, so their lock-screen visibility is PUBLIC.

### 12.9 "Reminders not arriving?" helper (Settings → Prayer & Mosques → Reminders)
A card with a short explanation and four buttons — each opens a **system** screen, none needs a restricted permission:
1. **Notification settings** — `Settings.ACTION_APP_NOTIFICATION_SETTINGS` with `Settings.EXTRA_APP_PACKAGE`.
2. **Battery settings** — `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (opens the list; the owner picks the app). Do **not** use `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (needs a restricted permission).
3. **Exact alarms** (API 31+) — `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` with the package URI.
4. **App info** — `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`.
Body text (generic, because XOS menu names vary): *"Some phones stop apps in the background to save battery. If namaz reminders are late or missing, open Battery settings and allow Hisaab to run without restrictions, and allow auto-start if your phone has that option."* Also shows a live status list: notifications allowed ✓/✗, exact reminders allowed ✓/✗/n.a., number of reminders currently scheduled, time of the next scheduled reminder.

### 12.10 Prayer screen layout (route `prayer`, reachable from Home card, Plans hub, mosque icon in Home top bar, widgets, shortcut)
Top to bottom (Compact):
1. **Top bar** (start-aligned under the status bar): title "Namaz Times" with Urdu subtitle; trailing icons: *Week* (opens week sheet), *Settings* (prayer settings route).
2. **Date block:** Gregorian date, Hijri date (with offset), city chip (tap → city picker). If not configured: only the setup card (§12.7) and a short explanation — no fake times.
3. **NextPrayerCard.**
4. **Today list** — six `PrayerRow`s in a `Column` inside one `ClayCard` (separators = 1 dp `outline` at 40 % alpha, not borders on every row).
5. **Mosques section** — header "Mosques" + **Add mosque** button; mosque cards (§12.6). Empty: `EmptyState(icon = mosque, title = "No mosque added yet", body = "Add your mosque to see its jamaat time next to every prayer.", action "Add mosque")`.
6. **Qibla card** (§12.11).
7. **Footer disclaimer** (`prayer_disclaimer`, `bodySmall`, secondary colour) and **Reminders** shortcut row.

**`PrayerRow` anatomy** (min height 64 dp, no fixed height; supports 200 % font):
* Leading: 4 dp wide state bar (animated colour: `prayer` for CURRENT, `accent` for NEXT, transparent otherwise) + a sliding highlight pill behind the whole row for CURRENT (`animateDpAsState` offset between rows, §6.7).
* Line 1: `PrayerName(displayPrayer)` · trailing **start time** (`AmountStyle.row`) with caption "Starts".
* Line 2 (only for Fajr, Dhuhr/Jumu'ah, Asr, Maghrib, Isha): **jamaat line** — mosque icon + `"<time> · <Mosque name>"` for the first (primary) entry; if there are more mosques a chevron/"+N more" toggles an inline expanded list of all mosques' jamaat times for that prayer; if there are none: an outlined small button **Add mosque time** (opens the editor on that prayer).
* Trailing state label as **text** ("Now", "Next", "Passed") — never colour-only.
* Sunrise row: no jamaat line; when it is CURRENT the row shows "No prayer now (after sunrise)".
* A start time that could not be computed shows "—" with the row's caption "Not defined at this latitude on this date".
* `semantics { contentDescription = "Asr, starts 4:19 PM, jamaat 4:45 PM at Masjid Bilal, next" }` per row.

**Week sheet:** 7-day table (date, weekday, five start times) from the calculator; Friday column cell for Dhuhr labelled "Jumu'ah". Today highlighted by outline + the word "Today".

### 12.11 Qibla card
Shows: "Qibla direction", `bearing°` and the 8-point cardinal (e.g. "267.7° W"), distance "≈ 2,800 km to the Kaaba", and a **static** dial drawn on a `Canvas` (north at the top, an arrow rotated by the bearing, labelled N/E/S/W). Caption: *"Direction measured clockwise from true north. This app does not use the compass sensor — align using your phone's compass."* No sensor or permission code.

### 12.12 Prayer settings screen (`prayer_settings` route; also reachable from Settings → Prayer & Mosques)
Sections: **Location** (city picker with search by English/Urdu, "Enter coordinates manually", the selected city and coordinates shown), **Calculation** (method dropdown with the five methods; Asr radio Hanafi/Shafi; defaults Karachi + Hanafi), **Fine-tune minutes** (−30…+30 stepper per prayer with live preview of the resulting time; "Reset all"), **Display** (time format System/12 h/24 h, Hijri offset −2…+2), **Reminders** (§12.8), **Mosques** (manage list), **Reminders not arriving?** (§12.9). Each change is applied immediately and the Next-Prayer card updates (observe settings as a `Flow`).

```kotlin
// core/prayer/PrayerSettings.kt   (stored through SettingsStore, §14.4; keys prefixed "prayer.")
package com.example.core.prayer

data class PrayerSettings(
    val cityKey: String? = null, val cityName: String = "",
    val latitude: Double? = null, val longitude: Double? = null,
    val method: CalcMethod = CalcMethod.KARACHI, val madhab: AsrMadhab = AsrMadhab.HANAFI,
    val adjustments: PrayerAdjustments = PrayerAdjustments.NONE,
    val timeFormat: String = "SYSTEM", val hijriOffsetDays: Int = 0,
    val remindersEnabled: Boolean = false, val remindAtStart: Boolean = true, val startLeadMinutes: Int = 0,
    val remindJamaat: Boolean = true, val jamaatLeadMinutes: Int = 15,
    val remindPrayers: Set<Prayer> = setOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
    val exactAlarms: Boolean = false
) {
    val isConfigured: Boolean get() = latitude != null && longitude != null
    fun toConfig(): PrayerConfig? = if (isConfigured) PrayerConfig(latitude!!, longitude!!, method, madhab, adjustments) else null

    fun toMap(): Map<String, String> = buildMap {
        cityKey?.let { put("prayer.cityKey", it) }; put("prayer.cityName", cityName)
        latitude?.let { put("prayer.lat", it.toString()) }; longitude?.let { put("prayer.lng", it.toString()) }
        put("prayer.method", method.key); put("prayer.madhab", madhab.key)
        put("prayer.adj", listOf(adjustments.fajr, adjustments.sunrise, adjustments.dhuhr, adjustments.asr, adjustments.maghrib, adjustments.isha).joinToString(","))
        put("prayer.timeFormat", timeFormat); put("prayer.hijriOffset", hijriOffsetDays.toString())
        put("prayer.remind.enabled", remindersEnabled.toString()); put("prayer.remind.atStart", remindAtStart.toString())
        put("prayer.remind.startLead", startLeadMinutes.toString()); put("prayer.remind.jamaat", remindJamaat.toString())
        put("prayer.remind.jamaatLead", jamaatLeadMinutes.toString())
        put("prayer.remind.prayers", remindPrayers.joinToString(",") { it.key }); put("prayer.remind.exact", exactAlarms.toString())
    }

    companion object {
        fun fromMap(m: Map<String, String>): PrayerSettings {
            val adj = m["prayer.adj"]?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 6 }
            return PrayerSettings(
                cityKey = m["prayer.cityKey"], cityName = m["prayer.cityName"].orEmpty(),
                latitude = m["prayer.lat"]?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 },
                longitude = m["prayer.lng"]?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 },
                method = CalcMethod.fromKey(m["prayer.method"]), madhab = AsrMadhab.fromKey(m["prayer.madhab"]),
                adjustments = adj?.let { PrayerAdjustments(it[0], it[1], it[2], it[3], it[4], it[5]) } ?: PrayerAdjustments.NONE,
                timeFormat = m["prayer.timeFormat"] ?: "SYSTEM", hijriOffsetDays = (m["prayer.hijriOffset"]?.toIntOrNull() ?: 0).coerceIn(-2, 2),
                remindersEnabled = m["prayer.remind.enabled"] == "true", remindAtStart = m["prayer.remind.atStart"] != "false",
                startLeadMinutes = m["prayer.remind.startLead"]?.toIntOrNull() ?: 0, remindJamaat = m["prayer.remind.jamaat"] != "false",
                jamaatLeadMinutes = m["prayer.remind.jamaatLead"]?.toIntOrNull() ?: 15,
                remindPrayers = m["prayer.remind.prayers"]?.split(",")?.mapNotNull { Prayer.fromKey(it) }?.toSet()
                    ?: setOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
                exactAlarms = m["prayer.remind.exact"] == "true"
            )
        }
    }
}
```
(`Double.toString()`/`toDoubleOrNull()` use `.` as decimal separator regardless of locale — correct for storage. Never use `String.format` for storage.)

**Prayer ViewModel:** `PrayerViewModel` exposes one `StateFlow<UiState<PrayerScreenData>>` built from `combine(settingsFlow, mosqueFlow, jamaatRuleFlow, minuteTicker)`; `minuteTicker` emits `LocalDateTime.now()` at every minute boundary (`flow { while (true) { emit(now()); delay(msUntilNextMinute()) } }`) and is collected only while the screen is visible (`WhileSubscribed(5_000)`). `PrayerScreenData` wraps `PrayerSnapshot` + formatted strings. The ViewModel never touches Android alarms; saving settings/mosques calls `PrayerRepository`, which then enqueues the reschedule worker.


---

**End of Part 4.** Next: Part 5 — but only after this part's phase gate in Part 8 §18 is true (Phase 3).
