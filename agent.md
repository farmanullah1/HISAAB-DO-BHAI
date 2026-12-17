# Hisaab Do Bhai (حساب دو بھائی) — Codebase Guide for AI Agents

> **Read this first:** This document is a self-contained technical reference for **Hisaab Do Bhai**, an offline-first native Android personal finance, bidirectional debt (`Karz`), committee (`Kameti`), `Zakat`, and Islamic prayer (`Salah`) companion built with Kotlin and Jetpack Compose. Every file path, version, entity, route, color hex code, and test count below was verified directly against the repository on disk.

---

## 1. Project Overview

### Identity & Purpose
- **App Name:** Hisaab Do Bhai (`app_name` in `app/src/main/res/values/strings.xml`, `rootProject.name` in `settings.gradle.kts`, `name` in `metadata.json`)
- **Application ID / Package:** `applicationId = "com.aistudio.hisaab.mkvxtb"`, `namespace = "com.example"` (`app/build.gradle.kts`)
- **One-Line Description:** A 100% offline-first Pakistani personal finance ledger, Karz/Kameti/Zakat manager, and Salah & Mosque companion built on integer `Long` paisa math.
- **Long Description:** Hisaab Do Bhai combines multi-wallet household bookkeeping (Cash, Bank, Mobile Wallets like JazzCash/Easypaisa/SadaPay/NayaPay, Savings, Other) with a Two-Tier Balance (Current vs. Available after Reserved funds), bidirectional money & item/service debt tracking (*Karz*), rotating savings committees (*Kameti*), Gold/Silver *Nisab* *Zakat* calculation & charity logging, recurring payment reminders, CSV/PDF statement exports, passphrase-encrypted AES-256-GCM backups across all 26 Room tables plus receipt attachments, offline astronomical prayer times with custom mosque *jamaat* schedules, Qibla bearing, and 6 Glance home-screen widgets.
- **Problem It Solves / Target Users:** Everyday Pakistani individuals, households, and informal shop/peer circles who track PKR cash, mobile wallets, *udhaar/karz*, *kameti* committees, and daily *namaz* timings—without internet access, bank-account linking, SMS-read permissions, cloud accounts, ads, or trackers.
- **Current Stage:** Feature-complete **MVP / Pre-Production** (Phases 0–5 completed per `docs/IMPROVEMENT_ROADMAP.md` and `CHANGELOG.md`; Phase 6 wallet/import/karz/kameti depth features, crash hardening, and Nano Banana 3 Emerald Glass artwork passes landed on disk with 39 unit/Robolectric test suites and 212 tests passing).

### Repository Layout at a Glance

```text
.
├── .editorconfig                                    # Code style rules (UTF-8, LF, 4-space Kotlin, max 120 chars)
├── .env.example                                     # Placeholder secrets template (# GEMINI_API_KEY commented out)
├── .gitignore                                       # Ignores build artifacts, .env, IDE files
├── CHANGELOG.md                                     # Phase 0–5 engineering, security & UI changelog
├── README.md                                        # Project overview & build commands
├── agent.md                                         # This codebase reference file
├── build.gradle.kts                                 # Top-level Gradle plugin aliases (AGP, Compose, KSP, Secrets, GMS)
├── debug.keystore.base64                            # Base64-encoded debug signing keystore for build environment
├── gradle.properties                                # JVM args (-Xmx4g), AndroidX, nonTransitiveRClass flags
├── gradlew                                          # Gradle wrapper Unix launcher script
├── metadata.json                                    # AI Studio platform metadata (name, description, capability flag)
├── settings.gradle.kts                              # Plugin/dependency repositories, rootProject.name, includes :app
├── app/
│   ├── build.gradle.kts                             # Android app config, dependencies, verifyManifestPermissions task
│   ├── docs/PERF_NOTES.md                           # Performance baseline notes
│   ├── proguard-rules.pro                           # Default ProGuard template (minifyEnabled = false in release)
│   ├── schemas/com.example.data.database.HisaabDatabase/
│   │   ├── 5.json                                   # Exported Room v5 schema
│   │   └── 6.json                                   # Exported Room v6 schema (current)
│   └── src/
│       ├── androidTest/java/com/example/            # Default Android instrumentation template (not run headless)
│       ├── main/
│       │   ├── AndroidManifest.xml                  # Permissions, MainActivity (ACTION_SEND), Receivers, 6 Widgets, FileProvider
│       │   ├── java/com/example/                    # 208 Kotlin source files (~60,899 LOC)
│       │   │   ├── MainActivity.kt                  # Single edge-to-edge ComponentActivity + FLAG_SECURE + Intent capture
│       │   │   ├── core/                            # Pure-Kotlin domain engines, crypto, export, WorkManager & alarms
│       │   │   ├── data/                            # Room DB v6, 26 Entities, 5 DAOs, Repositories & Prefs stores
│       │   │   ├── domain/                          # Compatibility Money facade delegating to core.money.Money
│       │   │   ├── ui/                              # Compose UI: Theme, Components, Navigation, ViewModels, Screens, Security
│       │   │   └── widget/                          # 6 Jetpack Glance home-screen widgets + WidgetRefreshWorker
│       │   └── res/                                 # 9 img_*.jpg assets, 5 XML vectors, local TTF fonts, XML rules/widgets
│       └── test/java/com/example/                   # 39 JUnit4 / Robolectric test suites (212 @Test methods)
├── docs/                                            # Architecture, Design System, Financial Invariants, DB Migrations, Security docs
├── gradle/
│   ├── libs.versions.toml                           # Version catalog for all Gradle plugins & dependencies
│   └── wrapper/                                     # gradle-wrapper.jar + gradle-wrapper.properties (Gradle 9.3.1)
└── public/                                          # Uploaded reference media assets (e.g., screenshots)
```

---

## 2. Tech Stack

### Languages, Frameworks & Libraries (`gradle/libs.versions.toml`, `app/build.gradle.kts`)

| Category | Technology / Library | Version | Notes |
|---|---|---|---|
| **Language** | Kotlin | `2.2.10` | Exclusive source language; JVM target `11` (`coreLibraryDesugaringEnabled = true`) |
| **Android SDK** | Compile / Target / Min SDK | `36.1` / `36` / `24` | `compileSdk { version = release(36) { minorApiLevel = 1 } }` |
| **UI Toolkit** | Jetpack Compose + Material 3 | Compose BOM `2024.09.00` | `material3`, `material-icons-core`, `material-icons-extended`, `activity-compose` `1.10.1` |
| **Navigation** | Navigation Compose | `2.8.9` | String routes + typed `navArgument` patterns (`NavScreen.kt`, `HisaabNavGraph.kt`) |
| **Persistence** | Room SQLite (`runtime`, `ktx`, `compiler`) | `2.7.0` | Current schema v`6`; KSP `2.3.5` codegen; schemas exported to `app/schemas/` |
| **Concurrency** | Kotlinx Coroutines (`core`, `android`, `test`) | `1.10.2` | `StateFlow` + `collectAsStateWithLifecycle()` (`lifecycle` `2.8.7`) |
| **Background Work** | WorkManager (`work-runtime-ktx`) | `2.10.0` | Prayer alarm top-up/reschedule, daily dues notifications, widget updates |
| **Home Widgets** | Jetpack Glance AppWidget | `1.1.1` | 6 `GlanceAppWidget` receivers + `WidgetRefreshWorker` |
| **Serialization** | Moshi (`moshi-kotlin`, `moshi-kotlin-codegen`) | `1.15.2` | KSP codegen + manual `org.json.JSONObject` in `DatabaseBackupHelper` |
| **Build Toolchain** | AGP / Gradle / Desugaring | AGP `9.1.1` / Gradle `9.3.1` / `desugar_jdk_libs` `2.1.5` | `core-ktx` `1.18.0`, KSP `2.3.5` |
| **Testing** | JUnit4 + Robolectric + Compose UI Test | `4.13.2` / `4.16.1` / `1.6.1` | 39 suites, 212 `@Test` methods; all unit/UI tests run on JVM without ADB |

### Build, Styling, State & Services Summary
- **Unused Template Plugins/Catalog Entries:** `build.gradle.kts` / `app/build.gradle.kts` still declare `secrets` (`2.0.1`) and `google-services` (`4.5.0` with `MissingGoogleServicesStrategy.WARN`), while `firebase-bom` (`34.17.0`) and all Firebase, Retrofit, OkHttp, Coil, CameraX, DataStore, and Play Location dependencies are **commented out** in `app/build.gradle.kts`.
- **Backend / Network / AI Services:** **None.** The app is 100% offline. `INTERNET` is explicitly prohibited by the custom Gradle task `verifyManifestPermissions` in `app/build.gradle.kts`. (`metadata.json` contains `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` only as a required AI Studio platform manifest capability; zero Gemini or HTTP calls exist in code.)
- **Styling Approach:** Custom **Frosted Emerald Glass ("Hisaab Glass")** design system layered over Material 3 (`ui/theme/HisaabColors.kt`, `HisaabGlass.kt`, `HisaabType.kt`, `HisaabDimens.kt`, `HisaabAppTheme.kt`) with bundled local `.ttf` fonts (`res/font/plus_jakarta_sans.ttf`, `res/font/inter.ttf`).
- **State Management & Routing:** Single-Activity MVVM (`HisaabViewModel`, `PrayerViewModel`, `DiagnosticsViewModel`) using `MutableStateFlow` / `combine` / `stateIn(SharingStarted.WhileSubscribed(5000))` and destination-scoped Flow collection inside `HisaabNavGraph.kt`.
- **Linting & Formatting:** `.editorconfig` + Android Lint (`./gradlew :app:lintDebug`; verified baseline: `0 errors, 171 warnings, 1 hint`).

---

## 3. Architecture

### Module & Data Flow Diagram

