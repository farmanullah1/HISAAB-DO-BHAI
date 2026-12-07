# Hisaab Do Bhai (حساب دو بھائی) — Engineering Audit & Improvement Roadmap

**Audit Scope:** Full repository inspection (`app/src/main`, `app/src/test`, Gradle build/manifests, Room schemas, docs)  
**Target Direction:** 100% Offline-First Pakistani Personal Finance & Salah Companion, evolving toward **Frosted Emerald Glass with opaque fallback** in Phases 4–5.  
**Current Execution Scope:** Phase 0 (Audit & Baseline) → Phase 1 (Security, Privacy & Vault Hardening) → Phase 2 (Financial Correctness, Atomicity & Migration Safety) → Phase 3 (Architecture Cleanup & Technical Debt Reduction) → Phase 4+ (UI Design System & Feature Enhancements).

---

## 1. Recorded Baseline (Verified Before Any Code Changes)

All commands below were executed directly against the repository workspace using the system `gradle` CLI (`gradlew` does not exist in this repository; `git` history is absent in this workspace):

| Check | Command | Observed Result |
|---|---|---|
| **Git Status** | `git status` | Exit code `128` (`not a git repository` — workspace has no `.git` metadata). |
| **Permissions + Full Unit/Robolectric Suite** | `gradle verifyManifestPermissions :app:testDebugUnitTest --console=plain` | **BUILD SUCCESSFUL** (`1m 44s`). `verifyManifestPermissions`: `SUCCESS: All merged manifests verified. Zero forbidden permissions found across all artifacts.` **26 test suites, 135 tests, 0 failures, 0 errors, 0 skipped** (all Robolectric `@Config(sdk = [36])` suites passed offline). |
| **Debug APK + Android Lint** | `gradle :app:assembleDebug :app:lintDebug --console=plain` | **BUILD SUCCESSFUL** (`3m 8s`). `app/build/reports/lint-results-debug.html`: **0 errors, 183 warnings, 1 hint**. |

### Lint Warning Breakdown (`lintDebug`)
- `UseKtx` (50), `HardcodedText` (28), `GradleDependency` (25), `UnusedResources` (25), `UnusedAttribute` (18), `NewerVersionAvailable` (9), `Overdraw` (7), `IconLocation` (6), `IconLauncherShape` (5), `ConstantLocale` (4), `PluralsCandidate` (3), `AndroidGradlePluginVersion` (2), `RedundantLabel` (1), `ReportShortcutUsage` (1).

### Test Suite Inventory (26 Suites, 135 Tests)
- `AccountingInvariantsTest`, `DatabaseMigrationTest`, `DatabaseMigration5To6Test`, `DesignSystemContrastTest`, `DueRepositoryDateTest`, `ExampleRobolectricTest`, `ExampleUnitTest`, `FeaturePolishUnitTest`, `FinancialEngineTest`, `KametiAndZakatTest`, `KarzAcceptanceTest`, `KarzMoneyVsItemTest`, `MoneyTest`, `NewFeaturesTest`, `PrayerEngineTest`
- `core/BackupCryptoTest`, `core/BankMessageParserTest`, `core/CsvWriterTest`, `core/DatabaseSelfCheckTest`, `core/InstallmentSplitterTest`, `core/MoneyCoreTest`, `core/NisabCalculatorTest`, `core/PkrFormatterTest`
- `core/finance/FinancePolishEnginesTest`, `core/finance/InsightsTagsCalculatorsTest`
- `widget/WidgetDataTest`

---

## 2. Feature Inventory (Entry Points, UI, State, Data, Tests)

