# Hisaab Do Bhai (حساب دو بھائی) — Agent Architecture & Engineering Guide

## 1. Project Overview

- **App Name:** Hisaab Do Bhai (`app_name` in `app/src/main/res/values/strings.xml`, `name` in `metadata.json`, `rootProject.name` in `settings.gradle.kts`)
- **Application ID / Namespace:** `applicationId = "com.aistudio.hisaab.mkvxtb"` / `namespace = "com.example"` (`app/build.gradle.kts`)
- **One-Line Description:** A 100% offline-first Android personal finance, informal debt (*Karz*), rotating committee (*Kameti*), Zakat/charity, savings jar, dues calendar, and Islamic prayer/Salah companion built for Pakistani Rupee (PKR) paisa accounting.
- **Long Description:** Hisaab Do Bhai combines multi-wallet expense/income/transfer tracking with Pakistan-specific financial and religious workflows: bidirectional personal loan ledgers (*Karz* — money or items/services with installment schedules and shareable slip previews), rotating savings committees (*Kameti* — contribution cycles and payout logging), Zakat Nisab calculation and payment progress tracking, savings jars with optional wallet auto-deduction, a unified upcoming dues calendar, Pakistani bank/wallet SMS text parsing (`Easypaisa`, `JazzCash`, `SadaPay`, `NayaPay`, `Meezan`, `HBL`, `UBL`, `MCB`, etc.), PDF/CSV statement export, AES-256-GCM encrypted backups, 6 Glance home-screen widgets, and offline astronomical prayer times with mosque jamaat schedules, Qibla bearing, and daily Salah habit streaks.
- **Problem It Solves & Target Users:** Addresses household and individual money management in Pakistan where users juggle cash wallets + bank/mobile wallets, informal interpersonal loans (*Karz*), committee pools (*Kameti*), Zakat obligations, and daily prayer timings without wanting cloud accounts or internet permissions.
- **Current Stage:** Feature-complete MVP / pre-release production candidate (`versionCode = 1`, `versionName = "1.0"`, `isMinifyEnabled = false` in `app/build.gradle.kts`) with **Phase 1 (Security, Privacy & Vault Hardening)**, **Phase 2 (Financial Correctness, Atomicity & Migration Safety)**, and **Phase 3 (Architecture Cleanup & Technical Debt Reduction)** completed. Builds cleanly with **31 test suites / 157 unit & Robolectric tests**, salted PBKDF2 Vault PIN lock, full 26-table AES-256-GCM encrypted backups, atomic ledger transactions, modularized domain repositories/screens, and custom manifest permission guardrails. Visual evolution toward **Frosted Emerald Glass** begins in Phase 4.

### Repo Layout at a Glance

```text
/
├── agent.md                                # This architectural reference for AI agents
├── build.gradle.kts                        # Root Gradle plugin declarations
├── settings.gradle.kts                     # Repositories & project name ("Hisaab Do Bhai")
├── gradle.properties                       # JVM memory (-Xmx4g), parallel/config cache flags
├── gradle/libs.versions.toml               # Central Gradle Version Catalog
├── metadata.json                           # AI Studio platform identity metadata
├── .env.example                            # Placeholder secrets template (commented out)
├── debug.keystore.base64                   # Base64-encoded debug signing keystore
├── app/
│   ├── build.gradle.kts                    # App module config, dependencies, verifyManifestPermissions task
│   ├── proguard-rules.pro                  # ProGuard / R8 rules (minification currently off)
│   ├── schemas/com.example.data.database.HisaabDatabase/
│   │   ├── 5.json                          # Exported Room schema v5
│   │   └── 6.json                          # Exported Room schema v6 (current)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml         # Permissions, MainActivity, receivers, 6 widgets, FileProvider
│       │   ├── res/                        # Fonts, drawables, adaptive icons, strings, widget XMLs
│       │   └── java/com/example/
│       │       ├── MainActivity.kt         # Edge-to-edge host, theme collection, intent/share routing
│       │       ├── core/                   # Pure Kotlin domain engines + Android workers/alarms/crypto
│       │       ├── data/                   # Room database, DAOs, 26 entities, repositories
│       │       ├── domain/                 # Legacy/UI-compat Money formatting & keypad helpers
│       │       ├── ui/                     # Theme, NavHost, ViewModels, screens, components, charts, security
│       │       └── widget/                 # 6 Jetpack Glance widgets & WidgetRefreshWorker
│       └── test/java/com/example/          # 31 JUnit + Robolectric test suites (157 @Test methods)
├── docs/                                   # Engineering roadmap, security/privacy, financial invariants & migration docs
├── prompt/                                 # Historical prompt artifacts
├── public/                                 # Static assets (if any; unused by Android APK)
├── .editorconfig                             # Code style & indentation rules (UTF-8, LF, Kotlin 4sp)
├── README.md                               # Synchronized project overview, architecture & gradle guide
├── Up_Until_Now.md                         # Historical milestone log (outdated)
├── brain.md                                # Historical architecture scratchpad (outdated)
├── newUpdate.md                            # Historical update notes (outdated)
└── Hisaab_Do_Bhai_Master_Specification*.md # Historical specs (outdated)
```

---

## 2. Tech Stack

All versions below come directly from `gradle/libs.versions.toml` and `app/build.gradle.kts`.

| Category | Technology / Library | Version | Status & Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Kotlin | `2.2.10` | Primary language for all app & test code |
| **Build System** | Android Gradle Plugin (AGP) / `gradle` | `9.1.1` | Build toolchain (uses system `gradle`; no `./gradlew` wrapper) |
| **Annotation Processing** | KSP (`com.google.devtools.ksp`) | `2.3.5` | Room compiler & Moshi codegen |
| **SDK Targets** | `minSdk` / `targetSdk` / `compileSdk` | `24` / `36` / `36.1` | Android 7.0+ runtime with Java 11 + `desugar_jdk_libs` `2.1.5` |
| **UI Toolkit** | Jetpack Compose (BOM) | `2024.09.00` | Material 3, UI, Graphics, Tooling Preview, Material Icons Core + Extended |
| **Activity & Lifecycle** | `activity-compose` / `lifecycle-*` | `1.10.1` / `2.8.7` | `enableEdgeToEdge()`, `collectAsStateWithLifecycle()`, `viewModel()` |
| **Navigation** | `androidx.navigation:navigation-compose` | `2.8.9` | String-pattern routes (`NavScreen.kt`) with `NavHost` |
| **Local Database** | Room (`room-runtime`, `room-ktx`, `room-compiler`) | `2.7.0` | Offline SQLite (`hisaab_database.db`), 26 entities, exported schemas |
| **Async / Reactive** | `kotlinx-coroutines-android` & `core` | `1.10.2` | Coroutines, `Flow`, `StateFlow`, `Dispatchers.IO` |
| **Background Work** | `androidx.work:work-runtime-ktx` | `2.10.0` | Finance daily reminders, widget updates, prayer alarm top-ups |
| **Widgets** | `androidx.glance:glance-appwidget` | `1.1.1` | 6 Compose-style home screen widgets |
| **JSON Serialization** | Moshi (`moshi-kotlin`, `moshi-kotlin-codegen`) | `1.15.2` | JSON export/import serialization |
| **Styling & Design** | Custom Clay Noor M3 Tokens | Custom | `HisaabColors`, `HisaabTypography`, `HisaabDimens`, `Modifier.clay()` |
| **Typography Assets** | Bundled `.ttf` fonts | Local | `res/font/plus_jakarta_sans.ttf` (display/numerals) & `res/font/inter.ttf` |
| **Testing** | JUnit4 / Robolectric / Coroutines Test | `4.13.2` / `4.16.1` / `1.10.2` | Pure-JVM domain tests + AndroidX Test `1.6.1` / `1.3.0` |
| **Gradle Plugins (Unused Runtime)** | Secrets (`2.0.1`), Google Services (`4.5.0`), Firebase BOM (`34.17.0`) | Configured | Applied/declared in `app/build.gradle.kts`, but Firebase/Retrofit/Coil/Camera libs are commented out; no `google-services.json` |
| **Linting / Formatting** | Android Lint + `.editorconfig` | AGP 9.1.1 | `.editorconfig` present; custom `verifyManifestPermissions` Gradle task (`lintDebug`: 0 errors) |
| **Backend / Cloud** | None (100% Offline) | — | Zero network permissions (`INTERNET` explicitly forbidden by build task) |

---

## 3. Architecture

### High-Level Module & Data Flow

