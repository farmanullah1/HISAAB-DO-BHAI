package com.example.ui.security

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import android.util.Base64
import android.view.WindowManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.WorkManager
import com.example.core.finance.android.FinanceReminderScheduler
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class BiometricStatus(val description: String) {
    AVAILABLE("Biometric hardware ready & enrolled"),
    NONE_ENROLLED("Hardware available but no biometric enrolled"),
    NO_HARDWARE("No biometric sensor detected"),
    HW_UNAVAILABLE("Sensor temporarily unavailable"),
    SECURITY_UPDATE_REQUIRED("Biometric security update required"),
    UNAVAILABLE("Biometrics unsupported on this device")
}

sealed class PinVerificationResult {
    data object Success : PinVerificationResult()
    data class Invalid(val failedAttempts: Int, val remainingBeforeLockout: Int) : PinVerificationResult()
    data class LockedOut(val remainingMs: Long, val failedAttempts: Int) : PinVerificationResult()
    data object NotConfigured : PinVerificationResult()
}

enum class VaultLockTimeoutPreset(val label: String, val timeoutMs: Long) {
    IMMEDIATE("Immediate", 0L),
    SECONDS_15("15s", 15_000L),
    MINUTE_1("1m", 60_000L),
    MINUTES_5("5m", 300_000L);

    companion object {
        fun fromNameOrDefault(raw: String?): VaultLockTimeoutPreset =
            entries.firstOrNull { it.name == raw } ?: SECONDS_15
    }
}

/**
 * Salted PBKDF2-HMAC-SHA256 verifier for 4-6 digit numeric Vault PINs.
 *
 * Design rationale:
 * - Short numeric PINs cannot rely on raw unsalted hashes or Keystore keys that break when a user
 *   changes OS lock settings. Per-install random 16-byte salt + 600,000 PBKDF2-HMAC-SHA256 rounds
 *   prevents trivial recovery from SharedPreferences while persistent exponential lockout blocks
 *   online/manual guessing.
 */
internal object VaultPinCodec {
    private const val PREFIX = "v2"
    const val DEFAULT_ITERATIONS = 600_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..6 && pin.all { it.isDigit() }

    fun hashPin(pin: String, iterations: Int = DEFAULT_ITERATIONS): String {
        require(isValidPinFormat(pin)) { "Vault PIN must be 4 to 6 numeric digits" }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = derive(pin.toCharArray(), salt, iterations)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$PREFIX$$iterations$$saltB64$$hashB64"
    }

    fun extractIterations(encoded: String): Int? {
        val parts = encoded.split('$')
        if (parts.size != 4 || parts[0] != PREFIX) return null
        return parts[1].toIntOrNull()?.takeIf { it in 10_000..2_000_000 }
    }