| Feature | Entry Point(s) | UI Screen(s) | ViewModel / State | Repository / Engine | Entities / Prefs / Files | Background Services & Tests |
|---|---|---|---|---|---|---|
| **1. Onboarding & Starter Seed** | `MainActivity` → `HisaabApp` | `OnboardingScreen.kt` | `HisaabViewModel` | `HisaabRepository`, `PrayerRepository` | `accounts`, `categories`, `app_setting`, `hisaab_prefs` (`onboarding_completed`, `hisaab_seeded_v2`) | Covered indirectly by repo defaults; UI flow not test-covered |
| **2. Home Dashboard & Scoped Wallets** | `NavScreen.Home` | `HomeScreen.kt` & 11 sub-cards, `HomeCustomizeSheet.kt` | `HisaabViewModel`, `PrayerViewModel` | `HomeDashboardConfig`, `SmartAlertEngine`, `BudgetPaceCalculator` | `accounts`, `transactions`, `category_budget`, `savings_goal`, `hisaab_prefs` (`home_layout_config`, `dismissed_alert_ids`) | `FinancePolishEnginesTest` |
| **3. Transactions, Templates & Receipts** | `NavScreen.AddTransaction`, `NavScreen.TransactionDetail`, FAB, `hisaab://add` | `AddTransactionScreen.kt`, `TransactionDetailScreen.kt`, `ReceiptViewerDialog.kt`, `NumericKeypad.kt` | `HisaabViewModel` | `HisaabRepository`, `TransactionTagCodec`, `domain/Money.kt` | `transactions`, `receipt_attachments`, `txn_template`, `filesDir/receipts/` | `AccountingInvariantsTest`, `FinancialEngineTest` |
| **4. Ledger, Batch Actions, SMS Import & Export** | `NavScreen.Ledger`, `ACTION_SEND` (`text/plain`) | `LedgerScreen.kt`, `ImportBankMessageDialog.kt`, `StatementExportDialog.kt` | `HisaabViewModel` | `HisaabRepository`, `BankMessageParser`, `StatementExporter`, `CsvWriter` | `transactions`, `import_fingerprint`, `cacheDir/statements/` | `BankMessageParserTest`, `CsvWriterTest`, `InsightsTagsCalculatorsTest` |
| **5. Karz (Money/Item Debts, Installments & Slips)** | `NavScreen.Karz`, `hisaab://add_karz` | `KarzScreen.kt`, `AddKarzScreen.kt`, `DebtDetailScreen.kt`, `KarzSlipPreviewDialog.kt` | `HisaabViewModel` | `HisaabRepository`, `InstallmentSplitter`, `KarzSlipGenerator` | `debts`, `debt_events`, `karz_installment`, linked `transactions` | `KarzAcceptanceTest`, `KarzMoneyVsItemTest`, `InstallmentSplitterTest` |
| **6. Kameti (Rotating Committees)** | `PlansHubScreen` → `NavScreen.Kameti` | `KametiScreen.kt` | `HisaabViewModel` | `HisaabRepository` | `kameti`, `kameti_contribution`, `kameti_payout`, linked `transactions` | `KametiAndZakatTest` |
| **7. Zakat Calculator & Charity** | `PlansHubScreen` → `NavScreen.Zakat` | `ZakatScreen.kt` | `HisaabViewModel` | `NisabCalculator`, `ZakatProgressCalculator`, `HisaabRepository` | `zakat_calculation`, `charity_record`, linked `transactions` | `KametiAndZakatTest`, `NisabCalculatorTest` |
| **8. Savings Jars & Net Worth** | `PlansHubScreen` → `NavScreen.Goals` / `NetWorth` | `SavingsGoalsScreen.kt`, `NetWorthScreen.kt` | `HisaabViewModel` | `HisaabRepository`, `GoalDao`, `NetWorthCalculator` | `savings_goal`, `goal_entry`, linked `transactions` | `FeaturePolishUnitTest`, `FinancePolishEnginesTest` |
| **9. Spending Insights** | `PlansHubScreen` → `NavScreen.Insights` | `SpendingInsightsScreen.kt`, `ClayDonutChart.kt`, `ClayBarChart.kt` | `HisaabViewModel` | `SpendingInsightsCalculator` | `transactions`, `accounts`, `categories` | `InsightsTagsCalculatorsTest` |
| **10. Dues Calendar, Recurring & Reminders** | `PlansHubScreen` → `NavScreen.Dues`, `FinanceReminderWorker` | `DuesCalendarScreen.kt`, `AddRecurringRuleDialog.kt` | **Direct UI → `DueRepository`** (`DuesCalendarScreen` bypasses VM for direct reads) + `HisaabViewModel` | `DueRepository`, `HisaabRepository` | `debts`, `karz_installment`, `recurring_rules`, `recurring_occurrences`, `user_reminder`, `app_setting` | `FinanceReminderWorker`, `DueRepositoryDateTest` |
| **11. Plans Tools & Global Search** | `NavScreen.Plans` | `PlansHubScreen.kt`, `NeedsScreen.kt`, `BillSplitterScreen.kt`, `QuickCalculatorScreen.kt`, `GlobalSearchScreen.kt` | `HisaabViewModel` | `BillSplitterCalculator`, `FinancialCalculators`, `HisaabRepository` | `needs`, `transactions`, `debts`, `kameti` | `InsightsTagsCalculatorsTest`, `FeaturePolishUnitTest` |
| **12. Prayer Times, Mosques, Qibla & Salah** | `PlansHubScreen` → `NavScreen.Prayer`, `hisaab://prayer` | `PrayerScreen.kt`, `PrayerSettingsScreen.kt` | `PrayerViewModel` | `PrayerRepository`, `RoomSettingsStore`, `PrayerCalculator`, `SalahTrackerEngine`, `Qibla`, `HijriDate` | `mosque`, `mosque_jamaat`, `app_setting` | `PrayerAlarmReceiver`, `SystemEventReceiver`, `PrayerTopUpWorker`, `PrayerEngineTest` |
| **13. Home Screen Widgets** | `Widget*Receiver`, `NavScreen.Widgets` | `WidgetsSettingsScreen.kt`, 6 Glance widgets | `RoomSettingsStore`, `HisaabDatabase`, `PrayerRepository` | `WidgetData.kt`, `WidgetActions.kt`, `WidgetColors.kt` | All active finance + prayer stores | `WidgetRefreshWorker`, `WidgetDataTest` |
| **14. Security, Backup & Diagnostics** | `NavScreen.Settings`, `NavScreen.Diagnostics`, lock gate | `BiometricLockScreen.kt`, `SettingsScreen.kt`, `DiagnosticsScreen.kt`, `BackupDialogs.kt`, `RestoreDataDialog.kt` | `SecurityManager`, `HisaabViewModel`, **Direct UI → `HisaabDao` & `DatabaseSelfCheck`** (`DiagnosticsScreen`) | `BackupCrypto`, `BackupManager`, `DatabaseBackupHelper`, `DatabaseSelfCheck` | `hisaab_security_prefs`, `audit_log`, all 26 DB tables, `filesDir/receipts/` | `BackupCryptoTest`, `DatabaseSelfCheckTest` |