```text
+---------------------------------------------------------------------------------+
|                                 ANDROID ENTRY POINTS                            |
|  MainActivity.kt (Edge-to-Edge, FLAG_SECURE, ACTION_SEND text, hisaab:// URI)   |
|  AppShortcuts.kt | 6 Glance Widgets | PrayerAlarmReceiver | SystemEventReceiver |
+----------------------------------------+----------------------------------------+
                                         |
                                         v
+---------------------------------------------------------------------------------+
|                              COMPOSE APP SHELL (ui/)                            |
|  HisaabTheme (HisaabAppTheme.kt) -> HisaabApp.kt                                |
|   ├── OnboardingScreen (if !onboarding_completed)                               |
|   ├── BiometricLockScreen (if SecurityManager.isLocked)                         |
|   └── AdaptiveScaffold (FloatingNavBar on Compact / HisaabRail on Med+Expanded) |
|        └── HisaabNavGraph (destination-scoped Flows, 4 Tabs + 17 Sub-Screens)    |
+--------------------+---------------------------------------+--------------------+
                     |                                       |
                     v                                       v
+--------------------------------------+   +--------------------------------------+
|         STATE & VIEWMODELS           |   |        PURE KOTLIN CORE (core/)      |
|  HisaabViewModel (AndroidViewModel)  |   |  core/money: Money, PkrFormatter,    |
|   - Exposes screen-scoped StateFlows |   |              InstallmentSplitter     |
|   - Coordinates financial writes,    |   |  core/finance: BudgetPace, NetWorth, |
|     banners, exports, & backups      |   |    SpendingInsights, SmartAlertEngine|
|  PrayerViewModel & DiagnosticsVM     |   |    BillSplitter, FinancialCalculators|
|   - Combines Room + 1-min ticker /   |   |    TransactionTagCodec, HomeConfig   |
|     DatabaseSelfCheck & Security     |   |  core/zakat: Nisab & ZakatProgress   |
+--------------------+-----------------+   |  core/prayer: PrayerCalculator,      |
                     |                     |    PrayerEngine, HijriDate, Qibla,   |
                     |                     |    JamaatResolver, SalahTrackerEngine|
                     |                     |  core/sms: BankMessageParser       |
                     |                     |  core/backup & export: BackupCrypto  |
                     v                     |    CsvWriter, StatementExporter      |
+--------------------------------------+   +--------------------------------------+
|            DATA & REPOSITORIES       |
|  HisaabRepository (Facade, 1,427 lines) delegating to:                          |
|   - AppPreferencesStore, KarzLedgerRepository, KametiZakatRepository,           |
|     GoalsNeedsRepository                                                        |
|  DueRepository — merges debts, installments, recurring bills, user reminders    |
|  PrayerRepository + RoomSettingsStore — mosques, jamaat rules, prayer/salah keys|
|  HisaabDatabase (Room v6, 5 DAOs, 26 Entities) + SharedPreferences + Files      |
+---------------------------------------------------------------------------------+
```

### Architectural Patterns & Layer Separation

