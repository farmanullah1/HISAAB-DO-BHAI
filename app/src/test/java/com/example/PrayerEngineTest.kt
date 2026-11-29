package com.example

import com.example.core.prayer.AsrMadhab
import com.example.core.prayer.CalcMethod
import com.example.core.prayer.EventKind
import com.example.core.prayer.FastingPhase
import com.example.core.prayer.FastingWindowCalculator
import com.example.core.prayer.HijriFormatter
import com.example.core.prayer.JamaatMode
import com.example.core.prayer.JamaatResolver
import com.example.core.prayer.JamaatRule
import com.example.core.prayer.MosqueInfo
import com.example.core.prayer.PlannedAlarm
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerAdjustments
import com.example.core.prayer.PrayerAlarmPlanner
import com.example.core.prayer.PrayerCalculator
import com.example.core.prayer.PrayerConfig
import com.example.core.prayer.PrayerEngine
import com.example.core.prayer.Qibla
import com.example.core.prayer.ReminderSettings
import com.example.core.prayer.RowState
import com.example.core.prayer.SalahTrackerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class PrayerEngineTest {

    private val karachiZone = ZoneId.of("Asia/Karachi")

    private fun toMinutes(h: Int, m: Int): Int = h * 60 + m

    private fun assertWithinTolerance(expected: Int, actual: Int?, tolerance: Int = 2, label: String) {
        assertNotNull("$label must not be null", actual)
        val diff = abs(expected - actual!!)
        assertTrue("$label expected ~$expected but got $actual (diff $diff > $tolerance)", diff <= tolerance)
    }

    @Test
    fun testPrayerTimesKarachi20261027() {
        val date = LocalDate.of(2026, 10, 27)
        val day = PrayerCalculator.compute(date, 24.8607, 67.0011, karachiZone)
        assertWithinTolerance(toMinutes(5, 19), day.minutes[Prayer.FAJR], 2, "Karachi Fajr")
        assertWithinTolerance(toMinutes(6, 36), day.minutes[Prayer.SUNRISE], 2, "Karachi Sunrise")
        assertWithinTolerance(toMinutes(12, 16), day.minutes[Prayer.DHUHR], 2, "Karachi Dhuhr")
        assertWithinTolerance(toMinutes(16, 19), day.minutes[Prayer.ASR], 2, "Karachi Asr")
        assertWithinTolerance(toMinutes(17, 55), day.minutes[Prayer.MAGHRIB], 2, "Karachi Maghrib")
        assertWithinTolerance(toMinutes(19, 12), day.minutes[Prayer.ISHA], 2, "Karachi Isha")
    }

    @Test
    fun testPrayerTimesKarachiSolstices() {
        // Summer solstice 2026-06-21
        val summer = PrayerCalculator.compute(LocalDate.of(2026, 6, 21), 24.8607, 67.0011, karachiZone)
        assertWithinTolerance(toMinutes(4, 14), summer.minutes[Prayer.FAJR], 2, "Summer Fajr")
        assertWithinTolerance(toMinutes(5, 43), summer.minutes[Prayer.SUNRISE], 2, "Summer Sunrise")
        assertWithinTolerance(toMinutes(12, 34), summer.minutes[Prayer.DHUHR], 2, "Summer Dhuhr")
        assertWithinTolerance(toMinutes(17, 16), summer.minutes[Prayer.ASR], 2, "Summer Asr")
        assertWithinTolerance(toMinutes(19, 24), summer.minutes[Prayer.MAGHRIB], 2, "Summer Maghrib")
        assertWithinTolerance(toMinutes(20, 53), summer.minutes[Prayer.ISHA], 2, "Summer Isha")

        // Winter solstice 2026-12-21
        val winter = PrayerCalculator.compute(LocalDate.of(2026, 12, 21), 24.8607, 67.0011, karachiZone)
        assertWithinTolerance(toMinutes(5, 51), winter.minutes[Prayer.FAJR], 2, "Winter Fajr")
        assertWithinTolerance(toMinutes(7, 12), winter.minutes[Prayer.SUNRISE], 2, "Winter Sunrise")
        assertWithinTolerance(toMinutes(12, 30), winter.minutes[Prayer.DHUHR], 2, "Winter Dhuhr")
        assertWithinTolerance(toMinutes(16, 12), winter.minutes[Prayer.ASR], 2, "Winter Asr")
        assertWithinTolerance(toMinutes(17, 48), winter.minutes[Prayer.MAGHRIB], 2, "Winter Maghrib")
        assertWithinTolerance(toMinutes(19, 9), winter.minutes[Prayer.ISHA], 2, "Winter Isha")
    }

    @Test
    fun testPrayerTimesLahore() {
        val oct27 = PrayerCalculator.compute(LocalDate.of(2026, 10, 27), 31.5204, 74.3587, karachiZone)
        assertWithinTolerance(toMinutes(4, 53), oct27.minutes[Prayer.FAJR], 2, "Lahore Oct Fajr")
        assertWithinTolerance(toMinutes(6, 14), oct27.minutes[Prayer.SUNRISE], 2, "Lahore Oct Sunrise")
        assertWithinTolerance(toMinutes(11, 46), oct27.minutes[Prayer.DHUHR], 2, "Lahore Oct Dhuhr")
        assertWithinTolerance(toMinutes(15, 40), oct27.minutes[Prayer.ASR], 2, "Lahore Oct Asr")
        assertWithinTolerance(toMinutes(17, 18), oct27.minutes[Prayer.MAGHRIB], 2, "Lahore Oct Maghrib")
        assertWithinTolerance(toMinutes(18, 40), oct27.minutes[Prayer.ISHA], 2, "Lahore Oct Isha")

        val jun21 = PrayerCalculator.compute(LocalDate.of(2026, 6, 21), 31.5204, 74.3587, karachiZone)
        assertWithinTolerance(toMinutes(3, 19), jun21.minutes[Prayer.FAJR], 2, "Lahore Jun Fajr")
        assertWithinTolerance(toMinutes(4, 58), jun21.minutes[Prayer.SUNRISE], 2, "Lahore Jun Sunrise")
        assertWithinTolerance(toMinutes(12, 4), jun21.minutes[Prayer.DHUHR], 2, "Lahore Jun Dhuhr")
        assertWithinTolerance(toMinutes(17, 1), jun21.minutes[Prayer.ASR], 2, "Lahore Jun Asr")
        assertWithinTolerance(toMinutes(19, 11), jun21.minutes[Prayer.MAGHRIB], 2, "Lahore Jun Maghrib")
        assertWithinTolerance(toMinutes(20, 50), jun21.minutes[Prayer.ISHA], 2, "Lahore Jun Isha")
    }

    @Test
    fun testPrayerTimesIslamabadAndQuetta() {
        val isb = PrayerCalculator.compute(LocalDate.of(2026, 10, 27), 33.6844, 73.0479, karachiZone)
        assertWithinTolerance(toMinutes(4, 58), isb.minutes[Prayer.FAJR], 2, "Islamabad Fajr")
        assertWithinTolerance(toMinutes(6, 22), isb.minutes[Prayer.SUNRISE], 2, "Islamabad Sunrise")
        assertWithinTolerance(toMinutes(11, 52), isb.minutes[Prayer.DHUHR], 2, "Islamabad Dhuhr")
        assertWithinTolerance(toMinutes(15, 42), isb.minutes[Prayer.ASR], 2, "Islamabad Asr")
        assertWithinTolerance(toMinutes(17, 21), isb.minutes[Prayer.MAGHRIB], 2, "Islamabad Maghrib")
        assertWithinTolerance(toMinutes(18, 44), isb.minutes[Prayer.ISHA], 2, "Islamabad Isha")

        val quetta = PrayerCalculator.compute(LocalDate.of(2026, 10, 27), 30.1798, 66.9750, karachiZone)
        assertWithinTolerance(toMinutes(5, 22), quetta.minutes[Prayer.FAJR], 2, "Quetta Fajr")
        assertWithinTolerance(toMinutes(6, 42), quetta.minutes[Prayer.SUNRISE], 2, "Quetta Sunrise")
        assertWithinTolerance(toMinutes(12, 16), quetta.minutes[Prayer.DHUHR], 2, "Quetta Dhuhr")
        assertWithinTolerance(toMinutes(16, 12), quetta.minutes[Prayer.ASR], 2, "Quetta Asr")
        assertWithinTolerance(toMinutes(17, 49), quetta.minutes[Prayer.MAGHRIB], 2, "Quetta Maghrib")
        assertWithinTolerance(toMinutes(19, 10), quetta.minutes[Prayer.ISHA], 2, "Quetta Isha")
    }

    @Test
    fun testQiblaCalculations() {
        // Karachi
        val bKarachi = Qibla.bearingDegrees(24.8607, 67.0011)
        val dKarachi = Qibla.distanceKm(24.8607, 67.0011)
        assertTrue("Karachi bearing: expected ~267.7 got $bKarachi", abs(bKarachi - 267.7) <= 0.5)
        assertTrue("Karachi distance: expected ~2800 got $dKarachi", abs(dKarachi - 2800) <= 25)

        // Lahore
        val bLahore = Qibla.bearingDegrees(31.5204, 74.3587)
        val dLahore = Qibla.distanceKm(31.5204, 74.3587)
        assertTrue("Lahore bearing: expected ~260.4 got $bLahore", abs(bLahore - 260.4) <= 0.5)
        assertTrue("Lahore distance: expected ~3598 got $dLahore", abs(dLahore - 3598) <= 25)

        // Islamabad
        val bIsb = Qibla.bearingDegrees(33.6844, 73.0479)
        val dIsb = Qibla.distanceKm(33.6844, 73.0479)
        assertTrue("Islamabad bearing: expected ~255.9 got $bIsb", abs(bIsb - 255.9) <= 0.5)
        assertTrue("Islamabad distance: expected ~3528 got $dIsb", abs(dIsb - 3528) <= 25)

        assertEquals("W", Qibla.cardinal(267.7))
    }

    @Test
    fun testHijriFormatter() {
        val date = LocalDate.of(2026, 10, 27)
        val formatted = HijriFormatter.format(date, 0)
        assertTrue("Month name must be from list", HijriFormatter.months.any { formatted.contains(it) })
        assertTrue("AH indicator must be present", formatted.endsWith("AH"))

        // Offset +1 gives different day
        val nextDayFormatted = HijriFormatter.format(date, 1)
        val prevDayFormatted = HijriFormatter.format(date, -1)
        assertTrue("Offsets must produce different formatted dates", formatted != nextDayFormatted)
        assertTrue("Offsets must produce different formatted dates", formatted != prevDayFormatted)
    }

    @Test
    fun testJamaatResolver() {
        val date = LocalDate.of(2026, 10, 27)
        val mosque1 = MosqueInfo(1L, "Masjid Bilal", isPrimary = true, archived = false)
        val mosque2 = MosqueInfo(2L, "Masjid Noor", isPrimary = false, archived = false)
        val mosques = listOf(mosque2, mosque1) // unordered list

        val rules = listOf(
            JamaatRule(1L, Prayer.ASR, JamaatMode.AFTER_START, null, 15, date.minusDays(10).toEpochDay()),
            JamaatRule(2L, Prayer.ASR, JamaatMode.FIXED, toMinutes(16, 45), null, date.minusDays(10).toEpochDay()),
            // Future rule - should be ignored today
            JamaatRule(1L, Prayer.ASR, JamaatMode.FIXED, toMinutes(17, 0), null, date.plusDays(5).toEpochDay())
        )

        val resolved = JamaatResolver.resolve(date, Prayer.ASR, toMinutes(16, 19), mosques, rules)
        assertEquals(2, resolved.size)
        // Primary mosque must be first
        assertEquals(1L, resolved[0].mosqueId)
        assertTrue(resolved[0].isPrimary)
        assertEquals(toMinutes(16, 19) + 15, resolved[0].minuteOfDay)

        // On future date, future rule should apply
        val futureResolved = JamaatResolver.resolve(date.plusDays(6), Prayer.ASR, toMinutes(16, 19), mosques, rules)
        assertEquals(toMinutes(17, 0), futureResolved.first { it.mosqueId == 1L }.minuteOfDay)
    }

    @Test
    fun testPrayerEngineTimelineStates() {
        val date = LocalDate.of(2026, 10, 27)
        val config = PrayerConfig(24.8607, 67.0011, CalcMethod.KARACHI, AsrMadhab.HANAFI, PrayerAdjustments.NONE)

        // 1. Before Fajr (e.g. 04:00) -> current = ISHA, next = Fajr START
        val beforeFajr = date.atTime(4, 0)
        val snap1 = PrayerEngine.build(beforeFajr, karachiZone, config, emptyList(), emptyList())
        assertEquals(Prayer.ISHA, snap1.current)
        assertEquals(Prayer.FAJR, snap1.next?.prayer)
        assertEquals(EventKind.START, snap1.next?.kind)

        // 2. Between Sunrise and Dhuhr (e.g. 09:00) -> current = SUNRISE, next = Dhuhr START
        val midMorning = date.atTime(9, 0)
        val snap2 = PrayerEngine.build(midMorning, karachiZone, config, emptyList(), emptyList())
        assertEquals(Prayer.SUNRISE, snap2.current)
        assertEquals(Prayer.DHUHR, snap2.next?.prayer)

        // 3. Friday DHUHR row has displayPrayer = JUMUAH
        val friday = LocalDate.of(2026, 10, 30) // Friday
        val snapFriday = PrayerEngine.build(friday.atTime(10, 0), karachiZone, config, emptyList(), emptyList())
        val dhuhrRow = snapFriday.rows.first { it.prayer == Prayer.DHUHR }
        assertEquals(Prayer.JUMUAH, dhuhrRow.displayPrayer)
    }

    @Test
    fun testPrayerAlarmPlanner() {
        val now = LocalDateTime.of(2026, 10, 27, 4, 0)
        val config = PrayerConfig(24.8607, 67.0011, CalcMethod.KARACHI, AsrMadhab.HANAFI, PrayerAdjustments.NONE)
        val mosque = MosqueInfo(1L, "Masjid Bilal", isPrimary = true, archived = false)
        val rules = listOf(
            JamaatRule(1L, Prayer.ASR, JamaatMode.FIXED, toMinutes(16, 45), null, now.toLocalDate().toEpochDay())
        )

        // 1. Reminders disabled -> empty
        val sDisabled = ReminderSettings(
            enabled = false, atStart = true, startLeadMin = 0,
            beforeJamaat = true, jamaatLeadMin = 15, prayers = Prayer.fard.toSet()
        )
        val alarmsDisabled = PrayerAlarmPlanner.plan(now, karachiZone, config, listOf(mosque), rules, sDisabled)
        assertTrue(alarmsDisabled.isEmpty())

        // 2. Reminders enabled -> plans start alarms and primary mosque jamaat alarms
        val sEnabled = ReminderSettings(
            enabled = true, atStart = true, startLeadMin = 0,
            beforeJamaat = true, jamaatLeadMin = 15, prayers = Prayer.fard.toSet()
        )
        val alarms = PrayerAlarmPlanner.plan(now, karachiZone, config, listOf(mosque), rules, sEnabled)
        assertTrue(alarms.isNotEmpty())
        assertTrue("Must include Fajr START alarm", alarms.any { it.prayer == Prayer.FAJR && it.kind == EventKind.START })
        assertTrue("Must include Asr JAMAAT alarm", alarms.any { it.prayer == Prayer.ASR && it.kind == EventKind.JAMAAT })

        // Request codes must be unique
        val reqCodes = alarms.map { it.requestCode }
        assertEquals(reqCodes.size, reqCodes.distinct().size)
    }

    @Test
    fun testPrayerAlarmPlanner_fridayJumuahAndSettingsRoundTrip() {
        val fridayMorning = LocalDateTime.of(2026, 10, 30, 8, 0) // Friday
        val config = PrayerConfig(24.8607, 67.0011, CalcMethod.KARACHI, AsrMadhab.HANAFI, PrayerAdjustments.NONE)
        val mosque = MosqueInfo(1L, "Masjid-e-Aqsa", isPrimary = true, archived = false)
        val rules = listOf(
            JamaatRule(1L, Prayer.DHUHR, JamaatMode.FIXED, toMinutes(13, 30), null, fridayMorning.toLocalDate().toEpochDay())
        )

        val reminderSettings = ReminderSettings(
            enabled = true,
            atStart = false,
            startLeadMin = 5,
            beforeJamaat = false,
            jamaatLeadMin = 15,
            prayers = emptySet(), // Even if standard daily prayers unselected, Friday Jumuah toggle still fires
            remindJumuah = true,
            jumuahLeadMin = 30
        )

        val alarms = PrayerAlarmPlanner.plan(fridayMorning, karachiZone, config, listOf(mosque), rules, reminderSettings)
        val fridayJumuahAlarms = alarms.filter {
            it.triggerAt.toLocalDate() == fridayMorning.toLocalDate() && it.displayPrayer == Prayer.JUMUAH
        }
        assertTrue("Friday Jumuah reminder should be scheduled", fridayJumuahAlarms.isNotEmpty())
        assertTrue("Jumuah alarm must honor 30m lead", fridayJumuahAlarms.all { it.leadMinutes == 30 })

        // Verify PrayerSettings persistence map preserves Jumuah fields
        val settings = com.example.core.prayer.PrayerSettings(
            cityKey = "karachi",
            cityName = "Karachi",
            latitude = 24.8607,
            longitude = 67.0011,
            remindJumuah = true,
            jumuahLeadMinutes = 45,
            startLeadMinutes = 10
        )
        val restored = com.example.core.prayer.PrayerSettings.fromMap(settings.toMap())
        assertTrue(restored.remindJumuah)
        assertEquals(45, restored.jumuahLeadMinutes)
        assertEquals(10, restored.startLeadMinutes)
    }

    @Test
    fun testFastingWindowCalculator_phasesAndShareText() {
        val date = LocalDate.of(2026, 10, 27)
        val config = PrayerConfig(24.8607, 67.0011, CalcMethod.KARACHI, AsrMadhab.HANAFI, PrayerAdjustments.NONE)
        val snapshot = PrayerEngine.build(
            now = LocalDateTime.of(date, LocalTime.of(12, 0)),
            zone = karachiZone,
            config = config,
            mosques = emptyList(),
            rules = emptyList()
        )
        val fajrMin = snapshot.rows.first { it.prayer == Prayer.FAJR }.startMinute!!
        val maghribMin = snapshot.rows.first { it.prayer == Prayer.MAGHRIB }.startMinute!!

        val beforeSehri = FastingWindowCalculator.calculate(snapshot.rows, LocalTime.of(4, 30))
        assertNotNull(beforeSehri)
        assertEquals(FastingPhase.BEFORE_SEHRI, beforeSehri!!.phase)
        assertEquals(fajrMin - toMinutes(4, 30), beforeSehri.remainingMinutes)

        val duringFast = FastingWindowCalculator.calculate(snapshot.rows, LocalTime.of(14, 0))
        assertNotNull(duringFast)
        assertEquals(FastingPhase.FASTING_ACTIVE, duringFast!!.phase)
        assertEquals(maghribMin - toMinutes(14, 0), duringFast.remainingMinutes)
        assertTrue(duringFast.progressFraction > 0.5f && duringFast.progressFraction < 1f)

        val afterIftar = FastingWindowCalculator.calculate(snapshot.rows, LocalTime.of(20, 0))
        assertNotNull(afterIftar)
        assertEquals(FastingPhase.AFTER_IFTAR, afterIftar!!.phase)
        assertEquals(0, afterIftar.remainingMinutes)
        assertEquals("1h 15m", FastingWindowCalculator.formatDuration(75))

        val shared = FastingWindowCalculator.formatTimetableShareText(
            cityName = "Karachi",
            gregorianDate = "27 Oct 2026",
            hijriDate = "15 Jumada al-Awwal",
            rows = snapshot.rows,
            prayerLabelProvider = { it.name },
            timeFormatter = { m -> "${m / 60}:${m % 60}" }
        )
        assertTrue(shared.contains("Prayer Timetable · Karachi"))
        assertTrue(shared.contains("Sehri Ends:"))
        assertTrue(shared.contains("Iftar:"))
    }

    @Test
    fun testSalahTrackerEngine_toggleDisplayLabelAndStreaks() {
        val friday = LocalDate.of(2026, 10, 30)
        val thursday = friday.minusDays(1)
        assertEquals("Jumuah", SalahTrackerEngine.displayLabel(Prayer.DHUHR, friday))
        assertEquals("Dhuhr", SalahTrackerEngine.displayLabel(Prayer.DHUHR, thursday))

        var log = SalahTrackerEngine.toggle(null, Prayer.FAJR)
        log = SalahTrackerEngine.toggle(log, Prayer.ASR)
        assertEquals(setOf(Prayer.FAJR, Prayer.ASR), SalahTrackerEngine.parseCompleted(log))
        log = SalahTrackerEngine.toggle(log, Prayer.FAJR)
        assertEquals(setOf(Prayer.ASR), SalahTrackerEngine.parseCompleted(log))

        val allFive = SalahTrackerEngine.encodeCompleted(SalahTrackerEngine.DAILY_PRAYERS.toSet())
        // Two completed previous days + partial today => streak stays 2 while today is in progress
        val logsInProgress = mapOf(
            SalahTrackerEngine.keyForDate(friday.minusDays(2)) to allFive,
            SalahTrackerEngine.keyForDate(friday.minusDays(1)) to allFive,
            SalahTrackerEngine.keyForDate(friday) to log
        )
        val summaryInProgress = SalahTrackerEngine.buildSummary(logsInProgress, friday)
        assertEquals(1, summaryInProgress.todayCount)
        assertEquals(2, summaryInProgress.currentStreakDays)
        assertEquals(7, summaryInProgress.last7Days.size)
        assertTrue(summaryInProgress.last7Days.last().isToday)
        assertFalse(summaryInProgress.last7Days.last().isComplete)

        // Completing today increments streak to 3
        val logsCompletedToday = logsInProgress + (SalahTrackerEngine.keyForDate(friday) to allFive)
        val summaryCompleted = SalahTrackerEngine.buildSummary(logsCompletedToday, friday)
        assertEquals(5, summaryCompleted.todayCount)
        assertEquals(3, summaryCompleted.currentStreakDays)
        assertTrue(summaryCompleted.last7Days.last().isComplete)
    }
}