---

## 3. Classified Audit Findings

### A. Confirmed Defects (P0 / P1)

1. **[P0 Security] Plaintext PIN + Default `"1234"` Fallback (`ui/security/SecurityManager.kt:108-123`, `BiometricLockScreen.kt:146`, `SettingsScreen.kt:976`)**
   - `vault_pin` is saved raw in `hisaab_security_prefs` (`SharedPreferences`).
   - `verifyPin()` accepts `"1234"` whenever `vault_pin` is unset, and `SettingsScreen` allows toggling lock on without setting a PIN while telling users `"Default is 1234"`.
   - Missing PIN confirmation on setup, attempt rate-limiting/lockout across restarts, and offline forgotten-PIN recovery.
2. **[P0 Data Loss + Security] Incomplete Backup Serialization/Restore & Missing Zip-Slip Guard (`core/backup/DatabaseBackupHelper.kt`, `BackupManager.kt`, `HisaabRepository.kt:1980-2113`)**
   - `exportAllDataAsJson()` omits **14 of 26 Room tables**: `debt_events`, `karz_installment`, `kameti`, `kameti_contribution`, `kameti_payout`, `charity_record`, `zakat_calculation`, `category_budget`, `recurring_occurrences`, `txn_template`, `savings_goal`, `goal_entry`, `import_fingerprint`, and `audit_log`, plus several columns on exported entities (`sourceType`, `sourceId`, `receiptPath`, `updatedAtEpochMs`, `linkedAccountId`, `settledAtEpochMs`, `writtenOffReason`, `nextDueEpochMs`, `doneAtEpochMs`, `createdAtEpochMs` on reserved amounts).
   - `restoreAllDataFromJson()` deletes `debt_events`, `reserved_amounts`, `recurring_rules`, and `user_reminder` (`lines 236, 241-243`) and **never restores any of those 4 tables, never restores mosques/jamaat rules, and leaves the 14 omitted tables untouched or inconsistent**.
   - `BackupManager.restoreEncryptedBackup` writes `File(receiptsDir, name)` (`line 158`) without canonical path Zip-Slip validation, has no receipt-directory snapshot/rollback if restore fails mid-way, and hardcodes `"appVersionName": "5.1"` (`line 63`).
   - `HisaabRepository.restoreDataFromJson()` deletes/re-inserts tables outside a single `db.withTransaction {}` block.
