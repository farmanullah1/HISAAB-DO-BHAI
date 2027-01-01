# Hisaab Do Bhai (حساب دو بھائی) — Codebase Guide for AI Agents

> **Read this first:** This document is a self-contained technical reference for **Hisaab Do Bhai**, an offline-first native Android personal finance, bidirectional debt (`Karz`), committee (`Kameti`), `Zakat`, and Islamic prayer (`Salah`) companion built with Kotlin and Jetpack Compose. Every file path, version, entity, route, color hex code, and test count below was verified directly against the repository on disk.

---

## 1. Project Overview

### Identity & Purpose
- **App Name:** Hisaab Do Bhai (`app_name` in `app/src/main/res/values/strings.xml`, `rootProject.name` in `settings.gradle.kts`, `name` in `metadata.json`)
- **Application ID / Package:** `applicationId = "com.aistudio.hisaab.mkvxtb"`, `namespace = "com.example"` (`app/build.gradle.kts`)
- **One-Line Description:** A 100% offline-first Pakistani personal finance ledger, Karz/Kameti/Zakat manager, and Salah & Mosque companion built on integer `Long` paisa math.
- **Long Description:** Hisaab Do Bhai combines multi-wallet, multi-currency (`fxRateMicros` + dated `fx_rate_snapshots` history with sparklines, CSV export/import, interactive date-scrubbing multi-currency `% change` comparison chart, edit/delete, backdating & clickable stale-rate wallet badges), multi-ledger (*Personal*, *Household*, *Shop* with full rename/icon/color/archive manager, undoable batch transaction moves & wallet moves, and cycle P&L) bookkeeping (Cash, Bank, Mobile Wallets like JazzCash/Easypaisa/SadaPay/NayaPay, Savings, Other) with a Two-Tier Balance (Current vs. Available after wallet-scoped Reserved funds), per-book monthly budgets, book-scoped spending insights & PNG summary cards, and 30/60/90-day cashflow forecasting (with `This Book` / `All Books` scope toggle, Kameti payout delay & bonus inflow What-If scenarios vs. baseline, payday allocation rules, 1-tap bill-rule shortcut, and Home payday-due banner), bidirectional money & item/service debt tracking (*Karz*), rotating savings committees (*Kameti*), Gold/Silver *Nisab* *Zakat* calculation, year-over-year Nisab comparison chart & charity logging, a Ramadan/Fitrana/Qada prayer planner (with 30-day Roza/Taraweeh/Charity checklist, 30-Juz Khatam tracker, multi-year Hijri archive comparison, and shareable single-year + year-over-year Emerald-and-Gold PNG summary cards), a receipt vault & warranty expiry tracker (with `ACTIVE`/`CLAIMED`/`REPLACED`/`EXPIRED` claim status, multiline service-log notes, `7`/`14`/`30`-day alert lead times, warranty inventory CSV export, PNG warranty claim card, in-app warranty PDF packet preview with downsampled page thumbnails & export, and 1-tap info copy), CSV bank statement import with saved book/wallet-bound mapping profiles, configurable recurring bill drift alerts (`5%`/`10%`/`15%`/`25%`, default `15%`) with 1-tap rule amount update, repeated-merchant bill suggestions & SHA-256 deduplication, undoable batch category reassignment, live review-queue badge count & inline 1-tap category picker for uncategorized ledger rows, recurring payment reminders, custom-cycle spending insights & CSV/PDF statement exports, passphrase-encrypted AES-256-GCM backups (with direct reminder deep link, `schemaVersion = 11`, optional `"preferences"` payload) across backed-up Room tables plus receipt attachments, offline astronomical prayer times with custom mosque *jamaat* schedules, Qibla bearing, static app shortcuts, and 7 Glance home-screen widgets.
- **Problem It Solves / Target Users:** Everyday Pakistani individuals, households, and informal shop/peer circles who track PKR and foreign-currency cash, mobile wallets, *udhaar/karz*, *kameti* committees, warranties, and daily *namaz* timings—without internet access, bank-account linking, SMS-read permissions, cloud accounts, ads, or trackers.
- **Current Stage:** Feature-complete **MVP / Pre-Production** (Room schema v`15` with 39 entities and non-destructive `MIGRATION_4_5`→`MIGRATION_14_15`, backup `schemaVersion = 11` with optional embedded `"preferences"`, `LedgerInvariantChecker`, backup dry-run gate, trilingual EN / Urdu RTL / Roman Urdu localization with full `<plurals>` support and 100% `AutoMirrored` directional icons, Frosted Emerald Glass UI with **Deep Customization Studio V1 & V2** (8-tab searchable studio, hex/RGB builder + WCAG contrast check, custom tabs/indicators/FAB, per-screen layouts & swipes, 12 saved presets), adaptive tablet `ListDetailPane` on both Ledger & Karz, PBKDF2 600k backup crypto, release R8 shrinking enabled, **336 main `.kt` files**, and **67 test suites / 330 `@Test` methods**).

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
│   ├── proguard-rules.pro                           # R8/ProGuard keep rules (isMinifyEnabled = true, isShrinkResources = true in release)
│   ├── schemas/com.example.data.database.HisaabDatabase/
│   │   ├── 5.json                                   # Exported Room v5 schema
│   │   ├── 6.json                                   # Exported Room v6 schema
│   │   ├── 7.json                                   # Exported Room v7 schema (typed Karz/Kameti/overdraft cols)
│   │   ├── 8.json                                   # Exported Room v8 schema (scoped reserves & rollover budgets)
│   │   └── 15.json                                  # Exported Room v15 schema (current; 9.json–14.json absent in container snapshot)
│   └── src/
│       ├── androidTest/java/com/example/            # Default Android instrumentation template (not run headless)
│       ├── main/
│       │   ├── AndroidManifest.xml                  # Permissions, MainActivity (ACTION_SEND, shortcuts), Receivers, 7 Widgets, FileProvider
│       │   ├── java/com/example/                    # Kotlin source files (v20)
│       │   │   ├── MainActivity.kt                  # Single edge-to-edge ComponentActivity + FLAG_SECURE + Intent capture
│       │   │   ├── core/                            # Pure-Kotlin domain engines, accounting, CSV (+ recurring & drift detector), SafeToSpendCalculator, BudgetRebalanceValidator, PhysicalAssetCalculator, SubscriptionAnalyticsEngine, KarzAgingCalculator, PartyStatementRenderer, AutoCategoryMatcher, SplitAllocationValidator, GoalPaceProjector, MonthlyTrendComparator, SnapshotComparator, KarzReceiptPngRenderer, FX history/import, PDF/PNG/CSV warranty exports, Zakat comparator, preferences/ (CustomizationModels, DeepCustomizationModels), i18n, crypto, shortcuts, alarms
│       │   │   ├── data/                            # Room DB v15, 39 Entities, 5 DAOs, Repositories (incl. PhysicalAssetsRepository, SubscriptionLogRepository, SmartRulesRepository, TransactionSplitsRepository, AccountManagement, RecurringBudget, LedgerBook, FxReceipt, ForecastScenario, V9Features facade, HisaabSeedHelper, HisaabFlowBuilders) & Prefs stores (AppPreferencesStore, CustomizationPreferencesStore)
│       │   │   ├── ui/                              # Compose UI: Glass Theme (incl. applyCustomThemeOverrides, ComfortPresets), Components (incl. ReceiptThumbnailCache, PhysicalAssetsSection, SubscriptionAnalyticsCard, RebalanceEnvelopeDialog), Split Navigation, Charts (incl. KarzRepaymentTrendChart, MultiCurrencyTrendChart & ZakatHistoryComparisonChart), ViewModels (incl. PreferencesViewModel, WidgetsViewModel), Screens (incl. SafeToSpendCard, KarzAgingAndStatement, settings/ Studio cards), Security
│       │   │   └── widget/                          # 7 Jetpack Glance home-screen widgets + WidgetRefreshWorker
│       │   └── res/                                 # 12 optimized Emerald Glass img_*.jpg assets (276 KB total in drawable-nodpi/), 10 XML vectors (incl. Pakistani category icons), shortcuts.xml, Noto Naskh Arabic/Plus Jakarta Sans/Inter TTFs, EN/UR/ur-Latn strings & plurals
│       └── test/java/com/example/                   # 67 JUnit4 / Robolectric test suites, 330 @Test methods (incl. CustomizationStudioTest, V20FeaturesTest, DatabaseMigration14To15Test)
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
| **Persistence** | Room SQLite (`runtime`, `ktx`, `compiler`) | `2.7.0` | Current schema v`15` (39 entities, 5 DAOs); KSP `2.3.5` codegen; schemas `5.json`–`8.json`, `15.json` present in `app/schemas/` |
| **Concurrency** | Kotlinx Coroutines (`core`, `android`, `test`) | `1.10.2` | `StateFlow` + `collectAsStateWithLifecycle()` (`lifecycle` `2.8.7`) |
| **Background Work** | WorkManager (`work-runtime-ktx`) | `2.10.0` | Prayer alarm top-up/reschedule, daily dues notifications, widget updates |
| **Home Widgets** | Jetpack Glance AppWidget | `1.1.1` | 7 `GlanceAppWidget` receivers + `WidgetRefreshWorker` |
| **Serialization** | `org.json.JSONObject` (manual) | Built-in | Moshi dependencies are commented out; `BackupSchemaEncoder`, `BackupSchemaDecoder`, `PreferencesPresetCodec`, and `DeepCustomizationCodec` use `org.json.JSONObject` |
| **Build Toolchain** | AGP / Gradle / Desugaring | AGP `9.1.1` / Gradle `9.3.1` / `desugar_jdk_libs` `2.1.5` | `core-ktx` `1.18.0`, KSP `2.3.5` |
| **Testing** | JUnit4 + Robolectric + Compose UI Test | `4.13.2` / `4.16.1` / `1.6.1` | 67 suites, 330 `@Test` methods; all unit/UI tests run on JVM without ADB |

### Build, Styling, State & Services Summary
- **Unused Template Plugins/Catalog Entries:** `secrets` and `google-services` plugins (plus Moshi, Firebase, Retrofit, OkHttp, Coil, CameraX, DataStore, and Play Location dependencies) are **commented out / removed** in `build.gradle.kts` and `app/build.gradle.kts`.
- **Backend / Network / AI Services:** **None.** The app is 100% offline. `INTERNET` is explicitly prohibited by the custom Gradle task `verifyManifestPermissions` in `app/build.gradle.kts`. (`metadata.json` contains `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` only as a required AI Studio platform manifest capability; zero Gemini or HTTP calls exist in code.)
- **Styling & Localization:** Custom **Frosted Emerald Glass ("Hisaab Glass")** design system layered over Material 3 (`ui/theme/HisaabColors.kt`, `HisaabGlass.kt`, `HisaabType.kt`, `HisaabDimens.kt`, `HisaabAppTheme.kt`) with bundled local `.ttf` fonts (`plus_jakarta_sans.ttf`, `inter.ttf`, and `noto_naskh_arabic.ttf` for Urdu), plus user-configurable Glass intensity, UI density, and font scaling presets. Live runtime language switching supports **English (`values/`)**, **Urdu RTL (`values-ur/`)**, and **Roman Urdu (`values-b+ur+Latn/`)** with matching `<plurals>` resources via `core/i18n/AppLanguage.kt` & `LocaleHelper.kt`.
- **State Management & Routing:** Single-Activity MVVM (`HisaabViewModel` delegating to repositories/stores, `PrayerViewModel`, `WidgetsViewModel`, `DiagnosticsViewModel`) using `MutableStateFlow` / `combine` / `stateIn(SharingStarted.WhileSubscribed(5000))` and split route files (`HisaabNavGraph.kt`, `CoreNavRoutes.kt`, `FinanceToolsNavRoutes.kt`, `SettingsPrayerNavRoutes.kt`).
- **Linting & Formatting:** `.editorconfig` + Android Lint (`./gradlew :app:lintDebug`; verified: **`0 errors`, `44 warnings`, `1 hint`**).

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
|  - Collects Flows per destination     |   |  - 7 Glance Widgets (AppWidget)  |
|  - Screens: Home, Karz, Plans,        |   |  - Static App Shortcuts (4)      |
|    Settings + 23 sub-routes         |   |  - PrayerAlarmReceiver / Worker  |
+-------------------+-------------------+   |  - FinanceReminderWorker         |
                    |                       |  - SystemEventReceiver (Boot/TZ) |
                    v                       +----------------+-----------------+
