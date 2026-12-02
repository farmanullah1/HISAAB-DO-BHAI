# Security, Privacy & Offline Threat Model

This document details the security, privacy, authentication, and encrypted backup architecture of **Hisaab Do Bhai (حساب دو بھائی)** after Phase 1 hardening.

---

## 1. Local Threat Model & Honest Boundaries

Hisaab Do Bhai is a **100% offline-only** personal finance and prayer companion with zero internet permissions, zero cloud sync, zero analytics, and zero remote accounts.

- **Database at rest (`hisaab_database.db`):** Kept as standard Room SQLite (unencrypted SQLite) per product decision. Physical device security relies on Android OS File-Based Encryption (FBE), the device lockscreen, the in-app **Vault Lock** (`SecurityManager`), optional **`FLAG_SECURE`** recents/screenshot blocking, and explicit OS backup exclusions.
- **Sensitive Preferences (`hisaab_security_prefs`):** Stored in `Context.MODE_PRIVATE` `SharedPreferences`. Vault PINs are **never** stored in plaintext; only a salted PBKDF2-HMAC-SHA256 verifier is persisted.
- **Internal Deep Links (`hisaab://`):** Used exclusively by local App Shortcuts, Glance Home Screen Widgets, and local notifications. No external `ACTION_VIEW` deep-link `<intent-filter>` is exported in `AndroidManifest.xml`, and pending deep links / `ACTION_SEND` text shares are held in memory until `!isLocked && isOnboardingDone && !mustResetPinAfterRecovery`.

---

## 2. Vault PIN Hashing, Verification & Lockout Policy

Implemented in `app/src/main/java/com/example/ui/security/SecurityManager.kt`:

1. **PBKDF2-HMAC-SHA256 Verifier (`VaultPinCodec`):**
   - Format: `v2$<iterations>$<base64_salt>$<base64_hash>`
   - Per-install cryptographically random **16-byte salt** (`java.security.SecureRandom`).
   - **210,000 PBKDF2-HMAC-SHA256 iterations** producing a 256-bit derived digest (`PBEKeySpec.clearPassword()` called in `finally`).
   - Constant-time comparison via `MessageDigest.isEqual`.
   - Supports **4 to 6 numeric digits**.
2. **Legacy Migration & Zero Hardcoded Default PIN:**
   - The legacy `"1234"` default PIN fallback has been **completely removed**.
   - `setLockConfigured(true)` returns `false` and refuses to enable the lock unless a custom Vault PIN is configured.
   - Any legacy plaintext `vault_pin` preference from earlier installs is automatically hashed into `vault_pin_hash` and removed synchronously via `.remove("vault_pin").commit()` on first access.
   - Changing the Vault PIN in `SettingsScreen` requires verifying the current PIN first (`attemptPinVerification`), entering the new 4–6 digit PIN, and confirming it.
3. **Persistent Exponential Lockout (`attemptPinVerification`):**
   - Failed attempts (`failed_pin_attempts`) and cooldown expiry (`lockout_until_epoch_ms`) are persisted across app restarts.
   - Backoff schedule:
     - `5` failures → **30 seconds** cooldown
     - `8` failures → **2 minutes** cooldown
     - `10+` failures → **10 minutes** cooldown
   - `sanitizeLockoutTimestamp` protects against system wall-clock rollbacks by clamping any future diff to `<= 10 minutes`.
4. **Background Grace Timer:**
   - Uses monotonic `SystemClock.elapsedRealtime()` (immune to wall-clock adjustments) with a **15-second** grace window before re-locking on foreground return.

---

## 3. Biometric Policy & Offline Forgotten-PIN Recovery

1. **Biometric Policy (`SecurityManager.getBiometricStatus` & `promptBiometric`):**
   - **Android 11+ (API 30+):** Strictly enforces `BiometricManager.Authenticators.BIOMETRIC_STRONG`.
   - **Android 10 (API 29):** Queries `BiometricManager.canAuthenticate()`.
   - **Android 9 (API 28):** Checks `PackageManager.FEATURE_FINGERPRINT`.
   - **Android 8.x (API 26–27):** Gracefully falls back to Vault PIN only.
   - Maps `BIOMETRIC_ERROR_LOCKOUT`, `LOCKOUT_PERMANENT`, `NO_BIOMETRICS`, `HW_UNAVAILABLE`, and cancellation errors cleanly without crashes; cancels active `CancellationSignal` on Activity/Screen disposal.
2. **Offline "Forgot PIN?" Recovery (`BiometricLockScreen.kt` & `HisaabApp.kt`):**
   - **Path A (If Biometric Unlock Enabled & Enrolled):** Authenticate with device biometrics (`isRecovery = true`), which clears lockout state and displays a mandatory **Set New Vault PIN** dialog (`RecoverySetNewPinDialog`) before allowing normal navigation or deep-link execution.
   - **Path B (Destructive Vault Reset — Always Available Offline):** 2-step confirmation dialog displaying an explicit backup warning and requiring the user to type `RESET` before invoking `SecurityManager.eraseVaultAndReset()`.
   - `eraseVaultAndReset()` cancels `FinanceReminderScheduler`, `WorkManager` jobs, and active notifications; clears all 26 Room tables (`clearAllTables()`); recursively deletes `filesDir/receipts`, `filesDir/exports`, and `cacheDir/statements`; clears `hisaab_prefs`, `prayer_alarm_codes`, and `hisaab_security_prefs`; resets in-memory flows; and increments `vaultResetEpoch` so `HisaabViewModel` reloads preferences and returns cleanly to onboarding.