3. **[P0 Security/Privacy] Backup Rule Stubs & Deprecated Biometric Policy (`res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`, `SecurityManager.kt:89, 172-228`)**
   - XML extraction rules still hold Android Studio `TODO` template comments instead of explicit exclusions for `hisaab_security_prefs.xml`, `hisaab_database.db*`, `receipts/`, and `statements/` (even though `allowBackup="false"` is present in `AndroidManifest.xml`).
   - `SecurityManager.getBiometricStatus()` calls deprecated `BiometricManager.canAuthenticate()` without explicit `BIOMETRIC_STRONG` authenticator policy and lacks explicit lockout/enrollment/lifecycle cancellation edge-case handling.
4. **[P0 Accounting] Non-Atomic Multi-Writes & Missing Idempotency Guards (`data/repository/HisaabRepository.kt`)**
   - Multi-table writes (`recordExpense`, `recordIncome`, `recordTransfer`, `updateTransaction`, `deleteTransaction`, `batchDeleteTransactions`, `confirmRecurringPayment`, `skipRecurringPayment`, `createDebt`, `recordDebtRepayment`, `recordAdditionalAdvance`, `settleDebtWithAdjustment`, `deleteDebt`, `splitDebtIntoInstallments`, `recordKarzInstallmentPayment`, `createKameti`, `recordKametiContribution`, `claimKametiPayout`, `recordCharityPayment`, `createSavingsGoal`, `addGoalContribution`) execute outside `db.withTransaction {}` (or read pre-condition state before entering `withTransaction`).
   - Repeated taps/retries can double-confirm `RecurringOccurrenceEntity`, double-claim `KametiPayoutEntity`, or overpay installments/Kameti cycles.
   - `deleteDebt()` crashes on FK `ON DELETE RESTRICT` when `karz_installment` rows exist and leaves `transactions.debtId` dangling.
5. **[P0 Accounting] Transfer Pair & Archived-Account Total Balance Mismatch (`HisaabRepository.kt:734`, `HisaabDao.kt:56-84`, `DatabaseSelfCheck.kt:51-53`)**
   - `HisaabRepository.recordTransfer()` inserts 1 row with `transferId = null`, whereas `DatabaseSelfCheck` expects paired rows sharing `transferId` (and flags 1-row transfers with non-null `transferId` as `orphaned_transfers`).
   - `HisaabDao.getTotalBalanceFlow()` sums only `INCOME` and `EXPENSE` across active accounts (`lines 78-84`), ignoring `TRANSFER` legs involving archived accounts and breaking sum-of-active-account balance conservation.
6. **[P0 Accounting] DueRepository Skips Partially Paid Debts (`data/repository/DueRepository.kt:42, 51, 73`)**
   - Filters `status == DebtStatus.ACTIVE`, excluding `DebtStatus.PARTIALLY_PAID` debts/installments from Upcoming Dues and notifications, and uses `originalPrincipalPaisa` instead of remaining `outstandingPaisa`.
7. **[P0 Accounting / Export] Floating-Point & CSV Safety Gaps (`core/export/StatementExporter.kt:92`, `domain/Money.kt`)**
   - `StatementExporter` computes CSV amounts via `tx.amountPaisa / 100.0`, includes `voidedAtEpochMs != null` transactions unless pre-filtered by callers, omits `CsvWriter.safeText()` formula-injection neutralization, and lacks a UTF-8 BOM.
   - Duplicate currency formatters (`com.example.domain.Money` vs `com.example.core.money.Money` + `PkrFormatter`) drift in symbol/grouping conventions (`Rs. 1,234.56` vs `₨ 12,34,567`).
8. **[P0 Safety / UX] Diagnostics Auto-Repair Without Confirmation & Misleading Labels (`ui/screens/DiagnosticsScreen.kt:187, 255, 263, 290-303`)**
   - Tapping `"Run self-check"` silently executes `DatabaseSelfCheck.repairFinding()` (`lines 296-299`) without showing findings, `repairPreview`, or asking for user confirmation.
   - Hardcodes `"5.2 (Clay Noor)"` (`lines 187, 255`) and falsely prints `"Security Lock: Hardware Keystore Verified"` (`line 263`).
9. **[P0 Data Loss Risk] Blind Destructive Migration Fallback (`data/database/HisaabDatabase.kt:321`)**
   - Uses `.fallbackToDestructiveMigration()` without restricting to unsupported historical pre-v4 versions; `app/schemas/` contains `5.json` and `6.json` only (`1..4.json` do not exist).