```text
+------------------------------------------------------------------------------+
|                            MainActivity (Edge-to-Edge)                        |
|  - Applies FLAG_SECURE (SecurityManager)                                     |
|  - Captures ACTION_SEND (text/plain) & internal hisaab:// URIs               |
+--------------------------------------+---------------------------------------+
                                       |
                                       v
+------------------------------------------------------------------------------+
|                       HisaabApp (Root Shell & Gates)                         |
|  1. Onboarding Gate (!onboarding_completed -> OnboardingScreen)              |
|  2. Vault Lock Gate (isLocked -> BiometricLockScreen + RecoverySetNewPin)    |
|  3. AdaptiveScaffold (Compact: Floating GlassNavBar+FAB | Med/Exp: Rail)     |
|  4. GlobalErrorBannerHost (LocalHisaabBanner) + Pending Deep Link Dispatcher |
+-------------------+--------------------------------------+-------------------+
                    |                                      |
                    v                                      v
+---------------------------------------+   +----------------------------------+
|   Navigation Compose (HisaabNavGraph) |   |   Background / System Surfaces   |
|  - Collects Flows per destination     |   |  - 6 Glance Widgets (AppWidget)  |
|  - Screens: Home, Karz, Plans,        |   |  - PrayerAlarmReceiver / Worker  |
|    Settings + 20 sub-routes         |   |  - FinanceReminderWorker         |
+-------------------+-------------------+   |  - SystemEventReceiver (Boot/TZ) |
                    |                       +----------------+-----------------+
                    v                                        |
+---------------------------------------+                    |
|             ViewModels                |                    |
|  - HisaabViewModel (AndroidViewModel) |                    |
|  - PrayerViewModel (AndroidViewModel) |                    |
|  - DiagnosticsViewModel               |                    |
+-------------------+-------------------+                    |
                    |                                        |
                    v                                        v
+------------------------------------------------------------------------------+
|                       Data Layer (Repositories & Stores)                      |
|  - HisaabRepository (1,791-line facade delegating to specialized stores):     |
|    * KarzLedgerRepository    * KametiZakatRepository                         |
|    * GoalsNeedsRepository    * AppPreferencesStore (SharedPrefs: hisaab_prefs)|
|  - DueRepository (unified Debt/Installment/Recurring/Reminder queries)       |
|  - PrayerRepository + RoomSettingsStore (app_setting KV table)               |
+--------------------------------------+---------------------------------------+
                                       |
              +------------------------+------------------------+
              v                                                 v
+-------------------------------+               +------------------------------+
|  Pure-Kotlin Core Engines     |               |    Room SQLite Database v6   |
|  (core/ package — zero UI):   |               |  - 26 @Entity tables         |
|  - Money / PkrFormatter       |               |  - 5 DAOs (HisaabDao,        |
|  - BankMessageParser          |               |    PrayerDao, SettingDao,    |
|  - Nisab/Kameti/Karz/NetWorth |               |    TemplateDao, GoalDao)     |
|  - PrayerCalculator / Qibla   |               |  - MIGRATION_4_5 & _5_6      |
|  - BackupCrypto / Manager     |               +------------------------------+
|  - CsvWriter / StatementExp.  |
|  - DatabaseSelfCheck          |
+-------------------------------+
```

### Key Architectural Patterns
- **Single-Activity MVVM + Repository Facade:** `HisaabRepository` acts as the primary facade injected into `HisaabViewModel`, internally delegating domain logic to `KarzLedgerRepository`, `KametiZakatRepository`, `GoalsNeedsRepository`, and `AppPreferencesStore`.
- **Pure-Kotlin Domain Engines (`core/`):** Financial calculations (`NetWorthCalculator`, `SpendingInsightsCalculator`, `BudgetPaceCalculator`, `SmartAlertEngine`, `KarzCalculator`, `KametiCalculator`, `NisabCalculator`, `InstallmentSplitter`, `Money`), SMS parsing (`BankMessageParser`), CSV/PDF export (`CsvWriter`, `StatementExporter`), backup crypto (`BackupCrypto`), and astronomical prayer math (`PrayerCalculator`, `HijriDate`, `Qibla`, `SalahTrackerEngine`) are decoupled from Compose UI for fast JVM testing.
- **Integer Paisa Arithmetic & Double-Entry Discipline:** All currency values are stored as signed/unsigned `Long` paisa (`100 paisa = Rs 1`). Transfers write paired debit/credit `TransactionEntity` rows sharing a UUID `transferId` and are deduplicated visually in `HisaabRepository.transactionsWithDetails`.
- **Entry Points:**
  - App UI root: `app/src/main/java/com/example/MainActivity.kt` → `com.example.ui.HisaabApp`
  - Navigation graph: `app/src/main/java/com/example/ui/navigation/HisaabNavGraph.kt` (`NavScreen.Home` start destination)
  - Database singleton: `HisaabDatabase.getInstance(context)`
  - Background entry points: `SystemEventReceiver`, `PrayerAlarmReceiver`, `PrayerTopUpWorker`, `PrayerRescheduleWorker`, `FinanceReminderWorker`, `WidgetRefreshWorker`, plus 6 `GlanceAppWidgetReceiver` subclasses.

---

## 4. Features (Current)

### 4.1 Onboarding & First-Launch Seeding
- **Summary:** 3-step guided setup creating the user's starting wallet/balance, appearance theme, and optional prayer city before entering the main dashboard.
- **User-Facing Behavior:** Users pick/customize a primary wallet and opening balance, choose Light/Dark/AMOLED appearance, optionally pick a Pakistani/global prayer city, or tap Skip (`onboarding_completed = true`).
- **Files Involved:** `ui/screens/OnboardingScreen.kt`, `ui/HisaabApp.kt`, `ui/viewmodel/HisaabViewModel.kt`, `data/repository/HisaabRepository.kt`, `res/drawable/img_onboarding_welcome_1797418232497.jpg`.
- **Data / APIs:** `accounts`, `categories`, `txn_template` starter presets (`hisaab_seeded_v2` in `hisaab_prefs`), `app_setting` (prayer city), `RoomSettingsStore`.
- **Edge Cases & Limitations:** Re-running onboarding requires *Settings → Vault Reset* (`eraseVaultAndReset()`); only one onboarding account is created via `upsertOnboardingAccount`, though additional wallets can be added in Settings.
- **Status:** ✅ Working

### 4.2 Home Dashboard, Scoped Wallets & Customization
- **Summary:** Modular financial & daily overview with hero balance card, horizontal wallet switcher, quick actions/presets, alerts, prayer preview, budgets, needs, goals, upcoming dues, and recent activity.
- **User-Facing Behavior:** Users view Total Balance vs. Available After Reserved funds, tap a wallet chip to scope the hero card and recent transactions (tap `"All ×"` to clear), long-press/tap wallet detail sheet (`WalletDetailSheet`) to pin/edit/reconcile/audit a wallet, toggle privacy masking (`₨ •••••`), use starter presets or saved templates, act on or dismiss smart alerts, and reorder/hide home cards in `HomeCustomizeSheet`.
- **Files Involved:** `ui/screens/home/HomeScreen.kt` (`RedesignedHomeScreen`), `HomeTopBar.kt`, `BalanceHeroCard.kt`, `AccountsRow.kt`, `WalletDetailSheet.kt`, `QuickActionsRow.kt`, `QuickPresetsRow.kt`, `SmartAlertsCard.kt`, `UpcomingCard.kt`, `BudgetsCard.kt`, `MonthSummaryCard.kt`, `NeedsPreviewCard.kt`, `SavingsGoalsPreviewCard.kt`, `RecentTransactionsCard.kt`, `HomeCustomizeSheet.kt`, `core/finance/{HomeDashboardConfig,SmartAlertEngine,BudgetPaceCalculator,WalletActivityCalculator}.kt`.
- **Data / APIs:** `HisaabViewModel` flows (`totalBalancePaisa`, `remainingBalancePaisa`, `accountsWithBalances`, `monthlySummary`, `transactions`, `pendingRecurringItems`, `activeNeeds`, `budgetProgressList`, `savingsGoals`, `topTemplates`, `smartAlerts`, `homeLayoutConfig`, `pinnedWalletIds`, `pinnedPlanRoutes`, `accountAuditLogs`), `PrayerViewModel.state`.
- **Edge Cases & Limitations:** When scoped to a single wallet, hero `Income`/`Spent` metrics compute a rolling 30-day window (`LocalDate.now().minusDays(30)`) in `HomeScreen.kt` rather than the calendar-month aggregate used when unscoped; `Reserved` amounts are global, not wallet-scoped (`heroRemainingBalance == selectedAccount.balancePaisa` when scoped).
- **Status:** ✅ Working

### 4.3 Transactions, Custom Keypad, Templates & Multi-Receipt Attachments
- **Summary:** Fast expense, income, and paired inter-wallet transfer entry/editing with custom numeric keypad, `#tag` chips, saved templates, smart category suggestions, and multi-photo receipts.
- **User-Facing Behavior:** Users enter amounts on an inline 12-key `NumericKeypad`, pick Expense/Income/Transfer, choose wallet(s) and category (with history-first `CategorySuggestionEngine` hints), add `#tags` in notes, save/reuse/archive quick templates, attach multiple receipt photos via zero-permission Android Photo Picker (`PickVisualMedia`), and inspect/duplicate/edit/delete (with Snackbar Undo) or convert any transaction into a recurring rule in `TransactionDetailScreen`.
- **Files Involved:** `ui/screens/AddTransactionScreen.kt`, `TransactionDetailScreen.kt`, `ui/components/{NumericKeypad,ReceiptViewerDialog,TransactionDetailDialog,TransactionRow}.kt`, `core/finance/{CategorySuggestionEngine,TransactionTagCodec}.kt`, `core/receipt/ReceiptPathMigrator.kt`, `data/repository/HisaabRepository.kt`.
- **Data / APIs:** `transactions`, `receipt_attachments`, `txn_template`, `audit_log`, `filesDir/receipts/`.
- **Edge Cases & Limitations:** Multi-receipt count is capped in repository logic (see `Phase6TransactionsImportTest`); receipts rely on internal relative filenames inside `filesDir/receipts/` (legacy absolute paths are migrated at startup by `ReceiptPathMigrator`). Submitting saves is guarded by an `isSaving` flag until Room commits.
- **Status:** ✅ Working

