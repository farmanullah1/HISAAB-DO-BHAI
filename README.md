# Hisaab Do Bhai (حساب دو بھائی)

<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Hisaab Do Bhai Logo" width="130" height="130" />
</p>

<p align="center">
  <strong>100% Offline-First Native Android Personal Finance, Karz Ledger & Salah Companion</strong><br>
  Built with Kotlin 2.2, Jetpack Compose (Material 3), Room SQLite v6, Jetpack Glance Widgets & Pure Integer Paisa Arithmetic.
</p>

---

## Executive Summary

**Hisaab Do Bhai** (حساب دو بھائی) is an offline-first personal finance and daily companion built for household and individual money management in Pakistan. It uses **integer `Long` paisa arithmetic** (`100 paisa = 1 PKR`), stores **all financial and prayer records locally on-device**, enforces **atomic double-entry Room transactions**, and requests **zero internet or external-storage permissions**.

### Core Capabilities
- **Unified Wallets & Two-Tier Balance:** Cash wallets, bank/mobile wallets, and savings accounts with Total Balance vs. Reserved Spendable Balance (`accounts`, `reserved_amounts`).
- **Ledger, Templates, Receipts & Bank SMS Paste Import:** Custom 12-key `NumericKeypad`, paired atomic `TRANSFER` legs sharing `transferId`, `#tag` filtering, batch tag/delete with undo, Android Photo Picker (`PickVisualMedia`) receipt storage in `filesDir/receipts/`, manual/share-sheet (`ACTION_SEND`) Pakistani bank/wallet message parsing with duplicate fingerprinting, and CSV/PDF statement exports.
- **Karz (قرض — Bidirectional Debt Ledger):** *I Gave* / *I Took* ledgers for both **money** and **item/service** obligations, optional wallet cash tracking, installment splitting (`karz_installment`), partial repayments, additional advances, due-date rescheduling, auditable write-offs, and shareable PNG debt slips.
- **Kameti (Rotating Committees):** Multi-member rotating savings committee scheduling, contribution tracking, and payout logging.
- **Zakat & Charity:** Offline Gold (`87.48g`) / Silver (`612.36g`) Nisab calculator, Hawl confirmation, immutable calculation snapshots, charity payment logging (`Zakat`, `Sadqah`, `Fitrana`, `Khairat`), and annual Zakat fulfillment progress.
- **Savings Jars & Net Worth:** Savings targets (`savings_goal`, `goal_entry`) with optional wallet deduction/withdrawal and holistic liquid + receivable − payable net worth analytics.
- **Dues Calendar, Recurring Rules & Custom Reminders:** Unified upcoming/overdue timeline combining debts, installments, manual-confirm recurring rules (never auto-deducted silently), and custom reminders with optional daily notification worker.
- **Planning Utilities & Insights:** Multi-month and wallet-filtered `SpendingInsightsScreen` (Canvas donut + bar charts), `"What I Need"` shopping planner, `BillSplitter` (converting participant shares to Karz), `QuickCalculator` (installment/markup, savings target, discount+tax), and cross-entity `GlobalSearch`.
- **Islamic Prayer Times, Mosques, Qibla & Salah Tracker:** Offline astronomical timetable for Pakistani/global cities, custom mosque `jamaat` schedules, Hijri dates, Sehri/Iftar windows, true-north Qibla bearing & distance, daily 5-prayer Salah streak tracker, and Prayer alarms.
- **6 Home-Screen Glance Widgets:** Next Prayer, Today's Prayers, What I Need, Dues This Week, Quick Add, and Balance & Budget Pace — with per-widget privacy masking and Light / Auto / AMOLED styling.
- **Security, Encrypted Backups & Diagnostics:** Salted PBKDF2-HMAC-SHA256 (`210,000` iterations) Vault PIN + `BIOMETRIC_STRONG` lock with persistent lockout and offline recovery, `FLAG_SECURE` screen-capture protection, AES-256-GCM passphrase-protected `.hisaab` & JSON backups across all **26 Room tables + receipts**, and read-only `DatabaseSelfCheck` diagnostics with explicit repair confirmation.

---

## Architecture Overview