10. **[P1 Receipt Resolution] Dead Migrator & Path Resolution Gap (`core/receipt/ReceiptPathMigrator.kt`, `HisaabRepository.saveReceiptImage`, `ReceiptViewerDialog.kt:43`, `TransactionDetailDialog.kt:186`)**
    - `saveReceiptImage` stores `targetFile.absolutePath` rather than relative filenames, while `ReceiptPathMigrator` is never invoked.

### B. Confirmed Technical Debt (P1 / P2)

- **Monolithic Files:** `HisaabRepository.kt` (2,207 lines), `DebtDetailScreen.kt` (1,746 lines), `SettingsScreen.kt` (1,727 lines), `PrayerScreen.kt` (1,321 lines), `HisaabViewModel.kt` (1,299 lines), `ZakatScreen.kt` (1,242 lines), `AddTransactionScreen.kt` (1,171 lines), `LedgerScreen.kt` (1,112 lines), `HisaabApp.kt` (1,043 lines, collects 28+ root flows).
- **Direct Data Layer Coupling in UI:** `DuesCalendarScreen` reads `DueRepository` directly; `DiagnosticsScreen` calls `HisaabDao` and `DatabaseSelfCheck` directly.
- **Dead / Superseded Code:** `AccountRepository.kt`, `TransactionRepository.kt`, `KarzRepository.kt` have zero active callers; legacy UI components `ExpressSpeedDialFAB.kt`, `BalanceCard.kt`, `MonthlySummaryCard.kt`, `BudgetSectionCard.kt`, `PendingRecurringCard.kt`, `ClayAnalyticsSection.kt` are unused.
- **Unused Build Plugins:** `com.google.gms.google-services` and `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` + `firebase-bom` are configured in `app/build.gradle.kts` even though all Firebase libraries are commented out and the app is 100% offline.
- **UI/Theme/Lint Debt:** Generic `Theme.MyApplication` style name (`AndroidManifest.xml`, `themes.xml`), `WindowClass.kt` reading `LocalConfiguration.current`, deprecated `menuAnchor()` calls (`ImportBankMessageDialog.kt`, `ReconciliationDialog.kt`), `WidgetColors.kt:64` redundant `.let`, and 28 `[HardcodedText]` + 4 `[ConstantLocale]` lint warnings.

### C. Outdated Documentation
- `README.md`, `Up_Until_Now.md`, `brain.md`, `newUpdate.md`, `Hisaab_Do_Bhai_Master_Specification*.md`, and `docs/QA_DEFECTS.md` describe obsolete v5 schema counts, 5-tab navigation, and old color palettes.

### D. Needs Runtime / Device Verification (Cannot Verify Without Device / ADB)
- Real physical-device fingerprint prompt behavior across OEMs (Android 9–16), `FLAG_SECURE` Recents thumbnail redaction on OEM launchers, `SCHEDULE_EXACT_ALARM` grant UX, and battery-optimization OEM prayer alarm delivery.

### E. Not an Issue
- **Manifest Permission Posture:** `verifyManifestPermissions` guarantees zero forbidden permissions (`INTERNET`, SMS, storage, location, camera, `USE_EXACT_ALARM`).
- **Offline Bank SMS Parsing & Android Photo Picker:** Strictly manual/share-sheet paste and zero-permission `PickVisualMedia`.
- **Internal Deep Links (`hisaab://`):** Triggered only from shortcuts/widgets/notifications without an exported `<intent-filter>`, keeping external URI injection surface closed (keep internal per user decision).
- **Standard Room Threat Model Choice:** Intentionally unencrypted Room SQLite (keep Room standard per user decision, documented transparently).

---

## 4. Phased Execution Plan & Acceptance Criteria

### Phase 0 — Engineering Audit & Baseline *(Completed)*
- Recorded baseline builds, manifest verification, unit/Robolectric tests (`26` suites / `135` tests), and Lint baseline; created `docs/IMPROVEMENT_ROADMAP.md` and `agent.md`.

