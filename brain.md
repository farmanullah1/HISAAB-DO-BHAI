# Hisaab Do Bhai (حساب دو بھائی) — Project Architecture & Status (brain.md)

**Master Specification:** v5.1 "Clay Noor" (`Hisaab_Do_Bhai_Master_Specification.md`)  
**Status Date:** 2026-11-02  
**Active Phase:** All Phases 0 through 9 COMPLETED (Release Ready)  

---

## 1. Project Baseline & Technical Identity

- **Platform:** Native Android (Kotlin 2.2.10, Jetpack Compose BOM 2024.09.00, Material 3, Room 2.7.0, Coroutines/Flow 1.10.2, WorkManager 2.10.0, Glance 1.1.1)
- **Base Package Name:** `com.example` (verified across source, manifest, and Room database)
- **Application ID:** `com.aistudio.hisaab.pjwnxq` (retained per Master Spec Decision D-04)
- **Compile SDK:** 35, **Target SDK:** 35, **Min SDK:** 26
- **Room Database Version:** 6 (`hisaab_database.db`, 26 tables: `accounts`, `categories`, `transactions`, `needs`, `receipt_attachments`, `recurring_rules`, `recurring_occurrences`, `reserved_amounts`, `debts`, `debt_events`, `kameti`, `kameti_contribution`, `kameti_payout`, `karz_installment`, `charity_record`, `zakat_calculation`, `category_budget`, `audit_log`, `user_reminder`, `import_fingerprint`, `mosque`, `mosque_jamaat`, `app_setting`, `txn_template`, `savings_goal`, `goal_entry`)
- **Schema Management:** Schema export enabled (`exportSchema = true`); schemas `5.json` and `6.json` committed.
- **Settings Storage Mechanism:** Unified via `SettingsStore` interface (`RoomSettingsStore` backed by `SettingDao` & `app_setting` table).

---

## 2. Phase Execution & Gate Signoff Summary

| Phase | Description | Spec Sections | Gate Status |
|---|---|---|---|
| **0 Audit & defect sweep** | Inspect repo, build baseline, run defect searches, create `docs/QA_DEFECTS.md` | §0, §1, §2, §3 | **PASSED** (Baseline recorded, no unauthorized changes) |
| **1 Safety net & data** | Financial invariant tests, PkrFormatter, Settings store, DB v6 migration | §14, §15.1, §3 | **PASSED** (All accounting tests green, schemas committed) |
| **2 Design foundation** | Clay Noor tokens (Light, Dark, AMOLED), components, contrast unit test | §4, §5, §6, §9, §10.2, §17.1 | **PASSED** (WCAG contrast green, tactile clay styling) |
| **3 Namaz module** | Core calculation engine, mosque jamaat times, Qibla, alarms, notifications | §12, §14.2, §14.3, §16.1, §17.2 | **PASSED** (Solar table accurate within ±2min, alarms active) |
| **4 Adaptive nav & Home** | Split repositories, AdaptiveScaffold, ListDetailPane, deep links, Home order | §7, §8.1, §8.2, §10 | **PASSED** (Compact bottom bar, expanded rail & 2-pane) |
| **5 Remaining screens** | Ledger, Karz, Plans hub, What I Need, Settings, Onboarding, Dues Calendar, Shortcuts | §8, §15.2, §15.11 | **PASSED** (Zero dead-ends, dynamic shortcuts active) |
| **6 Glance widgets** | Five widgets, privacy switches (masked defaults), daily dues reminder | §13, §15.3 | **PASSED** (Glance data loaders verified, masking confirmed) |
| **7 Data hardening** | Zakat relabel, Karz cash isolation, strong .hisaab AES-GCM backup, CSV safe | §15.4–§15.9 | **PASSED** (Tamper & roundtrip crypto verified, DB repair safe) |
| **8 Accessibility & Parser**| 48dp touch targets, TalkBack semantics, reduced motion, BankMessageParser | §10, §11, §6.7, §15.10 | **PASSED** (Synthetic tests green, SHA-256 deduplication) |
| **9 Final verification** | `verifyManifestPermissions`, zero network/SMS, release build, docs & README | §16.4, §16.5, §17.6 | **PASSED** (109/109 tests green, clean permissions) |

---

## 3. Detailed Phase Accomplishments