- **Pattern:** Single-Activity MVVM with unidirectional `StateFlow` streams down to Jetpack Compose screens and callback lambdas up to ViewModels.
- **UI Layer (`app/src/main/java/com/example/ui/`):** Stateless/screen-level Composables (`ui/screens/`, `ui/screens/home/`, `ui/screens/debt/`, `ui/screens/settings/`, `ui/screens/zakat/`, `ui/prayer/`, `ui/prayer/components/`), reusable Clay design components (`ui/components/`), custom Canvas charts (`ui/charts/`), and `AdaptiveScaffold` + `HisaabNavGraph` (`ui/HisaabApp.kt`, `ui/navigation/HisaabNavGraph.kt`). Root `HisaabApp` delegates destination-specific `StateFlow` collection into individual routes inside `HisaabNavGraph`.
- **ViewModel Layer (`ui/viewmodel/HisaabViewModel.kt`, `ui/viewmodel/DiagnosticsViewModel.kt`, `ui/prayer/PrayerViewModel.kt`):** Holds coroutine scopes (`viewModelScope`), derives reactive UI streams via `combine()`/`stateIn()`, manages global `UiBannerMessage` feedback (`bannerMessage`), and delegates mutations/self-checks to repositories.
- **Domain / Calculation Layer (`core/` & `domain/`):** Pure Kotlin, Android-free business engines covering integer-paisa parsing/formatting (`core/money/`), financial calculators, spending insights, smart alerts, net worth, budget pace, installment splitting, hashtag parsing (`#tag`), bank SMS regex parsing, Zakat Nisab math, astronomical prayer calculations, Hijri date conversion, Qibla bearing, Salah streaks, AES-256-GCM backup crypto, and CSV/PDF formatting.
- **Data Layer (`data/database/`, `data/model/`, `data/repository/`):** Room database (`HisaabDatabase` v6) with 5 DAOs (`HisaabDao`, `PrayerDao`, `SettingDao`, `TemplateDao`, `GoalDao`), cohesive repositories/stores (`HisaabRepository`, `AppPreferencesStore`, `KarzLedgerRepository`, `KametiZakatRepository`, `GoalsNeedsRepository`, `DueRepository`, `PrayerRepository`, `RoomSettingsStore`), `SharedPreferences`, and app-private file storage (`filesDir/receipts/`, `cacheDir/statements/`).
- **Entry Points:**
  1. `MainActivity.kt` — `enableEdgeToEdge()`, creates notification channels (`NotificationChannels.create`), enqueues `PrayerTopUpWorker`, publishes dynamic `AppShortcuts`, applies `FLAG_SECURE`, renders `HisaabTheme { HisaabApp() }`, and captures `ACTION_SEND` (`text/plain`) and `intent.data` deep links into `Companion` `MutableStateFlow`s.
  2. `core/prayer/android/PrayerAlarmReceiver.kt` — Fires prayer start/jamaat notifications.
  3. `core/prayer/android/SystemEventReceiver.kt` — Re-schedules prayer alarms on `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, `TIME_SET`.
  4. `core/finance/android/FinanceReminderWorker.kt` — Daily morning WorkManager job checking `DueRepository.upcomingOnce()` for items due today or overdue.
  5. `widget/*Receiver` & `WidgetRefreshWorker` — Six Glance `GlanceAppWidgetReceiver` entry points + periodic 30-minute refresh worker.

---

## 4. Features

> **Legend:** ✅ Working (wired end-to-end) · ⚠️ Partial (implemented with notable gaps/limitations) · ❌ Broken

### 1. First-Run Onboarding & Demo/Starter Seeding
- **Summary:** Multi-step initial setup configuring appearance, primary city for prayer times, and first wallet.
- **User Behavior:** Selects Light/Dark/AMOLED theme, chooses a Pakistani city (or coordinates) for prayer schedules, creates an opening wallet (`name`, `type`, `openingBalance`), and enters the app. Re-runnable via `SettingsScreen` (`prefs` reset / onboarding flag).
- **Files:** `app/src/main/java/com/example/ui/screens/OnboardingScreen.kt`, `app/src/main/java/com/example/ui/HisaabApp.kt`, `app/src/main/java/com/example/data/repository/HisaabRepository.kt`
- **Data/APIs:** Writes `onboarding_completed` and `hisaab_seeded_v2` in `hisaab_prefs` `SharedPreferences`; seeds default categories/starter data in `HisaabRepository`; updates `PrayerSettings` in `app_setting`.
- **Edge Cases / Limitations:** `onboarding_completed` reloads cleanly on destructive vault reset (`SecurityManager.vaultResetEpoch` triggers preference reload in `HisaabViewModel` and routes back to onboarding).
- **Status:** ✅ Working

### 2. Customizable Home Dashboard & Wallet Scoping
- **Summary:** Hub displaying total/available balance, quick actions, templates, smart alerts, next prayer, budget pace, goals, upcoming dues, wallets, monthly cash flow, wishlist preview, and recent activity.
- **User Behavior:** Filters metrics by tapping a specific account chip (`homeSelectedAccountId`), toggles privacy mode (masks amounts), taps one-tap templates or starter presets, dismisses/restores smart alerts, confirms due recurring bills inline, and reorders or hides any of the 11 dashboard sections via `HomeCustomizeSheet`.
- **Files:** `app/src/main/java/com/example/ui/screens/home/HomeScreen.kt`, `HomeTopBar.kt`, `BalanceHeroCard.kt`, `QuickActionsRow.kt`, `QuickPresetsRow.kt`, `SmartAlertsCard.kt`, `BudgetsCard.kt`, `SavingsGoalsPreviewCard.kt`, `UpcomingCard.kt`, `AccountsRow.kt`, `MonthSummaryCard.kt`, `NeedsPreviewCard.kt`, `RecentTransactionsCard.kt`, `HomeCustomizeSheet.kt`, `app/src/main/java/com/example/core/finance/HomeDashboardConfig.kt`, `SmartAlertEngine.kt`, `BudgetPaceCalculator.kt`
- **Data/APIs:** Consumes reactive flows from `HisaabViewModel` and `PrayerViewModel`; persists layout string (`Key:1;...`) in `hisaab_prefs` (`home_layout_config`) and dismissed alert IDs (`dismissed_alert_ids`).
- **Edge Cases / Limitations:** Legacy superseded home cards and `ExpressSpeedDialFAB` were removed in Phase 3.
- **Status:** ✅ Working

### 3. Transaction Entry, Editing, Templates & Receipts
- **Summary:** Numeric-keypad transaction logger supporting expenses, income, inter-wallet transfers, hashtag notes, reusable templates, and receipt photo attachments.
- **User Behavior:** Uses a custom `NumericKeypad` with quick PKR rupee increment chips, selects source/destination wallets and categories, attaches `#tags` in notes (`TransactionTagCodec`), saves/applies `TxnTemplateEntity` presets, or attaches a receipt photo via the zero-permission Android Photo Picker (`PickVisualMedia`).
- **Files:** `app/src/main/java/com/example/ui/screens/AddTransactionScreen.kt`, `TransactionDetailScreen.kt`, `app/src/main/java/com/example/ui/components/NumericKeypad.kt`, `ReceiptViewerDialog.kt`, `app/src/main/java/com/example/core/finance/TransactionTagCodec.kt`, `app/src/main/java/com/example/domain/Money.kt`
- **Data/APIs:** Calls `HisaabViewModel.recordExpense`, `recordIncome`, `recordTransfer`, `updateTransaction`, `saveTemplate`, `saveReceiptImage`; stores images in `filesDir/receipts/` and links `ReceiptAttachmentEntity`.
- **Edge Cases / Limitations:** Transfers atomically create **two** paired `TransactionEntity` rows sharing a UUID `transferId` (one debit leg, one credit leg), coalesced into a single logical `TransactionItem` in `HisaabRepository.transactionsWithDetails` and edited/voided/restored atomically as a pair. `ReceiptPathMigrator.runIfNeeded()` normalizes legacy absolute receipt paths on startup seeding, and `ReceiptPathMigrator.resolveReceiptFile()` enforces app-private sandbox resolution across viewers.
- **Status:** ✅ Working

### 4. Ledger, Batch Tools, Bank SMS Parsing & Statement Export
- **Summary:** Full searchable transaction history with multi-select batch actions, SMS/bank text import, and PDF/CSV statement generation.
- **User Behavior:** Filters by type, category, account, date/month, or `#tag`; enters batch selection mode to bulk-tag (`#tag`) or bulk-delete (void + undo); opens `TransactionDetailScreen` to edit, duplicate, template-ize, or convert a transaction to a recurring rule; pastes bank/mobile-wallet SMS text (or receives Android `ACTION_SEND` `text/plain` share intents) into `ImportBankMessageDialog` with duplicate fingerprint detection; exports scoped PDF (`PdfDocument`) or CSV (`CsvWriter`) statements.
- **Files:** `app/src/main/java/com/example/ui/screens/LedgerScreen.kt`, `TransactionDetailScreen.kt`, `app/src/main/java/com/example/ui/components/ImportBankMessageDialog.kt`, `StatementExportDialog.kt`, `app/src/main/java/com/example/core/sms/BankMessageParser.kt`, `app/src/main/java/com/example/core/export/StatementExporter.kt`, `CsvWriter.kt`
- **Data/APIs:** Reads `transactions` (`TransactionItem`), checks/writes `ImportFingerprintEntity`, writes exports to `cacheDir/statements/` and shares via `FileProvider`.
- **Edge Cases / Limitations:** SMS import is strictly manual paste or share-sheet (`ACTION_SEND`) — `READ_SMS`/`RECEIVE_SMS` are explicitly banned by policy and `verifyManifestPermissions`. `ImportBankMessageDialog.kt` uses deprecated `menuAnchor()` Material 3 overload.
- **Status:** ✅ Working

### 5. Karz (Informal Debt, Installments & Slip Generator)
- **Summary:** Bidirectional loan/borrowing ledger supporting money or physical item/service loans, partial repayments, installment splitting, write-offs, and printable slips.
- **User Behavior:** Logs *I Gave* (`I_GAVE`) or *I Took* (`I_TOOK`) records for either `MONEY` or `ITEM_SERVICE` debts with optional cash-account impact (`trackCash`), splits a debt into weekly/monthly `KarzInstallmentEntity` rows (`InstallmentSplitter`), records repayments or additional advances, reschedules due dates, settles with adjustment/write-off reason, and generates/shares a PNG slip (`KarzSlipGenerator`).
- **Files:** `app/src/main/java/com/example/ui/screens/KarzScreen.kt`, `AddKarzScreen.kt`, `DebtDetailScreen.kt`, `ui/screens/debt/*`, `app/src/main/java/com/example/ui/karz/KarzSlipGenerator.kt`, `KarzSlipPreviewDialog.kt`, `app/src/main/java/com/example/ui/charts/KarzLiabilityGauge.kt`, `app/src/main/java/com/example/core/money/InstallmentSplitter.kt`
- **Data/APIs:** `DebtEntity`, `DebtEventEntity`, `KarzInstallmentEntity`, optionally linked `TransactionEntity` when cash tracking is enabled.
- **Edge Cases / Limitations:** Interest fields (`isInterestEnabled`, `interestRatePercent`) exist on `DebtEntity` but interest-accrual math is not actively surfaced (`⚠️ UNCLEAR — verify` if kept strictly schema-only).
- **Status:** ✅ Working

### 6. Kameti (Rotating Savings Committees)
- **Summary:** Tracks Pakistani rotating savings committees (*BC / Kameti*) including periodic contributions and payout receipt.
- **User Behavior:** Creates a committee with `memberCount`, `contributionPaisa`, `KametiCadence` (`MONTHLY` / `WEEKLY` / etc.), `totalInstallments`, and `myPayoutInstallment`; marks installments paid (with optional wallet transaction link); records payout receipt; archives/completes committees.
- **Files:** `app/src/main/java/com/example/ui/screens/KametiScreen.kt`, `app/src/main/java/com/example/data/model/KametiEntity.kt`, `app/src/main/java/com/example/data/repository/HisaabRepository.kt`
- **Data/APIs:** `KametiEntity`, `KametiContributionEntity`, `KametiPayoutEntity`, plus linked `TransactionEntity` (`sourceType = "KAMETI"`).
- **Edge Cases / Limitations:** Committee payout scheduling assumes uniform cadence intervals from `startDateEpochDay`.
- **Status:** ✅ Working

### 7. Zakat Calculator & Charity / Obligation Progress Tracker
- **Summary:** Offline Nisab calculator (Gold 87.48g / Silver 612.36g), Zakat/Sadqah/Fitrana/Khairat ledger, and annual Zakat obligation-vs-paid progress bar.
- **User Behavior:** Enters current gold/silver rate per gram (in PKR), includes/excludes liquid balances, receivables, payables, and savings jars to compute `zakatPayablePaisa` (2.5% half-up integer math) with `Hawl` confirmation; saves immutable `ZakatCalculationEntity` snapshots; logs planned/paid `CharityRecordEntity` items optionally deducting from a wallet; monitors remaining Zakat obligation via `ZakatProgressCalculator`.
- **Files:** `app/src/main/java/com/example/ui/screens/ZakatScreen.kt`, `app/src/main/java/com/example/core/zakat/NisabCalculator.kt`, `ZakatProgressCalculator.kt`, `app/src/main/java/com/example/data/model/CharityAndZakatEntities.kt`
- **Data/APIs:** `ZakatCalculationEntity`, `CharityRecordEntity`, `accountsWithBalances`, `debts`, `savingsGoals`.
- **Edge Cases / Limitations:** Metal rates are user-entered (no network lookup); when a `CharityRecordEntity` has `zakatCalculationId == null`, `ZakatProgressCalculator` matches any paid `ZAKAT` record on or after the latest calculation's date.
- **Status:** ✅ Working

### 8. Savings Goals (Jars), Wallet Auto-Deduct & Net Worth
- **Summary:** Target money jars with edit support and optional wallet transfer/deduction, plus holistic Net Worth breakdown.
- **User Behavior:** Creates/edits/archives `SavingsGoalEntity` targets (name, target amount, optional target date), adds/withdraws entries (`GoalEntryEntity`), optionally links an account so contributions deduct from / return to a real wallet, and views total assets vs liabilities in `NetWorthScreen` (liquid cash + goals + receivables − payables − overdrawn balances).
- **Files:** `app/src/main/java/com/example/ui/screens/SavingsGoalsScreen.kt`, `NetWorthScreen.kt`, `app/src/main/java/com/example/core/finance/NetWorthCalculator.kt`, `app/src/main/java/com/example/data/model/GoalEntities.kt`
- **Data/APIs:** `GoalDao`, `SavingsGoalEntity`, `GoalEntryEntity`, `HisaabRepository`.
- **Edge Cases / Limitations:** `SavingsGoalEntity` stores money logically unless the user opts into wallet deduction; active Kameti commitment totals are tracked separately in `NetWorthSnapshot.activeCommitteesCommittedPaisa` rather than automatically inflated into cash assets.
- **Status:** ✅ Working

### 9. Multi-Month & Per-Wallet Spending Insights
- **Summary:** Interactive expense analytics across multiple time windows and optional per-wallet filtering.
- **User Behavior:** Switches periods (`THIS_MONTH`, `LAST_MONTH`, `THREE_MONTHS`, `SIX_MONTHS`, `THIS_YEAR`), filters by a specific wallet, inspects income/expense/savings rate/burn rate/period-over-period delta, explores custom Canvas donut and bar charts, taps top categories or `#tags` to jump straight into pre-filtered `LedgerScreen`, and views busiest weekday, wallet share, and largest expense.
- **Files:** `app/src/main/java/com/example/ui/screens/SpendingInsightsScreen.kt`, `app/src/main/java/com/example/core/finance/SpendingInsightsCalculator.kt`, `app/src/main/java/com/example/ui/charts/ClayDonutChart.kt`, `ClayBarChart.kt`
- **Data/APIs:** Pure computation over `TransactionItem` list + `activeAccounts`.
- **Edge Cases / Limitations:** `ClayAnalyticsSection.kt` in `ui/charts/` is an older unused chart wrapper with hardcoded colors.
- **Status:** ✅ Working

### 10. Dues Calendar, Recurring Rules & Custom Reminders
- **Summary:** Unified chronological schedule aggregating debts, Karz installments, recurring bill occurrences, and custom user reminders, plus daily notification scheduling.
- **User Behavior:** Browses upcoming and overdue items by week/month/all, creates custom `UserReminderEntity` items, marks reminders done or deletes them, confirms due `RecurringOccurrenceEntity` bills (creating ledger transactions and advancing the rule), and configures daily dues notifications (`FinanceReminderWorker`).
- **Files:** `app/src/main/java/com/example/ui/screens/DuesCalendarScreen.kt`, `app/src/main/java/com/example/data/repository/DueRepository.kt`, `app/src/main/java/com/example/core/dues/DueModels.kt`, `app/src/main/java/com/example/core/finance/android/FinanceReminderWorker.kt`, `app/src/main/java/com/example/ui/components/AddRecurringRuleDialog.kt`
- **Data/APIs:** Consumes reactive `observeDuesRange` from `HisaabViewModel` (backed by `DueRepository` + `HisaabDao`); stores reminder prefs (`finance.reminder.*`) in `app_setting`.
- **Edge Cases / Limitations:** Clicking a `RECURRING_OCCURRENCE` source navigates to `Settings` (where rules are managed) rather than opening a dedicated rule editor directly from Calendar (`HisaabNavGraph.kt`).
- **Status:** ✅ Working

### 11. Planning Tools: Wishlist ("What I Need"), Bill Splitter, Quick Calculators & Global Search
- **Summary:** Suite of everyday planning utilities grouped in `PlansHubScreen`.
- **User Behavior:**
  - **Wishlist (`NeedsScreen`):** Tracks wanted items with expected price/store/URL/notes, marks bought (optionally logging an expense transaction via `BuyNeedDialog`), supports undo delete and clear-done.
  - **Bill Splitter (`BillSplitterScreen`):** Splits bills evenly or unevenly among participants, logs user's share as an expense, and creates `Karz` entries for owed shares via `recordBillSplit`.
  - **Quick Calculators (`QuickCalculatorScreen`):** Computes installment/markup plans, savings target cadence, and discount+tax splits, with direct handoffs to create a debt, expense, savings goal, or bill split.
  - **Global Search (`GlobalSearchScreen`):** Instant offline search across transactions, debts, committees, and needs.
- **Files:** `PlansHubScreen.kt`, `NeedsScreen.kt`, `BillSplitterScreen.kt`, `QuickCalculatorScreen.kt`, `GlobalSearchScreen.kt` (under `ui/screens/`), `BillSplitterCalculator.kt`, `FinancialCalculators.kt`, `BuyNeedDialog.kt`, `AddNeedDialog.kt`
- **Data/APIs:** `HisaabViewModel` + pure calculators in `core/finance/`.
- **Edge Cases / Limitations:** `PlansHubScreen` acts as a hub launcher for 10+ sub-features (`Goals`, `NetWorth`, `BillSplitter`, `Insights`, `Calculators`, `Kameti`, `Zakat`, `Needs`, `Prayer`, `Dues`, `Search`, `Diagnostics`).
- **Status:** ✅ Working

### 12. Islamic Prayer Times, Mosques, Qibla, Reminders & Daily Salah Tracker
- **Summary:** Offline astronomical prayer timetable for Pakistani/global cities, custom mosque jamaat overrides, Qibla compass bearing, exact/inexact prayer alarms, and 5-daily Salah streak tracker.
- **User Behavior:** Picks city or custom lat/long, selects calculation method & madhab (e.g., Karachi / Hanafi) and per-prayer minute adjustments, adds/edits multiple mosques (`MosqueEntity`, `MosqueJamaatEntity` — fixed time or minutes after start with effective dates), views 7-day timetable (`WeekSheet`), checks Sehri/Iftar fasting windows (`FastingWindowCalculator`) and Hijri dates (`HijriDate`), toggles daily 5 prayers (`FAJR`, `DHUHR`/`Jumuah`, `ASR`, `MAGHRIB`, `ISHA`) for a streak summary (`SalahTrackerEngine`), and schedules start/jamaat notifications.
- **Files:** `app/src/main/java/com/example/ui/prayer/*` (`PrayerScreen.kt`, `PrayerSettingsScreen.kt`, `PrayerViewModel.kt`, `CityPicker.kt`, `MosqueEditorSheet.kt`, `NextPrayerCard.kt`, `QiblaCard.kt`, `WeekSheet.kt`, `PrayerUi.kt`), `app/src/main/java/com/example/core/prayer/*`, `app/src/main/java/com/example/data/repository/PrayerRepository.kt`
- **Data/APIs:** `mosque`, `mosque_jamaat`, `app_setting` (`prayer.*`, `prayer.salah.log.YYYY-MM-DD`); `AlarmManager` + `PrayerTopUpWorker` + `PrayerAlarmReceiver` + `SystemEventReceiver`.
- **Edge Cases / Limitations:** Intentionally does **not** use GPS (`ACCESS_FINE_LOCATION` forbidden) or device compass hardware (`QiblaCard` shows true-north bearing & distance to Kaaba for manual phone compass alignment). Exact alarms (`SCHEDULE_EXACT_ALARM`) require user grant on Android 12+ (`canScheduleExactAlarms()`), falling back gracefully when denied.
- **Status:** ✅ Working

### 13. Home Screen Widgets (6 Glance Widgets) & Widget Privacy Controls
- **Summary:** Six Android home-screen widgets with independent dark/light/AMOLED styling and privacy redaction.
- **User Behavior:** Pins any of the 6 widgets (`Next Prayer`, `Today's Prayers`, `What I Need`, `Dues This Week`, `Quick Add`, `Balance & Budget Pace`) via launcher or `WidgetsSettingsScreen` (`requestPinAppWidget` on API 26+), and toggles masking for amounts (`₨ ••••`), due names, and shopping item names.
- **Files:** `app/src/main/java/com/example/widget/*` (`BalanceBudgetWidget.kt`, `DuesWidget.kt`, `NeedsWidget.kt`, `NextPrayerWidget.kt`, `TodayPrayersWidget.kt`, `QuickAddWidget.kt`, `HisaabWidgets.kt`, `WidgetActions.kt`, `WidgetColors.kt`, `WidgetData.kt`), `app/src/main/java/com/example/ui/screens/WidgetsSettingsScreen.kt`
- **Data/APIs:** Reads directly from `HisaabDatabase`, `PrayerRepository`, and `RoomSettingsStore` (`widget.*` keys); refreshes every 30 min (`WidgetRefreshWorker`), ~3s after writes (`refreshSoon`), and after prayer transitions (`scheduleBoundary`).
- **Edge Cases / Limitations:** Minor typo in `WidgetColors.kt:64` (`HisaabAmoled.debt.let { HisaabLight.debt }`, functionally harmless); widget tap actions fire `MainActivity` with `hisaab://...` URIs.
- **Status:** ✅ Working

### 14. Security Vault, Encrypted Backup/Restore & Database Diagnostics
- **Summary:** Salted PBKDF2 Vault PIN + `BIOMETRIC_STRONG` app lock with persistent lockout and offline recovery, `FLAG_SECURE` screenshot blocking, AES-256-GCM passphrase-protected 26-table backups with Zip-Slip & rollback protection, JSON export/restore, and read-only database integrity diagnostics with explicit repair confirmation.
- **User Behavior:** Enables app lock (15-second monotonic `elapsedRealtime` grace window) after configuring and confirming a custom 4–6 digit Vault PIN (no `"1234"` default), unlocks with biometrics (`BIOMETRIC_STRONG` on API 30+), uses **"Forgot PIN?"** offline recovery (biometric unlock + mandatory new PIN, or 2-step `RESET` vault wipe with backup warning), toggles `FLAG_SECURE`, exports/restores encrypted `.hisaab` or JSON backups covering all 26 Room tables + `filesDir/receipts/`, and runs read-only `DatabaseSelfCheck` scans in `DiagnosticsScreen` with explicit `AlertDialog` confirmation before applying any repair.
- **Files:** `SettingsScreen.kt`, `DiagnosticsScreen.kt`, `ui/security/SecurityManager.kt`, `BiometricLockScreen.kt`, `core/backup/BackupCrypto.kt`, `BackupManager.kt`, `DatabaseBackupHelper.kt`, `core/diagnostics/DatabaseSelfCheck.kt`, `ui/components/BackupDialogs.kt`, `RestoreDataDialog.kt`, `ReconciliationDialog.kt`, `ReservedMoneyDialog.kt`
- **Data/APIs:** `hisaab_security_prefs` `SharedPreferences`, `HisaabDatabase` (`audit_log`), `FileProvider`, `BuildConfig.VERSION_NAME`.
- **Edge Cases / Limitations:** `hisaab_database.db` remains intentionally unencrypted standard Room SQLite (relying on Android FBE, Vault Lock, OS backup exclusions, and encrypted `.hisaab` backups); physical OEM biometric/Recents behavior requires real device testing.
- **Status:** ✅ Working

---

## 5. UI / UX

### Screen-by-Screen Inventory (`NavScreen.kt` & `HisaabApp.kt`)

| Route / Screen | Composable (`File`) | Nav Chrome | Purpose |
| :--- | :--- | :--- | :--- |
| *(Gate 1)* | `OnboardingScreen` (`ui/screens/OnboardingScreen.kt`) | Hidden | First-launch theme, city, and initial wallet setup |
| *(Gate 2)* | `BiometricLockScreen` (`ui/security/BiometricLockScreen.kt`) | Hidden | Fingerprint + PIN gate when `SecurityManager.isLocked` is true |
| `home` | `RedesignedHomeScreen` (`ui/screens/home/HomeScreen.kt`) | Shown + FAB | Balance hero, quick actions/presets, alerts, prayer, budgets, goals, dues, wallets |
| `karz` | `KarzScreen` (`ui/screens/KarzScreen.kt`) | Shown | Debt summary gauge, receivable/payable tabs, active/settled Karz list |
| `plans` | `PlansHubScreen` (`ui/screens/PlansHubScreen.kt`) | Shown | Hub directory linking to Goals, Net Worth, Insights, Kameti, Zakat, Needs, Prayer, Dues, Split, Calculators, Search, Diagnostics |
| `settings` | `SettingsScreen` (`ui/screens/SettingsScreen.kt`) | Shown | Accounts, categories, recurring rules, appearance/wallpaper colors, security, backup, reconciliation, prayer/widget/diagnostics links |
| `add?...` | `AddTransactionScreen` (`ui/screens/AddTransactionScreen.kt`) | Hidden | Expense/Income/Transfer entry & edit with `NumericKeypad`, templates, receipts |
| `add_karz/{direction}?...` | `AddKarzScreen` (`ui/screens/AddKarzScreen.kt`) | Hidden | Create money or item/service Karz record |
| `debt_detail/{debtId}` | `DebtDetailScreen` (`ui/screens/DebtDetailScreen.kt`) | Hidden | Debt timeline, repayments, installments, write-off, due date edit, slip generator |
| `ledger?...` | `LedgerScreen` (`ui/screens/LedgerScreen.kt`) | Hidden | Filterable ledger, batch tag/delete, SMS bank import, PDF/CSV export |
| `transaction_detail/{txId}` | `TransactionDetailScreen` (`ui/screens/TransactionDetailScreen.kt`) | Hidden | Single transaction view, edit, duplicate, template save, recurring conversion |
| `dues` | `DuesCalendarScreen` (`ui/screens/DuesCalendarScreen.kt`) | Hidden | Unified debts/installments/recurring/reminders calendar & confirmation |
| `goals` | `SavingsGoalsScreen` (`ui/screens/SavingsGoalsScreen.kt`) | Hidden | Savings jars CRUD + deposits/withdrawals + optional wallet auto-deduct |
| `kameti` | `KametiScreen` (`ui/screens/KametiScreen.kt`) | Hidden | Committee groups, installment matrix, contribution/payout logging |
| `zakat` | `ZakatScreen` (`ui/screens/ZakatScreen.kt`) | Hidden | Gold/Silver Nisab calculator, Zakat calculation snapshots, charity records, obligation progress |
| `needs` | `NeedsScreen` (`ui/screens/NeedsScreen.kt`) | Hidden | Shopping wishlist with buy-to-expense conversion & undo |
| `insights` | `SpendingInsightsScreen` (`ui/screens/SpendingInsightsScreen.kt`) | Hidden | Multi-month & per-wallet cash flow analytics, category donut, weekly bars, tags |
| `net_worth` | `NetWorthScreen` (`ui/screens/NetWorthScreen.kt`) | Hidden | Assets vs liabilities breakdown & wallet shares |
| `bill_splitter?...` | `BillSplitterScreen` (`ui/screens/BillSplitterScreen.kt`) | Hidden | Even/custom group bill split -> expense + Karz creation |
| `calculators` | `QuickCalculatorScreen` (`ui/screens/QuickCalculatorScreen.kt`) | Hidden | Installment/markup, savings target, and discount+tax split calculators |
| `search` | `GlobalSearchScreen` (`ui/screens/GlobalSearchScreen.kt`) | Hidden | Cross-entity search across transactions, debts, committees, and needs |
| `prayer` | `PrayerScreen` (`ui/prayer/PrayerScreen.kt`) | Hidden | Live prayer countdown, daily start/jamaat timetable, Qibla card, Salah tracker & streak, 7-day sheet |
| `prayer_settings` | `PrayerSettingsScreen` (`ui/prayer/PrayerSettingsScreen.kt`) | Hidden | City picker, calc method, madhab, offsets, mosque CRUD, reminders, OEM battery/alarm links |
| `widgets` | `WidgetsSettingsScreen` (`ui/screens/WidgetsSettingsScreen.kt`) | Hidden | Widget privacy toggles & system launcher pin actions |
| `diagnostics` | `DiagnosticsScreen` (`ui/screens/DiagnosticsScreen.kt`) | Hidden | `DatabaseSelfCheck` audit findings & explicit-confirmation repairs |
| `design_catalogue` *(debug only)* | `DesignSystemCatalogueScreen` (`ui/screens/DesignSystemCatalogueScreen.kt`) | Hidden | Interactive token, contrast, and Glass component showcase (`BuildConfig.DEBUG`) |

### Design System ("Frosted Emerald / Hisaab Glass")

- **Components (`ui/components/`, `ui/charts/`, `ui/navigation/`):**
  - Surfaces & cards: `GlassSurface` / `GlassCard` / `Modifier.hisaabGlass()` (`GlassVariant.Card`, `Subtle`, `Chrome`, `Sheet`, `Hero`) with translucent frosted fills (or opaque `reduceTransparency` fallback), directional rim gradient, tactile press scale, and haptics (`Modifier.clay()` and `ClayCard()` delegate here).
  - Navigation & bars: `GlassNavigationBar` (compact floating pill), `GlassNavigationRail` (medium/expanded rail), `GlassTopBar` (hosts inline `GlobalErrorBanner`), `GlassAtmosphereBackdrop` (subtle emerald/gold glow behind root `AdaptiveScaffold`, selective blur strictly on API 31+ when `!reduceTransparency && !reduceMotion && !isAmoledCanvas`).
  - Buttons, inputs & sheets: `GlassButton` (`Primary`, `Tonal`, `Quiet`, `Danger`, `Accent`; `ClayButton` delegates), `GlassIconButton`, `GlassInput`, `GlassFilterRow` / `GlassFilterChip`, `GlassBottomSheet` (`HisaabSheet`), `GlassDialog`, `NumericKeypad`.
  - Visual polish & charts: `AnimatedAmountText`, `GlassProgress` / `GlassCircularProgress`, `GlassChartContainer`, `GlassEmptyState` (`ClayEmptyState`), `GlassSnackbar`, `ClayDonutChart`, `ClayBarChart`, `KarzLiabilityGauge`, bundled drawables `img_clay_karz_art.jpg`, `img_clay_ledger_hero.jpg`.
- **Color & Glass Tokens (`ui/theme/HisaabColors.kt`, `HisaabGlass.kt`):**
  - **Light (`HisaabLight`):** `canvas = #F5F6F3`, `surface = #FFFFFF`, `surfaceRaised = #FCFDFA`, `surfaceSunken = #E7EDE8`, `ink = #151B18`, `inkSecondary = #4B5B53`, `primary = #176B4B`, `accent = #D7AD55`, `income = #1A875F`, `expense = #C9403C`, `transfer = #2764C7`, `warning = #AD6809`, `error = #C9403C`, `heroTop = #176B4B`, `heroBottom = #0C422D`.
  - **Dark (`HisaabDark`):** `canvas = #101512`, `surface = #171E1A`, `surfaceRaised = #202923`, `surfaceSunken = #0A0E0B`, `ink = #F2F6F3`, `inkSecondary = #A8BAB0`, `primary = #A4D7BE`, `accent = #D7AD55`, `income = #28A879`, `expense = #E46D69`, `transfer = #6497E8`, `warning = #E5A845`, `error = #E46D69`, `heroTop = #195840`, `heroBottom = #0D3022`.
  - **AMOLED (`HisaabAmoled`):** `canvas = #000000`, `surface = #0A0F0C`, `surfaceRaised = #131B16`, `surfaceSunken = #050806`, `heroTop = #144633`, `heroBottom = #081F16`.
  - **4 Accent Presets (`AccentPreset`):** `EMERALD_NOOR` (`0xFF176B4B`), `AMBER_SAFFRON` (`0xFFB8740E`), `SLATE_INDIGO` (`0xFF33499E`), `TERRACOTTA_CLAY` (`0xFFA6462F`).
  - **Dynamic Wallpaper Harmonization (API 31+):** `harmonizeWithDynamicScheme()` blends Material You `ColorScheme` tokens while enforcing WCAG 2.1 contrast (`>= 4.5:1` text on `canvas`/`surface`/`raised`, `>= 3.0:1` accents/UI) and preserving true-black AMOLED surfaces.
- **Typography (`ui/theme/HisaabType.kt`):**
  - `DisplayFontFamily` = `Plus Jakarta Sans` (`res/font/plus_jakarta_sans.ttf`); `BodyFontFamily` = `Inter` (`res/font/inter.ttf`).
  - `displayLarge` (`44.sp`), `displayMedium` (`34.sp`), and all `AmountStyle` tokens (`hero = 40.sp`, `large = 24.sp`, `row = 16.sp`, `small = 13.sp`) force `fontFeatureSettings = "tnum"` (tabular numerals) so PKR columns align vertically.
- **Spacing, Radii & Elevation (`ui/theme/HisaabDimens.kt`):**
  - `Space`: `xs = 4.dp`, `s = 8.dp`, `m = 12.dp`, `l = 16.dp`, `xl = 24.dp`, `xxl = 32.dp`, `xxxl = 48.dp`.
  - `Radius`: `s = 12.dp`, `m = 16.dp`, `l = 20.dp`, `xl = 28.dp`, `pill = 999.dp`.
  - `Elev`: `card = 3.dp`, `raised = 6.dp`, `sheet = 12.dp`.
  - `Sizes`: `minTouch = 48.dp`, `fab = 64.dp`, `navBar = 72.dp`, `topBar = 56.dp`, `maxFormWidth = 640.dp`, `maxContentWidth = 1200.dp`, `maxDialogWidth = 560.dp`.
- **Layout Breakpoints & Navigation Model (`WindowClass.kt`, `AdaptiveScaffold.kt`, `ListDetailPane.kt`):**
  - `Compact` (`< 600.dp` width): floating pill `GlassNavigationBar` (`64.dp` tall, `maxWidth = 520.dp`) + `FloatingActionButton` (`home_fab`, Home tab only) + `16.dp` horizontal padding.
  - `Medium` (`600..839.dp`): `GlassNavigationRail` (`80.dp` wide) + `24.dp` horizontal padding.
  - `Expanded` (`>= 840.dp`) or short height (`< 480.dp`): `GlassNavigationRail` (`104.dp` wide on Expanded) + `32.dp` padding, with `NavHost` constrained to `widthIn(max = 1040.dp)`.
  - Banner Feedback (`GlobalErrorBanner.kt`): Rendered inline inside `GlassTopBar` (sub-screens) and below `HomeTopBar` (Home) to prevent top-bar overlap; rendered at `Alignment.TopCenter` with `statusBarsPadding()` only during Onboarding and LockScreen.
- **Accessibility, Responsiveness & Motion:**
  - Minimum `48.dp` touch targets enforced via `Sizes.minTouch`; `Role.Tab` and `selected` semantics on nav pills; RTL enabled (`android:supportsRtl="true"`); contrast verified across all themes & opaque fallbacks by `DesignSystemContrastTest` and `GlassDesignSystemTest`.
  - Motion tokens (`Motion.FAST = 120ms`, `NORMAL = 220ms`, `SLOW = 360ms`, `pressSpring`, `settleSpring`, `240ms` theme color transitions) respect `LocalReduceMotion` (`reduceMotion` preference), while `reduceTransparency` switches all glass layers to crisp opaque surfaces.
- **Overall Look & Feel:** Frosted emerald and warm ivory glass over a subtle forest-emerald & gold ambient backdrop (`#F5F6F3` light / `#101512` dark / `#000000` AMOLED), crisp tabular numerals, high-clarity chart containers, and 4-tab floating navigation (`docs/DESIGN_SYSTEM.md`).

---

## 6. Data & State

### Room Database (`HisaabDatabase` — Version 6, `hisaab_database.db`)

Type converters in `app/src/main/java/com/example/data/database/Converters.kt`; migrations `MIGRATION_4_5` and `MIGRATION_5_6` defined in `HisaabDatabase.kt`; 5 DAOs (`HisaabDao`, `PrayerDao`, `SettingDao`, `TemplateDao`, `GoalDao`). All money amounts are stored as **signed/unsigned `Long` paisa** (`1 PKR = 100 paisa`).

| Table Name | Entity Class (`data/model/`) | Key Fields & Types |
| :--- | :--- | :--- |
| `accounts` | `AccountEntity` | `id: Long`, `name: String`, `type: AccountType`, `openingBalancePaisa: Long`, `colorHex: String`, `isArchived: Boolean`, `createdAtEpochMs: Long` |
| `categories` | `CategoryEntity` | `id: Long`, `name: String`, `type: CategoryType`, `iconKey: String`, `colorHex: String`, `monthlyLimitPaisa: Long?`, `createdAtEpochMs: Long` |
| `transactions` | `TransactionEntity` | `id: Long`, `type: TransactionType`, `amountPaisa: Long`, `fromAccountId: Long?`, `toAccountId: Long?`, `categoryId: Long?`, `note: String`, `receiptPath: String?`, `recurringOccurrenceId: Long?`, `debtId: Long?`, `sourceType: String?`, `sourceId: Long?`, `transferId: String?`, `reversalOfId: Long?`, `voidedAtEpochMs: Long?`, `dateEpochMs: Long`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `needs` | `NeedEntity` | `id: Long`, `name: String`, `expectedPricePaisa: Long?`, `whereToGet: String`, `externalUrl: String`, `note: String`, `isDone: Boolean`, `createdAtEpochMs: Long`, `doneAtEpochMs: Long?` |
| `receipt_attachments` | `ReceiptAttachmentEntity` | `id: Long`, `transactionId: Long`, `localRelativePath: String`, `mimeType: String`, `fileSizeBytes: Long`, `createdAtEpochMs: Long` |
| `recurring_rules` | `RecurringRuleEntity` | `id: Long`, `title: String`, `type: TransactionType`, `amountPaisa: Long`, `accountId: Long`, `categoryId: Long`, `frequency: RecurringFrequency`, `startDateEpochMs: Long`, `nextDueEpochMs: Long`, `isActive: Boolean`, `note: String`, `createdAtEpochMs: Long` |
| `recurring_occurrences` | `RecurringOccurrenceEntity` | `id: Long`, `ruleId: Long`, `occurrenceDateEpochMs: Long`, `status: OccurrenceStatus`, `transactionId: Long?`, `createdAtEpochMs: Long` |
| `reserved_amounts` | `ReservedAmountEntity` | `id: Long`, `title: String`, `amountPaisa: Long`, `targetDateEpochMs: Long?`, `note: String`, `isActive: Boolean`, `createdAtEpochMs: Long` |
| `debts` | `DebtEntity` | `id: Long`, `personName: String`, `direction: DebtDirection`, `originalPrincipalPaisa: Long`, `kind: DebtKind`, `itemDescription: String`, `itemQuantity: Double?`, `itemUnit: String`, `estimatedValuePaisa: Long?`, `dateEpochMs: Long`, `dueDateEpochMs: Long?`, `description: String`, `phoneNumber: String`, `notes: String`, `status: DebtStatus`, `linkedAccountId: Long?`, `isInterestEnabled: Boolean`, `interestRatePercent: Double`, `settledAtEpochMs: Long?`, `writtenOffReason: String?`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `debt_events` | `DebtEventEntity` | `id: Long`, `debtId: Long` (FK CASCADE), `type: DebtEventType`, `amountPaisa: Long`, `dateEpochMs: Long`, `note: String`, `accountId: Long?`, `transactionId: Long?`, `receiptPath: String?`, `createdAtEpochMs: Long` |
| `karz_installment` | `KarzInstallmentEntity` | `id: Long`, `debtId: Long` (FK RESTRICT), `number: Int`, `totalCount: Int`, `dueDateEpochDay: Long`, `scheduledPaisa: Long`, `paidPaisa: Long`, `status: InstallmentStatus`, `note: String` |
| `kameti` | `KametiEntity` | `id: Long`, `name: String`, `memberCount: Int`, `contributionPaisa: Long`, `cadence: KametiCadence`, `startDateEpochDay: Long`, `totalInstallments: Int`, `myPayoutInstallment: Int`, `expectedPayoutPaisa: Long?`, `status: KametiStatus`, `note: String`, `archived: Boolean`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `kameti_contribution` | `KametiContributionEntity` | `id: Long`, `kametiId: Long` (FK RESTRICT), `installmentIndex: Int`, `dueDateEpochDay: Long`, `expectedPaisa: Long`, `paidPaisa: Long`, `status: ContributionStatus`, `lastPaidDateEpochDay: Long?`, `note: String` |
| `kameti_payout` | `KametiPayoutEntity` | `id: Long`, `kametiId: Long` (FK RESTRICT, unique), `expectedDateEpochDay: Long`, `expectedPaisa: Long?`, `receivedPaisa: Long?`, `receivedDateEpochDay: Long?`, `status: PayoutStatus`, `transactionId: Long?` |
| `charity_record` | `CharityRecordEntity` | `id: Long`, `category: CharityCategory`, `customCategoryName: String?`, `recipientName: String`, `amountPaisa: Long`, `status: CharityStatus`, `plannedDateEpochDay: Long?`, `paidDateEpochDay: Long?`, `accountId: Long?`, `transactionId: Long?`, `zakatCalculationId: Long?`, `note: String` |
| `zakat_calculation` | `ZakatCalculationEntity` | `id: Long`, `createdAtEpochMs: Long`, `label: String`, `standard: String`, `weightMgUsed: Long`, `ratePerGramPaisa: Long`, `rateEnteredDateEpochDay: Long`, `rateSource: String`, `nisabThresholdPaisa: Long`, `eligibleWealthPaisa: Long`, `zakatPayablePaisa: Long`, `nisabReached: Boolean`, `hawlConfirmedByUser: Boolean`, `assumptionsJson: String`, `note: String` |
| `category_budget` | `CategoryBudgetEntity` | `id: Long`, `categoryId: Long`, `monthKey: String` (`"YYYY-MM"` or `"*"`), `limitPaisa: Long` |
| `audit_log` | `AuditLogEntity` | `id: Long`, `createdAtEpochMs: Long`, `entityType: String`, `entityId: Long`, `action: String`, `amountPaisa: Long?` |
| `user_reminder` | `UserReminderEntity` | `id: Long`, `title: String`, `dateEpochDay: Long`, `done: Boolean` |
| `import_fingerprint` | `ImportFingerprintEntity` | `id: Long`, `fingerprint: String` (unique SHA-256), `transactionId: Long`, `createdAtEpochMs: Long` |
| `mosque` | `MosqueEntity` | `id: Long`, `name: String`, `area: String`, `note: String`, `isPrimary: Boolean`, `sortOrder: Int`, `archived: Boolean`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `mosque_jamaat` | `MosqueJamaatEntity` | `id: Long`, `mosqueId: Long` (FK CASCADE), `prayer: String`, `mode: String` (`"FIXED"`/`"AFTER_START"`), `fixedMinute: Int?`, `offsetMinutes: Int?`, `effectiveFromEpochDay: Long` |
| `app_setting` | `AppSettingEntity` | `key: String` (PK), `value: String` — stores `prayer.*`, `prayer.salah.log.*`, `widget.*`, `finance.reminder.*` |
| `txn_template` | `TxnTemplateEntity` | `id: Long`, `label: String`, `type: String`, `amountPaisa: Long?`, `accountId: Long?`, `categoryId: Long?`, `note: String`, `sortOrder: Int`, `useCount: Int`, `lastUsedEpochMs: Long`, `archived: Boolean` |
| `savings_goal` | `SavingsGoalEntity` | `id: Long`, `name: String`, `targetPaisa: Long`, `targetEpochDay: Long?`, `createdAtEpochMs: Long`, `archived: Boolean` |
| `goal_entry` | `GoalEntryEntity` | `id: Long`, `goalId: Long` (FK CASCADE), `amountPaisa: Long` (signed `+`/`-`), `epochDay: Long`, `note: String` |

### Key-Value Preferences, Files & Background Services

- **`SharedPreferences`:**
  - `"hisaab_prefs"`: `onboarding_completed`, `hisaab_seeded_v2`, `privacy_mode`, `theme_mode`, `amoled_mode`, `accent_preset`, `reduce_motion`, `use_wallpaper_colors`, `home_layout_config`, `dismissed_alert_ids`, `last_backup_epoch_ms`.
  - `"hisaab_security_prefs"`: `lock_enabled`, `biometric_enabled`, `flag_secure_enabled`, `vault_pin_hash` (`PBKDF2-HMAC-SHA256` salted verifier), `failed_pin_attempts`, `lockout_until_epoch_ms` (legacy plaintext `vault_pin` is auto-migrated & deleted).
  - `"prayer_alarm_codes"`: Persisted alarm request codes for cleanup/rescheduling.
- **File Storage:**
  - `context.filesDir/receipts/` — Receipt images copied from Android Photo Picker.
  - `context.cacheDir/statements/` — Generated PDF (`PdfDocument`) and CSV (`CsvWriter`) statements + temporary backup exports shared via `${applicationId}.fileprovider` (`app/src/main/res/xml/file_paths.xml`).
- **State Management:** `HisaabViewModel` holds mutable preference `MutableStateFlow`s alongside Room-derived `StateFlow`s (`SharingStarted.WhileSubscribed(5_000)`); `PrayerViewModel` combines `observeSettings()`, `observeMosques()`, `observeRules()`, `observeSalahLogs()`, and a `minuteTicker` flow into `StateFlow<UiState<PrayerScreenData>>`.
- **Network / API Endpoints:** None — 0 HTTP/network calls.
- **Permissions (`AndroidManifest.xml`):**
  - Declared: `USE_BIOMETRIC`, `VIBRATE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`.
  - Explicitly blocked by `verifyManifestPermissions`: `INTERNET`, `READ_SMS`, `RECEIVE_SMS`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `CAMERA`, `USE_EXACT_ALARM`.

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- JDK 11+ (tested with `JavaVersion.VERSION_11` in `app/build.gradle.kts`)
- Android SDK with `compileSdk` 36 (minorApiLevel 1), Build Tools, and `ANDROID_SDK_ROOT` configured
- System `gradle` CLI on `PATH` (note: **no `gradlew` / Gradle Wrapper** exists in this repo — always use `gradle`, never `./gradlew`, and do **not** create `local.properties`)
- Android device or emulator (API 24–36) for interactive testing

### Install & Sync
Dependencies resolve automatically via Gradle from `google()` and `mavenCentral()` (`settings.gradle.kts`):
```bash
gradle help
```

### Build Commands
```bash
# Assemble debug APK (signed with root debug.keystore)
gradle assembleDebug

# Verify zero forbidden permissions in merged manifests
gradle verifyManifestPermissions

# Run Android Lint checks (Phase 4 verified: 0 errors, 200 warnings, 1 hint)
gradle lintDebug
```

### Test Commands
```bash
# Run pure-JVM unit tests
gradle :app:testDebugUnitTest --tests "com.example.core.*" --tests "com.example.MoneyTest" --tests "com.example.DesignSystemContrastTest" --tests "com.example.PrayerEngineTest" --tests "com.example.DueRepositoryDateTest"

# Run full unit + Robolectric suite (Phase 4 verified: 32 suites, 162 tests passed offline)
gradle :app:testDebugUnitTest
```

### Dev / Deploy Process
- **Debug Install (when ADB / Android Studio is connected locally):** `gradle installDebug` (auto-signs with `debug.keystore`).
- **Release Build (`app/build.gradle.kts`):** Configured via environment variables `KEYSTORE_PATH` (default `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD` (`keyAlias = "upload"`). Run `gradle bundleRelease` or `gradle assembleRelease` once signing env vars are provided.
- **Note:** `isMinifyEnabled = false` and `isCrunchPngs = false` are currently set in `release` (`app/build.gradle.kts:44-46`).

---

## 8. Conventions & Code Style

- **File & Package Naming:**
  - Pure Kotlin business engines live in `com.example.core.<domain>` (`accounting`, `backup`, `diagnostics`, `dues`, `export`, `finance`, `money`, `prayer`, `receipt`, `shortcuts`, `sms`, `zakat`).
  - Room tables use `<Name>Entity.kt` (`data/model/`); DAOs live in `data/database/`; Repositories in `data/repository/`; Composables in `ui/` grouped by `screens/`, `screens/home/`, `prayer/`, `components/`, `charts/`, `karz/`, `navigation/`, `security/`, `theme/`.
- **UI Identifiers & Accessibility:** Primary interactive Composables consistently attach `Modifier.testTag("snake_case_name")`; `Icon` and `IconButton` controls include descriptive `contentDescription` (or `null` for decorative icons).
- **Money Arithmetic:** All monetary values MUST use integer `Long` paisa (`100L = 1 PKR`). Floating-point types (`Float`/`Double`) are forbidden for monetary totals; use `Math.addExact` / `Math.subtractExact` / half-up integer division.
- **Theming Rule:** Read design tokens via `HisaabTheme.colors` (`LocalHisaabColors`), `HisaabTypography`, `Space`, `Radius`, `Elev`, and `Sizes` rather than calling `MaterialTheme.colorScheme` directly or hardcoding hex colors in Composables.
- **Formatting & Imports:** Standard Kotlin 4-space indentation; explicit imports; `.editorconfig` present (`UTF-8`, `LF`, `120` max line length for Kotlin). Notice `.git` history/commit conventions are absent from this workspace.

---

## 9. Known Issues, TODOs & Tech Debt

### TODO / FIXME / HACK Comments Found
- None remaining in `app/src/main/res/xml/data_extraction_rules.xml` or `backup_rules.xml` (both explicitly exclude `hisaab_security_prefs.xml`, `hisaab_prefs.xml`, `prayer_alarm_codes.xml`, `hisaab_database*`, `receipts`, and `exports`).

### Known Bugs & UX / Architecture Rough Edges
1. **External `hisaab://` Deep Links Kept Internal (`app/src/main/AndroidManifest.xml`, `HisaabApp.kt`):** `MainActivity` handles `hisaab://...` URIs internally from `AppShortcuts`, widgets, and notifications only (no external `<intent-filter>` by design) and gates pending deep links/shares behind `!isLocked && isOnboardingDone`.
2. **Hardcoded English Strings in Screens:** Android Lint `[HardcodedText]` / `[ConstantLocale]` warnings remain because several finance screens still embed English literals directly instead of `res/values/strings.xml`.
3. **WidgetsSettingsScreen Store Access:** `WidgetsSettingsScreen.kt` still instantiates `RoomSettingsStore(HisaabDatabase.getInstance(context).settingDao())` directly for Glance widget preview/settings toggles.
4. **Narrowed Migration Fallback (`HisaabDatabase.kt`):** Uses `.fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)` (protecting v4/v5/v6 user data; historical v1–v3 schemas predate exported schemas).

### Remaining Tech Debt & Verification Notes
- **Thin Wrapper `domain/Money.kt` vs `core/money/Money.kt`:** `domain.Money` delegates normalization, paisa scaling, and overflow-checked math to `core.money.Money`, while preserving distinct formatting (`"Rs. 1,234.56"` vs `PkrFormatter`'s `"₨ 12,34,567"`).
- **Larger Files Worth Optional Future Splits:** `HisaabRepository.kt` (facade `1,427` lines delegating to 4 extracted domain stores/repos), `HisaabViewModel.kt` (`1,314` lines), `AddTransactionScreen.kt` (`1,171` lines), and `LedgerScreen.kt` (`1,112` lines).
- **Outdated Historical Docs:** `Up_Until_Now.md`, `brain.md`, `newUpdate.md`, `Hisaab_Do_Bhai_Master_Specification*.md`, and `docs/QA_DEFECTS.md` describe older schemas/designs. Use `README.md`, `docs/IMPROVEMENT_ROADMAP.md`, `docs/SECURITY_AND_PRIVACY.md`, `docs/FINANCIAL_INVARIANTS.md`, `docs/DATABASE_AND_MIGRATIONS.md`, and `CHANGELOG.md` as current engineering references.
- **Robolectric Offline Status:** All 32 test suites (162 tests, including `@Config(sdk = [36])` Robolectric suites) run and pass offline with cached dependencies (`-Drobolectric` uses `~/.m2` symlinked to `/home/appuser/.m2` in container).

---

## 10. Open Areas for Improvement

### 🚀 New Feature Ideas
1. **Recurring Rule Direct Editor & Skipped/Snoozed History:** Let users tap a `RECURRING_OCCURRENCE` row in `DuesCalendarScreen` to open a dedicated rule-management sheet/screen (edit amount, skip occurrence, snooze by N days) instead of jumping to general `SettingsScreen`.
2. **Monthly Category Budget Comparison & Carryover Reports:** Extend `CategoryBudgetEntity` (`monthKey = "YYYY-MM"` vs `"*"`) UI so users can set month-specific budget overrides (e.g., Ramadan/Eid months) and view historical budget adherence across past months.
3. **Interactive Hijri & Ramadan Fasting Planner:** Build on `FastingWindowCalculator` and `HijriDate` to show a full Ramadan 30-day Sehri/Iftar calendar table with shareable daily timetable export.

### ✨ Existing-Feature Enhancements
4. **Unify `Money` Formatting Across Ledger & Calculators:** Consolidate `com.example.domain.Money` and `com.example.core.money.Money` / `PkrFormatter` so users can toggle `CurrencyStyle` (`₨` vs `Rs` vs `PKR`) and South Asian lakh/crore grouping consistently across every screen.
5. **Interactive Zakat Asset Snapshot Breakdown:** Allow tapping saved `ZakatCalculationEntity` rows in `ZakatScreen` to inspect the deserialized `assumptionsJson` asset/liability lines and clone last year's calculation as a starting template.
6. **Item/Service Karz Slip & Partial Return Quantity Tracking:** Enhance `KarzSlipGenerator` and `DebtDetailScreen` so `DebtKind.ITEM_SERVICE` records show unit/quantity remaining rather than defaulting to PKR-only layouts.

### 🎨 UI Polish Opportunities
7. **Visual Evolution Toward Frosted Emerald Glass (Phase 4+):** Evolve Clay Noor surfaces, top bars, navigation chrome, and cards into Frosted Emerald Glass with performant opaque fallback (`reduceTransparency` / AMOLED / high contrast) and verified WCAG contrast.
8. **Adaptive `ListDetailPane` Adoption:** Leverage `ProvideContainerWindowDimensions` (`WindowClass.kt`) on `KarzScreen` -> `DebtDetailScreen` and `LedgerScreen` -> `TransactionDetailScreen` for tablets/foldables.
9. **Extract String Resources for Localization (Urdu + English):** Migrate hardcoded Compose UI strings in finance screens into `res/values/strings.xml` so future Urdu (`values-ur`) translation becomes straightforward.

### 🧭 UX Flow Improvements
10. **First-Launch Privacy Mode & Vault Onboarding Prompt:** Surface optional Vault PIN creation during final onboarding step alongside currency/city setup.
11. **Direct Quick-Nav from `PlansHubScreen` Pinning:** Allow users to pin 1–2 favorite `Plans` sub-screens (e.g., `Prayer`, `Kameti`, or `Zakat`) to the Home `QuickActionsRow` or `HomeCustomizeSheet`.

### 🐛 Performance & Code-Quality Wins
12. **Split `HisaabViewModel`, `AddTransactionScreen`, and `LedgerScreen`:** Extract feature ViewModels (`LedgerViewModel`, `KarzViewModel`) and modularize `AddTransactionScreen.kt` / `LedgerScreen.kt` / `WidgetsSettingsScreen.kt` following the Phase 3 sub-package pattern.

---

## 11. Quick-Reference Cheat Sheet

| If You Want to Change... | Look Here |
| :--- | :--- |
| App name, package ID, SDK versions, dependencies, or forbidden permissions | `app/build.gradle.kts`, `gradle/libs.versions.toml`, `settings.gradle.kts`, `metadata.json` |
| Manifest permissions, widgets, receivers, `FileProvider`, share intents | `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml` |
| Theme colors, glass tokens, accent presets, dark/AMOLED, wallpaper harmonization | `app/src/main/java/com/example/ui/theme/HisaabColors.kt`, `HisaabGlass.kt`, `HisaabAppTheme.kt` |
| Typography, tabular numerals, spacing, radii, breakpoints | `app/src/main/java/com/example/ui/theme/HisaabType.kt`, `HisaabDimens.kt`, `WindowClass.kt` |
| Navigation routes, bottom pill bar, navigation rail, deep-link dispatch | `app/src/main/java/com/example/ui/navigation/NavScreen.kt`, `AdaptiveScaffold.kt`, `HisaabNavGraph.kt`, `ui/HisaabApp.kt` |
| Inline top-bar error/success banners, Glass surfaces & Design System Catalogue | `app/src/main/java/com/example/ui/components/GlobalErrorBanner.kt`, `HisaabChrome.kt`, `GlassSurface.kt`, `DesignSystemCatalogueScreen.kt`, `docs/DESIGN_SYSTEM.md` |
| PKR currency parsing & South Asian lakh/crore formatting | `app/src/main/java/com/example/core/money/Money.kt`, `PkrFormatter.kt`, `domain/Money.kt` |
| Room database version, migrations, DAOs, and 26 tables | `app/src/main/java/com/example/data/database/HisaabDatabase.kt`, `HisaabDao.kt`, `data/model/*.kt` |
| Core financial mutations, seeding, and business rules | `app/src/main/java/com/example/data/repository/HisaabRepository.kt`, `ui/viewmodel/HisaabViewModel.kt` |
| Home dashboard sections & smart financial alerts | `app/src/main/java/com/example/core/finance/HomeDashboardConfig.kt`, `SmartAlertEngine.kt`, `ui/screens/home/HomeScreen.kt` |
| Multi-month & per-wallet analytics | `app/src/main/java/com/example/core/finance/SpendingInsightsCalculator.kt`, `ui/screens/SpendingInsightsScreen.kt` |
| Karz debts, installments, and shareable slips | `app/src/main/java/com/example/core/money/InstallmentSplitter.kt`, `ui/screens/DebtDetailScreen.kt`, `ui/karz/KarzSlipGenerator.kt` |
| Zakat Nisab math, obligation progress, and charity records | `app/src/main/java/com/example/core/zakat/NisabCalculator.kt`, `ZakatProgressCalculator.kt`, `ui/screens/ZakatScreen.kt` |
| SMS / bank message parser & statement PDF/CSV export | `app/src/main/java/com/example/core/sms/BankMessageParser.kt`, `core/export/StatementExporter.kt`, `CsvWriter.kt` |
| Encrypted `.hisaab` backup crypto & DB integrity repair | `app/src/main/java/com/example/core/backup/BackupCrypto.kt`, `BackupManager.kt`, `core/diagnostics/DatabaseSelfCheck.kt` |
| Security, Vault Lock, Backup & Financial Docs | `docs/SECURITY_AND_PRIVACY.md`, `docs/FINANCIAL_INVARIANTS.md`, `docs/DATABASE_AND_MIGRATIONS.md`, `CHANGELOG.md` |
| App lock, PBKDF2 PIN verification, BiometricPrompt, `FLAG_SECURE` | `app/src/main/java/com/example/ui/security/SecurityManager.kt`, `BiometricLockScreen.kt` |
| Prayer timetable, mosques, Qibla, Hijri dates, Salah streaks, alarms | `app/src/main/java/com/example/core/prayer/*`, `ui/prayer/PrayerViewModel.kt`, `PrayerScreen.kt` |
| Home-screen Glance widgets & privacy controls | `app/src/main/java/com/example/widget/*`, `ui/screens/WidgetsSettingsScreen.kt` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