### Phase 1 — Security, Privacy & Vault Hardening *(Completed)*
- **Targets:** `ui/security/SecurityManager.kt`, `ui/security/BiometricLockScreen.kt`, `ui/screens/SettingsScreen.kt`, `ui/HisaabApp.kt`, `MainActivity.kt`, `core/backup/BackupCrypto.kt`, `BackupManager.kt`, `DatabaseBackupHelper.kt`, `data/repository/HisaabRepository.kt`, `ui/components/BackupDialogs.kt`, `RestoreDataDialog.kt`, `res/xml/data_extraction_rules.xml`, `backup_rules.xml`, `ui/screens/DiagnosticsScreen.kt`.
- **Completed Deliverables:**
  1. Replaced plaintext `vault_pin` with per-install salted **PBKDF2-HMAC-SHA256** (`210,000` iterations, 16-byte salt, constant-time `MessageDigest.isEqual`) + one-time silent migration & removal of legacy `vault_pin`.
  2. Completely removed `"1234"` default PIN fallback; require custom 4–6 digit PIN + confirmation before enabling lock; require current PIN when changing PIN.
  3. Added persistent exponential failed-attempt lockout across restarts (`5 -> 30s`, `8 -> 2m`, `10+ -> 10m`) and offline **Forgot PIN?** recovery (**Unlock with Biometrics** if enabled & enrolled → prompt new PIN, OR 2-step destructive **Erase & Reset Vault** with backup warning).
  4. Hardened BiometricPolicy (`BIOMETRIC_STRONG` on API 30+, graceful handling of no hardware / none enrolled / lockout / cancel / lifecycle) and ensured internal deep links stay gated behind `!isLocked`.
  5. Hardened Backup/Restore: serialized & restored **all 26 tables** and fields while keeping v1 `.hisaab` & legacy JSON backward compatibility; pre-validated manifest, SHA-256, schema version (`<= 6`), and ZIP entry canonical paths (Zip-Slip guard) before mutating data; added receipt-directory snapshot/rollback on failure; wrapped DB restore in `db.withTransaction {}`; fixed `BuildConfig.VERSION_NAME`.
  6. Excluded `hisaab_security_prefs.xml`, `hisaab_prefs.xml`, `prayer_alarm_codes.xml`, `hisaab_database*`, `receipts/`, and `exports/` in `data_extraction_rules.xml` & `backup_rules.xml`; verified zero sensitive logging.
  7. Added `SecurityManagerTest` & `BackupManagerTest`; published `docs/SECURITY_AND_PRIVACY.md` and updated `CHANGELOG.md` + `agent.md`.

### Phase 2 — Financial Correctness, Database Integrity & Migration Safety *(Completed)*
- **Targets:** `data/repository/HisaabRepository.kt`, `DueRepository.kt`, `data/database/HisaabDatabase.kt`, `HisaabDao.kt`, `core/money/*`, `domain/Money.kt`, `core/export/StatementExporter.kt`, `core/receipt/*`, `core/diagnostics/DatabaseSelfCheck.kt`, `ui/screens/DiagnosticsScreen.kt`, `ui/components/ReceiptViewerDialog.kt`, `TransactionDetailDialog.kt`, `ui/viewmodel/HisaabViewModel.kt`.
- **Completed Deliverables:**
  1. Wrapped multi-table financial writes (`recordExpense`, `recordIncome`, `recordTransfer`, `updateTransaction`, `deleteTransactionGroup`, `batchDeleteTransactions`, `restoreTransactions`, `batchAddTagToTransactions`, `confirmRecurringPayment`, `skipRecurringPayment`, Karz advances/repayments/installments/settle/delete, Kameti contributions/payouts, charity payments, savings goals, `buyNeed`, `importBankTransaction`) inside `db.withTransaction {}` with idempotency guards.
  2. Unified paired debit/credit transfers sharing stable `transferId` (atomic edit/void/delete/restore of both sides, display deduplication in `transactionsWithDetails`, accurate `getTotalBalanceFlow()` including archived-account transfers).
  3. Fixed `DueRepository`, `NetWorthCalculator`, `SmartAlertEngine`, and `KarzScreen` (`PARTIALLY_PAID` & `outstandingPaisa`), wired `ReceiptPathMigrator` + unified safe `resolveReceiptFile()`, hardened `StatementExporter` (`Long` paisa formatting, void exclusion, `CsvWriter.safeText()`, UTF-8 BOM), and consolidated `domain.Money` onto `core.money.Money` helpers.
  4. Replaced unconditional `.fallbackToDestructiveMigration()` with `.fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)` and added `DatabaseMigration4To6Test`.
  5. Upgraded `DatabaseSelfCheck` (read-only scans, `duplicate_confirmed_occurrences` check & repair) and updated `DiagnosticsScreen` to require an explicit confirmation `AlertDialog` with `repairPreview` before applying repairs; replaced hardcoded version & false `"Hardware Keystore Verified"` label.
  6. Added `DatabaseMigration4To6Test`, `Phase2FinancialInvariantsTest`, and `StatementExporterAndReceiptTest` (`31 suites, 157 tests` passing); published `docs/FINANCIAL_INVARIANTS.md` & `docs/DATABASE_AND_MIGRATIONS.md`; updated `CHANGELOG.md` + `agent.md`.