### Phase 7: Data Hardening (§15.4 – §15.9)
- **Zakat Tab:** Relabeled to "Nisab & Zakat estimate" (removed "automatically"). Added 4-step wizard with Silver/Gold method, asset selection with money Karz receivables (default unchecked), Karz payables deductions (default unchecked), Hawl verification checkbox, and scholar disclaimer.
- **Karz Cash Movement Isolation:** Account picker strictly guarded for `MONEY` debts only; non-cash items display "Reference only — does not change your balance" and force `selectedAccountId = null` and `recordCashMovement = false`.
- **Needs "Buy" Flow:** Added `BuyNeedDialog` executing atomic expense record + need completion in one `db.withTransaction`.
- **Encrypted Backup Container (`.hisaab`):** Full implementation of `BackupCrypto` container format (`HSBK` magic + version 1 + PBKDF2 310,000 iter + AES-256-GCM + ZIP of `manifest.json`, `data.json`, `receipts/`), self-verification on backup, hash & schema version checking on restore.
- **Settings Screen Dialogs:** Added `CreateEncryptedBackupDialog`, `RestoreEncryptedBackupDialog`, `BackupRestoreSummaryDialog`, and warning confirmation for unencrypted plain JSON exports.
- **Receipts & CSV Protection:** Normalized relative paths in `filesDir/receipts/`, UTF-8 BOM, and formula-injection protection (`=`, `+`, `-`, `@`, `\t`, `\r`).
- **Database Self-Check:** Integrated read-only audits for balance invariants, orphaned transfers/settlements, missing receipts, and invalid jamaat rules, with preview-and-confirm non-destructive repairs.

### Phase 8: Accessibility, Performance, Motion QA & Bank Message Parser (§11, §6.7, §15.10)
- **Accessibility & Semantics:**
  - Guaranteed minimum touch targets $\ge 48$ dp across buttons, chips, and icon targets.
  - Added rich TalkBack accessibility semantics to `QiblaCard` (announces compass cardinal direction, bearing, and distance).
  - Verified `PrayerRowItem` announces prayer name, start time, jamaat time, mosque name, and state.
  - Verified `DuesCalendarScreen` day cells announce full date and count of scheduled items.
- **Motion & Battery Preservation:**
  - Built `LocalReduceMotion.current` integration across custom animations (`shimmer`, `staggeredEntrance`, `SuccessCheck`).
- **Performance & StrictMode Documentation:**
  - Authored `/docs/PERF_NOTES.md` documenting cold-start measurements via `adb shell am start -W`, GPU profiling, thread hygiene, Room `Dispatchers.IO`, and database indices.
- **Bank Message Parser (§15.10):**
  - Pure-Kotlin `BankMessageParser.kt` parsing alerts from Easypaisa, JazzCash, Meezan Bank, SadaPay, NayaPay, HBL, Alfalah, and other Pakistani financial institutions.
  - Extracts amount (in Paisa), direction (`DEBIT`/`CREDIT`), merchant/recipient guess, last-4 digits, and timestamp with per-field confidence (`FOUND`, `GUESSED`, `UNKNOWN`).
  - Computes SHA-256 fingerprint for deduplication against `import_fingerprint` table.
  - Built `ImportBankMessageDialog.kt` allowing paste or system share (`ACTION_SEND text/plain`) into `LedgerScreen`.
  - Added unit test suite `BankMessageParserTest.kt` using synthetic messages.

### Phase 9: Final Verification & Release Readiness (§16.4, §16.5, §17.6)
- **Manifest Permissions Task:**
  - Added `verifyManifestPermissions` task in `app/build.gradle.kts`.
  - Ran `gradle :app:verifyManifestPermissions --no-configuration-cache`:
    ```
    SUCCESS: All merged manifests verified. Zero forbidden permissions found across all artifacts.
    BUILD SUCCESSFUL in 4s
    ```
- **Unit & Robolectric Test Suite:**
  - Ran `gradle :app:testDebugUnitTest`:
    ```
    109 tests completed, 0 failures, 0 skipped, 100% success rate
    BUILD SUCCESSFUL in 4m 27s
    ```
- **Applet Compilation:**
  - Ran `compile_applet`: **BUILD SUCCESSFUL**.
- **Documentation Updated:**
  - Comprehensive `README.md` covering architecture, offline privacy model, permissions table, prayer calculations, and backup guide.

---

## 4. Verification Evidence & Artifact Summary

- **Tests Passing:** 109 / 109 tests (100%)
- **Forbidden Permissions in Merged Manifest:** 0 (INTERNET, READ_SMS, CAMERA, LOCATION completely absent)
- **Offline Integrity:** 100% local persistence via Room SQLite v6 and encrypted `.hisaab` backups
- **Release Status:** Ready for production deployment
