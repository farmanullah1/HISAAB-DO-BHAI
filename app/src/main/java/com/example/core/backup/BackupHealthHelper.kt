package com.example.core.backup

import java.util.concurrent.TimeUnit

enum class PassphraseStrength(val label: String, val score: Int) {
    EMPTY("Enter passphrase", 0),
    WEAK("Weak", 1),
    FAIR("Fair", 2),
    STRONG("Strong", 3),
    VERY_STRONG("Very strong", 4)
}

data class PassphraseEvaluation(
    val strength: PassphraseStrength,
    val hint: String,
    val fraction: Float
)

data class BackupReminderState(
    val shouldRemind: Boolean,
    val daysSinceLastBackup: Long?,
    val title: String,
    val subtitle: String
)

object BackupHealthHelper {

    val DEFAULT_REMINDER_INTERVAL_MS: Long = TimeUnit.DAYS.toMillis(30)
    val SNOOZE_DURATION_MS: Long = TimeUnit.DAYS.toMillis(30)

    fun evaluateReminder(
        lastBackupEpochMs: Long?,
        snoozeUntilEpochMs: Long?,
        nowEpochMs: Long = System.currentTimeMillis(),
        intervalMs: Long = DEFAULT_REMINDER_INTERVAL_MS
    ): BackupReminderState {
        if (snoozeUntilEpochMs != null && snoozeUntilEpochMs > nowEpochMs) {
            return BackupReminderState(
                shouldRemind = false,
                daysSinceLastBackup = lastBackupEpochMs?.let { ((nowEpochMs - it).coerceAtLeast(0L)) / TimeUnit.DAYS.toMillis(1) },
                title = "",
                subtitle = ""
            )
        }
        if (lastBackupEpochMs == null || lastBackupEpochMs <= 0L) {
            return BackupReminderState(
                shouldRemind = true,
                daysSinceLastBackup = null,
                title = "Back up your vault offline",
                subtitle = "No encrypted .hisaab backup saved yet. Export a copy to protect your records."
            )
        }
        val elapsedMs = (nowEpochMs - lastBackupEpochMs).coerceAtLeast(0L)
        val days = elapsedMs / TimeUnit.DAYS.toMillis(1)
        return if (elapsedMs >= intervalMs) {
            BackupReminderState(
                shouldRemind = true,
                daysSinceLastBackup = days,
                title = "Time for a monthly backup",
                subtitle = "Last encrypted backup was $days days ago. Save a fresh offline copy."
            )
        } else {
            BackupReminderState(
                shouldRemind = false,
                daysSinceLastBackup = days,
                title = "",
                subtitle = ""
            )
        }
    }

    fun evaluatePassphrase(passphrase: String): PassphraseEvaluation {
        if (passphrase.isEmpty()) {
            return PassphraseEvaluation(
                strength = PassphraseStrength.EMPTY,
                hint = "Use 12+ characters with mixed words, numbers, or symbols.",
                fraction = 0f
            )
        }
        var points = 0
        if (passphrase.length >= 8) points++
        if (passphrase.length >= 12) points++
        if (passphrase.length >= 16) points++

        val hasLower = passphrase.any { it.isLowerCase() }
        val hasUpper = passphrase.any { it.isUpperCase() }
        val hasDigit = passphrase.any { it.isDigit() }
        val hasSymbol = passphrase.any { !it.isLetterOrDigit() }
        val classes = listOf(hasLower, hasUpper, hasDigit, hasSymbol).count { it }
        if (classes >= 2) points++
        if (classes >= 3) points++

        val distinctChars = passphrase.toSet().size
        val lowEntropy = distinctChars <= 3 || passphrase.lowercase() in setOf(
            "password", "12345678", "1234567890", "qwertyui", "hisaab123", "pakistan"
        )
        if (lowEntropy) points = points.coerceAtMost(1)

        return when {
            passphrase.length < 6 || points <= 1 -> PassphraseEvaluation(
                strength = PassphraseStrength.WEAK,
                hint = "Too short or predictable — add more length and variety.",
                fraction = 0.25f
            )
            points == 2 -> PassphraseEvaluation(
                strength = PassphraseStrength.FAIR,
                hint = "Good start — adding numbers, symbols, or another word helps.",
                fraction = 0.5f
            )
            points in 3..4 -> PassphraseEvaluation(
                strength = PassphraseStrength.STRONG,
                hint = "Strong passphrase — write it down safely offline.",
                fraction = 0.78f
            )
            else -> PassphraseEvaluation(
                strength = PassphraseStrength.VERY_STRONG,
                hint = "Excellent passphrase for AES-256-GCM protection.",
                fraction = 1f
            )
        }
    }
}