### Phase 3 — Architecture Cleanup & Technical Debt Reduction *(Completed)*
- **Targets:** `data/repository/*`, `ui/HisaabApp.kt`, `ui/navigation/HisaabNavGraph.kt`, `ui/viewmodel/DiagnosticsViewModel.kt`, `ui/screens/DiagnosticsScreen.kt`, `DuesCalendarScreen.kt`, `DebtDetailScreen.kt` + `ui/screens/debt/*`, `SettingsScreen.kt` + `ui/screens/settings/*`, `ZakatScreen.kt` + `ui/screens/zakat/*`, `PrayerScreen.kt` + `ui/prayer/components/*`, `WindowClass.kt`, `.editorconfig`, `README.md`, `CHANGELOG.md`, `agent.md`.
- **Completed Deliverables:**
  1. Modularized `HisaabRepository.kt` (`2,207` → `1,427` lines) by extracting cohesive domain repositories/stores (`AppPreferencesStore`, `KarzLedgerRepository`, `KametiZakatRepository`, `GoalsNeedsRepository`) behind the existing repository facade.
  2. Deleted 9 verified-unused legacy files (`AccountRepository.kt`, `TransactionRepository.kt`, `KarzRepository.kt`, `ExpressSpeedDialFAB.kt`, `BalanceCard.kt`, `MonthlySummaryCard.kt`, `BudgetSectionCard.kt`, `PendingRecurringCard.kt`, `ClayAnalyticsSection.kt`) while preserving active `ReceiptPathMigrator.kt`.
  3. Removed direct `HisaabDao`/`DatabaseSelfCheck` access from `DiagnosticsScreen` (via new `DiagnosticsViewModel`) and removed direct `DueRepository` dependency from `DuesCalendarScreen` (via `observeDuesRange` passed from `HisaabViewModel`).
  4. Extracted `HisaabNavGraph.kt` and `RecoverySetNewPinDialog.kt` from `HisaabApp.kt` (`1,167` → `278` lines) and scoped `StateFlow` collection to individual destination builders rather than collecting 28+ flows at the root `NavHost`.
  5. Decomposed `DebtDetailScreen.kt` (`1,746` → `386` lines), `SettingsScreen.kt` (`1,814` → `617` lines), `ZakatScreen.kt` (`1,242` → `193` lines), and `PrayerScreen.kt` (`1,321` → `360` lines) into focused sub-packages (`ui/screens/debt/`, `ui/screens/settings/`, `ui/screens/zakat/`, `ui/prayer/components/`).
  6. Fixed minor theme/lint quirks (`Theme.HisaabDoBhai`, `MenuAnchorType.PrimaryNotEditable`, `WidgetColors`, `ClayEmptyState`, `ProvideContainerWindowDimensions`), added `.editorconfig`, synchronized docs, and verified `verifyManifestPermissions`, `31` suites / `157` tests (`0` failures), `assembleDebug`, and `lintDebug` (`0` errors, `199` warnings).