### 4.4 Ledger, Search, Batch Actions, Bank Message Import & Statement Export
- **Summary:** Full searchable transaction ledger with `"More Filters"` sheet, batch tagging/deletion, offline bank/wallet message parser (`ACTION_SEND` or paste), and CSV/PDF statement generation.
- **User-Facing Behavior:** Users search by note/category/wallet/`#tag`, filter by transaction type, timeframe, wallet, category, and tag via `GlassBottomSheet`, multi-select rows to batch-tag or batch-delete (with undo), paste or share (`ACTION_SEND text/plain`) Pakistani bank/JazzCash/Easypaisa/SadaPay/NayaPay SMS alerts with duplicate detection and custom regex rules (`CustomBankRule`), and export filtered CSV (UTF-8 BOM + formula-safe) or paginated PDF statements.
- **Files Involved:** `ui/screens/LedgerScreen.kt`, `ui/components/{ImportBankMessageDialog,StatementExportDialog}.kt`, `core/sms/BankMessageParser.kt`, `core/export/{CsvWriter,StatementExporter}.kt`, `data/repository/AppPreferencesStore.kt`.
- **Data / APIs:** `transactions`, `import_fingerprint`, `hisaab_prefs` (`custom_bank_rules_json`), `cacheDir/statements/` shared via `FileProvider`.
- **Edge Cases & Limitations:** Strictly zero `READ_SMS`/`RECEIVE_SMS` permissions—requires manual paste or Android Share Sheet; custom bank rule regexes rely on user-supplied patterns (`Pattern.compile` wrapped in `runCatching` inside `BankMessageParser`).
- **Status:** ✅ Working

### 4.5 Karz (Bidirectional Money & Item/Service Debt Ledger)
- **Summary:** Track money lent (*I Gave*) or borrowed (*I Took*) alongside physical items/services (`DebtKind.ITEM_SERVICE`), installments, partial repayments, write-offs, and shareable PNG debt slips.
- **User-Facing Behavior:** Users create money or item/service debts with optional due date, phone number, item quantity/unit/estimated value, and optional wallet cash impact (`recordCashMovement`), view summary gauges & direction/kind filters in `KarzScreen`, inspect full `debt_events` history in `DebtDetailScreen`, record repayments or additional advances (with partial item quantity tracking & proportional paisa math), split balances into weekly/monthly `karz_installment` schedules, reschedule due dates, settle/write off with reason, view per-person aggregated history (`KarzPersonHistoryDialog`), and export/share 3 PNG slip types (`REMINDER`, `REPAYMENT_RECEIPT`, `FINAL_SETTLEMENT`).
- **Files Involved:** `ui/screens/KarzScreen.kt`, `AddKarzScreen.kt`, `DebtDetailScreen.kt`, `ui/screens/debt/{DebtDetailSections,DebtCashDialogs,DebtManagementDialogs,KarzPersonHistoryDialog}.kt`, `ui/karz/{KarzSlipGenerator,KarzSlipPreviewDialog}.kt`, `ui/charts/KarzLiabilityGauge.kt`, `core/finance/KarzCalculator.kt`, `core/money/InstallmentSplitter.kt`, `data/repository/KarzLedgerRepository.kt`, `res/drawable/img_empty_karz_emerald_1797419572586.jpg`.
- **Data / APIs:** `debts`, `debt_events`, `karz_installment`, `transactions`, `user_reminder`, `audit_log`.
- **Edge Cases & Limitations:** Item/service debts default cash-movement tracking off so lending goods doesn't distort cash wallet balances unless toggled on. Proportional quantity notes encode metadata inline via `[qty:...]` tags inside `debt_events.note`.
- **Status:** ✅ Working

### 4.6 Kameti (Rotating Savings Committees / BC)
- **Summary:** Manage multi-member rotating committees (*BC/Kameti*), installment schedules, member rosters, partial/late/skipped/missed contributions, and payout receipt.
- **User-Facing Behavior:** Users configure committee name, member count, contribution amount, cadence (weekly, monthly, or custom day interval), turn index (`myPayoutInstallment`), and member roster; record full or partial installment payments (optionally debiting a wallet and attaching a receipt); reschedule, mark skipped/missed; pause/resume/complete committees; and claim the lump-sum payout to a wallet.
- **Files Involved:** `ui/screens/KametiScreen.kt`, `ui/screens/kameti/KametiDialogsAndRows.kt`, `core/finance/KametiCalculator.kt`, `data/repository/KametiZakatRepository.kt`.
- **Data / APIs:** `kameti`, `kameti_contribution`, `kameti_payout`, linked `transactions`, `receipts/`.
- **Edge Cases & Limitations:** Custom interval days, member roster names, and contribution receipt paths are serialized via encoded markers in `kameti.note` and `kameti_contribution.note` (`KametiCalculator`) rather than dedicated SQL columns to keep Room schema v6 unchanged. `kameti_contribution` and `kameti_payout` use `ForeignKey.RESTRICT`, so deletion requires cleanup in repository methods.
- **Status:** ✅ Working

### 4.7 Zakat Estimator & Charity Log
- **Summary:** Offline Gold/Silver *Nisab* calculator with Hawl check, immutable calculation snapshots, and *Zakat/Sadqah/Fitrana/Khairat* disbursement tracking.
- **User-Facing Behavior:** Users enter cash/savings, gold/silver weights & user-supplied market rates per gram, receivables, investments, and short-term liabilities, confirm *Hawl*, pick Gold (`87.48g`) or Silver (`612.36g`) standard, save immutable snapshots, and log planned or paid charity disbursements (optionally debiting a wallet and linking to a Zakat calculation to track remaining obligation progress).
- **Files Involved:** `ui/screens/ZakatScreen.kt`, `ui/screens/zakat/{ZakatCalculatorSection,CharityLogSection}.kt`, `core/zakat/{NisabCalculator,ZakatProgressCalculator}.kt`, `data/repository/KametiZakatRepository.kt`.
- **Data / APIs:** `zakat_calculation`, `charity_record`, `transactions`, `accounts`.
- **Edge Cases & Limitations:** Gold/silver rates are strictly user-entered offline (no live commodity API).
- **Status:** ✅ Working

### 4.8 Savings Jars, Wishlist ("What I Need"), Net Worth & Spending Insights
- **Summary:** Dedicated savings jars, purchase wishlist that converts to expenses/goals, net-worth breakdown, and multi-chart spending analytics.
- **User-Facing Behavior:**
  - *Savings Goals (`SavingsGoalsScreen`):* Create target jars with optional target date, contribute/withdraw (optionally deducting from/returning to a wallet), archive jars, and view milestone progress.
  - *Wishlist & Needs (`NeedsScreen`):* Log items to buy (`expectedPricePaisa`, `whereToGet`, `externalUrl`, `note`), mark done, archive/clear done, convert a need directly into a Savings Goal, or execute `"Buy Now"` (`buyNeed`) to record an expense and mark the item done atomically.
  - *Net Worth (`NetWorthScreen`):* Inspect Liquid Assets + Receivables + Deducted/Virtual Savings − Payables − Zakat obligations.
  - *Spending Insights (`SpendingInsightsScreen`):* Filter by period/wallet, inspect Canvas donut (`ClayDonutChart`) and bar (`ClayBarChart`) breakdowns by category and `#tag`, and tap slices/tags to drill straight into the filtered `LedgerScreen`.
- **Files Involved:** `ui/screens/{SavingsGoalsScreen,NeedsScreen,NetWorthScreen,SpendingInsightsScreen}.kt`, `ui/charts/{ClayDonutChart,ClayBarChart}.kt`, `core/finance/{NetWorthCalculator,SpendingInsightsCalculator}.kt`, `data/repository/GoalsNeedsRepository.kt`, `res/drawable/img_empty_goals_1797418232835.jpg`.
- **Data / APIs:** `savings_goal`, `goal_entry`, `needs`, `accounts`, `transactions`, `debts`, `zakat_calculation`.
- **Edge Cases & Limitations:** Deducted vs. virtual savings jar attribution relies on `#savings-jar` tag detection on transactions (`NetWorthCalculator`, `Phase6WalletsTest`); `NeedsScreen` URLs are plain text fields without an external browser launcher in `NeedsScreen` (keeping external surface minimal).
- **Status:** ✅ Working

### 4.9 Plans Workspace, Global Search, Bill Splitter & Quick Calculators
- **Summary:** Categorized launcher hub with search, pinned favorites, and recently used tools, plus global cross-entity search and 3 offline financial utilities.
- **User-Facing Behavior:** Users browse 11 tools in `PlansHubScreen`, filter by keyword or *Pinned*, pin tools to appear on both Plans and Home, open `GlobalSearchScreen` to search transactions/debts/kametis/needs simultaneously, split group bills in `BillSplitterScreen` (with equal/custom shares and automatic Karz debt creation for unpaid shares + optional my-share expense), or run Loan/EMI Markup, Goal Target, and Discount+Tax calculators in `QuickCalculatorScreen` (with 1-tap handoff to Add Karz, Log Expense, Create Goal, or Bill Splitter).
- **Files Involved:** `ui/screens/{PlansHubScreen,GlobalSearchScreen,BillSplitterScreen,QuickCalculatorScreen}.kt`, `core/finance/{BillSplitterCalculator,FinancialCalculators}.kt`, `res/drawable/img_plans_workspace_hero_1797419571455.jpg`.
- **Data / APIs:** `AppPreferencesStore` (`pinned_plan_routes`, `recent_plan_routes`), `HisaabRepository`, `debts`, `transactions`, `kameti`, `needs`.
- **Edge Cases & Limitations:** `BillSplitterScreen` defaults all participants equally until edited; `Export Statements` tile opens `StatementExportDialog` directly as a modal rather than pushing a separate route.
- **Status:** ✅ Working

