package com.example

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.ui.security.PinVerificationResult
import com.example.ui.security.SecurityManager
import com.example.ui.security.VaultPinCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityManagerTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        SecurityManager.resetForTesting()
        HisaabDatabase.resetForTesting()
        clearAllPrefsAndFiles()
    }

    @After
    fun teardown() {
        SecurityManager.resetForTesting()
        HisaabDatabase.resetForTesting()
        clearAllPrefsAndFiles()
    }

    private fun clearAllPrefsAndFiles() {
        context.getSharedPreferences(SecurityManager.SECURITY_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("prayer_alarm_codes", Context.MODE_PRIVATE).edit().clear().commit()
        listOf(
            File(context.filesDir, "receipts"),
            File(context.filesDir, "exports"),
            File(context.cacheDir, "statements")
        ).forEach { it.deleteRecursively() }
    }

    @Test
    fun pinHashing_usesUniqueSaltAndRejectsRawComparison() {
        val hashA = VaultPinCodec.hashPin("4829", iterations = 10_000)
        val hashB = VaultPinCodec.hashPin("4829", iterations = 10_000)

        assertTrue(hashA.startsWith("v2$"))
        assertNotEquals("Salted hashes must differ across runs", hashA, hashB)
        assertFalse(hashA.contains("4829"))
        assertTrue(VaultPinCodec.verify("4829", hashA))
        assertTrue(VaultPinCodec.verify("4829", hashB))
        assertFalse(VaultPinCodec.verify("1234", hashA))
    }

    @Test
    fun noConfiguredPin_rejects1234AndRefusesLockActivation() {
        val sm = SecurityManager(context, pinIterations = 10_000)

        assertFalse(sm.hasVaultPin())
        assertEquals(PinVerificationResult.NotConfigured, sm.attemptPinVerification("1234"))
        assertFalse("Enabling lock without a PIN must fail cleanly", sm.setLockConfigured(true))
        assertFalse(sm.isLockConfigured.value)
    }

    @Test
    fun legacyPlaintextPin_migratesSilentlyToSaltedHashAndDeletesPlaintext() {
        val prefs = context.getSharedPreferences(SecurityManager.SECURITY_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("vault_pin", "59210")
            .putBoolean("lock_enabled", true)
            .commit()

        val sm = SecurityManager(context, pinIterations = 10_000)

        assertTrue(sm.hasVaultPin())
        assertEquals(5, sm.pinLength.value)
        assertNull("Legacy plaintext vault_pin must be removed", prefs.getString("vault_pin", null))
        assertTrue("Migrated hash must exist", !prefs.getString("vault_pin_hash", null).isNullOrBlank())
        assertEquals(PinVerificationResult.Success, sm.attemptPinVerification("59210"))
        assertFalse(sm.verifyPin("1234"))
    }

    @Test
    fun failedAttempts_triggerPersistentExponentialLockoutAndSurviveRestart() {
        var nowWallMs = 1_700_000_000_000L
        var nowElapsedMs = 50_000L
        val sm = SecurityManager(
            context = context,
            wallClockMs = { nowWallMs },
            elapsedClockMs = { nowElapsedMs },
            pinIterations = 10_000
        )
        sm.setVaultPin("654321")
        assertTrue(sm.setLockConfigured(true))
        assertEquals(6, sm.pinLength.value)

        // First 4 invalid attempts do not lock out yet
        for (attempt in 1..4) {
            val res = sm.attemptPinVerification("000000")
            assertTrue(res is PinVerificationResult.Invalid)
            assertEquals(attempt, (res as PinVerificationResult.Invalid).failedAttempts)
        }

        // 5th failure triggers 30s lockout
        val fifth = sm.attemptPinVerification("000000")
        assertTrue(fifth is PinVerificationResult.LockedOut)
        assertEquals(30_000L, (fifth as PinVerificationResult.LockedOut).remainingMs)

        // Persists across SecurityManager recreation and rejects even the right PIN during cooldown
        val restarted = SecurityManager(
            context = context,
            wallClockMs = { nowWallMs },
            elapsedClockMs = { nowElapsedMs },
            pinIterations = 10_000
        )
        assertTrue(restarted.attemptPinVerification("654321") is PinVerificationResult.LockedOut)

        // Advance past 30s cooldown -> attempts #6 and #7 each enforce 30s cooldown, #8 escalates to 2m lockout
        nowWallMs += 31_000L
        val sixth = restarted.attemptPinVerification("000000") // #6
        assertTrue(sixth is PinVerificationResult.LockedOut)
        assertEquals(30_000L, (sixth as PinVerificationResult.LockedOut).remainingMs)

        nowWallMs += 31_000L
        val seventh = restarted.attemptPinVerification("000000") // #7
        assertTrue(seventh is PinVerificationResult.LockedOut)
        assertEquals(30_000L, (seventh as PinVerificationResult.LockedOut).remainingMs)

        nowWallMs += 31_000L
        val eighth = restarted.attemptPinVerification("000000") // #8
        assertTrue(eighth is PinVerificationResult.LockedOut)
        assertEquals(120_000L, (eighth as PinVerificationResult.LockedOut).remainingMs)

        // Backward wall-clock jump clamps lockout window rather than hanging for years
        nowWallMs -= 50_000_000L
        val clampedRemaining = restarted.getRemainingLockoutMs()
        assertTrue("Lockout must be clamped to <= 10 minutes", clampedRemaining <= 10 * 60_000L)

        // Advance past 10m ceiling -> valid PIN succeeds and clears failed attempt state
        nowWallMs += 11 * 60_000L
        assertEquals(PinVerificationResult.Success, restarted.attemptPinVerification("654321"))
        assertEquals(0, restarted.failedAttempts.value)
        assertEquals(0L, restarted.lockoutUntilEpochMs.value)
    }

    @Test
    fun backgroundGracePeriod_usesElapsedRealtimeToRelockAfter15Seconds() {
        var nowElapsedMs = 100_000L
        val sm = SecurityManager(
            context = context,
            wallClockMs = { 5_000_000L },
            elapsedClockMs = { nowElapsedMs },
            pinIterations = 10_000
        )
        sm.setVaultPin("2468")
        sm.setLockConfigured(true)
        sm.unlock()

        val activity: Activity = Robolectric.buildActivity(Activity::class.java).create().get()
        sm.onActivityStarted(activity)
        assertFalse(sm.isLocked.value)

        // Background for 10s -> stays unlocked
        sm.onActivityStopped(activity)
        nowElapsedMs += 10_000L
        sm.onActivityStarted(activity)
        assertFalse(sm.isLocked.value)

        // Background for 16s -> locks again
        sm.onActivityStopped(activity)
        nowElapsedMs += 16_000L
        sm.onActivityStarted(activity)
        assertTrue(sm.isLocked.value)
    }

    @Test
    fun eraseVaultAndReset_wipesDatabasePrefsAndFilesAtomically() = runBlocking(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        db.dao().insertAccount(
            AccountEntity(
                name = "Secret Savings",
                type = AccountType.SAVINGS,
                openingBalancePaisa = 999_000L,
                colorHex = "#1B7A57"
            )
        )
        assertEquals(1, db.dao().getAccountsCount())

        val receiptFile = File(File(context.filesDir, "receipts").apply { mkdirs() }, "receipt_1.jpg")
        receiptFile.writeBytes(byteArrayOf(1, 2, 3, 4))
        val exportFile = File(File(context.filesDir, "exports").apply { mkdirs() }, "backup.hisaab")
        exportFile.writeBytes(byteArrayOf(5, 6, 7))

        val appPrefs = context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)
        appPrefs.edit().putBoolean("onboarding_completed", true).putBoolean("privacy_mode", true).commit()

        val sm = SecurityManager(context, pinIterations = 10_000)
        sm.setVaultPin("7391")
        sm.setLockConfigured(true)
        sm.lockNow()
        assertTrue(sm.isLocked.value)

        val result = sm.eraseVaultAndReset()
        assertTrue(result.isSuccess)

        assertEquals(0, db.dao().getAccountsCount())
        assertFalse(receiptFile.exists())
        assertFalse(exportFile.exists())
        assertFalse(appPrefs.getBoolean("onboarding_completed", false))
        assertFalse(sm.isLocked.value)
        assertFalse(sm.isLockConfigured.value)
        assertFalse(sm.hasVaultPin())
        assertEquals(1, sm.vaultResetEpoch.value)
    }

    @Test
    fun transparentPinUpgrade_rehashesLegacyIterationsAndRecordsIterationCount() {
        assertEquals(600_000, VaultPinCodec.DEFAULT_ITERATIONS)
        val defaultHash = VaultPinCodec.hashPin("3579")
        assertEquals(600_000, VaultPinCodec.extractIterations(defaultHash))

        // Simulate an existing install with an older lower-iteration hash (e.g. 10,000 < target 25,000)
        val legacyHash = VaultPinCodec.hashPin("3579", iterations = 10_000)
        val prefs = context.getSharedPreferences(SecurityManager.SECURITY_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("vault_pin_hash", legacyHash)
            .putInt("vault_pin_length", 4)
            .putBoolean("lock_enabled", true)
            .commit()

        val upgradedManager = SecurityManager(context, pinIterations = 25_000)
        assertEquals(PinVerificationResult.Success, upgradedManager.attemptPinVerification("3579"))

        val rehashed = prefs.getString("vault_pin_hash", null)!!
        assertNotEquals("Hash should be rotated with fresh salt & target iterations", legacyHash, rehashed)
        assertEquals(25_000, VaultPinCodec.extractIterations(rehashed))
        assertEquals(25_000, prefs.getInt("vault_pin_iterations", 0))
        assertEquals(PinVerificationResult.Success, upgradedManager.attemptPinVerification("3579"))
    }
}