### Phase 4 — Visual Design System ("Frosted Emerald / Hisaab Glass") *(Completed)*
- **Targets:** `ui/theme/HisaabColors.kt`, `HisaabGlass.kt`, `HisaabAppTheme.kt`, `ui/components/*`, `ui/navigation/AdaptiveScaffold.kt`, `NavScreen.kt`, `HisaabNavGraph.kt`, `ui/screens/DesignSystemCatalogueScreen.kt`, `ui/screens/DiagnosticsScreen.kt`, `ui/screens/settings/SettingsAppearanceCard.kt`, `data/repository/AppPreferencesStore.kt`, `docs/DESIGN_SYSTEM.md`, `DesignSystemContrastTest.kt`, `GlassDesignSystemTest.kt`.
- **Completed Deliverables:**
  1. Defined Frosted Emerald Glass color & translucent surface tokens (`HisaabGlassTokens`, `GlassAtmosphereBackdrop`, `effectiveSurfaceColor`) with `reduceTransparency` opaque tonal fallback persisted in `AppPreferencesStore` and toggled in *Settings → Appearance*.
  2. Fixed `harmonizeWithDynamicScheme()` in `HisaabColors.kt` so `inkSecondary` meets `>= 4.5:1` WCAG contrast against `canvas`, `surface`, and `raised`.
  3. Delivered cohesive `Glass*` component primitives (`GlassSurface`, `GlassCard`, `GlassTopBar`, `GlassBottomSheet`, `GlassDialog`, `GlassButton`, `GlassIconButton`, `GlassInput`, `GlassFilterChip`, `GlassProgress`, `GlassChartContainer`, `GlassEmptyState`, `GlassSnackbar`, `GlassNavigationBar`/`Rail`) with backward-compatible `Clay*`/`Hisaab*` delegation.
  4. Added `BuildConfig.DEBUG`-gated `DesignSystemCatalogueScreen` (`NavScreen.DesignCatalogue`), `docs/DESIGN_SYSTEM.md`, and `GlassDesignSystemTest`; verified `verifyManifestPermissions`, `32` suites / `162` tests (`0` failures), `assembleDebug`, and `lintDebug` (`0` errors, `200` warnings, `1` hint).

### Phase 5 — Core UI/UX Redesign *(Completed)*
- **Targets:** `ui/screens/home/*`, `PlansHubScreen.kt`, `AddTransactionScreen.kt`, `TransactionDetailScreen.kt`, `LedgerScreen.kt`, `KarzScreen.kt`, `AddKarzScreen.kt`, `DebtDetailScreen.kt`, `ui/screens/debt/*`, `ui/karz/*`, `SettingsScreen.kt`, `ui/screens/settings/*`, `OnboardingScreen.kt`, `HisaabNavGraph.kt`, `AppPreferencesStore.kt`, `HisaabRepository.kt`, `HisaabViewModel.kt`, `Phase5UiFlowsTest.kt`.
- **Completed Deliverables:**
  1. Migrated Home (`BalanceHeroCard`, `UpcomingCard`, `HomeCustomizeSheet`, `RecentTransactionsCard`), Plans Hub (`PlansHubScreen`), Add/Edit Transaction, Transaction Detail, Ledger, Karz (`KarzScreen`, `AddKarzScreen`, `DebtDetailScreen`, `KarzSlipGenerator`, `KarzSlipPreviewDialog`), Settings, and Onboarding to Frosted Emerald Glass surfaces over `GlassAtmosphereBackdrop`.
  2. Added `BalanceHeroCard` reserved pill & wallet-scope clear affordance, Plans search + `Pinned Favorites` / `Recently Used` persistence (`AppPreferencesStore`) + Home pinned shortcuts, and removed `Diagnostics` from `PlansHubScreen`.
  3. Added duplicate-submit `isSaving` guard & `onComplete`/`onError` persistence confirmation in `AddTransactionScreen`, plus a `"More Filters"` `GlassBottomSheet` in `LedgerScreen`.
  4. Separated `DebtKind.MONEY` and `DebtKind.ITEM_SERVICE` across Karz filters, entry inputs, wallet-impact badges (`debt_wallet_impact_badge`), ledger-only repayment defaults, and `REMINDER`/`REPAYMENT_RECEIPT`/`FINAL_SETTLEMENT` slip modes.
  5. Updated `Settings` & `Onboarding` with `GlassDialog` PIN setup, dynamic `Locale.getDefault()` date formatters, plain-English offline & `.hisaab` backup responsibility callouts, and manual zero-GPS prayer city messaging.
  6. Added `Phase5UiFlowsTest` (`7` Compose Robolectric tests); verified `verifyManifestPermissions`, `33` suites / `169` tests (`0` failures), `:app:assembleDebug`, and `:app:lintDebug` (`BUILD SUCCESSFUL`).

### Future Phases (Active Continuation)
- **Phase 6 (Existing Finance Feature Enhancements):** Incremental enhancements to Wallets & balances, manual bank import, Karz partial item returns & interest audit, Kameti irregular/skipped states, Zakat calculation inspection/cloning, Savings & budgets history/carryover, and Insights drill-down & net worth explanations.
- **Phases 7–11:** Dues/recurring management, Prayer/Salah/Ramadan expansions, offline reporting & financial calendar, performance/accessibility sweeps, and final release validation.