+---------------------------------------+                    |
|             ViewModels                |                    |
|  - HisaabViewModel (AndroidViewModel) |                    |
|  - PrayerViewModel (AndroidViewModel) |                    |
|  - DiagnosticsViewModel               |                    |
|  - WidgetsViewModel                   |                    |
+-------------------+-------------------+                    |
                    |                                        |
                    v                                        v
+------------------------------------------------------------------------------+
|                       Data Layer (Repositories & Stores)                      |
|  - HisaabRepository (1,198-line facade delegating to specialized stores):      |
|    * AccountManagementRepository * KarzLedgerRepository                       |
|    * KametiZakatRepository       * GoalsNeedsRepository                       |
|    * TransactionLedgerRepository * HisaabBackupRepository                     |
|    * RecurringBudgetRepository   * V9FeaturesRepository                       |
|    * HisaabSeedHelper            * HisaabFlowBuilders                         |
|    * AppPreferencesStore (hisaab_prefs)                                       |
|    * CustomizationPreferencesStore (studio_* JSON + scalar keys)              |
|  - DueRepository (unified Debt/Installment/Recurring/Reminder queries)       |
|  - PrayerRepository + RoomSettingsStore (app_setting KV table)               |
+--------------------------------------+---------------------------------------+
                                       |
              +------------------------+------------------------+
              v                                                 v
+-------------------------------+               +------------------------------+
|  Pure-Kotlin Core Engines     |               |    Room SQLite Database v15  |
|  (core/ — zero UI):           |               |  - 39 @Entity tables         |
|  - LedgerInvariantChecker     |               |  - 5 DAOs (HisaabDao,        |
|  - Money / Format / FX / Cycle|               |    PrayerDao, SettingDao,    |
|  - CashflowForecast / Payday  |               |    TemplateDao, GoalDao)     |
|  - FxRateHistory / Books      |               |  - MIGRATION_4_5 .. _14_15   |
|  - BankMsg + CsvStatementPrsr |               +------------------------------+
|  - CsvRecurringDetector+Drift |
|  - BudgetEnvelope / HeroCalc  |
|  - Nisab/Kameti/Karz/NetWorth |
|  - Prayer / Fitrana / Qibla   |
|  - RamadanArchiveComparator   |
|  - BackupCrypto/Health/DryRun |
|  - CsvWriter / StmtExp / PNG  |
|  - RamadanSummary+Archive PNG |
|  - WarrantyClaim / PdfPacket  |
|  - AppLanguage / DateDisplay  |
|  - QuietHours / QuickActions  |
|  - AppShortcuts / SelfCheck   |
+-------------------------------+
```

### Key Architectural Patterns
- **Single-Activity MVVM + Repository Facade:** `HisaabRepository` acts as the primary facade injected into `HisaabViewModel`, internally delegating domain logic to `AccountManagementRepository`, `RecurringBudgetRepository`, `KarzLedgerRepository`, `KametiZakatRepository`, `GoalsNeedsRepository`, `TransactionLedgerRepository`, `HisaabBackupRepository`, `V9FeaturesRepository` (slim facade over `LedgerBookRepository`, `FxReceiptRepository`, and `ForecastScenarioRepository`), `HisaabSeedHelper`, `HisaabFlowBuilders`, and `AppPreferencesStore`.
- **Pure-Kotlin Domain Engines (`core/`):** Financial calculations (`NetWorthCalculator`, `SpendingInsightsCalculator`, `BudgetPaceCalculator`, `BudgetCycleCalculator`, `CashflowForecastEngine`, `PaydayAllocationCalculator`, `SmartAlertEngine`, `KarzCalculator`, `KametiCalculator`, `NisabCalculator`, `InstallmentSplitter`, `Money`, `MoneyFormatConfig`, `CurrencyConverter`), parsing (`BankMessageParser`, `CsvStatementParser`), CSV/PDF/PNG export (`CsvWriter`, `StatementExporter`, `MonthlySummaryPngRenderer`), backup crypto (`BackupCrypto`), formatting/policy (`DateDisplayFormatter`, `QuietHoursPolicy`, `HomeQuickActionSlot`), static shortcuts (`AppShortcuts`), and astronomical prayer math (`PrayerCalculator`, `FastingWindowCalculator`, `FitranaCalculator`, `HijriDate`, `Qibla`, `SalahTrackerEngine`) are decoupled from Compose UI for fast JVM testing.
- **Integer Paisa Arithmetic & Double-Entry Discipline:** All currency values are stored as signed/unsigned `Long` paisa (`100 paisa = Rs 1`). Foreign-currency wallets carry an offline `fxRateMicros: Long` multiplier (`fxRateMicrosSnapshot` recorded on transactions). Transfers write paired debit/credit `TransactionEntity` rows sharing a UUID `transferId` and are deduplicated visually in `HisaabRepository.transactionsWithDetails`.
- **Entry Points:**
  - App UI root: `app/src/main/java/com/example/MainActivity.kt` → `com.example.ui.HisaabApp`
  - Navigation graph: `app/src/main/java/com/example/ui/navigation/HisaabNavGraph.kt` (`NavScreen.Home` start destination)
  - Database singleton: `HisaabDatabase.getInstance(context)`
  - Background entry points: `SystemEventReceiver`, `PrayerAlarmReceiver`, `PrayerTopUpWorker`, `PrayerRescheduleWorker`, `FinanceReminderWorker`, `WidgetRefreshWorker`, plus 7 `GlanceAppWidgetReceiver` subclasses and 4 static launcher shortcuts (`res/xml/shortcuts.xml`).

---

## 4. Features (Current)

### 4.1 Onboarding & First-Launch Seeding
- **Summary:** 3-step guided setup creating the user's starting wallet/balance, appearance theme, and optional prayer city before entering the main dashboard.
- **User-Facing Behavior:** Users pick/customize a primary wallet and opening balance, choose Light/Dark/AMOLED appearance, optionally pick a Pakistani/global prayer city, or tap Skip (`onboarding_completed = true`).
- **Files Involved:** `ui/screens/OnboardingScreen.kt`, `ui/HisaabApp.kt`, `ui/viewmodel/HisaabViewModel.kt`, `data/repository/HisaabRepository.kt`, `res/drawable/img_onboarding_emerald_1797931758062.jpg`.
- **Data / APIs:** `accounts`, `categories`, `txn_template` starter presets (`hisaab_seeded_v2` in `hisaab_prefs`), `app_setting` (prayer city), `RoomSettingsStore`.
- **Edge Cases & Limitations:** Re-running onboarding requires *Settings → Vault Reset* (`eraseVaultAndReset()`); only one onboarding account is created via `upsertOnboardingAccount`, though additional wallets can be added in Settings.
- **Status:** ✅ Working

### 4.2 Home Dashboard, Scoped Wallets & Customization
- **Summary:** Modular financial & daily overview with hero balance card, horizontal wallet switcher, quick actions/presets, alerts, prayer preview, budgets, needs, goals, upcoming dues, and recent activity.
- **User-Facing Behavior:** Users view Total Balance vs. Available After Reserved funds, act on or dismiss a **Payday Due Banner** (`PaydayDueBanner`) when a scheduled payday rule is ready, tap a wallet chip to scope the hero card and recent transactions (tap `"All ×"` to clear), tap wallet detail sheet (`WalletDetailSheet`) to pin/edit/reconcile/manage wallet-scoped reserves (`ReservedMoneyDialog`) or audit a wallet, toggle privacy masking (`₨ •••••`), use starter presets or saved templates, act on or dismiss smart alerts, and reorder/hide home cards in `HomeCustomizeSheet`.
- **Files Involved:** `ui/screens/home/HomeScreen.kt` (`RedesignedHomeScreen`), `HomeTopBar.kt`, `BalanceHeroCard.kt`, `PaydayDueBanner.kt`, `AccountsRow.kt`, `WalletDetailSheet.kt`, `QuickActionsRow.kt`, `QuickPresetsRow.kt`, `SmartAlertsCard.kt`, `UpcomingCard.kt`, `BudgetsCard.kt`, `MonthSummaryCard.kt`, `NeedsPreviewCard.kt`, `SavingsGoalsPreviewCard.kt`, `RecentTransactionsCard.kt`, `HomeCustomizeSheet.kt`, `ui/components/ReservedMoneyDialog.kt`, `core/finance/{HomeDashboardConfig,SmartAlertEngine,BudgetPaceCalculator,WalletActivityCalculator,PaydayDueEvaluator}.kt`.
- **Data / APIs:** `HisaabViewModel` flows (`totalBalancePaisa`, `remainingBalancePaisa`, `accountsWithBalances`, `monthlySummary`, `transactions`, `pendingRecurringItems`, `activeNeeds`, `budgetProgressList`, `savingsGoals`, `topTemplates`, `smartAlerts`, `homeLayoutConfig`, `pinnedWalletIds`, `pinnedPlanRoutes`, `accountAuditLogs`, `paydayRules`, `snoozedPaydayMonthKeys`), `PrayerViewModel.state`.
- **Edge Cases & Limitations:** Scoped hero `Income`/`Spent` metrics share `HomeHeroMetricsCalculator` with a persisted Calendar Month / Rolling 30-day window toggle, and wallet-scoped `ReservedAmountEntity` buckets (`accountId` nullable in Room v8) are managed directly from `WalletDetailSheet` → `ReservedMoneyDialog(initialAccountId)`. Monthly category envelopes (`BudgetsCard`) support rollover carryover & per-month overrides via `BudgetEnvelopeCalculator`.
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
- **User-Facing Behavior:** Users search by note/category/wallet/`#tag`, filter by transaction type, timeframe (including **Custom** From/To date range picker), wallet, category, tag, and **Review Queue toggles (`Uncategorized` and `Missing Receipt`)** via `GlassBottomSheet`, see inline PKR-equivalent captions on non-PKR rows (`LedgerRow`, `TransactionDetailScreen`), multi-select rows to batch-tag, **batch-reassign category with Snackbar Undo** (`BatchCategoryDialog` restoring exact prior `txId -> categoryId` mappings, atomic, matches `CategoryType` → `TransactionType`, skips transfers/voided, writes `TXN_BATCH` audit log), **batch-move between ledger books** (moving paired transfer legs atomically with an audit log entry), or batch-delete (with undo), tap empty-state `"Import CSV"` or `"Receipt Vault"` shortcuts, paste or share (`ACTION_SEND text/plain`) Pakistani bank/wallet alerts using **6 built-in `BankRulePresets` templates** (Easypaisa, JazzCash, SadaPay, NayaPay, Meezan Bank, UBL/HBL Bill) and an interactive **"Test Rule with Sample SMS"** live preview sandbox, and export filtered CSV or paginated PDF statements.
- **Files Involved:** `ui/screens/LedgerScreen.kt`, `ui/screens/ledger/{LedgerFilterStateHolder,LedgerComponents}.kt`, `ui/components/{ImportBankMessageDialog,StatementExportDialog}.kt`, `core/sms/{BankMessageParser,BankRulePresets}.kt`, `core/export/{CsvWriter,StatementExporter}.kt`, `data/repository/{AppPreferencesStore,V9FeaturesRepository}.kt`.
- **Data / APIs:** `transactions`, `import_fingerprint`, `hisaab_prefs` (`custom_bank_rules_json`), `cacheDir/statements/` shared via `FileProvider`.
- **Edge Cases & Limitations:** Strictly zero `READ_SMS`/`RECEIVE_SMS` permissions—requires manual paste or Android Share Sheet; custom bank rule regexes are validated against ReDoS hazards via `BankMessageParser.validateCustomRegex`.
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
- **Files Involved:** `ui/screens/KametiScreen.kt`, `ui/screens/kameti/{KametiRows,KametiForms,KametiDialogs}.kt`, `core/finance/KametiCalculator.kt`, `data/repository/KametiZakatRepository.kt`.
- **Data / APIs:** `kameti`, `kameti_contribution`, `kameti_payout`, linked `transactions`, `receipts/`.
- **Edge Cases & Limitations:** Room v7 migrated `kameti.memberRosterJson`, `kameti.customIntervalDays`, and `kameti_contribution.receiptRelativePath` into typed SQL columns (`MIGRATION_6_7`). `kameti_contribution` and `kameti_payout` use `ForeignKey.RESTRICT`, so deletion requires cleanup in repository methods.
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
  - *Net Worth (`NetWorthScreen`):* Inspect Liquid Assets + Receivables + Deducted/Virtual Savings − Payables − Zakat obligations, plus an offline **Currency Exposure (Offline FX)** breakdown (`CurrencyExposureCalculator`) and **FX Rate History** card (`FxRateHistoryCalculator`, backed by `fx_rate_snapshots`) showing a `MiniSparkline` trend chart, **multi-currency normalized `% change` comparison chart** (`MultiCurrencyTrendChart` with `30d`/`90d`/`1y`/`All` pills), **CSV import (`OpenDocument`, deduped)** & CSV export (`FileProvider`), edit/delete (with confirmation), backdated snapshot entry (`YYYY-MM-DD`), delta %, implied unrealized PKR holdings impact, and auto-logging whenever a non-PKR wallet rate changes.
  - *Spending Insights (`SpendingInsightsScreen`):* Filter by ledger book (`All Books` / per-book when `>= 2` books exist), period (including **`"Current Cycle"`** honoring `LocalBudgetCycleStartDay` and Custom From/To date pickers), or wallet; inspect Canvas donut (`ClayDonutChart`) and bar (`ClayBarChart`) breakdowns by category and `#tag`, and tap slices/tags to drill straight into the filtered `LedgerScreen`.