### 4.10 Dues Calendar, Recurring Rules & Daily Finance Reminders
- **Summary:** Unified calendar/timeline of upcoming and overdue obligations paired with manual-confirm recurring rules and optional morning notifications.
- **User-Facing Behavior:** Users inspect `DuesCalendarScreen` across debts, karz installments, pending recurring occurrences, and custom reminders (`UserReminderEntity`); confirm (`confirmRecurringPayment`) or skip recurring bills (never auto-posted silently); add/toggle/delete custom reminders; and configure daily morning notification time and lock-screen privacy (`Show details`) in `WidgetsSettingsScreen`.
- **Files Involved:** `ui/screens/DuesCalendarScreen.kt`, `ui/components/AddRecurringRuleDialog.kt`, `core/dues/DueModels.kt`, `core/finance/android/FinanceReminderWorker.kt`, `data/repository/DueRepository.kt`.
- **Data / APIs:** `recurring_rules`, `recurring_occurrences`, `debts`, `karz_installment`, `user_reminder`, `app_setting` (`finance.reminder.*`), `WorkManager`, `POST_NOTIFICATIONS` (API 33+).
- **Edge Cases & Limitations:** Recurring rules require explicit confirmation (`confirmRecurringPayment`) rather than silent background deductions; `DuesCalendarScreen` navigates to `Settings` for editing `RECURRING_OCCURRENCE` rule definitions (`HisaabNavGraph`).
- **Status:** ✅ Working