    fun verify(pin: String, encoded: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        val parts = encoded.split('$')
        if (parts.size != 4 || parts[0] != PREFIX) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations !in 10_000..2_000_000) return false
        val salt = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }.getOrNull() ?: return false
        if (salt.isEmpty() || expected.isEmpty()) return false
        val actual = derive(pin.toCharArray(), salt, iterations)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun derive(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

class SecurityManager internal constructor(
    private val context: Context,
    private val wallClockMs: () -> Long = { System.currentTimeMillis() },
    private val elapsedClockMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val pinIterations: Int = VaultPinCodec.DEFAULT_ITERATIONS
) : Application.ActivityLifecycleCallbacks {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(SECURITY_PREFS_NAME, Context.MODE_PRIVATE)

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _isLockConfigured = MutableStateFlow(false)
    val isLockConfigured: StateFlow<Boolean> = _isLockConfigured.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(true)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isFlagSecureEnabled = MutableStateFlow(false)
    val isFlagSecureEnabled: StateFlow<Boolean> = _isFlagSecureEnabled.asStateFlow()

    private val _pinLength = MutableStateFlow(4)
    val pinLength: StateFlow<Int> = _pinLength.asStateFlow()

    private val _failedAttempts = MutableStateFlow(0)
    val failedAttempts: StateFlow<Int> = _failedAttempts.asStateFlow()

    private val _lockoutUntilEpochMs = MutableStateFlow(0L)
    val lockoutUntilEpochMs: StateFlow<Long> = _lockoutUntilEpochMs.asStateFlow()

    private val _mustResetPinAfterRecovery = MutableStateFlow(false)
    val mustResetPinAfterRecovery: StateFlow<Boolean> = _mustResetPinAfterRecovery.asStateFlow()

    private val _vaultResetEpoch = MutableStateFlow(0)
    val vaultResetEpoch: StateFlow<Int> = _vaultResetEpoch.asStateFlow()

    private val _lockTimeoutPreset = MutableStateFlow(VaultLockTimeoutPreset.SECONDS_15)
    val lockTimeoutPreset: StateFlow<VaultLockTimeoutPreset> = _lockTimeoutPreset.asStateFlow()

    private var backgroundElapsedMs: Long = 0L
    private var startedActivityCount: Int = 0
    private var activeCancellationSignal: CancellationSignal? = null
    private val pinLock = Any()

    init {
        migrateLegacyPlaintextPinIfPresent()
        syncFromPrefs(lockOnInitIfEnabled = true)
        (context.applicationContext as? Application)?.registerActivityLifecycleCallbacks(this)
    }

    fun setLockTimeoutPreset(preset: VaultLockTimeoutPreset) {
        prefs.edit { putString(KEY_LOCK_TIMEOUT_PRESET, preset.name) }
        _lockTimeoutPreset.value = preset
    }

    private fun syncFromPrefs(lockOnInitIfEnabled: Boolean) {
        val configured = prefs.getBoolean(KEY_LOCK_ENABLED, false)
        _isLockConfigured.value = configured
        _isBiometricEnabled.value = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)
        _isFlagSecureEnabled.value = prefs.getBoolean(KEY_FLAG_SECURE_ENABLED, false)
        _pinLength.value = prefs.getInt(KEY_PIN_LENGTH, 4).coerceIn(4, 6)
        _failedAttempts.value = prefs.getInt(KEY_FAILED_ATTEMPTS, 0).coerceAtLeast(0)
        _lockoutUntilEpochMs.value = sanitizeLockoutTimestamp(prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L))
        _lockTimeoutPreset.value = VaultLockTimeoutPreset.fromNameOrDefault(prefs.getString(KEY_LOCK_TIMEOUT_PRESET, null))
        if (lockOnInitIfEnabled && configured) {
            _isLocked.value = true
        }
    }

    /**
     * Migrates any legacy plaintext `vault_pin` entry to salted PBKDF2-HMAC-SHA256 and deletes the
     * raw preference immediately so plaintext PINs never remain persisted on disk.
     */
    private fun migrateLegacyPlaintextPinIfPresent() {
        synchronized(pinLock) {
            val legacyPin = prefs.getString(KEY_LEGACY_PLAINTEXT_PIN, null) ?: return
            prefs.edit {
                remove(KEY_LEGACY_PLAINTEXT_PIN)
                if (VaultPinCodec.isValidPinFormat(legacyPin) && prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()) {
                    putString(KEY_PIN_HASH, VaultPinCodec.hashPin(legacyPin, pinIterations))
                    putInt(KEY_PIN_LENGTH, legacyPin.length)
                    putInt(KEY_PIN_ITERATIONS, pinIterations)
                }
            }
        }
    }

    private fun sanitizeLockoutTimestamp(rawUntilMs: Long): Long {
        if (rawUntilMs <= 0L) return 0L
        val now = wallClockMs()
        if (now >= rawUntilMs) {
            prefs.edit { putLong(KEY_LOCKOUT_UNTIL_MS, 0L) }
            return 0L
        }
        val diff = rawUntilMs - now
        if (diff > MAX_LOCKOUT_MS) {
            // Protect against manual/system wall clock jumping backward
            val clamped = now + MAX_LOCKOUT_MS
            prefs.edit { putLong(KEY_LOCKOUT_UNTIL_MS, clamped) }
            return clamped
        }
        return rawUntilMs
    }

    override fun onActivityStarted(activity: Activity) {
        if (startedActivityCount == 0 && _isLockConfigured.value) {
            val elapsed = elapsedClockMs() - backgroundElapsedMs
            val timeoutMs = _lockTimeoutPreset.value.timeoutMs
            if (backgroundElapsedMs > 0L && elapsed >= timeoutMs) {
                _isLocked.value = true
            }
        }
        startedActivityCount++
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
        if (startedActivityCount == 0) {
            backgroundElapsedMs = elapsedClockMs()
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        applyFlagSecure(activity)
    }

    override fun onActivityResumed(activity: Activity) {
        applyFlagSecure(activity)
    }

    override fun onActivityPaused(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        cancelBiometricPrompt()
    }

    fun getBiometricStatus(): BiometricStatus {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java) ?: return BiometricStatus.UNAVAILABLE
            return when (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NO_HARDWARE
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus.HW_UNAVAILABLE
                BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricStatus.SECURITY_UPDATE_REQUIRED
                else -> BiometricStatus.UNAVAILABLE
            }
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            val bm = context.getSystemService(BiometricManager::class.java) ?: return BiometricStatus.UNAVAILABLE
            @Suppress("DEPRECATION")
            return when (bm.canAuthenticate()) {
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NO_HARDWARE
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus.HW_UNAVAILABLE
                else -> BiometricStatus.UNAVAILABLE
            }
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
            val hasFp = context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
            return if (hasFp) BiometricStatus.AVAILABLE else BiometricStatus.NO_HARDWARE
        }
        return BiometricStatus.UNAVAILABLE
    }

    fun canUseBiometricUnlock(): Boolean =
        _isBiometricEnabled.value && getBiometricStatus() == BiometricStatus.AVAILABLE

    fun isDeviceSecure(): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    fun hasVaultPin(): Boolean {
        migrateLegacyPlaintextPinIfPresent()
        return !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
    }

    fun getRemainingLockoutMs(): Long {
        val rawUntil = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        if (rawUntil <= 0L) {
            _lockoutUntilEpochMs.value = 0L
            return 0L
        }
        val until = sanitizeLockoutTimestamp(rawUntil)
        _lockoutUntilEpochMs.value = until
        if (until <= 0L) return 0L
        return (until - wallClockMs()).coerceAtLeast(0L)
    }

    fun verifyPin(pin: String): Boolean =
        attemptPinVerification(pin) is PinVerificationResult.Success

    suspend fun attemptPinVerificationAsync(pin: String): PinVerificationResult =
        withContext(Dispatchers.Default) { attemptPinVerification(pin) }

    fun attemptPinVerification(pin: String): PinVerificationResult = synchronized(pinLock) {
        migrateLegacyPlaintextPinIfPresent()
        val remainingLockout = getRemainingLockoutMs()
        if (remainingLockout > 0L) {
            return@synchronized PinVerificationResult.LockedOut(
                remainingMs = remainingLockout,
                failedAttempts = _failedAttempts.value
            )
        }

        val storedHash = prefs.getString(KEY_PIN_HASH, null)
        if (storedHash.isNullOrBlank()) {
            // Never accept any hardcoded default PIN such as "1234"
            return@synchronized PinVerificationResult.NotConfigured
        }

        if (VaultPinCodec.verify(pin, storedHash)) {
            val actualIter = VaultPinCodec.extractIterations(storedHash) ?: 0
            val recordedIter = prefs.getInt(KEY_PIN_ITERATIONS, 0)
            if (actualIter < pinIterations) {
                val upgradedHash = VaultPinCodec.hashPin(pin, pinIterations)
                prefs.edit {
                    putString(KEY_PIN_HASH, upgradedHash)
                    putInt(KEY_PIN_ITERATIONS, pinIterations)
                }
            } else if (recordedIter != actualIter) {
                prefs.edit { putInt(KEY_PIN_ITERATIONS, actualIter) }
            }
            clearFailedAttemptState()
            PinVerificationResult.Success
        } else {
            val nextFailures = _failedAttempts.value + 1
            val cooldownMs = lockoutDurationForFailures(nextFailures)
            val untilMs = if (cooldownMs > 0L) wallClockMs() + cooldownMs else 0L
            prefs.edit {
                putInt(KEY_FAILED_ATTEMPTS, nextFailures)
                putLong(KEY_LOCKOUT_UNTIL_MS, untilMs)
            }
            _failedAttempts.value = nextFailures
            _lockoutUntilEpochMs.value = untilMs
            if (cooldownMs > 0L) {
                PinVerificationResult.LockedOut(
                    remainingMs = cooldownMs,
                    failedAttempts = nextFailures
                )
            } else {
                PinVerificationResult.Invalid(
                    failedAttempts = nextFailures,
                    remainingBeforeLockout = (FIRST_LOCKOUT_ATTEMPTS - nextFailures).coerceAtLeast(1)
                )
            }
        }
    }

    private fun clearFailedAttemptState() {
        prefs.edit {
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        }
        _failedAttempts.value = 0
        _lockoutUntilEpochMs.value = 0L
    }

    suspend fun setVaultPinAsync(newPin: String) = withContext(Dispatchers.Default) {
        setVaultPin(newPin)
    }

    fun setVaultPin(newPin: String) = synchronized(pinLock) {
        require(VaultPinCodec.isValidPinFormat(newPin)) { "Vault PIN must be 4 to 6 numeric digits" }
        val hash = VaultPinCodec.hashPin(newPin, pinIterations)
        prefs.edit {
            remove(KEY_LEGACY_PLAINTEXT_PIN)
            putString(KEY_PIN_HASH, hash)
            putInt(KEY_PIN_LENGTH, newPin.length)
            putInt(KEY_PIN_ITERATIONS, pinIterations)
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        }
        _pinLength.value = newPin.length
        _failedAttempts.value = 0
        _lockoutUntilEpochMs.value = 0L
        _mustResetPinAfterRecovery.value = false
    }

    fun clearRecoveryPinResetPrompt() {
        _mustResetPinAfterRecovery.value = false
    }

    fun setLockConfigured(enabled: Boolean): Boolean {
        if (enabled && !hasVaultPin()) {
            return false
        }
        prefs.edit { putBoolean(KEY_LOCK_ENABLED, enabled) }
        _isLockConfigured.value = enabled
        if (!enabled) {
            _isLocked.value = false
            _mustResetPinAfterRecovery.value = false
        }
        return true
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_BIOMETRIC_ENABLED, enabled) }
        _isBiometricEnabled.value = enabled
    }

    fun setFlagSecureEnabled(activity: Activity?, enabled: Boolean) {
        prefs.edit { putBoolean(KEY_FLAG_SECURE_ENABLED, enabled) }
        _isFlagSecureEnabled.value = enabled
        activity?.let { applyFlagSecure(it, enabled) }
    }

    fun applyFlagSecure(activity: Activity, enabled: Boolean = _isFlagSecureEnabled.value) {
        if (enabled) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun unlock() {
        cancelBiometricPrompt()
        backgroundElapsedMs = 0L
        _isLocked.value = false
    }

    fun lockNow() {
        if (_isLockConfigured.value) {
            _isLocked.value = true
        }
    }

    fun cancelBiometricPrompt() {
        activeCancellationSignal?.let {
            if (!it.isCanceled) {
                it.cancel()
            }
        }
        activeCancellationSignal = null
    }

    fun promptBiometric(
        activity: Activity,
        isRecovery: Boolean = false,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            return
        }
        val status = getBiometricStatus()
        if (status != BiometricStatus.AVAILABLE) {
            onError(status.description)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            cancelBiometricPrompt()

            val executor = ContextCompat.getMainExecutor(activity)
            val signal = CancellationSignal()
            activeCancellationSignal = signal

            runCatching {
                val builder = BiometricPrompt.Builder(activity)
                    .setTitle("Hisaab Do Bhai Vault")
                    .setSubtitle(
                        if (isRecovery) "Verify identity to reset your Vault PIN"
                        else "Authenticate with biometrics to unlock"
                    )
                    .setDescription("Verify your identity to unlock your local ledger")
                    .setNegativeButton("Use Vault PIN", executor) { _, _ ->
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            onError("Enter your Vault PIN below")
                        }
                    }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                }

                val prompt = builder.build()

                prompt.authenticate(signal, executor, object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        super.onAuthenticationSucceeded(result)
                        activeCancellationSignal = null
                        clearFailedAttemptState()
                        if (isRecovery) {
                            _mustResetPinAfterRecovery.value = true
                        }
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            unlock()
                            onSuccess()
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        super.onAuthenticationError(errorCode, errString)
                        activeCancellationSignal = null
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            val friendly = when (errorCode) {
                                BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
                                BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> null
                                BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT ->
                                    "Too many biometric attempts. Try again later or use your Vault PIN."
                                BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT_PERMANENT ->
                                    "Biometrics locked by system. Unlock device security or use your Vault PIN."
                                BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ->
                                    "No biometrics enrolled on this device."
                                BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE,
                                BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT ->
                                    "Biometric sensor unavailable."
                                else -> errString?.toString() ?: "Biometric authentication unavailable"
                            }
                            if (friendly != null) {
                                onError(friendly)
                            }
                        }
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            onError("Biometric not recognized. Try again or enter your Vault PIN.")
                        }
                    }
                })
            }.onFailure {
                activeCancellationSignal = null
                onError("Biometric prompt unavailable. Enter your Vault PIN.")
            }
        } else {
            onError("Biometrics not supported on this Android version")
        }
    }

    /**
     * Explicit destructive recovery for forgotten PIN on a 100% offline device:
     * clears all database tables, local receipt/export/statement files, background finance reminders,
     * and app/security preferences, then resets the app lock cleanly.
     */
    @android.annotation.SuppressLint("ApplySharedPref")
    suspend fun eraseVaultAndReset(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            cancelBiometricPrompt()
            runCatching { FinanceReminderScheduler.cancel(context) }
            runCatching { WorkManager.getInstance(context).cancelAllWork() }
            runCatching { NotificationManagerCompat.from(context).cancelAll() }

            val db = HisaabDatabase.getInstance(context)
            db.clearAllTables()

            listOf(
                File(context.filesDir, "receipts"),
                File(context.filesDir, "exports"),
                File(context.cacheDir, "statements")
            ).forEach { dir ->
                if (dir.exists()) {
                    dir.deleteRecursively()
                }
            }

            // Intentional synchronous commit() on IO dispatcher to guarantee wipe persistence before reset completes.
            context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE).edit(commit = true) { clear() }
            context.getSharedPreferences("prayer_alarm_codes", Context.MODE_PRIVATE).edit(commit = true) { clear() }
            prefs.edit(commit = true) { clear() }

            backgroundElapsedMs = 0L
            _isLocked.value = false
            _isLockConfigured.value = false
            _isBiometricEnabled.value = true
            _isFlagSecureEnabled.value = false
            _pinLength.value = 4
            _failedAttempts.value = 0
            _lockoutUntilEpochMs.value = 0L
            _mustResetPinAfterRecovery.value = false
            _lockTimeoutPreset.value = VaultLockTimeoutPreset.SECONDS_15
            _vaultResetEpoch.value = _vaultResetEpoch.value + 1
        }
    }

    companion object {
        const val SECURITY_PREFS_NAME = "hisaab_security_prefs"
        private const val KEY_LEGACY_PLAINTEXT_PIN = "vault_pin"
        private const val KEY_PIN_HASH = "vault_pin_hash"
        private const val KEY_PIN_LENGTH = "vault_pin_length"
        private const val KEY_PIN_ITERATIONS = "vault_pin_iterations"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_FLAG_SECURE_ENABLED = "flag_secure_enabled"
        private const val KEY_FAILED_ATTEMPTS = "failed_pin_attempts"
        private const val KEY_LOCKOUT_UNTIL_MS = "lockout_until_epoch_ms"
        private const val KEY_LOCK_TIMEOUT_PRESET = "vault_lock_timeout_preset"

        private const val FIRST_LOCKOUT_ATTEMPTS = 5
        private const val MAX_LOCKOUT_MS = 10 * 60_000L

        internal fun lockoutDurationForFailures(failures: Int): Long = when {
            failures >= 10 -> 10 * 60_000L
            failures >= 8 -> 2 * 60_000L
            failures >= FIRST_LOCKOUT_ATTEMPTS -> 30_000L
            else -> 0L
        }

        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: SecurityManager? = null

        fun getInstance(context: Context): SecurityManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SecurityManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        internal fun resetForTesting() {
            synchronized(this) {
                INSTANCE?.cancelBiometricPrompt()
                INSTANCE = null
            }
        }
    }
}