- **Files Involved:** `ui/screens/{SavingsGoalsScreen,NeedsScreen,NetWorthScreen,SpendingInsightsScreen}.kt`, `ui/charts/{ClayDonutChart,ClayBarChart,MultiCurrencyTrendChart}.kt`, `core/finance/{NetWorthCalculator,CurrencyExposureCalculator,SpendingInsightsCalculator,FxRateHistoryCalculator}.kt`, `data/repository/GoalsNeedsRepository.kt`, `res/drawable-nodpi/img_empty_sanctuary_emerald_1797931758837.jpg`.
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
- **User-Facing Behavior:** Users inspect `DuesCalendarScreen` across debts, karz installments, pending recurring occurrences, and custom reminders (`UserReminderEntity`); confirm (`confirmRecurringPayment`) or skip recurring bills (never auto-posted silently); manage active/paused rules, edit, delete, or `"Log Now"` in the dedicated `RecurringRulesScreen` (`NavScreen.RecurringRules`); and configure daily morning notification time and lock-screen privacy (`Show details`) in `WidgetsSettingsScreen`.
- **Files Involved:** `ui/screens/{DuesCalendarScreen,RecurringRulesScreen}.kt`, `ui/components/AddRecurringRuleDialog.kt`, `core/dues/DueModels.kt`, `core/finance/android/FinanceReminderWorker.kt`, `data/repository/DueRepository.kt`.
- **Data / APIs:** `recurring_rules`, `recurring_occurrences`, `debts`, `karz_installment`, `user_reminder`, `app_setting` (`finance.reminder.*`), `WorkManager`, `POST_NOTIFICATIONS` (API 33+).
- **Edge Cases & Limitations:** Recurring rules require explicit confirmation (`confirmRecurringPayment`) rather than silent background deductions. Tapping a `RECURRING_OCCURRENCE` in `DuesCalendarScreen` navigates directly to `RecurringRulesScreen`.
- **Status:** ✅ Working

