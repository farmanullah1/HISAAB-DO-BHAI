package com.example

import com.example.data.repository.DueRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DueRepositoryDateTest {

    @Test
    fun epochMsToLocalEpochDay_usesLocalCalendarDayInPositiveOffsetTimezone() {
        val karachiZone = ZoneId.of("Asia/Karachi") // UTC+5
        // 00:30 AM on May 15 in Karachi is still May 14 19:30 UTC
        val localMidnightPlus30 = LocalDateTime.of(2026, 5, 15, 0, 30)
            .atZone(karachiZone)
            .toInstant()
            .toEpochMilli()

        val expectedEpochDay = LocalDate.of(2026, 5, 15).toEpochDay()
        val actualEpochDay = DueRepository.epochMsToLocalEpochDay(localMidnightPlus30, karachiZone)
        assertEquals(expectedEpochDay, actualEpochDay)
    }
}