---

## 4. Screen Privacy, OS Backup Exclusions & Masked Surfaces

- **`FLAG_SECURE` Privacy Shield:** Managed in `SecurityManager.setFlagSecureEnabled` and enforced via `Application.ActivityLifecycleCallbacks` (`onActivityCreated`, `onActivityResumed`) plus `MainActivity.onCreate`, blocking screenshots and Recents thumbnails when enabled.
- **OS Auto-Backup & Device Transfer Exclusions:** `AndroidManifest.xml` keeps `android:allowBackup="false"`, and both `app/src/main/res/xml/data_extraction_rules.xml` and `app/src/main/res/xml/backup_rules.xml` explicitly exclude:
  - `hisaab_security_prefs.xml`
  - `hisaab_prefs.xml`
  - `prayer_alarm_codes.xml`
  - `hisaab_database.db`, `hisaab_database.db-wal`, `hisaab_database.db-shm`
  - `receipts` and `exports`
- **Privacy Mode, Widgets & Notifications:**
  - Home-screen Glance widgets (`WidgetData.kt`) hide monetary amounts by default unless `widget.showAmounts == "true"` is explicitly enabled in `WidgetsSettingsScreen`.
  - Financial due notifications (`FinanceReminderWorker.kt`) suppress specific debt titles/person names by default unless `finance.reminder.showDetails == "true"` is explicitly enabled.
  - Zero `android.util.Log` or `println` calls exist in `app/src/main` logging PINs, passphrases, notes, or backup JSON payloads.

---

## 5. Encrypted Backup & Atomic Restore Hardening

Implemented across `BackupCrypto.kt`, `BackupManager.kt`, `DatabaseBackupHelper.kt`, and `HisaabRepository.kt`:

1. **Archive Encryption (`BackupCrypto.kt`):**
   - Magic header `HSBK`, format version `1`, **310,000 PBKDF2-HMAC-SHA256** iterations, random 16-byte salt, random 12-byte GCM IV, **AES-256-GCM** with full header authenticated as AAD.
2. **Full 26-Table Export/Restore (`DatabaseBackupHelper.kt`):**
   - Both encrypted `.hisaab` backups and plain JSON export/restore serialize and restore **all 26 Room tables** (`accounts`, `categories`, `transactions`, `needs`, `reserved_amounts`, `debts`, `debt_events`, `karz_installment`, `kameti`, `kameti_contribution`, `kameti_payout`, `charity_record`, `zakat_calculation`, `category_budget`, `recurring_rules`, `recurring_occurrences`, `receipt_attachments`, `user_reminder`, `import_fingerprint`, `audit_log`, `txn_template`, `savings_goal`, `goal_entry`, `mosque`, `mosque_jamaat`, `app_setting`), including previously omitted columns (`receiptPath`, `recurringOccurrenceId`, `sourceType`, `sourceId`, `linkedAccountId`, interest/write-off fields, timestamps).
   - Preserves backward compatibility with legacy v1 `.hisaab` and v2.1 JSON exports lacking newer arrays.
3. **Integrity, Path Traversal & Rollback Guards (`BackupManager.kt`):**
   - Manifest records real `BuildConfig.VERSION_NAME`, `formatVersion`, `dbSchemaVersion` (`<= 6`), `tableCounts`, `receiptCount`, and SHA-256 checksum of `data.json`.
   - `sanitizeReceiptEntryName` enforces canonical file path checks rejecting `..`, `/`, `\`, leading `.`, and null bytes (**Zip-Slip protection**).
   - `BackupJsonValidator.validate` checks required tables, schema bounds, and row structures before altering any files or database rows.
   - `restoreEncryptedBackup` snapshots existing `filesDir/receipts/` to `cacheDir/receipt_rollback_<ts>/`, executes `db.withTransaction { db.restoreAllDataFromJson(dataJson) }`, and restores the original receipt directory on any failure while Room rolls back the database transaction.
   - Both `createEncryptedBackup` and `exportDataAsJsonFile` update `last_backup_epoch_ms` via `markBackupCompleted()`.

---

## 6. Automated Security & Backup Test Coverage

- `app/src/test/java/com/example/SecurityManagerTest.kt` (PBKDF2 salting & constant-time verification, legacy `vault_pin` migration & deletion, `"1234"` rejection when unconfigured, lock-enable guard, persistent 5/8/10-failure lockout + clock rollback clamping, elapsed-realtime 15s grace timer, full `eraseVaultAndReset()` cleanup).
- `app/src/test/java/com/example/core/BackupCryptoTest.kt` (AES-GCM round-trip, wrong passphrase, ciphertext/header tampering, short/invalid magic rejection).
- `app/src/test/java/com/example/core/BackupManagerTest.kt` (full 26-table + receipt `.hisaab` round-trip, wrong passphrase, tampered SHA-256 hash, truncation, Zip-Slip `../` rejection, DB failure receipt+row rollback, `HisaabRepository.restoreDataFromJson` pre-validation).