### 4.11 Prayer Times, Mosques, Qibla, Hijri Calendar & Salah Tracker
- **Summary:** Zero-GPS offline astronomical prayer timetable, mosque *jamaat* manager, true-north Qibla bearing, Sehri/Iftar windows, 5-prayer daily tracker, and exact/inexact prayer alarms.
- **User-Facing Behavior:** Users select from curated Pakistani/world cities (`PrayerCities`) or manually enter latitude/longitude, configure calculation method (Karachi / Umm al-Qura / MWL / ISNA / Egypt), Hanafi/Shafi *Asr* juristic method, per-prayer minute offsets, and Hijri day adjustment; add/edit multiple mosques with per-prayer `FIXED` or `AFTER_START` *jamaat* rules and effective dates; inspect 7-day timetable (`WeekSheet`), Hijri month & Sehri/Iftar fasting card, static true-north Qibla bearing + Kaaba distance (`QiblaCard`), track daily 5 prayers + streak (`SalahTrackerEngine`); and enable start/*jamaat* notifications (`PrayerAlarmScheduler`).
- **Files Involved:** `ui/prayer/{PrayerScreen,PrayerSettingsScreen,PrayerViewModel,PrayerUi,NextPrayerCard,QiblaCard,CityPicker,MosqueEditorSheet,WeekSheet}.kt`, `ui/prayer/components/{PrayerTimetableSections,PrayerExtrasCards}.kt`, `core/prayer/*`, `core/prayer/android/{NotificationChannels,PrayerAlarmReceiver,PrayerAlarmScheduler,PrayerRescheduleWorker,PrayerTopUpWorker,SystemEventReceiver}.kt`, `res/drawable/{img_prayer_sanctuary_hero_1797419572144.jpg,img_empty_sanctuary_emerald_1797931758837.jpg}`.
- **Data / APIs:** `mosque`, `mosque_jamaat`, `app_setting` (`prayer.*`, `salah.*`), `prayer_alarm_codes` SharedPreferences, `AlarmManager`, `WorkManager`.
- **Edge Cases & Limitations:** Intentionally requests zero GPS or compass sensor permissions—`QiblaCard` instructs users to align manually with an external compass/phone compass; `SCHEDULE_EXACT_ALARM` falls back gracefully to inexact alarms when denied on Android 12+ and links to OEM battery/alarm settings.
- **Status:** ✅ Working

### 4.12 Home Screen Glance Widgets & Static App Shortcuts
- **Summary:** 7 Jetpack Glance widgets exposing prayer, Salah streak, balance/budget (cycle-aware & format-aware), dues, shopping needs, and 1-tap quick-add shortcuts, plus 4 static launcher shortcuts.
- **User-Facing Behavior:** Users preview, configure theme (`AUTO` / `LIGHT` / `AMOLED`), toggle Hijri display, compact layout, and privacy masks (`showAmounts`, `showDueNames`, `showNeedNames`), force-refresh, or pin widgets (`NextPrayer`, `TodayPrayers`, `Needs`, `Dues`, `QuickAdd`, `BalanceBudget`, `SalahStreak`) directly from `WidgetsSettingsScreen`. Long-pressing the launcher icon exposes 4 voice-free static shortcuts (`add_expense`, `add_income`, `forecast`, `prayer`).
- **Files Involved:** `widget/{HisaabWidgets,WidgetData,WidgetActions,WidgetColors,NextPrayerWidget,TodayPrayersWidget,NeedsWidget,DuesWidget,QuickAddWidget,BalanceBudgetWidget,SalahStreakWidget}.kt`, `ui/screens/WidgetsSettingsScreen.kt`, `core/shortcuts/AppShortcuts.kt`, `res/xml/widget_*_info.xml`, `res/xml/shortcuts.xml`, `res/layout/widget_preview_*.xml`. All 7 widgets share Emerald Glass + antique-gold (`accent` / `accentContainer` / `onAccentContainer`) `WidgetPalette` tokens, icon medallions, and matching `res/values/colors.xml` preview swatches.
- **Data / APIs:** `HisaabDatabase`, `PrayerRepository`, `RoomSettingsStore` (`widget.*`), `AppPreferencesStore` (salary-day cycle & `MoneyFormatConfig`), `WorkManager` (`WidgetRefreshWorker`), internal `hisaab://` deep links via `PendingIntent`.
- **Edge Cases & Limitations:** Launcher widget pinning (`AppWidgetManager.requestPinAppWidget`) requires Android 8.0+ and launcher support; `WidgetsSettingsScreen` manages state cleanly through `WidgetsViewModel` (`ui/viewmodel/WidgetsViewModel.kt`).
- **Status:** ✅ Working

### 4.13 Vault Security, Encrypted Backups & Self-Check Diagnostics
- **Summary:** PBKDF2 PIN + `BIOMETRIC_STRONG` lock (with configurable auto-lock timeout), `FLAG_SECURE`, AES-256-GCM `.hisaab` backups (30 tables + receipts), and read-only DB integrity diagnostics with previewed repairs.
- **User-Facing Behavior:** Users configure a 4–6 digit Vault PIN, optional `BIOMETRIC_STRONG` unlock, auto-lock timeout (`Immediate`/`15s`/`1m`/`5m`), and `FLAG_SECURE` screen-capture protection in Settings; unlock via `BiometricLockScreen` (with exponential lockout and offline **Forgot PIN?** recovery via Biometric reset or 2-step `RESET` destructive vault wipe); export/restore passphrase-encrypted `.hisaab` ZIP archives or plain JSON backups (`BackupDialogs`, `RestoreDataDialog`); and run `DiagnosticsScreen` scans to inspect findings and confirm optional repairs (`DatabaseSelfCheck`).
- **Files Involved:** `ui/security/{SecurityManager,BiometricLockScreen,RecoverySetNewPinDialog}.kt`, `ui/screens/{SettingsScreen,DiagnosticsScreen,DesignSystemCatalogueScreen}.kt`, `ui/screens/settings/{SettingsSectionCards,SettingsAppearanceCard,SettingsFormatsCycleCard,SettingsPrivacyAlertsCard,SettingsDataSections,SettingsVaultPinDialog}.kt`, `ui/viewmodel/DiagnosticsViewModel.kt`, `ui/components/{BackupDialogs,BackupReminderCard,RestoreDataDialog}.kt`, `core/backup/{BackupCrypto,BackupHealthHelper,BackupManager,BackupVerificationReport,DatabaseBackupHelper,BackupSchemaEncoder,BackupSchemaDecoder}.kt`, `core/diagnostics/DatabaseSelfCheck.kt`, `res/drawable/img_vault_shield_seal_1797419573046.jpg`.
- **Data / APIs:** `hisaab_security_prefs` (`vault_pin_hash`, `vault_lock_timeout_preset`, lockout timestamps), `hisaab_prefs` (`last_backup_epoch_ms`, `backup_reminder_snooze_until_epoch_ms`), `BiometricPrompt`, `FileProvider`, backed-up Room tables (39 total entities in v15) + optional `"preferences"` payload + `filesDir/receipts/`.
- **Edge Cases & Limitations:** Room SQLite (`hisaab_database.db`) itself is intentionally standard unencrypted SQLite (documented in `docs/SECURITY_AND_PRIVACY.md` and `DiagnosticsScreen`); PIN hashes use 210,000 PBKDF2-HMAC-SHA256 iterations and new v2 `.hisaab` backups use **600,000** iterations + AES-256-GCM (still decrypts legacy v1 310k archives). Both encrypted `.hisaab` files and pasted JSON pass through a non-mutating dry-run verification report before restore; `BackupReminderCard` nudges users every 30 days with snooze support; `CreateEncryptedBackupDialog` displays a live passphrase strength meter.
- **Status:** ✅ Working

### 4.14 Cashflow Forecast & Payday Split Planner (Room v9–v11)
- **Summary:** 30/60/90-day projected balance forecast scoped per book or across all books, plus repeatable payday income allocation rules with 1-tap recurring bill creation and a Home payday-due prompt.
- **User-Facing Behavior:** Users toggle 30/60/90-day horizons and **`All Books` / active book** scope in `CashflowForecastScreen` combining wallet balances, recurring rules, debts, and kameti obligations; create/edit/toggle `payday_rules` with percentage/fixed splits; convert any payday rule directly into a recurring bill reminder via the 1-tap **`Bill Rule`** shortcut (`CreateBillRuleFromPaydayDialog`); execute a payday split manually (recording `lastExecutedMonthKey`); and see a non-destructive `PaydayDueBanner` on `HomeScreen` with Execute Split / Edit / Dismiss (per-month snooze).
- **Files Involved:** `ui/screens/CashflowForecastScreen.kt`, `ui/screens/home/PaydayDueBanner.kt`, `ui/charts/CashflowForecastChart.kt`, `core/finance/{CashflowForecastEngine,PaydayAllocationCalculator,PaydayDueEvaluator,BudgetCycleCalculator}.kt`, `data/repository/V9FeaturesRepository.kt`, `res/drawable/img_hero_forecast_emerald_1797931755196.jpg`.
- **Data / APIs:** `payday_rules`, `accounts`, `recurring_rules`, `debts`, `kameti_contribution`, `transactions`, `hisaab_prefs` (`snoozed_payday_month_keys`).
- **Edge Cases & Limitations:** Payday splits require manual execution (no silent background posting) and update `lastExecutedMonthKey` inside a Room transaction to prevent accidental double execution.
- **Status:** ✅ Working

### 4.15 Multi-Ledger Books, Per-Book Budgets & Multi-Currency Wallets (Room v9–v11)
- **Summary:** Separate *Personal*, *Household*, and *Shop* ledger books with a full manager sheet, batch wallet/transaction reassignment, per-book monthly category budgets, and offline FX wallets with dated history.
- **User-Facing Behavior:** Users switch or create ledger books directly from `HomeTopBar` via `BookSwitcherChip` / `BookSwitcherDialog`, or open **`LedgerBookManagerSheet`** to rename, change icon/color presets, archive/restore (with last-active-book guard), **move wallets between books**, and inspect per-book current-cycle Income/Expense/Net summaries (`LedgerBookSummaryCalculator`). Monthly category budgets (`category_budget` unique index `(categoryId, monthKey, ledgerId)`) and spending progress isolate cleanly per active book. When adding or editing wallets (`AddAccountDialog`), users pick currency presets (`CurrencyConverter.PRESETS`) and an offline exchange rate (`fxRateMicros: Long`), auto-logging dated `fx_rate_snapshots` entries displayed on `NetWorthScreen`, inline PKR equivalents on non-PKR transactions, and `Currency` + `FX Rate` columns in CSV statement exports (`StatementExporter`).
- **Files Involved:** `ui/components/{BookSwitcherSheet,LedgerBookManagerSheet,AddAccountDialog}.kt`, `ui/screens/home/{HomeTopBar,AccountsRow,HomeScreen}.kt`, `ui/screens/{NetWorthScreen,LedgerScreen,TransactionDetailScreen}.kt`, `core/money/CurrencyConverter.kt`, `core/finance/{LedgerBookSummaryCalculator,CurrencyExposureCalculator,FxRateHistoryCalculator}.kt`, `core/export/StatementExporter.kt`, `data/repository/V9FeaturesRepository.kt`.
- **Data / APIs:** `ledger_books`, `accounts` (`ledgerId`, `currencyCode`, `fxRateMicros`, `rateUpdatedEpochDay`), `transactions` (`ledgerId`, `fxRateMicrosSnapshot`), `category_budget` (`ledgerId` in unique index), `fx_rate_snapshots` (v11), `hisaab_prefs` (`active_ledger_id`).
- **Edge Cases & Limitations:** Strictly offline exchange rates entered manually by the user—no live FX API; historical transactions snapshot `fxRateMicrosSnapshot` so changing a wallet's current rate never rewrites past CSV exports; archiving the last active book is blocked in both UI and repository.
- **Status:** ✅ Working

### 4.16 Ramadan, Fitrana, Checklist, Khatam, Share Card & Qada Planner (Room v9–v11)
- **Summary:** Offline Ramadan charity goal tracker, Fitrana calculator, 30-day Roza/Taraweeh/Charity checklist, 30-Juz Quran Khatam tracker, multi-year Hijri archive comparison, shareable PNG summary card, and Qada (missed prayer) log.
- **User-Facing Behavior:** Users track annual Ramadan charity targets per Hijri year, compute Fitrana by commodity and headcount (`FitranaCalculator`), monitor Sehri/Iftar fasting windows (`FastingWindowCalculator`), toggle daily **Roza / Taraweeh / Charity** logs across Days `1..30`, track **Juz 1–30** completion with an animated gold progress arc (`khatamJuzMask`, honoring `LocalReduceMotion`), compare fasts/Taraweeh/charity days/Khatam Juz/Fitrana across saved Hijri years in the **Multi-Year Ramadan Archive** card (`RamadanArchiveComparator`), share a **1080×1350 Emerald-and-Gold single-year summary card** or **year-over-year comparison PNG card** (`RamadanArchivePngRenderer` with signed deltas and privacy toggle hiding PKR goals), and log/offset Qada prayer counts (`qada_prayer_log`) from `RamadanPlannerScreen`.
- **Files Involved:** `ui/screens/RamadanPlannerScreen.kt`, `core/export/{RamadanSummaryPngRenderer,RamadanArchivePngRenderer}.kt`, `core/prayer/{FastingWindowCalculator,FitranaCalculator,RamadanArchiveComparator}.kt`, `data/repository/V9FeaturesRepository.kt`, `res/drawable-nodpi/img_hero_ramadan_emerald_1797931755195.jpg`, `res/drawable/ic_ramadan_crescent.xml`.
- **Data / APIs:** `ramadan_plan` (`khatamJuzMask` in v10), `ramadan_daily_log` (v10), `qada_prayer_log`, `charity_record`, `cacheDir/statements/` via `FileProvider`.
- **Edge Cases & Limitations:** Commodity rates for Fitrana are user-supplied offline; saving Fitrana plan preserves existing `khatamJuzMask`.
- **Status:** ✅ Working

### 4.17 Receipt Vault, Warranty Alerts, Status/Logs, Claim Cards & PDF Packet Preview/Export (Room v9–v12)
- **Summary:** Searchable gallery of stored receipts with warranty claim status (`ACTIVE`/`CLAIMED`/`REPLACED`/`EXPIRED`), service-log notes, expiry reminders (`7`/`14`/`30`-day lead times), PNG warranty claim cards, in-app PDF packet preview with downsampled thumbnails & export, and 1-tap vendor/item clipboard copy.
- **User-Facing Behavior:** Users browse all attached receipts across transactions, attach or edit warranty metadata (`warrantyItemName`, `vendorName`, `warrantyExpiryEpochDay`, `warrantyAlertLeadDays`, `warrantyClaimStatus`, `serviceLogNote` up to 500 chars), toggle automatic expiry reminders synced into `DuesCalendarScreen` via `linkedReminderId` (scheduled at `expiry - leadDays`), share a 1080×1480 PNG **Warranty Claim Card**, **multi-select receipts to preview (`WarrantyPacketPreviewDialog`: downsampled `inSampleSize = 8` IO thumbnails, page count, total recorded value, missing-photo warning, per-page breakdown) and export a combined PDF claim packet** (`WarrantyPacketPdfExporter`), and 1-tap copy item/vendor/expiry info to the clipboard.
- **Files Involved:** `ui/screens/ReceiptVaultScreen.kt`, `ui/components/{ReceiptViewerDialog,EmeraldGraphics}.kt`, `core/export/{WarrantyClaimRenderer,WarrantyPacketPdfExporter}.kt`, `data/repository/V9FeaturesRepository.kt`, `res/drawable-nodpi/img_empty_receipt_vault_1797931755880.jpg`.
- **Data / APIs:** `receipt_attachments` (v9 warranty cols, v10 `warrantyAlertLeadDays`, v12 `warrantyClaimStatus` & `serviceLogNote`), `user_reminder`, `filesDir/receipts/`, `cacheDir/statements/` via `FileProvider`.
- **Edge Cases & Limitations:** Uses relative paths inside app-private `filesDir/receipts/`; reminders surface inside `DuesCalendarScreen` and morning `FinanceReminderWorker` notifications.
- **Status:** ✅ Working

### 4.18 CSV Bank Statement Importer (Book/Wallet Profiles, Drift Alerts, Recurring Suggestions) & Book-Scoped PNG Summary Cards
- **Summary:** Zero-permission `OpenDocument` CSV bank statement import with saved book/wallet-bound mapping profiles, recurring bill drift warnings (`≥15%`), repeated-merchant bill suggestions, & SHA-256 deduplication, plus book-scoped monthly PNG summary cards.
- **User-Facing Behavior:** Users import bank CSV exports via `CsvImportWizardDialog` (column mapping preview, save/apply/delete named **`csv_mapping_profiles`** presets bound to optional default Ledger Book & Wallet, automatic duplicate skipping via `import_fingerprint`, warning banners from `CsvRecurringDetector.detectDrift` when an imported debit exceeds an active recurring rule by ≥15%, and 1-tap **"Repeated bills detected — tap to track"** chips wired to `addRecurringRule(...)`) and generate shareable monthly summary images via `MonthlySummaryPngDialog` with **All Books / active book scope toggle**, 3 visual styles (`Emerald` / `Minimal` / `Story`), and a privacy masking toggle. Statement exports (`StatementExportDialog`) support a `"Current Cycle"` salary-day preset and respect `LocalMoneyFormat`.
- **Files Involved:** `ui/components/{CsvImportWizardDialog,MonthlySummaryPngDialog,StatementExportDialog}.kt`, `core/csv/{CsvStatementParser,CsvRecurringDetector}.kt`, `core/export/{MonthlySummaryPngRenderer,StatementExporter}.kt`, `data/repository/V9FeaturesRepository.kt`.
- **Data / APIs:** `transactions`, `import_fingerprint`, `csv_mapping_profiles` (v10 + v12 `defaultLedgerId`, `defaultAccountId`), `recurring_rules`, `cacheDir/statements/` via `FileProvider`.
- **Edge Cases & Limitations:** CSV import runs locally via Android Storage Access Framework (`OpenDocument`) with zero broad storage permissions.
- **Status:** ✅ Working

### 4.19 Smart-Preset Customizations (Formats, Cycle, Comfort, Privacy & Quiet Hours)
- **Summary:** Simple, preset-driven personalization across regional formatting, salary-day cycles, Home actions/keypad, Glass aesthetics, per-wallet privacy, and quiet hours.
- **User-Facing Behavior:**
  - *Formats & Cycle (`SettingsFormatsCycleCard`):* Lakh/Crore vs. International grouping, `₨`/`Rs`/`PKR` symbol style, decimals toggle, show Hijri alongside Gregorian everywhere (`DateDisplayFormatter`), week start day (Mon/Sun/Sat), and custom salary-day budget cycle start (`1..28`, `BudgetCycleCalculator`).
  - *Home Quick Actions & Keypad:* Customize the 4 Home quick-action slots (`HomeQuickActionSlot`) and numeric keypad quick-increment presets (`AddTransactionScreen`).
  - *Comfort & Glass:* Glass intensity (`Solid`/`Subtle`/`Rich`), UI density (`Compact`/`Default`/`Cozy`), and font scaling (`Small`/`Default`/`Large`).
  - *Privacy & Quiet Hours (`SettingsPrivacyAlertsCard`):* Per-wallet privacy masking (`masked_wallet_ids` via `LocalMaskedWalletIds`), notification quiet hours with prayer-alarm bypass toggle (`QuietHoursPolicy`), and Vault auto-lock timeout (`Immediate`/`15s`/`1m`/`5m`).
- **Files Involved:** `ui/screens/settings/{SettingsFormatsCycleCard,SettingsPrivacyAlertsCard,SettingsAppearanceCard}.kt`, `ui/components/AnimatedAmountText.kt`, `ui/screens/home/{AccountsRow,HomeScreen}.kt`, `ui/screens/AddTransactionScreen.kt`, `core/money/MoneyFormatConfig.kt`, `core/i18n/DateDisplayFormatter.kt`, `core/finance/{BudgetCycleCalculator,HomeQuickActionSlot,QuietHoursPolicy}.kt`.
- **Data / APIs:** `AppPreferencesStore` (`hisaab_prefs`), `SecurityManager` (`vault_lock_timeout_preset`).
- **Edge Cases & Limitations:** All foundational formats/cycle/privacy toggles live cleanly alongside the expanded Deep Customization Studio described in Section 4.20.
- **Status:** ✅ Working

### 4.20 Deep Customization Studio (V1 & V2 — All-Aspects Settings)
- **Summary:** Tabbed, searchable Settings Studio giving full visual, navigation, per-screen, workflow, and preset control with zero Room schema bump and zero extra permissions.
- **User-Facing Behavior:**
  - *Studio Organization (`SettingsScreen.kt`):* 8 top filter tabs (`All`, `Presets`, `Theme`, `Tabs`, `Screens`, `Workflow`, `Privacy`, `Data`), instant cross-tab search bar, and a `StudioLiveMiniPreview` card shown on `Theme` and `Tabs`.
  - *Theme & Hex/RGB Builder (`SettingsThemeBuilderCard.kt`):* 9 accent presets + toggleable custom hex/RGB color overrides (`primary`, `accent`, `canvas`, `surfaceRaised`, `income`, `expense`, `transfer`, `heroTop`, `heroBottom`) with optional **separate Light & Dark override palettes** (`useSeparateDarkOverrides`), **per-category custom color overrides** (`categoryColorOverrides`, wired via `resolveCategoryColor` in `BudgetsCard`), WCAG contrast ratio readout and one-tap auto-fix, hero gradient angle (`0–360°`), sheen & lattice toggles, glass opacity / border opacity / card elevation sliders, local bundled font pairings, corner radii, card styles, backdrop styles, and monospace numerals.
  - *Bottom Navigation Tabs & FAB (`SettingsTabsAndScreensCards.kt`, `AdaptiveScaffold.kt`, `HisaabApp.kt`):* Vertical **drag-and-drop handle** (`DragIndicator`) plus accessible Up/Down arrows to reorder, show/hide (2–5 visible slots among `HOME`, `LEDGER`, `KARZ`, `PLANS`, `ZAKAT`, `SETTINGS`), and inline rename (max 12 chars) with a warning guardrail and **universal Settings fallback gear in `GlassTopBar` on every screen** when Settings is hidden from the bottom bar; 5 indicator styles (`PILL`, `OUTLINE`, `UNDERLINE`, `DOT`, `GLOW`); FAB visibility (`HOME_ONLY`, `ALL_TABS`, `HIDDEN`), position (`START`, `CENTER`, `END`), style (`STANDARD`, `COMPACT`, `EXTENDED`), and tap action (`ADD_EXPENSE`, `ADD_INCOME`, `TRANSFER`, `QUICK_CALC`, `QUICK_MENU` dropdown).
  - *Per-Screen & Branding Controls (`SettingsTabsAndScreensCards.kt`):* Header alignment (`LEFT`, `CENTERED`, `COMPACT`), subtitle toggle, direct **Customize** (`Tune`) shortcuts in screen headers (`Home`, `Ledger`, `Karz`, `Plans`) routed via `LocalStudioNav`, screen transition style (`SLIDE_FADE`, `CROSSFADE`, `SCALE`, `INSTANT`), book name/subtitle, continuous font (`0.85–1.30`) & amount (`0.85–1.35`) scale sliders, Home toggles (`homeShowQuickActions`, `homeShowSafeToSpend`, `homeShowHeroSparkline`), Ledger default sort (`NEWEST`, `OLDEST`, `HIGHEST_AMOUNT`, `LOWEST_AMOUNT`), row density (`COMPACT`/`STANDARD`/`SPACIOUS`), **Frosted Emerald Glass Inflow/Outflow/Net summary bar** (`ledgerShowSummaryBar`), left/right swipe actions (`DELETE`/`EDIT`/`DUPLICATE` opening pre-filled clone/`NONE`), Karz default view/direction/settled-tab visibility/reminder prefix, Plans layout (`LIST`/`GRID_2`/`COMPACT_TILES`), pinned/recent strip toggles, budget alert threshold (`50–95%`), Zakat custom gold/silver nisab gram overrides + **annual Zakat CSV export** (`ZakatSummaryCsvExporter`) alongside PNG summary card, and Add Transaction 4 custom keypad chips, templates/tags/receipts visibility, and stay-after-save toggle.
  - *Presets & Backup Embedding:* 4 built-in theme presets + up to **12** saved user presets (`PreferencesPresetCodec.MAX_SAVED_PRESETS = 12`, `FORMAT_VERSION = 2`) with JSON import/export, backwards-compatible loading of v1 JSON payloads, and optional embedding under `"preferences"` in backup `schemaVersion = 11`.
- **Files Involved:** `core/preferences/{CustomizationModels,DeepCustomizationModels}.kt`, `core/export/{ZakatSummaryPngRenderer,ZakatSummaryCsvExporter}.kt`, `data/repository/CustomizationPreferencesStore.kt`, `ui/viewmodel/PreferencesViewModel.kt`, `ui/theme/{ComfortPresets,HisaabColors,HisaabGlass,HisaabAppTheme,Theme}.kt`, `ui/components/HisaabChrome.kt`, `ui/navigation/{HisaabNavGraph,NavScreen,AdaptiveScaffold,SettingsPrayerNavRoutes}.kt`, `ui/HisaabApp.kt`, `ui/screens/SettingsScreen.kt`, `ui/screens/settings/{SettingsCustomizationStudioCards,SettingsThemeBuilderCard,SettingsTabsAndScreensCards}.kt`, `ui/screens/home/{HomeScreen,HomeTopBar,BalanceHeroCard,BudgetsCard}.kt`, `ui/screens/LedgerScreen.kt`, `ui/screens/ledger/LedgerComponents.kt`, `ui/components/TransactionRow.kt`, `ui/screens/KarzScreen.kt`, `ui/screens/PlansHubScreen.kt`, `ui/screens/ZakatScreen.kt`, `ui/screens/zakat/ZakatCalculatorSection.kt`, `ui/screens/AddTransactionScreen.kt`, `ui/screens/addtransaction/AddTransactionSections.kt`.
- **Data / APIs:** `CustomizationPreferencesStore` (SharedPreferences keys including `studio_custom_theme_json`, `studio_nav_chrome_json`, `studio_screen_config_json`), `DeepCustomizationCodec`, `PreferencesPresetCodec`, `ContrastHelper`, `LocalStudioNav`.
- **Edge Cases & Limitations:** All values are clamped/deduplicated by `normalized()` (2–5 visible tabs, 12-char tab labels, 4 valid keypad chips, clamped scales/thresholds, max 32 category color overrides). All V2 fields including `karzReminderPrefix`, `budgetAlertThresholdPct`, `ledgerDefaultFilter`, `ledgerShowSummaryBar`, `bookSubtitle`, and the universal hidden-Settings top-bar fallback gear are live-wired.
- **Status:** ✅ Working (`CustomizationStudioTest` + `V20FeaturesTest` + `BackupManagerTest` pass; `compile_applet` green)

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
| `ledger?...` | `LedgerScreen` (`ui/screens/LedgerScreen.kt`) | Filtered transaction list, batch book move, FX hints, SMS/CSV import & Vault empty-state CTAs | No |
| `add_karz/{direction}?...` | `AddKarzScreen` (`ui/screens/AddKarzScreen.kt`) | Create money or item/service debt | No |
| `debt_detail/{debtId}` | `DebtDetailScreen` (`ui/screens/DebtDetailScreen.kt`) | Repayments, advances, installments, slips, write-off | No |
| `kameti` | `KametiScreen` (`ui/screens/KametiScreen.kt`) | Rotating committee circles, turns, payouts | No |
| `zakat` | `ZakatScreen` (`ui/screens/ZakatScreen.kt`) | Nisab estimator + charity log | No |
| `goals` | `SavingsGoalsScreen` (`ui/screens/SavingsGoalsScreen.kt`) | Savings jars & contributions | No |
| `net_worth` | `NetWorthScreen` (`ui/screens/NetWorthScreen.kt`) | Assets vs. liabilities, virtual jars & dated FX Rate History card | No |
| `insights` | `SpendingInsightsScreen` (`ui/screens/SpendingInsightsScreen.kt`) | Donut & bar charts + drill-down | No |
| `bill_splitter?...` | `BillSplitterScreen` (`ui/screens/BillSplitterScreen.kt`) | Split group bill & generate Karz entries | No |
| `calculators` | `QuickCalculatorScreen` (`ui/screens/QuickCalculatorScreen.kt`) | EMI/markup, Goal, Discount+Tax tools | No |
| `needs` | `NeedsScreen` (`ui/screens/NeedsScreen.kt`) | Shopping wishlist + "Buy Now" expense | No |
| `dues` | `DuesCalendarScreen` (`ui/screens/DuesCalendarScreen.kt`) | Unified upcoming/overdue timeline & reminders | No |
| `recurring_rules?ruleId=...` | `RecurringRulesScreen` (`ui/screens/RecurringRulesScreen.kt`) | Active/paused recurring rules manager, Edit, Pause, Log Now | No |
| `search` | `GlobalSearchScreen` (`ui/screens/GlobalSearchScreen.kt`) | Cross-entity search (tx, debts, kametis, needs) | No |
| `prayer` | `PrayerScreen` (`ui/prayer/PrayerScreen.kt`) | Daily times, mosque jamaat, Qibla, Hijri, Salah tracker | No |
| `prayer_settings` | `PrayerSettingsScreen` (`ui/prayer/PrayerSettingsScreen.kt`) | City/coords, Fiqh method, offsets, alarm controls | No |
| `widgets` | `WidgetsSettingsScreen` (`ui/screens/WidgetsSettingsScreen.kt`) | Live previews, widget theme/privacy, pinning, daily reminder | No |
| `diagnostics` | `DiagnosticsScreen` (`ui/screens/DiagnosticsScreen.kt`) | Self-check scan, repair confirmation, posture report | No |
| `forecast` | `CashflowForecastScreen` (`ui/screens/CashflowForecastScreen.kt`) | Book-scoped 30/60/90-day forecast, payday split & Bill Rule shortcut | No |
| `receipt_vault` | `ReceiptVaultScreen` (`ui/screens/ReceiptVaultScreen.kt`) | Receipt gallery, warranty alerts, multi-receipt PDF packet & copy | No |
| `ramadan` | `RamadanPlannerScreen` (`ui/screens/RamadanPlannerScreen.kt`) | Ramadan charity, Fitrana, Qada, daily log, Khatam & PNG card | No |
| `design_catalogue` | `DesignSystemCatalogueScreen` (`ui/screens/DesignSystemCatalogueScreen.kt`) | Debug-only (`BuildConfig.DEBUG`) Glass component showcase | No |

*(Key modal sheets/dialogs: `BookSwitcherDialog` / `BookSwitcherChip` in `ui/components/BookSwitcherSheet.kt`, `LedgerBookManagerSheet` in `ui/components/LedgerBookManagerSheet.kt`, `ReservedMoneyDialog` in `ui/components/ReservedMoneyDialog.kt`, `CsvImportWizardDialog` in `ui/components/CsvImportWizardDialog.kt`, `MonthlySummaryPngDialog` in `ui/components/MonthlySummaryPngDialog.kt`, and `StatementExportDialog` with `"Current Cycle"` preset.)*

### Component Library & Design System ("Frosted Emerald / Hisaab Glass")
- **Glass Primitives (`ui/components/GlassSurface.kt`, `GlassButton.kt`, `GlassEmptyState.kt`, `HisaabChrome.kt`, `HisaabSheet.kt`):**
  - `GlassSurface`, `GlassCard` (`Modifier.hisaabGlass()` with directional rim gradient `borderHighlight` → `borderEdge` → `borderShadow` and spring press scale + haptics), `GlassSectionCard` (`ui/screens/settings/SettingsSectionCards.kt`)
  - `GlassTopBar`, `GlassBottomSheet`, `GlassDialog` (`usePlatformDefaultWidth = false`, max `560.dp`, scrollable content + `FlowRow` actions), `GlassButton`, `GlassIconButton`, `GlassInput`, `GlassFilterRow` / `GlassFilterChip`, `GlassProgress` / `GlassCircularProgress`, `GlassChartContainer`, `GlassEmptyState` (static/battery-friendly, gold-tinted rim), `GlassSnackbar`, `GlassNavigationBar` / `GlassNavigationRail`.
  - **Refined Emerald Glass Graphics (`ui/components/EmeraldGraphics.kt`, `ui/charts/`):** Reusable `IslamicGeometricLattice` (8-point star watermark on `BalanceHeroCard` and `NextPrayerCard`), `HeroGoldSheen`, `GlassIconMedallion`, and `SanctuaryHeroBanner`, paired with upgraded charts: `CashflowForecastChart` (smooth cubic-bezier area curve, dashed zero-floor line, gold milestone dots, drag/tap scrubber tooltip), `MiniSparkline`, `ClayBarChart` (vertical gradient bars, dashed gridlines, right-aligned compact ticks, gold selection indicator), `ClayDonutChart` (`3.5°` segment gaps, gold inner hairline ring, `AnimatedContent` readout), and `KarzLiabilityGauge` (outer dial ticks + emerald-to-gold gradient arc). Both `MonthlySummaryPngRenderer` and `KarzSlipGenerator` render with bundled `Plus Jakarta Sans` / `Inter` fonts, geometric watermarks, ratio rings, perforated ticket notches, and embossed offline seal stamps.
  - All legacy `ClaySurface`, `ClayButton`, `ClayEmptyState`, and `ClaySectionCard` wrappers have been retired and migrated onto `Glass*` primitives (`ClayButton.kt`, `ClayEmptyState.kt`, `ClaySurface.kt` deleted).
  - **Comfort Presets:** Smart presets for **Glass Intensity** (`Solid`/`Subtle`/`Rich`), **UI Density** (`Compact`/`Default`/`Cozy`), and **Font Scale** (`Small`/`Default`/`Large`) propagate through `HisaabAppTheme.kt` and `HisaabGlass.kt`.
- **Atmosphere Backdrop (`GlassAtmosphereBackdrop` in `ui/theme/HisaabGlass.kt`):** Soft sunlit yellow-gold + honey ambient glow behind the root `AdaptiveScaffold`; automatically degrades to solid canvas in AMOLED mode or when `reduceTransparency` is enabled.

### Color Palette, Typography & Spacing (`ui/theme/HisaabColors.kt`, `HisaabType.kt`, `HisaabDimens.kt`)

#### Base Solar Gold Liquid Glass Tokens (`HisaabColors.kt`, default preset `SOLAR_GOLD`)

| Token | Light (`HisaabLight`) | Dark (`HisaabDark`) | AMOLED (`HisaabAmoled`) |
|---|---|---|---|
| `canvas` | `#FFFFFF` | `#0B0B0D` | `#000000` |
| `surface` | `#FAF9F6` | `#151518` | `#0E0E11` |
| `surfaceRaised` | `#FFFFFF` | `#1E1E24` | `#18181D` |
| `surfaceSunken` | `#F3F0E6` | `#070709` | `#070709` |
| `ink` | `#151411` | `#F7F5EE` | `#F7F5EE` |
| `inkSecondary` | `#575246` | `#BEB9AC` | `#BEB9AC` |
| `outline` / `outlineStrong` | `#EAE4D5` / `#D2C8B0` | `#2D3A32` / `#475B4E` | `#222E27` / `#394D41` |
| `primary` / `onPrimary` | `#8A6100` / `#FFFFFF` | `#F6CA44` / `#1C1400` | `#F6CA44` / `#1C1400` |
| `primaryContainer` / `on` | `#FFF0AE` / `#332400` | `#3F3108` / `#FFEDA8` | `#3F3108` / `#FFEDA8` |
| `accent` / `onAccent` | `#F5C83B` / `#1E1600` | `#FAD868` / `#1C1400` | `#FAD868` / `#1C1400` |
| `heroTop` → `heroBottom` | `#855E00` → `#4D3600` | `#523C08` → `#261B03` | `#423006` → `#1D1502` |
| `income` / `expense` | `#1A875F` / `#C9403C` | `#28A879` / `#E46D69` | `#28A879` / `#E46D69` |
| `transfer` / `debt` | `#2764C7` / `#1E3A8A` | `#6497E8` / `#E3B866` | `#6497E8` / `#E3B866` |
| `committee` / `charity` / `prayer` | `#6D28D9` / `#047857` / `#0F6B51` | `#C4A8EE` / `#7CD4B2` / `#7CCBD6` | `#C4A8EE` / `#7CD4B2` / `#7CCBD6` |
| `warning` / `error` / `success` | `#AD6809` / `#C62828` / `#1A875F` | `#E5A845` / `#F2B8B5` / `#28A879` | `#E5A845` / `#F2B8B5` / `#28A879` |

- **Accent Presets (`AccentPreset`):** `SOLAR_GOLD` (`#E5B420`, default), `EMERALD_NOOR` (`#176B4B`, preserves classic emerald canvases & surfaces), `AMBER_SAFFRON` (`#B8740E`), `SLATE_INDIGO` (`#33499E`), `TERRACOTTA_CLAY` (`#A6462F`), plus Android 12+ optional Wallpaper Colors (`useWallpaperColors`) passed through `harmonizeWithDynamicScheme()` with WCAG contrast guards (`>= 4.5:1` for `ink` and `inkSecondary` against `canvas`/`surface`/`raised`, `>= 3.0:1` for `primary`/`accent`).
- **Typography (`HisaabType.kt`):**
  - `DisplayFontFamily`: `res/font/plus_jakarta_sans.ttf` (`displayLarge` `44.sp`, `displayMedium` `34.sp`, `headlineLarge..titleSmall`)
  - `BodyFontFamily`: `res/font/inter.ttf` (`bodyLarge` `16.sp`, `bodyMedium` `14.sp`, `bodySmall` `12.sp`, `labelLarge..Small`)
  - `AmountStyle` (`tnum` tabular numerals enforced): `hero` (`40.sp` Plus Jakarta Sans Bold), `large`/`card` (`24.sp`), `row` (`16.sp` Inter SemiBold), `small` (`13.sp`).
- **Spacing, Radii & Sizes (`HisaabDimens.kt`):**
  - `Space`: `xs=4.dp`, `s=8.dp`, `m=12.dp`, `l=16.dp`, `xl=24.dp`, `xxl=32.dp`, `xxxl=48.dp`
  - `Radius`: `s=14.dp`, `m=18.dp`, `l=24.dp`, `xl=30.dp`, `pill=999.dp`
  - `Elev`: `card=2.dp`, `raised=8.dp`, `sheet=16.dp`
  - `Sizes`: `minTouch=48.dp`, `fab=60.dp`, `navBar=68.dp`, `topBar=56.dp`, `maxFormWidth=640.dp`, `maxContentWidth=1200.dp`, `maxDialogWidth=560.dp`

### Layout Patterns, Navigation & Responsiveness
- **Navigation Model (`NavScreen.kt`, `AdaptiveScaffold.kt`, `HisaabApp.kt`):** 4 top-level tabs (`Home`, `Debts`/`Karz`, `Plans`, `Settings`) + `+` FAB on `Home` (on `Compact` portrait) or `NavigationRail` header FAB (on `Medium`/`Expanded` or short landscape screens). Bottom bar automatically hides on all 23 secondary sub-routes (22 release + `design_catalogue` in debug).
- **Responsive Breakpoints (`WindowClass.kt`):** Container-based `ProvideContainerWindowDimensions` (`BoxWithConstraints`) drives `WindowClass.Compact` (<600dp), `Medium` (600–839dp), and `Expanded` (>=840dp), alongside `isShortHeight()`.
  - `HomeScreen` switches from single-column `LazyColumn` (`Compact`) to 2-column `LazyVerticalGrid` (`Medium`/`Expanded`).
  - `PlansHubScreen` switches grid columns `2` → `3` → `4` across `Compact` / `Medium` / `Expanded`.
  - Root content container is capped at `widthIn(max = 1040.dp)` in `HisaabApp.kt`.
  - `ListDetailPane.kt` (`ui/navigation/`) provides two-pane adaptation on `Expanded` screens and is wired into **both** `LedgerScreen` + `TransactionDetailScreen` and `KarzScreen` + `DebtDetailScreen` (via shared `DebtDetailRouteContent` in `FinanceToolsNavRoutes.kt`).

### Animations, Accessibility & Look and Feel
- **Animations (`Motion.kt`, `HisaabDimens.kt`, `AnimatedAmountText.kt`, `HisaabNavGraph.kt`):** `FAST=120ms`, `NORMAL=220ms`, `SLOW=360ms`, `pressSpring()` (`0.6f / 900f`), `settleSpring()` (`0.8f / 380f`), `staggeredEntrance` (`40ms` cap 8), `AnimatedAmountText` animated counters, `SuccessCheck` animated checkmark, `shimmer()` loading modifier, and NavHost fade/horizontal slide transitions—all bypassed cleanly when `LocalReduceMotion.current` is true.
- **Haptics (`HisaabHaptics.kt`):** Tactile tick feedback on card/nav presses.
- **Accessibility:** `48.dp` minimum touch targets enforced via `Sizes.minTouch` / `Modifier.heightIn(min = Sizes.minTouch)`, `Glass` contrast verified by `DesignSystemContrastTest` and `GlassDesignSystemTest`, explicit `reduceTransparency` opaque mode and `reduceMotion` mode in Settings, and semantic `testTag`s across screens.
- **Visual Assets (`app/src/main/res/drawable-nodpi/` & `drawable/`):** Custom sunlit yellow-gold Liquid Glass adaptive launcher icon (`img_launcher_sunlit_gold.jpg` with etched geometric filigree, corner flourishes, sweeping pearlescent ribbons, crescent + 8-point star, and ivory-white beveled `Rs` monogram on solid `#FDF2D6` adaptive background + matching shield/crescent/star `ic_launcher_monochrome.xml`) + **10 unified, compressed sunlit gold Liquid Glass raster illustrations/hero banners** (`317 KB` total across all 11 `drawable-nodpi/` JPEGs — all legacy dark-emerald rasters retired): `img_onboarding_gold.jpg`, `img_hero_plans_gold.jpg`, `img_hero_prayer_gold.jpg`, `img_vault_seal_gold.jpg`, `img_empty_karz_gold.jpg`, `img_hero_forecast_gold_1798366491738.jpg`, `img_hero_ramadan_gold_1798366491928.jpg`, `img_hero_zakat_gold_1798366490936.jpg`, `img_hero_networth_gold_1798366491578.jpg`, `img_empty_liquid_gold_1798366510551.jpg` + 10 XML vectors (`ic_chai`, `ic_fuel_pump`, `ic_mobile_load`, `ic_utility_bolt`, `ic_ramadan_crescent`, `ic_mosque`, `ic_notification`, `ic_launcher_background`, `ic_launcher_foreground`, `ic_launcher_monochrome`), mapped in `ui/components/CategoryIconHelper.kt` (`getIcon` + `getCustomDrawableRes`).
- **Rendering & Memory Performance:** `GlassAtmosphereBackdrop`, `IslamicGeometricLattice`, `HeroGoldSheen`, `CashflowForecastChart` (with What-If dashed baseline comparison overlay, legend & one-time bonus/expense simulation), and `KarzRepaymentTrendCard` use `Modifier.drawWithCache` to eliminate per-frame `Path`/`Brush`/`PathEffect` allocations. `ReceiptThumbnailCache` provides a 4 MiB `LruCache` with bounds-first `RGB_565` downsampling off the main thread. `ZakatSummaryPngRenderer` exports a shareable 1080×1350 Solar Gold annual Zakat & Nisab card PNG via FileProvider.
- **Look and Feel:** Minimal, airy Apple Liquid Glass aesthetic — pure white canvas (`#FFFFFF`) in Light mode or deep obsidian (`#0B0B0D` / AMOLED `#000000`) in Dark mode, warm sunlit yellow-gold accents (`#E5B420` / `#F5C83B`), frosted translucent cards and floating capsules with bright specular white-to-gold rims, unified gold glass artwork and matching widget previews, generous breathing room, and tabular numerals. Classic Emerald Noor remains selectable in Settings.

---

## 6. Data & State

### Room SQLite Database (`HisaabDatabase` v15, `app/src/main/java/com/example/data/database/HisaabDatabase.kt`)
- **Database Name:** `hisaab_database.db` (`allowMainThreadQueries` disabled in production; `MIGRATION_4_5` through `MIGRATION_14_15`; `.fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)`). `installTransactionConstraintsAndTriggers` accepts `includeV9Columns = !preserveExistingRows` so `MIGRATION_6_7` does not prematurely create v9 columns prior to `MIGRATION_8_9`.
- **DAOs (5):** `HisaabDao`, `PrayerDao`, `SettingDao`, `TemplateDao`, `GoalDao`.

#### Complete 39-Table Schema Inventory

| Table Name | Entity Class | Key Columns & Types |
|---|---|---|
| `accounts` | `AccountEntity` | `id: Long`, `name: String`, `type: AccountType`, `openingBalancePaisa: Long`, `colorHex: String`, `isArchived: Boolean`, `createdAtEpochMs: Long`, `allowOverdraft: Boolean` (v7), `ledgerId: Long` (v9), `currencyCode: String` (v9), `fxRateMicros: Long` (v9), `rateUpdatedEpochDay: Long?` (v9) |
| `categories` | `CategoryEntity` | `id: Long`, `name: String`, `type: CategoryType`, `iconKey: String`, `colorHex: String`, `monthlyLimitPaisa: Long?`, `createdAtEpochMs: Long` |
| `transactions` | `TransactionEntity` | `id: Long`, `type: TransactionType`, `amountPaisa: Long`, `fromAccountId: Long?`, `toAccountId: Long?`, `categoryId: Long?`, `note: String`, `receiptPath: String?`, `recurringOccurrenceId: Long?`, `debtId: Long?`, `sourceType: String?`, `sourceId: Long?`, `transferId: String?`, `reversalOfId: Long?`, `voidedAtEpochMs: Long?`, `dateEpochMs: Long`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long`, `ledgerId: Long` (v9), `fxRateMicrosSnapshot: Long?` (v9) |
| `debts` | `DebtEntity` | `id: Long`, `personName: String`, `direction: DebtDirection`, `originalPrincipalPaisa: Long`, `kind: DebtKind`, `itemDescription: String`, `itemQuantity: Double?`, `itemUnit: String`, `estimatedValuePaisa: Long?`, `dateEpochMs: Long`, `dueDateEpochMs: Long?`, `description: String`, `phoneNumber: String`, `notes: String`, `status: DebtStatus`, `linkedAccountId: Long?`, `isInterestEnabled: Boolean`, `interestRatePercent: Double`, `settledAtEpochMs: Long?`, `writtenOffReason: String?`, `createdAtEpochMs: Long`, `updatedAtEpochMs: Long` |
| `debt_events` | `DebtEventEntity` | `id: Long`, `debtId: Long` (FK CASCADE), `type: DebtEventType`, `amountPaisa: Long`, `dateEpochMs: Long`, `note: String`, `accountId: Long?`, `transactionId: Long?`, `receiptPath: String?`, `itemQuantity: Double?` (v7), `itemUnit: String?` (v7), `createdAtEpochMs: Long` |
| `karz_installment` | `KarzInstallmentEntity` | `id: Long`, `debtId: Long` (FK RESTRICT), `number: Int`, `totalCount: Int`, `dueDateEpochDay: Long`, `scheduledPaisa: Long`, `paidPaisa: Long`, `status: InstallmentStatus`, `note: String` |
| `needs` | `NeedEntity` | `id: Long`, `name: String`, `expectedPricePaisa: Long?`, `whereToGet: String`, `externalUrl: String`, `note: String`, `isDone: Boolean`, `createdAtEpochMs: Long`, `doneAtEpochMs: Long?` |
| `recurring_rules` | `RecurringRuleEntity` | `id: Long`, `title: String`, `type: TransactionType`, `amountPaisa: Long`, `accountId: Long`, `categoryId: Long`, `frequency: RecurringFrequency`, `startDateEpochMs: Long`, `nextDueEpochMs: Long`, `isActive: Boolean`, `note: String`, `createdAtEpochMs: Long` |
| `recurring_occurrences` | `RecurringOccurrenceEntity` | `id: Long`, `ruleId: Long`, `occurrenceDateEpochMs: Long`, `status: OccurrenceStatus`, `transactionId: Long?`, `createdAtEpochMs: Long` |
| `reserved_amounts` | `ReservedAmountEntity` | `id: Long`, `title: String`, `amountPaisa: Long`, `targetDateEpochMs: Long?`, `accountId: Long?` (v8, indexed), `note: String`, `isActive: Boolean`, `createdAtEpochMs: Long` |
| `receipt_attachments` | `ReceiptAttachmentEntity` | `id: Long`, `transactionId: Long`, `localRelativePath: String`, `mimeType: String`, `fileSizeBytes: Long`, `createdAtEpochMs: Long`, `warrantyItemName: String?` (v9), `vendorName: String?` (v9), `warrantyExpiryEpochDay: Long?` (v9), `warrantyReminderEnabled: Boolean` (v9), `linkedReminderId: Long?` (v9), `warrantyAlertLeadDays: Int` (v10, default `14`), `warrantyClaimStatus: String` (v12, default `'ACTIVE'`), `serviceLogNote: String` (v12, default `''`) |
| `category_budget` | `CategoryBudgetEntity` | `id: Long`, `categoryId: Long`, `monthKey: String`, `limitPaisa: Long`, `rolloverEnabled: Boolean` (v8), `carryoverPaisa: Long` (v8), `ledgerId: Long` (v11, default `1L`, indexed; unique `(categoryId, monthKey, ledgerId)`) |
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
| `ledger_books` (v9) | `LedgerBookEntity` | `id: Long`, `name: String`, `iconKey: String`, `colorHex: String`, `sortOrder: Int`, `isDefault: Boolean`, `archived: Boolean`, `createdAtEpochMs: Long` |
| `payday_rules` (v9) | `PaydayRuleEntity` | `id: Long`, `ledgerId: Long`, `title: String`, `expectedIncomePaisa: Long`, `paydayDayOfMonth: Int`, `targetAccountId: Long`, `allocationsJson: String`, `isActive: Boolean`, `lastExecutedMonthKey: String?`, `createdAtEpochMs: Long` |
| `qada_prayer_log` (v9) | `QadaPrayerLogEntity` | `id: Long`, `prayer: String`, `delta: Int`, `epochDay: Long`, `note: String`, `createdAtEpochMs: Long` |
| `ramadan_plan` (v9–v10) | `RamadanPlanEntity` | `id: Long`, `hijriYear: Int`, `charityGoalPaisa: Long`, `fitranaHeadcount: Int`, `fitranaRatePaisa: Long`, `fitranaCommodity: String`, `note: String`, `khatamJuzMask: Int` (v10), `updatedAtEpochMs: Long` |
| `ramadan_daily_log` (v10) | `RamadanDailyLogEntity` | `id: Long`, `hijriYear: Int`, `dayOfMonth: Int` (unique pair), `fasted: Boolean`, `taraweeh: Boolean`, `charityDone: Boolean`, `note: String`, `updatedAtEpochMs: Long` |
| `csv_mapping_profiles` (v10, v12) | `CsvMappingProfileEntity` | `id: Long`, `name: String` (unique), `dateColumn: Int`, `descriptionColumn: Int`, `amountColumn: Int?`, `debitColumn: Int?`, `creditColumn: Int?`, `datePattern: String`, `hasHeaderRow: Boolean`, `updatedAtEpochMs: Long`, `defaultLedgerId: Long?` (v12), `defaultAccountId: Long?` (v12) |
| `fx_rate_snapshots` (v11) | `FxRateSnapshotEntity` | `id: Long`, `currencyCode: String`, `rateMicros: Long`, `epochDay: Long` (indexed `(currencyCode, epochDay)`), `note: String`, `createdAtEpochMs: Long` |
| `auto_category_rules` (v14) | `AutoCategoryRuleEntity` | `id: Long`, `merchantPattern: String`, `matchMode: String`, `categoryId: Long`, `transactionType: String`, `priority: Int`, `isEnabled: Boolean`, `createdAtEpochMs: Long` |
| `transaction_splits` (v14) | `TransactionSplitEntity` | `id: Long`, `transactionId: Long` (FK CASCADE to `transactions.id`), `categoryId: Long`, `amountPaisa: Long`, `note: String`, `createdAtEpochMs: Long` |
| `physical_assets` (v15) | `PhysicalAssetEntity` | `id: Long`, `name: String`, `category: String` (`GOLD`/`SILVER`/`PROPERTY`/`VEHICLE`/`INVESTMENT`/`OTHER`), `quantityMg: Long`, `unit: String` (`GRAM`/`TOLA`/`UNIT`), `purityKarat: Int`, `ratePerGramPaisa: Long`, `estimatedTotalPaisa: Long`, `isZakatable: Boolean`, `note: String`, `archived: Boolean`, `updatedAtEpochMs: Long` |
| `subscription_price_logs` (v15) | `SubscriptionPriceLogEntity` | `id: Long`, `recurringRuleId: Long` (FK CASCADE to `recurring_rules.id`), `previousAmountPaisa: Long`, `newAmountPaisa: Long`, `effectiveEpochMs: Long`, `source: String` (`MANUAL_EDIT`/`CSV_DRIFT`), `note: String` |

### Local Storage, Preferences & File Paths
- **`SharedPreferences` (`hisaab_prefs` via `AppPreferencesStore`):** Onboarding/seeding flags (`onboarding_completed`, `hisaab_seeded_v2`), theme/comfort (`theme_mode`, `amoled_mode`, `accent_preset`, `use_wallpaper_colors`, `reduce_motion`, `reduce_transparency`, `glass_intensity`, `ui_density`, `font_scale_preset`), localization & formatting (`app_language`, `number_grouping`, `currency_style`, `show_decimals`, `show_hijri_everywhere`, `week_start_day`, `budget_cycle_start_day`), Home & keypad (`home_layout_config`, `home_quick_actions`, `keypad_preset`, `hero_date_window`, `active_ledger_id`, `safe_to_spend_enabled`, `safe_to_spend_include_bills`, `safe_to_spend_buffer_percent`), Zakat & Ledger controls (`zakat_auto_sync_assets`, `remember_ledger_filters`, `last_ledger_date_window`, `last_ledger_account_id`, `csv_drift_threshold_percent`), privacy & alerts (`privacy_mode`, `masked_wallet_ids`, `quiet_hours_preset`, `quiet_hours_bypass_prayer`, `dismissed_alert_ids`), pins/rules/backups (`pinned_plan_routes`, `recent_plan_routes`, `pinned_wallet_ids`, `custom_bank_rules_json`, `last_backup_epoch_ms`, `backup_reminder_snooze_until_epoch_ms`).
- **`SharedPreferences` (`hisaab_security_prefs` via `SecurityManager`):** `vault_pin_hash`, `vault_pin_length`, `vault_lock_timeout_preset`, `lock_enabled`, `biometric_enabled`, `flag_secure_enabled`, `failed_pin_attempts`, `lockout_until_epoch_ms` (excluded from Android OS backup/transfer).
- **`SharedPreferences` (`prayer_alarm_codes`):** Pending alarm request-code registry.
- **App Sandbox Files (`res/xml/file_paths.xml`):**
  - `filesDir/receipts/` — Receipt images imported via `PickVisualMedia` (`FileProvider` authority `${applicationId}.fileprovider`).
  - `filesDir/exports/` — Encrypted `.hisaab` & JSON backup staging.
  - `cacheDir/statements/` — Exported CSV & PDF statements and monthly PNG summary cards.
- **OS Backup Exclusions:** Both `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` explicitly exclude `hisaab_security_prefs.xml`, `hisaab_prefs.xml`, `prayer_alarm_codes.xml`, `hisaab_database.db*`, `receipts`, and `exports`, alongside `android:allowBackup="false"` in `AndroidManifest.xml`.

### Internal Deep Links, Receivers & Workers (Zero Network APIs)
- **Internal URIs (`hisaab://`, handled in `HisaabApp.dispatchDeepLink`, NOT exported via `<intent-filter>`):** `hisaab://home`, `hisaab://add/{income|transfer|karz|expense}`, `hisaab://karz`, `hisaab://kameti`, `hisaab://zakat`, `hisaab://prayer(/settings)`, `hisaab://plans`, `hisaab://goals`, `hisaab://search`, `hisaab://needs`, `hisaab://dues`, `hisaab://ledger`, `hisaab://forecast`, `hisaab://receipt_vault`, `hisaab://ramadan`, `hisaab://widgets`, `hisaab://diagnostics`, `hisaab://networth`, `hisaab://splitter`, `hisaab://insights`, `hisaab://calculators`, `hisaab://settings`.
- **Share Sheet Ingestion:** `MainActivity` accepts `ACTION_SEND` (`text/plain`), stores `pendingSharedText`, and opens `hisaab://ledger` (once unlocked & onboarded).
- **BroadcastReceivers & Workers:** `PrayerAlarmReceiver` (`exported=false`), `SystemEventReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, `TIME_SET`), `PrayerTopUpWorker`, `PrayerRescheduleWorker`, `FinanceReminderWorker`, `WidgetRefreshWorker`, and 7 `AppWidget` receivers.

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

# 2. Run JVM unit & offline Robolectric test suites (58 suites / 290 @Test methods; no emulator/ADB needed)
./gradlew :app:testDebugUnitTest --console=plain

# 3. Assemble debug APK (output: app/build/outputs/apk/debug/app-debug.apk)
./gradlew :app:assembleDebug --console=plain

# 4. Run Android Lint checks (0 errors, 44 warnings, 1 hint; report: app/build/reports/lint-results-debug.html)
./gradlew :app:lintDebug --console=plain

# 5. Build release APK/AAB (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD env vars)
./gradlew :app:assembleRelease
```

*(Note: System `gradle` can be substituted for `./gradlew` if needed. In offline/containerized environments, Robolectric resolves SDK 36 android-all artifacts from the local Maven/Gradle caches. Release signing uses `KEYSTORE_PATH` / `${rootDir}/my-upload-key.jks`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables.)*

### Deployment Posture
- Target: Standard Android APK/AAB distribution (Google Play compliant permission footprint: zero storage, location, camera, SMS, or internet permissions; Android Photo Picker for images).
- ProGuard/R8 shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) is **enabled** in `app/build.gradle.kts` (`dependenciesInfo.includeInApk = false`, `includeInBundle = true`) with Room v12 entity/model keep rules audited in `app/proguard-rules.pro`.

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

### Verified Remaining Tech Debt & Open Rough Edges
1. **Repository Facade & ViewModel Sizes:** `data/repository/HisaabRepository.kt` is **`1,198` lines**, `ui/viewmodel/HisaabViewModel.kt` is **`1,084` lines**, `ui/screens/SettingsScreen.kt` is **`1,038` lines**, and `data/repository/V9FeaturesRepository.kt` is **`354` lines**.
2. **Missing Historical Room Schema JSONs (`9.json`–`14.json`) in Snapshot:** `app/schemas/com.example.data.database.HisaabDatabase/` currently contains `5.json`–`8.json` and `15.json`, while `9.json`–`14.json` are absent in this container snapshot.
3. **Minor Unattached V2 Field:** `ScreenCustomizationConfig.ledgerShowSummaryBar` is stored and persisted in Settings, while Ledger daily totals are currently governed by `LocalLedgerRowPrefs.showDailyTotals`.
4. **Unverified Release Packaging & Device Behaviors in Headless Container:** `:app:packageRelease` requires `my-upload-key.jks` (`KEYSTORE_PATH`) which is absent in this cloud environment. Physical-device behaviors (OEM biometric prompts, `FLAG_SECURE`, `SCHEDULE_EXACT_ALARM` grant UX, battery-saver alarm throttling) and native Skia `PdfDocument` rendering cannot be fully exercised in headless Robolectric JVM.
5. **Intentional `edit(commit = true)` in `SecurityManager.kt`:** Synchronously commits the factory-reset wipe (`hisaab_prefs`, `prayer_alarm_codes`, and vault `prefs`) before emitting `_vaultResetEpoch` (do not convert to `apply()`).

---

## 10. Open Areas for Improvement

### 🚀 New Feature Ideas
1. **Separate Light & Dark Custom Color Maps:** Allow `CustomThemeOverrides` to store distinct hex overrides for Light mode and Dark/AMOLED mode instead of one shared override map.
2. **Per-Category Color Overrides:** Extend the Custom Theme Builder so users can pick custom colors per expense/income category directly in Settings.
3. **Per-Receipt Service-Log Event History:** Upgrade the single `serviceLogNote` field to a dated multi-entry repair timeline for long-warranty appliances.
4. **Custom What-If Scenario Presets in Cashflow Forecast:** Let users enter a custom one-time expense or custom bonus day/amount and save named runway scenarios locally.
5. **Zakat Historical Export (CSV / PNG Card):** Share a clean annual Zakat & Nisab summary card matching the Ramadan and Monthly Insights PNG renderer style.

### ✨ Existing-Feature Enhancements
6. **Wire Remaining V2 Per-Screen Fields:** Consume `karzReminderPrefix` in Karz WhatsApp/SMS reminder sharing, `budgetAlertThresholdPct` in `BudgetPaceCalculator` / `SmartAlertEngine`, `ledgerDefaultFilter` as initial Ledger filter, and `bookSubtitle` in `HomeTopBar` / exported statements.
7. **Per-Category Drift Threshold Overrides:** Allow power users to set tighter drift thresholds on fixed bills (e.g., Internet `5%`) while leaving utilities flexible (`25%`).
8. **True Swipe-to-Duplicate Action on Ledger:** Wire `SwipeActionPreset.DUPLICATE` directly to a one-tap duplicate mutation (instead of opening the detail sheet).

### 🎨 UI Polish Opportunities
9. **Interactive Scrubbing on `CashflowForecastChart`:** Mirror `MultiCurrencyTrendChart`'s crosshair/tooltip scrubbing onto the 30/60/90-day runway line chart.
10. **Drag-and-Drop Tab Reordering:** Upgrade Up/Down arrow buttons in `SettingsTabAndFabStudioCard` with smooth drag-and-drop handles while keeping accessible arrow actions.

### 🧭 UX Flow Improvements
11. **Direct "Customize This Screen" Shortcuts:** Add subtle customize icons in Home, Ledger, Karz, and Plans top bars that jump straight to the matching Settings Studio tab (`Theme`, `Tabs`, or `Screens`).
12. **Auto-Enable Settings Top-Bar Gear When Hidden:** Ensure a clearly reachable top-bar Settings button appears whenever `NavChromeConfig.isSettingsHiddenFromBar` is true so users never lose quick access.

### ⚡ Performance & Code-Quality Wins
13. **Restore Missing Exported Room Schemas (`9.json`–`14.json`):** Re-commit historical schema JSONs from version history so all migration tests run green offline.
14. **Decompose `HisaabRepository`, `HisaabViewModel` & `SettingsScreen`:** Split the `1,000+`-line facade, ViewModel, and Settings Studio container into smaller focused modules to keep rebuilds and reviews fast.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change... | Look at... |
|---|---|
| App colors, accent presets, contrast harmonization | `app/src/main/java/com/example/ui/theme/HisaabColors.kt` |
| Glass translucency, intensity, density, rim borders | `app/src/main/java/com/example/ui/theme/HisaabGlass.kt`, `HisaabAppTheme.kt`, `ui/components/GlassSurface.kt` |
| Islamic patterns, icon medallions, charts & category icons | `ui/components/{EmeraldGraphics,CategoryIconHelper}.kt`, `ui/charts/{CashflowForecastChart,MiniSparkline,ClayBarChart,ClayDonutChart,KarzLiabilityGauge,ZakatHistoryComparisonChart}.kt` |
| Typography, font scale & tabular numeral styles | `app/src/main/java/com/example/ui/theme/HisaabType.kt`, `app/src/main/res/font/` |
| Spacing, radii, motion durations, breakpoints | `app/src/main/java/com/example/ui/theme/HisaabDimens.kt`, `WindowClass.kt` |
| Adaptive nav bar / navigation rail & FAB | `app/src/main/java/com/example/ui/navigation/AdaptiveScaffold.kt`, `ui/HisaabApp.kt` |
| Screen routes, arguments & deep links (`?openBackup=true`) | `ui/navigation/NavScreen.kt`, `HisaabNavGraph.kt`, `CoreNavRoutes.kt`, `FinanceToolsNavRoutes.kt`, `SettingsPrayerNavRoutes.kt` |
| Static launcher app shortcuts | `app/src/main/res/xml/shortcuts.xml`, `core/shortcuts/AppShortcuts.kt` |
| App strings (EN / Urdu RTL / Roman Urdu), plurals & dates | `res/values*/strings.xml`, `core/i18n/{AppLanguage,LocaleHelper,DateDisplayFormatter}.kt`, `res/font/noto_naskh_arabic.ttf` |
| Room entities, DAOs & migrations (v15, 39 tables) | `data/database/HisaabDatabase.kt`, `HisaabDao.kt`, `data/model/*`, `app/schemas/.../15.json` |
| Core financial mutations & invariants | `core/accounting/LedgerInvariantChecker.kt`, `data/repository/{HisaabRepository,AccountManagementRepository,RecurringBudgetRepository,KarzLedgerRepository,KametiZakatRepository,GoalsNeedsRepository,TransactionLedgerRepository,LedgerBookRepository,FxReceiptRepository,ForecastScenarioRepository,SmartRulesRepository,TransactionSplitsRepository,V9FeaturesRepository,HisaabSeedHelper,HisaabFlowBuilders}.kt` |
| v19 engines (smart rules, splits, goal pace, monthly trends, snapshot compare, Karz PNG) | `core/finance/{AutoCategoryMatcher,SplitAllocationValidator,GoalPaceProjector,MonthlyTrendComparator}.kt`, `core/export/{SnapshotComparator,KarzReceiptPngRenderer}.kt`, `ui/components/{SmartRulesSheet,SplitTransactionDialog,SnapshotCompareSheet}.kt`, `ui/insights/MonthlyTrendsCard.kt`, `ui/screens/plans/PlansCycleCloseBanner.kt` |
| Deep Customization Studio V1 & V2 (hex builder, tabs, FAB, per-screen, 12 presets) | `core/preferences/{CustomizationModels,DeepCustomizationModels}.kt`, `data/repository/CustomizationPreferencesStore.kt`, `ui/viewmodel/PreferencesViewModel.kt`, `ui/theme/{ComfortPresets,HisaabColors,HisaabGlass}.kt`, `ui/screens/SettingsScreen.kt`, `ui/screens/settings/{SettingsCustomizationStudioCards,SettingsThemeBuilderCard,SettingsTabsAndScreensCards}.kt` |
| SharedPreferences UI/format/cycle/drift/privacy keys | `data/repository/AppPreferencesStore.kt`, `ui/screens/settings/{SettingsFormatsCycleCard,SettingsPrivacyAlertsCard,SettingsAppearanceCard}.kt` |
| Money formatting, FX sparkline/CSV import/scrubbing chart & age | `core/money/{Money,MoneyFormatConfig,CurrencyConverter,PkrFormatter}.kt`, `core/finance/{CurrencyExposureCalculator,FxRateHistoryCalculator}.kt`, `ui/charts/MultiCurrencyTrendChart.kt`, `ui/screens/home/AccountsRow.kt` |
| Cashflow forecast, What-If scenarios, payday splits & cycle | `ui/screens/CashflowForecastScreen.kt`, `ui/screens/home/PaydayDueBanner.kt`, `core/finance/{CashflowForecastEngine,PaydayAllocationCalculator,PaydayDueEvaluator,BudgetCycleCalculator}.kt` |
| Zakat Nisab calculator & YoY comparison chart | `ui/screens/ZakatScreen.kt`, `ui/screens/zakat/ZakatCalculatorSection.kt`, `core/zakat/{NisabCalculator,ZakatProgressCalculator,ZakatHistoryComparator}.kt`, `ui/charts/ZakatHistoryComparisonChart.kt` |
| Multi-ledger books switcher, review badge, inline picker & batch move/category undo | `ui/components/{BookSwitcherSheet,LedgerBookManagerSheet}.kt`, `core/finance/LedgerBookSummaryCalculator.kt`, `ui/screens/LedgerScreen.kt`, `ui/screens/ledger/{LedgerComponents,LedgerFilterStateHolder}.kt`, `ui/screens/home/{HomeTopBar,HomeScreen}.kt` |
| Wallet reserves & detail sheet | `ui/components/ReservedMoneyDialog.kt`, `ui/screens/home/WalletDetailSheet.kt` |
| Receipt vault, warranty CSV export, status/logs, PNG card & PDF preview | `ui/screens/ReceiptVaultScreen.kt`, `ui/components/ReceiptViewerDialog.kt`, `core/export/{WarrantyClaimRenderer,WarrantyPacketPdfExporter,WarrantyInventoryCsvExporter}.kt` |
| Ramadan checklist, Khatam, multi-year archive, Fitrana & PNG cards | `ui/screens/RamadanPlannerScreen.kt`, `core/export/{RamadanSummaryPngRenderer,RamadanArchivePngRenderer}.kt`, `core/prayer/{FastingWindowCalculator,FitranaCalculator,RamadanArchiveComparator}.kt` |
| Vault PIN hashing, timeout, lockout, biometrics | `ui/security/SecurityManager.kt`, `BiometricLockScreen.kt` |
| Encrypted `.hisaab` backup, health & restore | `core/backup/{BackupCrypto,BackupHealthHelper,BackupManager,BackupVerificationReport,DatabaseBackupHelper,BackupSchemaEncoder,BackupSchemaDecoder}.kt` |
| Pakistani bank SMS parsing, presets & rule tester | `core/sms/{BankMessageParser,BankRulePresets}.kt`, `ui/components/ImportBankMessageDialog.kt` |
| CSV importer, saved profiles, drift threshold presets & 1-tap rule update | `core/csv/{CsvStatementParser,CsvRecurringDetector}.kt`, `ui/components/CsvImportWizardDialog.kt`, `ui/screens/RecurringRulesScreen.kt` |
| Book-scoped insights, CSV/PDF statement & PNG card export | `ui/screens/SpendingInsightsScreen.kt`, `core/export/{CsvWriter,StatementExporter,MonthlySummaryPngRenderer}.kt`, `ui/components/{StatementExportDialog,MonthlySummaryPngDialog}.kt` |
| Prayer calculations, Qibla, Hijri & alarms | `core/prayer/*`, `core/prayer/android/*`, `ui/prayer/*` |
| Home screen Glance widgets (7) & privacy | `widget/*`, `ui/screens/WidgetsSettingsScreen.kt`, `ui/viewmodel/WidgetsViewModel.kt`, `res/xml/widget_*_info.xml` |
| Integrity checks & repair tools | `core/diagnostics/DatabaseSelfCheck.kt`, `ui/viewmodel/DiagnosticsViewModel.kt` |
| Permissions guardrail & dependencies | `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml` |

---

## How to Use This Document

Read sections **1–6** for context, then jump to section **10** to pick an improvement area. Use section **7** to run `./gradlew verifyManifestPermissions` and `./gradlew :app:testDebugUnitTest` before and after every change, and keep all edits strictly aligned with the offline-first, zero-network, integer-paisa invariants documented in `docs/FINANCIAL_INVARIANTS.md` and `docs/SECURITY_AND_PRIVACY.md`.