### 4.11 Prayer Times, Mosques, Qibla, Hijri Calendar & Salah Tracker
- **Summary:** Zero-GPS offline astronomical prayer timetable, mosque *jamaat* manager, true-north Qibla bearing, Sehri/Iftar windows, 5-prayer daily tracker, and exact/inexact prayer alarms.
- **User-Facing Behavior:** Users select from curated Pakistani/world cities (`PrayerCities`) or manually enter latitude/longitude, configure calculation method (Karachi / Umm al-Qura / MWL / ISNA / Egypt), Hanafi/Shafi *Asr* juristic method, per-prayer minute offsets, and Hijri day adjustment; add/edit multiple mosques with per-prayer `FIXED` or `AFTER_START` *jamaat* rules and effective dates; inspect 7-day timetable (`WeekSheet`), Hijri month & Sehri/Iftar fasting card, static true-north Qibla bearing + Kaaba distance (`QiblaCard`), track daily 5 prayers + streak (`SalahTrackerEngine`); and enable start/*jamaat* notifications (`PrayerAlarmScheduler`).
- **Files Involved:** `ui/prayer/{PrayerScreen,PrayerSettingsScreen,PrayerViewModel,PrayerUi,NextPrayerCard,QiblaCard,CityPicker,MosqueEditorSheet,WeekSheet}.kt`, `ui/prayer/components/{PrayerTimetableSections,PrayerExtrasCards}.kt`, `core/prayer/*`, `core/prayer/android/{NotificationChannels,PrayerAlarmReceiver,PrayerAlarmScheduler,PrayerRescheduleWorker,PrayerTopUpWorker,SystemEventReceiver}.kt`, `res/drawable/{img_prayer_sanctuary_hero_1797419572144.jpg,img_empty_kameti_prayer_1797418231726.jpg}`.
- **Data / APIs:** `mosque`, `mosque_jamaat`, `app_setting` (`prayer.*`, `salah.*`), `prayer_alarm_codes` SharedPreferences, `AlarmManager`, `WorkManager`.
- **Edge Cases & Limitations:** Intentionally requests zero GPS or compass sensor permissions—`QiblaCard` instructs users to align manually with an external compass/phone compass; `SCHEDULE_EXACT_ALARM` falls back gracefully to inexact alarms when denied on Android 12+ and links to OEM battery/alarm settings.
- **Status:** ✅ Working

### 4.12 Home Screen Glance Widgets
- **Summary:** 6 Jetpack Glance widgets exposing prayer, balance/budget, dues, shopping needs, and 1-tap quick-add shortcuts with per-widget privacy masking.
- **User-Facing Behavior:** Users preview, configure theme (`AUTO` / `LIGHT` / `AMOLED`), toggle Hijri display, compact layout, and privacy masks (`showAmounts`, `showDueNames`, `showNeedNames`), force-refresh, or pin widgets (`NextPrayer`, `TodayPrayers`, `Needs`, `Dues`, `QuickAdd`, `BalanceBudget`) directly from `WidgetsSettingsScreen`.
- **Files Involved:** `widget/{HisaabWidgets,WidgetData,WidgetActions,WidgetColors,NextPrayerWidget,TodayPrayersWidget,NeedsWidget,DuesWidget,QuickAddWidget,BalanceBudgetWidget}.kt`, `ui/screens/WidgetsSettingsScreen.kt`, `res/xml/widget_*_info.xml`, `res/layout/widget_preview_*.xml`.
- **Data / APIs:** `HisaabDatabase`, `PrayerRepository`, `RoomSettingsStore` (`widget.*`), `WorkManager` (`WidgetRefreshWorker`), internal `hisaab://` deep links via `PendingIntent`.
- **Edge Cases & Limitations:** Launcher widget pinning (`AppWidgetManager.requestPinAppWidget`) requires Android 8.0+ and launcher support; `WidgetsSettingsScreen` reads/writes `RoomSettingsStore` directly via `HisaabDatabase.getInstance(context)` rather than a ViewModel.
- **Status:** ✅ Working

### 4.13 Vault Security, Encrypted Backups & Self-Check Diagnostics
- **Summary:** PBKDF2 PIN + `BIOMETRIC_STRONG` lock, `FLAG_SECURE`, AES-256-GCM `.hisaab` backups (26 tables + receipts), and read-only DB integrity diagnostics with previewed repairs.
- **User-Facing Behavior:** Users configure a 4–6 digit Vault PIN, optional `BIOMETRIC_STRONG` unlock, and `FLAG_SECURE` screen-capture protection in Settings; unlock via `BiometricLockScreen` (with exponential lockout and offline **Forgot PIN?** recovery via Biometric reset or 2-step `RESET` destructive vault wipe); export/restore passphrase-encrypted `.hisaab` ZIP archives or plain JSON backups (`BackupDialogs`, `RestoreDataDialog`); and run `DiagnosticsScreen` scans to inspect findings and confirm optional repairs (`DatabaseSelfCheck`).
- **Files Involved:** `ui/security/{SecurityManager,BiometricLockScreen,RecoverySetNewPinDialog}.kt`, `ui/screens/{SettingsScreen,DiagnosticsScreen,DesignSystemCatalogueScreen}.kt`, `ui/screens/settings/{SettingsSectionCards,SettingsAppearanceCard,SettingsDataSections,SettingsVaultPinDialog}.kt`, `ui/viewmodel/DiagnosticsViewModel.kt`, `ui/components/{BackupDialogs,RestoreDataDialog}.kt`, `core/backup/{BackupCrypto,BackupManager,DatabaseBackupHelper}.kt`, `core/diagnostics/DatabaseSelfCheck.kt`, `res/drawable/img_vault_shield_seal_1797419573046.jpg`.
- **Data / APIs:** `hisaab_security_prefs` (`vault_pin_hash`, lockout timestamps), `BiometricPrompt`, `FileProvider`, all 26 Room tables + `filesDir/receipts/`.
- **Edge Cases & Limitations:** Room SQLite (`hisaab_database.db`) itself is intentionally standard unencrypted SQLite (documented in `docs/SECURITY_AND_PRIVACY.md` and `DiagnosticsScreen`); PIN hashes use 210,000 PBKDF2-HMAC-SHA256 iterations and `.hisaab` backups use 310,000 iterations + AES-256-GCM.
- **Status:** ✅ Working

---

## 5. UI / UX

### Screen-by-Screen Inventory

| Route / Entry | Composable / Screen File | Role | Nav Chrome Visible? |
|---|---|---|---|
| Gate 1 (First Run) | `OnboardingScreen` (`ui/screens/OnboardingScreen.kt`) | 3-step wallet, theme & city setup | No |
| Gate 2 (Locked) | `BiometricLockScreen` (`ui/security/BiometricLockScreen.kt`) | PIN + Biometric lock + lockout + recovery | No (overlay) |
| `home` | `RedesignedHomeScreen` (`ui/screens/home/HomeScreen.kt`) | Main customizable financial & prayer dashboard | Yes (Bar/Rail + FAB) |
| `karz` | `KarzScreen` (`ui/screens/KarzScreen.kt`) | Money & item/service debt ledger + summary | Yes |
| `plans` | `PlansHubScreen` (`ui/screens/PlansHubScreen.kt`) | Categorized tool launcher, search, pins & recents | Yes |
| `settings` | `SettingsScreen` (`ui/screens/SettingsScreen.kt`) | Vault, appearance, wallets, categories, recurring, backups | Yes |
| `add?...` | `AddTransactionScreen` (`ui/screens/AddTransactionScreen.kt`) | Create/edit expense, income, transfer + keypad | No |
| `transaction_detail/{txId}` | `TransactionDetailScreen` (`ui/screens/TransactionDetailScreen.kt`) | View/edit/delete/duplicate/tag/receipts | No |
| `ledger?...` | `LedgerScreen` (`ui/screens/LedgerScreen.kt`) | Filtered transaction list, batch actions, SMS import, export | No |
| `add_karz/{direction}?...` | `AddKarzScreen` (`ui/screens/AddKarzScreen.kt`) | Create money or item/service debt | No |
| `debt_detail/{debtId}` | `DebtDetailScreen` (`ui/screens/DebtDetailScreen.kt`) | Repayments, advances, installments, slips, write-off | No |
| `kameti` | `KametiScreen` (`ui/screens/KametiScreen.kt`) | Rotating committee circles, turns, payouts | No |
| `zakat` | `ZakatScreen` (`ui/screens/ZakatScreen.kt`) | Nisab estimator + charity log | No |
| `goals` | `SavingsGoalsScreen` (`ui/screens/SavingsGoalsScreen.kt`) | Savings jars & contributions | No |
| `net_worth` | `NetWorthScreen` (`ui/screens/NetWorthScreen.kt`) | Assets vs. liabilities & virtual jars | No |
| `insights` | `SpendingInsightsScreen` (`ui/screens/SpendingInsightsScreen.kt`) | Donut & bar charts + drill-down | No |
| `bill_splitter?...` | `BillSplitterScreen` (`ui/screens/BillSplitterScreen.kt`) | Split group bill & generate Karz entries | No |
| `calculators` | `QuickCalculatorScreen` (`ui/screens/QuickCalculatorScreen.kt`) | EMI/markup, Goal, Discount+Tax tools | No |
| `needs` | `NeedsScreen` (`ui/screens/NeedsScreen.kt`) | Shopping wishlist + "Buy Now" expense | No |
| `dues` | `DuesCalendarScreen` (`ui/screens/DuesCalendarScreen.kt`) | Unified upcoming/overdue timeline & reminders | No |
| `search` | `GlobalSearchScreen` (`ui/screens/GlobalSearchScreen.kt`) | Cross-entity search (tx, debts, kametis, needs) | No |
| `prayer` | `PrayerScreen` (`ui/prayer/PrayerScreen.kt`) | Daily times, mosque jamaat, Qibla, Hijri, Salah tracker | No |
| `prayer_settings` | `PrayerSettingsScreen` (`ui/prayer/PrayerSettingsScreen.kt`) | City/coords, Fiqh method, offsets, alarm controls | No |
| `widgets` | `WidgetsSettingsScreen` (`ui/screens/WidgetsSettingsScreen.kt`) | Live previews, widget theme/privacy, pinning, daily reminder | No |
| `diagnostics` | `DiagnosticsScreen` (`ui/screens/DiagnosticsScreen.kt`) | Self-check scan, repair confirmation, posture report | No |
| `design_catalogue` | `DesignSystemCatalogueScreen` (`ui/screens/DesignSystemCatalogueScreen.kt`) | Debug-only (`BuildConfig.DEBUG`) Glass component showcase | No |

### Component Library & Design System ("Frosted Emerald / Hisaab Glass")
- **Glass Primitives (`ui/components/GlassSurface.kt`, `HisaabChrome.kt`, `HisaabSheet.kt`):**
  - `GlassSurface`, `GlassCard` (`Modifier.hisaabGlass()` with directional rim gradient `borderHighlight` → `borderEdge` → `borderShadow` and spring press scale + haptics)
  - `GlassTopBar`, `GlassBottomSheet`, `GlassDialog` (`usePlatformDefaultWidth = false`, max `560.dp`, scrollable content + `FlowRow` actions), `GlassButton`, `GlassIconButton`, `GlassInput`, `GlassFilterRow` / `GlassFilterChip`, `GlassProgress` / `GlassCircularProgress`, `GlassChartContainer`, `GlassEmptyState`, `GlassSnackbar`, `GlassNavigationBar` / `GlassNavigationRail`.
  - Legacy `Clay*` / `Hisaab*` wrappers (`ClaySurface.kt`, `ClayButton.kt`, `ClayEmptyState.kt`) delegate cleanly to the `Glass*` primitives for backward compatibility.
- **Atmosphere Backdrop (`GlassAtmosphereBackdrop` in `ui/theme/HisaabGlass.kt`):** Soft emerald + gold ambient glow behind the root `AdaptiveScaffold`; automatically degrades to solid canvas in AMOLED mode or when `reduceTransparency` is enabled.

### Color Palette, Typography & Spacing (`ui/theme/HisaabColors.kt`, `HisaabType.kt`, `HisaabDimens.kt`)

#### Base Emerald Noor Tokens (`HisaabColors.kt`)

| Token | Light (`HisaabLight`) | Dark (`HisaabDark`) | AMOLED (`HisaabAmoled`) |
|---|---|---|---|
| `canvas` | `#F5F6F3` | `#101512` | `#000000` |
| `surface` | `#FFFFFF` | `#171E1A` | `#0A0F0C` |
| `surfaceRaised` | `#FCFDFA` | `#202923` | `#131B16` |
| `surfaceSunken` | `#E7EDE8` | `#0A0E0B` | `#050806` |
| `ink` | `#131B16` | `#EEF3EF` | `#EEF3EF` |
| `inkSecondary` | `#3B4D43` | `#C0CEC4` | `#C0CEC4` |
| `outline` / `outlineStrong` | `#C8D6CC` / `#9EB3A5` | `#2D3A32` / `#475B4E` | `#222E27` / `#394D41` |
| `primary` / `onPrimary` | `#176B4B` / `#FFFFFF` | `#A4D7BE` / `#072E1E` | `#A4D7BE` / `#072E1E` |
| `primaryContainer` / `on` | `#D1ECE0` / `#073623` | `#164734` / `#D6F3E4` | `#164734` / `#D6F3E4` |
| `accent` / `onAccent` | `#D7AD55` / `#211700` | `#D7AD55` / `#231800` | `#D7AD55` / `#231800` |
| `heroTop` → `heroBottom` | `#176B4B` → `#0C422D` | `#195840` → `#0D3022` | `#144633` → `#081F16` |
| `income` / `expense` | `#1A875F` / `#C9403C` | `#28A879` / `#E46D69` | `#28A879` / `#E46D69` |
| `transfer` / `debt` | `#2764C7` / `#1E3A8A` | `#6497E8` / `#E3B866` | `#6497E8` / `#E3B866` |
| `committee` / `charity` / `prayer` | `#6D28D9` / `#047857` / `#0F6B51` | `#C4A8EE` / `#7CD4B2` / `#7CCBD6` | `#C4A8EE` / `#7CD4B2` / `#7CCBD6` |
| `warning` / `error` / `success` | `#AD6809` / `#C62828` / `#1A875F` | `#E5A845` / `#F2B8B5` / `#28A879` | `#E5A845` / `#F2B8B5` / `#28A879` |

- **Accent Presets (`AccentPreset`):** `EMERALD_NOOR` (`#176B4B`), `AMBER_SAFFRON` (`#B8740E`), `SLATE_INDIGO` (`#33499E`), `TERRACOTTA_CLAY` (`#A6462F`), plus Android 12+ optional Wallpaper Colors (`useWallpaperColors`) passed through `harmonizeWithDynamicScheme()` with WCAG contrast guards (`>= 4.5:1` for `ink` and `inkSecondary` against `canvas`/`surface`/`raised`, `>= 3.0:1` for `primary`/`accent`).
- **Typography (`HisaabType.kt`):**
  - `DisplayFontFamily`: `res/font/plus_jakarta_sans.ttf` (`displayLarge` `44.sp`, `displayMedium` `34.sp`, `headlineLarge..titleSmall`)
  - `BodyFontFamily`: `res/font/inter.ttf` (`bodyLarge` `16.sp`, `bodyMedium` `14.sp`, `bodySmall` `12.sp`, `labelLarge..Small`)
  - `AmountStyle` (`tnum` tabular numerals enforced): `hero` (`40.sp` Plus Jakarta Sans Bold), `large`/`card` (`24.sp`), `row` (`16.sp` Inter SemiBold), `small` (`13.sp`).
- **Spacing, Radii & Sizes (`HisaabDimens.kt`):**
  - `Space`: `xs=4.dp`, `s=8.dp`, `m=12.dp`, `l=16.dp`, `xl=24.dp`, `xxl=32.dp`, `xxxl=48.dp`
  - `Radius`: `s=12.dp`, `m=16.dp`, `l=20.dp`, `xl=28.dp`, `pill=999.dp`
  - `Elev`: `card=3.dp`, `raised=6.dp`, `sheet=12.dp`
  - `Sizes`: `minTouch=48.dp`, `fab=64.dp`, `navBar=72.dp`, `topBar=56.dp`, `maxFormWidth=640.dp`, `maxContentWidth=1200.dp`, `maxDialogWidth=560.dp`

### Layout Patterns, Navigation & Responsiveness
- **Navigation Model (`NavScreen.kt`, `AdaptiveScaffold.kt`, `HisaabApp.kt`):** 4 top-level tabs (`Home`, `Debts`/`Karz`, `Plans`, `Settings`) + `+` FAB on `Home` (on `Compact` portrait) or `NavigationRail` header FAB (on `Medium`/`Expanded` or short landscape screens). Bottom bar automatically hides on all 20 secondary sub-routes (19 release + `design_catalogue` in debug).
- **Responsive Breakpoints (`WindowClass.kt`):** Container-based `ProvideContainerWindowDimensions` (`BoxWithConstraints`) drives `WindowClass.Compact` (<600dp), `Medium` (600–839dp), and `Expanded` (>=840dp), alongside `isShortHeight()`.
  - `HomeScreen` switches from single-column `LazyColumn` (`Compact`) to 2-column `LazyVerticalGrid` (`Medium`/`Expanded`).
  - `PlansHubScreen` switches grid columns `2` → `3` → `4` across `Compact` / `Medium` / `Expanded`.
  - Root content container is capped at `widthIn(max = 1040.dp)` in `HisaabApp.kt`.
  - `ListDetailPane.kt` (`ui/navigation/`) provides two-pane adaptation on `Expanded` screens and is wired into `LedgerScreen.kt` + `TransactionDetailScreen`.

### Animations, Accessibility & Look and Feel
- **Animations (`Motion.kt`, `HisaabDimens.kt`, `AnimatedAmountText.kt`, `HisaabNavGraph.kt`):** `FAST=120ms`, `NORMAL=220ms`, `SLOW=360ms`, `pressSpring()` (`0.6f / 900f`), `settleSpring()` (`0.8f / 380f`), `staggeredEntrance` (`40ms` cap 8), `AnimatedAmountText` animated counters, `SuccessCheck` animated checkmark, `shimmer()` loading modifier, and NavHost fade/horizontal slide transitions—all bypassed cleanly when `LocalReduceMotion.current` is true.
- **Haptics (`HisaabHaptics.kt`):** Tactile tick feedback on card/nav presses.
- **Accessibility:** `48.dp` minimum touch targets enforced via `Sizes.minTouch` / `Modifier.heightIn(min = Sizes.minTouch)`, `Glass` contrast verified by `DesignSystemContrastTest` and `GlassDesignSystemTest`, explicit `reduceTransparency` opaque mode and `reduceMotion` mode in Settings, and semantic `testTag`s across screens.
- **Visual Assets (`app/src/main/res/drawable/`):** Custom Nano Banana / Emerald Glass adaptive launcher icon (`img_launcher_emblem_v2.jpg` on `#0B3F29` adaptive background) + 8 bundled raster illustrations/hero art (`img_onboarding_welcome_1797418232497.jpg`, `img_empty_ledger_1797418231367.jpg`, `img_empty_goals_1797418232835.jpg`, `img_empty_kameti_prayer_1797418231726.jpg`, `img_empty_karz_emerald_1797419572586.jpg`, `img_plans_workspace_hero_1797419571455.jpg`, `img_prayer_sanctuary_hero_1797419572144.jpg`, `img_vault_shield_seal_1797419573046.jpg`) + 5 XML vectors (`ic_chai`, `ic_mosque`, `ic_notification`, `ic_launcher_*`).
- **Look and Feel:** Calm, tactile, high-craft financial sanctuary — warm ivory canvas (`#F5F6F3`) or deep pine charcoal (`#101512`) with translucent frosted cards, crisp 1dp rim borders, restrained antique gold (`#D7AD55`) accents, and tabular numerals.

---

## 6. Data & State

### Room SQLite Database (`HisaabDatabase` v6, `app/src/main/java/com/example/data/database/HisaabDatabase.kt`)
- **Database Name:** `hisaab_database.db` (`allowMainThreadQueries` disabled in production; `MIGRATION_4_5`, `MIGRATION_5_6`; `.fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)`).
- **DAOs (5):** `HisaabDao`, `PrayerDao`, `SettingDao`, `TemplateDao`, `GoalDao`.

#### Complete 26-Table Schema Inventory

| Table Name | Entity Class | Key Columns & Types |
|---|---|---|
| `accounts` | `AccountEntity` | `id: Long`, `name: String`, `type: AccountType`, `openingBalancePaisa: Long`, `colorHex: String`, `isArchived: Boolean`, `createdAtEpochMs: Long` |
| `categories` | `CategoryEntity` | `id: Long`, `name: String`, `type: CategoryType`, `iconKey: String`, `colorHex: String`, `monthlyLimitPaisa: Long?`, `createdAtEpochMs: Long` |
| `transactions` | `TransactionEntity` | `id: Long`, `type: TransactionType`, `amountPaisa: Long`, `fromAccountId: Long?`, `toAccountId: Long?`, `categoryId: Long?`, `note: String`, `receiptPath: String?`, `recurringOccurrenceId: Long?`, `debtId: Long?`, `sourceType: String?`, `sourceId: Long?`, `transferId: String?`, `reversalOfId: Long?`, `voidedAtEpochMs: Long?`, `dateEpochMs: Long`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `debts` | `DebtEntity` | `id: Long`, `personName: String`, `direction: DebtDirection`, `originalPrincipalPaisa: Long`, `kind: DebtKind`, `itemDescription: String`, `itemQuantity: Double?`, `itemUnit: String`, `estimatedValuePaisa: Long?`, `dateEpochMs: Long`, `dueDateEpochMs: Long?`, `description: String`, `phoneNumber: String`, `notes: String`, `status: DebtStatus`, `linkedAccountId: Long?`, `isInterestEnabled: Boolean`, `interestRatePercent: Double`, `settledAtEpochMs: Long?`, `writtenOffReason: String?`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `debt_events` | `DebtEventEntity` | `id: Long`, `debtId: Long` (FK CASCADE), `type: DebtEventType`, `amountPaisa: Long`, `dateEpochMs: Long`, `note: String`, `accountId: Long?`, `transactionId: Long?`, `receiptPath: String?`, `createdAtEpochMs: Long` |
| `karz_installment` | `KarzInstallmentEntity` | `id: Long`, `debtId: Long` (FK RESTRICT), `number: Int`, `totalCount: Int`, `dueDateEpochDay: Long`, `scheduledPaisa: Long`, `paidPaisa: Long`, `status: InstallmentStatus`, `note: String` |
| `needs` | `NeedEntity` | `id: Long`, `name: String`, `expectedPricePaisa: Long?`, `whereToGet: String`, `externalUrl: String`, `note: String`, `isDone: Boolean`, `createdAtEpochMs: Long`, `doneAtEpochMs: Long?` |
| `recurring_rules` | `RecurringRuleEntity` | `id: Long`, `title: String`, `type: TransactionType`, `amountPaisa: Long`, `accountId: Long`, `categoryId: Long`, `frequency: RecurringFrequency`, `startDateEpochMs: Long`, `nextDueEpochMs: Long`, `isActive: Boolean`, `note: String`, `createdAtEpochMs: Long` |
| `recurring_occurrences` | `RecurringOccurrenceEntity` | `id: Long`, `ruleId: Long`, `occurrenceDateEpochMs: Long`, `status: OccurrenceStatus`, `transactionId: Long?`, `createdAtEpochMs: Long` |
| `reserved_amounts` | `ReservedAmountEntity` | `id: Long`, `title: String`, `amountPaisa: Long`, `targetDateEpochMs: Long?`, `note: String`, `isActive: Boolean`, `createdAtEpochMs: Long` |
| `receipt_attachments` | `ReceiptAttachmentEntity` | `id: Long`, `transactionId: Long`, `localRelativePath: String`, `mimeType: String`, `fileSizeBytes: Long`, `createdAtEpochMs: Long` |
| `category_budget` | `CategoryBudgetEntity` | `id: Long`, `categoryId: Long`, `monthKey: String`, `limitPaisa: Long` |
| `audit_log` | `AuditLogEntity` | `id: Long`, `createdAtEpochMs: Long`, `entityType: String`, `entityId: Long`, `action: String`, `amountPaisa: Long?` |
| `user_reminder` | `UserReminderEntity` | `id: Long`, `title: String`, `dateEpochDay: Long`, `done: Boolean` |
| `import_fingerprint` | `ImportFingerprintEntity` | `id: Long`, `fingerprint: String` (unique), `transactionId: Long`, `createdAtEpochMs: Long` |
| `kameti` | `KametiEntity` | `id: Long`, `name: String`, `memberCount: Int`, `contributionPaisa: Long`, `cadence: KametiCadence`, `startDateEpochDay: Long`, `totalInstallments: Int`, `myPayoutInstallment: Int`, `expectedPayoutPaisa: Long?`, `status: KametiStatus`, `note: String`, `archived: Boolean`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `kameti_contribution` | `KametiContributionEntity` | `id: Long`, `kametiId: Long` (FK RESTRICT), `installmentIndex: Int`, `dueDateEpochDay: Long`, `expectedPaisa: Long`, `paidPaisa: Long`, `status: ContributionStatus`, `lastPaidDateEpochDay: Long?`, `note: String` |
| `kameti_payout` | `KametiPayoutEntity` | `id: Long`, `kametiId: Long` (FK RESTRICT, unique), `expectedDateEpochDay: Long`, `expectedPaisa: Long?`, `receivedPaisa: Long?`, `receivedDateEpochDay: Long?`, `status: PayoutStatus`, `transactionId: Long?` |
| `charity_record` | `CharityRecordEntity` | `id: Long`, `category: CharityCategory`, `customCategoryName: String?`, `recipientName: String`, `amountPaisa: Long`, `status: CharityStatus`, `plannedDateEpochDay: Long?`, `paidDateEpochDay: Long?`, `accountId: Long?`, `transactionId: Long?`, `zakatCalculationId: Long?`, `note: String` |
| `zakat_calculation` | `ZakatCalculationEntity` | `id: Long`, `createdAtEpochMs: Long`, `label: String`, `standard: String`, `weightMgUsed: Long`, `ratePerGramPaisa: Long`, `rateEnteredDateEpochDay: Long`, `rateSource: String`, `nisabThresholdPaisa: Long`, `eligibleWealthPaisa: Long`, `zakatPayablePaisa: Long`, `nisabReached: Boolean`, `hawlConfirmedByUser: Boolean`, `assumptionsJson: String`, `note: String` |
| `mosque` | `MosqueEntity` | `id: Long`, `name: String`, `area: String`, `note: String`, `isPrimary: Boolean`, `sortOrder: Int`, `archived: Boolean`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `mosque_jamaat` | `MosqueJamaatEntity` | `id: Long`, `mosqueId: Long` (FK CASCADE), `prayer: String`, `mode: String`, `fixedMinute: Int?`, `offsetMinutes: Int?`, `effectiveFromEpochDay: Long` |
| `app_setting` | `AppSettingEntity` | `key: String` (PK), `value: String` |
| `txn_template` | `TxnTemplateEntity` | `id: Long`, `label: String`, `type: String`, `amountPaisa: Long?`, `accountId: Long?`, `categoryId: Long?`, `note: String`, `sortOrder: Int`, `useCount: Int`, `lastUsedEpochMs: Long`, `archived: Boolean` |
| `savings_goal` | `SavingsGoalEntity` | `id: Long`, `name: String`, `targetPaisa: Long`, `targetEpochDay: Long?`, `createdAtEpochMs: Long`, `archived: Boolean` |
| `goal_entry` | `GoalEntryEntity` | `id: Long`, `goalId: Long` (FK CASCADE), `amountPaisa: Long`, `epochDay: Long`, `note: String` |

### Local Storage, Preferences & File Paths
- **`SharedPreferences` (`hisaab_prefs` via `AppPreferencesStore`):** Onboarding/seeding flags (`onboarding_completed`, `hisaab_seeded_v2`), theme/motion/transparency (`theme_mode`, `amoled_mode`, `accent_preset`, `use_wallpaper_colors`, `reduce_motion`, `reduce_transparency`), `privacy_mode`, `home_layout_config`, `dismissed_alert_ids`, `pinned_plan_routes`, `recent_plan_routes`, `pinned_wallet_ids`, `custom_bank_rules_json`, `last_backup_epoch_ms`.
- **`SharedPreferences` (`hisaab_security_prefs` via `SecurityManager`):** `vault_pin_hash`, `vault_pin_length`, `lock_enabled`, `biometric_enabled`, `flag_secure_enabled`, `failed_pin_attempts`, `lockout_until_epoch_ms` (excluded from Android OS backup/transfer).
- **`SharedPreferences` (`prayer_alarm_codes`):** Pending alarm request-code registry.
- **App Sandbox Files (`res/xml/file_paths.xml`):**
  - `filesDir/receipts/` — Receipt images imported via `PickVisualMedia` (`FileProvider` authority `${applicationId}.fileprovider`).
  - `filesDir/exports/` — Encrypted `.hisaab` & JSON backup staging.
  - `cacheDir/statements/` — Exported CSV & PDF statements.
- **OS Backup Exclusions:** Both `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` explicitly exclude `hisaab_security_prefs.xml`, `hisaab_prefs.xml`, `prayer_alarm_codes.xml`, `hisaab_database.db*`, `receipts`, and `exports`, alongside `android:allowBackup="false"` in `AndroidManifest.xml`.

### Internal Deep Links, Receivers & Workers (Zero Network APIs)
- **Internal URIs (`hisaab://`, handled in `HisaabApp.dispatchDeepLink`, NOT exported via `<intent-filter>`):** `hisaab://home`, `hisaab://add/{income|transfer|karz|expense}`, `hisaab://karz`, `hisaab://kameti`, `hisaab://zakat`, `hisaab://prayer(/settings)`, `hisaab://plans`, `hisaab://goals`, `hisaab://search`, `hisaab://needs`, `hisaab://dues`, `hisaab://ledger`, `hisaab://widgets`, `hisaab://diagnostics`, `hisaab://networth`, `hisaab://splitter`, `hisaab://insights`, `hisaab://calculators`, `hisaab://settings`.
- **Share Sheet Ingestion:** `MainActivity` accepts `ACTION_SEND` (`text/plain`), stores `pendingSharedText`, and opens `hisaab://ledger` (once unlocked & onboarded).
- **BroadcastReceivers & Workers:** `PrayerAlarmReceiver` (`exported=false`), `SystemEventReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, `TIME_SET`), `PrayerTopUpWorker`, `PrayerRescheduleWorker`, `FinanceReminderWorker`, `WidgetRefreshWorker`, and 6 `AppWidget` receivers.

### Auth & Permissions Model
- **Vault Auth (`SecurityManager`):** Salted PBKDF2-HMAC-SHA256 (`210,000` iterations, 16-byte `SecureRandom` salt, constant-time comparison) for 4–6 digit PINs; no default `"1234"` PIN; exponential persistent lockout (`5 -> 30s`, `8 -> 2m`, `10+ -> 10m`) with wall-clock rollback guard; `BIOMETRIC_STRONG` on Android 11+ (API 30+); 15-second monotonic `elapsedRealtime()` background lock grace window; offline recovery via Biometrics (forces new PIN dialog) or 2-step `RESET` destructive wipe (`eraseVaultAndReset()`).
- **Permissions (`AndroidManifest.xml`):**
  - `USE_BIOMETRIC`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`
  - `POST_NOTIFICATIONS` (runtime-requested on Android 13+)
  - **Explicitly forbidden by `verifyManifestPermissions`:** `INTERNET`, `READ_SMS`, `RECEIVE_SMS`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `CAMERA`, `USE_EXACT_ALARM`.

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- **JDK:** 11+ (`JavaVersion.VERSION_11` in `app/build.gradle.kts`)
- **Android SDK:** `compileSdk = 36.1`, `targetSdk = 36`, `minSdk = 24` (`ANDROID_SDK_ROOT` set in environment; **do NOT create `local.properties`**)
- **Gradle:** Wrapper `./gradlew` (`gradle/wrapper/gradle-wrapper.properties` targets Gradle `9.3.1`) or system `gradle` CLI

### Setup & Verification Commands

```bash
# 1. Verify merged manifests contain zero forbidden permissions
./gradlew verifyManifestPermissions --console=plain

# 2. Run all 39 JVM unit & offline Robolectric test suites (212 tests; no emulator/ADB needed)
./gradlew :app:testDebugUnitTest --console=plain

# 3. Assemble debug APK (output: app/build/outputs/apk/debug/app-debug.apk)
./gradlew :app:assembleDebug --console=plain

# 4. Run Android Lint checks (output: app/build/reports/lint-results-debug.html)
./gradlew :app:lintDebug --console=plain

# 5. Build release APK/AAB (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD env vars)
./gradlew :app:assembleRelease
```

*(Note: System `gradle` can be substituted for `./gradlew` if needed. In offline/containerized environments, Robolectric resolves SDK 36 android-all artifacts from the local Maven/Gradle caches. Release signing uses `KEYSTORE_PATH` / `${rootDir}/my-upload-key.jks`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables.)*

### Deployment Posture
- Target: Standard Android APK/AAB distribution (Google Play compliant permission footprint: zero storage, location, camera, SMS, or internet permissions; Android Photo Picker for images).
- ProGuard/R8 shrinking (`isMinifyEnabled`) is currently `false` in `app/build.gradle.kts` (`dependenciesInfo.includeInApk = false`, `includeInBundle = true`).

---

## 8. Conventions & Code Style

- **Formatting (`.editorconfig`):**
  - `charset = utf-8`, `end_of_line = lf`, trailing newline on
  - Kotlin / Gradle KTS / Java: `indent_size = 4`, `max_line_length = 120`, `ij_kotlin_allow_trailing_comma = false`
  - XML / JSON / TOML: `indent_size = 2`
- **Package & File Organization:**
  - `core/<domain>/` — Pure-Kotlin business logic (`*Calculator.kt`, `*Engine.kt`, `*Parser.kt`); Android wrappers under `core/<domain>/android/`
  - `data/model/` — Room entities (`*Entity.kt`) and UI projections (`Models.kt`, `DebtWithDetails.kt`)
  - `data/database/` — Room DB, TypeConverters, DAOs (`*Dao.kt`)
  - `data/repository/` — Repositories and stores (`*Repository.kt`, `*Store.kt`)
  - `ui/screens/` — Top-level screens (`*Screen.kt`), with complex screens decomposed into sub-packages (`home/`, `debt/`, `kameti/`, `settings/`, `zakat/`, `ui/prayer/components/`)
  - `ui/theme/` — All color hex constants, typography, dimension tokens, and glass styling
- **UI & Naming Conventions:**
  - Never hardcode `Color(0x...)` in UI code outside `ui/theme/` (verified: 0 violations in `app/src/main/java/`). Use `HisaabTheme.colors` and `HisaabTheme.glass`.
  - Keep primary interactive controls tagged with `Modifier.testTag("snake_case_name")` and minimum touch target `Sizes.minTouch` (`48.dp`).
  - Use `Long` paisa variables suffixed with `Paisa` (`amountPaisa`, `outstandingPaisa`, `openingBalancePaisa`) and epoch timestamps suffixed with `EpochMs` or `EpochDay`.
- **Import Ordering:** `⚠️ UNCLEAR — verify` (`.editorconfig` configures charset, line length, indentation, and trailing commas only, with no explicit Kotlin import-order rule).
- **Commit / Branch Conventions:** `⚠️ UNCLEAR — verify` (workspace has no `.git` metadata directory).

---

## 9. Known Issues, TODOs & Tech Debt

### TODO / FIXME / HACK Comments
- `grep -rnI "TODO\|FIXME\|HACK\|XXX" app/src/` → **0 matches** across all source and test files.

### Verified Rough Edges, Incomplete Cleanups & Tech Debt
1. **Large Monolithic Source Files Remain:**
   - `data/repository/HisaabRepository.kt` (**1,791 lines**) — still houses core transaction, ledger, backup, and seeding logic alongside delegation.
   - `ui/viewmodel/HisaabViewModel.kt` (**1,546 lines**) — single ViewModel owning nearly all finance flows and intents.
   - `ui/screens/kameti/KametiDialogsAndRows.kt` (**1,516 lines**), `ui/screens/AddTransactionScreen.kt` (**1,414 lines**), `ui/screens/LedgerScreen.kt` (**1,299 lines**), `core/backup/DatabaseBackupHelper.kt` (**1,122 lines**), `ui/navigation/HisaabNavGraph.kt` (**1,119 lines**).
2. **Direct Database Access Outside ViewModel (`ui/screens/WidgetsSettingsScreen.kt:92-93`):** Calls `HisaabDatabase.getInstance(context)` and instantiates `RoomSettingsStore(db.settingDao())` directly inside the Composable instead of reading/writing via a ViewModel.
3. **Unused Gradle Plugins (`app/build.gradle.kts`):** `secrets` and `google-services` remain declared in `app/build.gradle.kts` even though the app is strictly 100% offline (`firebase-bom` and all Firebase dependencies are commented out).
4. **Compatibility / Dual-API Legacy Surface:**
   - `domain/Money.kt` remains alongside `core/money/Money.kt` + `core/money/PkrFormatter.kt`.
   - Legacy `Clay*` (`ClaySurface.kt`, `ClayButton.kt`, `ClayEmptyState.kt`) wrappers coexist alongside `Glass*` primitives (`GlassSurface.kt`, `HisaabChrome.kt`).
   - `metadata.json` description still carries legacy `"Clay-inspired design"` copy while the UI uses Frosted Emerald Glass.
5. **Inline Encoded Strings in Room Columns:** `KametiCalculator` (`kameti.note` / `kameti_contribution.note` for roster, custom interval days, receipt paths) and `KarzCalculator` (`debt_events.note` for `[qty:...]` partial item quantities) store structured metadata inside free-text `note` columns rather than typed Room columns.
6. **Hardcoded UI Strings, Lint Warnings & Release Shrinking:** Newer UI screens (`PlansHubScreen`, `DiagnosticsScreen`, `WidgetsSettingsScreen`, `KarzScreen`) still contain hardcoded English strings instead of `strings.xml` entries, limiting Urdu/localization readiness; `./gradlew :app:lintDebug` reports `0 errors, 171 warnings, 1 hint` (dominated by `60` `UseKtx`, `28` XML `HardcodedText` in widget previews, `37` dependency/AGP version notices, and `18` `UnusedAttribute`); `app/proguard-rules.pro` has no custom rules and `isMinifyEnabled` is `false` for release builds.
7. **Unverified Physical-Device Behaviors (No ADB/Emulator in Build Container):** Biometric prompt edge cases across OEMs, `FLAG_SECURE` behavior in Recents, `SCHEDULE_EXACT_ALARM` grant UX, and OEM battery-saver suppression of prayer/finance notifications cannot be verified on-device in this headless environment.
8. **Historical Phase Docs Snapshot:** `docs/QA_DEFECTS.md` and parts of `docs/IMPROVEMENT_ROADMAP.md` reflect earlier Phase 0–5 snapshot notes (e.g., pre-Glass palette or v5 counts), whereas `agent.md`, `README.md`, and `CHANGELOG.md` reflect the current codebase.

---

## 10. Open Areas for Improvement

### 🚀 New Feature Ideas
1. **Multi-Language Localization (English & Urdu / Roman Urdu):** Extract remaining hardcoded UI strings into `res/values/strings.xml` and add `values-ur/strings.xml` with RTL layout verification (`android:supportsRtl="true"` is already declared in `AndroidManifest.xml`).
2. **Offline Scheduled Backups Reminder & Export Folder Check:** Add an automated monthly reminder card/notification nudging users to export an encrypted `.hisaab` backup (tracking `last_backup_epoch_ms` already stored in `AppPreferencesStore`).
3. **Interactive Category Budget Envelope Management:** Allow creating/editing/archiving per-month `CategoryBudgetEntity` overrides (`category_budget`) and visual rollover rules directly from `HomeScreen` / `BudgetsCard` instead of only fixed category limits.

### ✨ Existing-Feature Enhancements
4. **Typed Room Migration v7 for Kameti & Karz Metadata:** Move `[qty:...]` item quantities (`KarzCalculator`), Kameti member rosters, custom intervals, and contribution receipt paths (`KametiCalculator`) out of encoded `note` strings into proper nullable Room columns in a `MIGRATION_6_7`.
5. **Wallet-Scoped Reserved Funds & Custom Date Range Analytics:** Allow assigning `ReservedAmountEntity` buckets to specific wallets so the scoped Balance Hero Card shows wallet-level available spend, and add a custom date-range picker to `SpendingInsightsScreen` and `LedgerScreen`.
6. **SMS Bank Rule Tester & Template Library:** Expand `ImportBankMessageDialog` with an interactive "Test Rule" live preview against pasted SMS samples and built-in community regex presets for additional Pakistani microfinance/banking formats.

### 🎨 UI Polish Opportunities
7. **Consolidate Legacy `Clay*` Wrappers onto `Glass*`:** Migrate remaining `ClaySurface` / `ClayButton` / `ClayEmptyState` callers directly onto `Glass*` primitives so compatibility aliases in `ui/components/` and `ui/theme/Color.kt` can be retired.
8. **Responsive Tablet / Foldable List-Detail Rollout:** Extend `ui/navigation/ListDetailPane.kt` (already wired into `LedgerScreen` + `TransactionDetailScreen`) to `KarzScreen` + `DebtDetailScreen` for `WindowClass.Expanded` screens.

### 🧭 UX Flow Improvements
9. **Dedicated Recurring Rules Manager Route:** `DuesCalendarScreen` currently routes `RECURRING_OCCURRENCE` taps to the top of `SettingsScreen`; add a deep-linked recurring rules sheet/screen so users land directly on the rule they tapped.
10. **In-App Quick Backup Verification & Passphrase Strength Meter:** Add a "Verify Backup File" dry-run check in `RestoreDataDialog` (running `BackupCrypto.decrypt` + `BackupJsonValidator.validate` without mutating live data) so users can test `.hisaab` archives safely.

### 🐛 Likely Bug Fixes & Hardening
11. **Lift `WidgetsSettingsScreen` State Into a `WidgetsViewModel`:** Remove direct `HisaabDatabase.getInstance(context)` and `RoomSettingsStore` calls from `WidgetsSettingsScreen.kt` so settings load/refresh reactively and safely survive configuration changes.
12. **Strict `Scoped` Hero Monthly Window Consistency:** Align the 30-day rolling calculation for wallet-scoped `HomeScreen` hero income/spent (`HomeScreen.kt:170-185`) with the calendar-month window used by `monthlySummary` when unscoped so numbers match switching between All Accounts and single-wallet views.

### ⚡ Performance & Code-Quality Wins
13. **Decompose Remaining 1,000+ Line Files:** Split `HisaabRepository.kt` (1,791 lines — extract `BackupRepository` / `LedgerRepository`), `HisaabViewModel.kt` (1,546 lines — extract feature ViewModels or UI state holders), `KametiDialogsAndRows.kt` (1,516 lines), `AddTransactionScreen.kt` (1,414 lines), `LedgerScreen.kt` (1,299 lines), `DatabaseBackupHelper.kt` (1,122 lines), and `HisaabNavGraph.kt` (1,119 lines).
14. **Remove Unused Build Plugins & Enable Release R8:** Strip unused `google-services` and `secrets` plugin declarations from `build.gradle.kts` / `app/build.gradle.kts`, and configure `isMinifyEnabled = true` + explicit ProGuard rules for Room/Moshi before store release.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change... | Look at... |
|---|---|
| App colors, accent presets, contrast harmonization | `app/src/main/java/com/example/ui/theme/HisaabColors.kt` |
| Glass translucency, rim borders, ambient backdrop | `app/src/main/java/com/example/ui/theme/HisaabGlass.kt`, `ui/components/GlassSurface.kt` |
| Typography & tabular numeral styles | `app/src/main/java/com/example/ui/theme/HisaabType.kt`, `app/src/main/res/font/` |
| Spacing, radii, motion durations, breakpoints | `app/src/main/java/com/example/ui/theme/HisaabDimens.kt`, `WindowClass.kt` |
| Adaptive nav bar / navigation rail & FAB | `app/src/main/java/com/example/ui/navigation/AdaptiveScaffold.kt`, `ui/HisaabApp.kt` |
| Screen routes, arguments & deep links | `app/src/main/java/com/example/ui/navigation/NavScreen.kt`, `HisaabNavGraph.kt`, `ui/HisaabApp.kt` |
| App strings & launcher icon | `app/src/main/res/values/strings.xml`, `res/values/ic_launcher_background.xml`, `res/drawable/img_launcher_emblem_v2.jpg` |
| Room entities, DAOs & migrations | `app/src/main/java/com/example/data/database/HisaabDatabase.kt`, `HisaabDao.kt`, `data/model/*` |
| Core financial mutations & invariants | `app/src/main/java/com/example/data/repository/HisaabRepository.kt`, `KarzLedgerRepository.kt`, `KametiZakatRepository.kt`, `GoalsNeedsRepository.kt` |
| SharedPreferences UI/dashboard/rule keys | `app/src/main/java/com/example/data/repository/AppPreferencesStore.kt` |
| Money formatting & integer paisa math | `app/src/main/java/com/example/core/money/Money.kt`, `PkrFormatter.kt`, `domain/Money.kt` |
| Vault PIN hashing, lockout, biometrics & wipe | `app/src/main/java/com/example/ui/security/SecurityManager.kt`, `BiometricLockScreen.kt` |
| Encrypted `.hisaab` backup & JSON restore | `app/src/main/java/com/example/core/backup/BackupCrypto.kt`, `BackupManager.kt`, `DatabaseBackupHelper.kt` |
| Pakistani bank SMS parsing & custom rules | `app/src/main/java/com/example/core/sms/BankMessageParser.kt`, `ui/components/ImportBankMessageDialog.kt` |
| CSV / PDF statement export | `app/src/main/java/com/example/core/export/CsvWriter.kt`, `StatementExporter.kt` |
| Prayer calculations, Qibla, Hijri & alarms | `app/src/main/java/com/example/core/prayer/*`, `core/prayer/android/*`, `ui/prayer/*` |
| Home screen Glance widgets & privacy | `app/src/main/java/com/example/widget/*`, `ui/screens/WidgetsSettingsScreen.kt` |
| Integrity checks & repair tools | `app/src/main/java/com/example/core/diagnostics/DatabaseSelfCheck.kt`, `ui/viewmodel/DiagnosticsViewModel.kt` |
| Permissions guardrail & dependencies | `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml` |

---

## How to Use This Document

Read sections **1–6** for context, then jump to section **10** to pick an improvement area. Use section **7** to run `./gradlew verifyManifestPermissions` and `./gradlew :app:testDebugUnitTest` before and after every change, and keep all edits strictly aligned with the offline-first, zero-network, integer-paisa invariants documented in `docs/FINANCIAL_INVARIANTS.md` and `docs/SECURITY_AND_PRIVACY.md`.
