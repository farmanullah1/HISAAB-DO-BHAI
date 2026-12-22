package com.example.core

import com.example.core.backup.BackupHealthHelper
import com.example.core.backup.PassphraseStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class BackupHealthHelperTest {

    @Test
    fun evaluateReminder_promptsWhenNeverBackedUpOrStale() {
        val now = TimeUnit.DAYS.toMillis(100)
        val never = BackupHealthHelper.evaluateReminder(lastBackupEpochMs = null, snoozeUntilEpochMs = null, nowEpochMs = now)
        assertTrue(never.shouldRemind)
        assertNull(never.daysSinceLastBackup)

        val recent = BackupHealthHelper.evaluateReminder(
            lastBackupEpochMs = now - TimeUnit.DAYS.toMillis(5),
            snoozeUntilEpochMs = null,
            nowEpochMs = now
        )
        assertFalse(recent.shouldRemind)
        assertEquals(5L, recent.daysSinceLastBackup)

        val stale = BackupHealthHelper.evaluateReminder(
            lastBackupEpochMs = now - TimeUnit.DAYS.toMillis(31),
            snoozeUntilEpochMs = null,
            nowEpochMs = now
        )
        assertTrue(stale.shouldRemind)
        assertEquals(31L, stale.daysSinceLastBackup)
    }

    @Test
    fun evaluateReminder_respectsActiveSnooze() {
        val now = TimeUnit.DAYS.toMillis(100)
        val snoozed = BackupHealthHelper.evaluateReminder(
            lastBackupEpochMs = null,
            snoozeUntilEpochMs = now + TimeUnit.DAYS.toMillis(7),
            nowEpochMs = now
        )
        assertFalse(snoozed.shouldRemind)
    }

    @Test
    fun evaluatePassphrase_scoresAcrossStrengthTiers() {
        assertEquals(PassphraseStrength.EMPTY, BackupHealthHelper.evaluatePassphrase("").strength)
        assertEquals(PassphraseStrength.WEAK, BackupHealthHelper.evaluatePassphrase("12345").strength)
        assertEquals(PassphraseStrength.WEAK, BackupHealthHelper.evaluatePassphrase("password").strength)
        assertEquals(PassphraseStrength.WEAK, BackupHealthHelper.evaluatePassphrase("aaaaaaaaaaaa").strength)
        assertEquals(PassphraseStrength.WEAK, BackupHealthHelper.evaluatePassphrase("abcdefgh").strength)
        assertEquals(PassphraseStrength.FAIR, BackupHealthHelper.evaluatePassphrase("Abcdefgh").strength)
        assertEquals(PassphraseStrength.STRONG, BackupHealthHelper.evaluatePassphrase("chai_time_99").strength)
        assertEquals(PassphraseStrength.VERY_STRONG, BackupHealthHelper.evaluatePassphrase("Karachi!Chai#2026").strength)
    }
}