Single-Activity MVVM + Repository + Pure-Kotlin Domain Engines:

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, FLAG_SECURE, ACTION_SEND & internal hisaab:// URI capture
├── core/                            # Android-free domain engines + WorkManager / Alarms / Crypto / Export
│   ├── accounting/                  # Pure ledger invariants
│   ├── backup/                      # BackupCrypto (AES-256-GCM), BackupManager, DatabaseBackupHelper (26 tables)
│   ├── diagnostics/                 # DatabaseSelfCheck (read-only scans + previewed traceable repairs)
│   ├── dues/                        # Unified dues timeline models
│   ├── export/                      # StatementExporter (PDF/CSV) & CsvWriter (BOM + formula neutralization)
│   ├── finance/                     # BudgetPace, NetWorth, SpendingInsights, SmartAlerts, Calculators, Workers
│   ├── money/                       # Money parsing/checked math, PkrFormatter, InstallmentSplitter
│   ├── prayer/                      # PrayerCalculator, HijriDate, Qibla, SalahTracker, Alarms & Workers
│   ├── receipt/                     # ReceiptPathMigrator & sandboxed file resolution
│   ├── shortcuts/                   # Dynamic AppShortcuts
│   ├── sms/                         # Offline BankMessageParser (manual paste / ACTION_SEND only)
│   └── zakat/                       # NisabCalculator & ZakatProgressCalculator
├── data/
│   ├── database/                    # HisaabDatabase (Room v6, migrations 4->5, 5->6), Converters, 5 DAOs
│   ├── model/                       # 26 Room Entity tables + domain projections
│   └── repository/
│       ├── HisaabRepository.kt      # Facade delegating specialized domains + core ledger/backup/seed ops
│       ├── AppPreferencesStore.kt   # SharedPreferences-backed UI/dashboard/backup prefs store
│       ├── KarzLedgerRepository.kt  # Atomic debts, events, repayments, installments, write-offs
│       ├── KametiZakatRepository.kt # Atomic Kameti committees, Zakat snapshots, Charity logs
│       ├── GoalsNeedsRepository.kt  # Savings goals/entries, Needs wishlist, Reserved amounts
│       ├── DueRepository.kt         # Unified due-item Flow/queries across all active obligations
│       ├── PrayerRepository.kt      # Mosques & jamaat schedules
│       └── SettingsStore.kt         # Room key-value app_setting store
├── ui/
│   ├── HisaabApp.kt                 # Onboarding/Lock gates + AdaptiveScaffold + Navigation shell
│   ├── navigation/                  # NavScreen routes & HisaabNavGraph (destination-scoped Flow collection)
│   ├── viewmodel/                   # HisaabViewModel, DiagnosticsViewModel, UiState
│   ├── prayer/                      # PrayerViewModel, PrayerScreen, PrayerSettingsScreen & components/
│   ├── screens/                     # Home (home/), DebtDetail (debt/), Settings (settings/), Zakat (zakat/), etc.
│   ├── security/                    # SecurityManager & BiometricLockScreen
│   ├── components/ & charts/        # Frosted Emerald Glass / Material 3 components, NumericKeypad, Donut/Bar/Gauge charts
│   └── theme/                       # HisaabColors, HisaabAppTheme, HisaabType, HisaabDimens, WindowClass
└── widget/                          # 6 Glance home-screen widgets & WidgetRefreshWorker
```

---

## Building, Testing & Verification

> **Important:** Use the bundled `./gradlew` wrapper (Gradle 9.3.1) or system `gradle` CLI. Do **not** create `local.properties` when `ANDROID_SDK_ROOT` is configured in the environment.

### Prerequisites
- **JDK 11+** (`JavaVersion.VERSION_11`)
- **Android SDK** (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`)
- **Gradle Wrapper / CLI** (`./gradlew` or `gradle` on `PATH`)

### Common Commands
```bash
# Verify merged manifests contain zero forbidden permissions (INTERNET, SMS, storage, location, camera, USE_EXACT_ALARM)
./gradlew verifyManifestPermissions

# Run all unit & offline Robolectric tests (39 suites, 212 tests)
./gradlew :app:testDebugUnitTest

# Assemble debug APK (app/build/outputs/apk/debug/app-debug.apk)
./gradlew :app:assembleDebug

# Run Android Lint checks
./gradlew :app:lintDebug
```

---

## Privacy & Accounting Guarantees

- **Zero Network & Zero Trackers:** `INTERNET` is explicitly blocked by the `verifyManifestPermissions` Gradle task; no analytics, ad SDKs, or cloud sync exist.
- **No Cloud OS Backup Leakage:** `res/xml/data_extraction_rules.xml` and `backup_rules.xml` exclude `hisaab_security_prefs.xml`, `hisaab_prefs.xml`, `prayer_alarm_codes.xml`, `hisaab_database.db*`, `receipts`, and `exports`.
- **Internal-Only Deep Links:** `hisaab://` URIs are dispatched only from widgets, shortcuts, and local notifications and stay gated behind Vault Unlock and Onboarding completion.
- **Documentation References:**
  - `agent.md` — Complete self-contained codebase guide for engineering/AI agents
  - `docs/IMPROVEMENT_ROADMAP.md` — Engineering audit & phased roadmap
  - `docs/SECURITY_AND_PRIVACY.md` — Threat model, PBKDF2/Biometric Vault & backup crypto details
  - `docs/FINANCIAL_INVARIANTS.md` — Accounting rules, paisa math & idempotency invariants
  - `docs/DATABASE_AND_MIGRATIONS.md` — Room schema history & migration guarantees
  - `CHANGELOG.md` — Detailed phase-by-phase engineering changelog
