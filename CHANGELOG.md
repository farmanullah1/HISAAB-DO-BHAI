# Changelog

All notable engineering, security, financial integrity, and documentation changes to **Hisaab Do Bhai (حساب دو بھائی)** are documented here.

---

## [Phase 5 — Core UI/UX Redesign] (Completed)

### Home Dashboard & Plans Hub (`ui/screens/home/`, `PlansHubScreen.kt`, `AppPreferencesStore.kt`, `HisaabViewModel.kt`, `HisaabNavGraph.kt`)
- Upgraded `BalanceHeroCard`, `UpcomingCard`, `HomeCustomizeSheet`, `RecentTransactionsCard`, and `HomeScreen` to Frosted Emerald Glass (`GlassCard`, `GlassSurface`, `GlassAtmosphereBackdrop`, `AmountStyle`), adding a distinct `Reserved` pill (`hero_reserved_badge`) when unscoped, a `"All ×"` scope clear pill, and quick shortcuts on `HomeScreen` for tools pinned from Plans.
- Redesigned `PlansHubScreen` onto `GlassTopBar`, transparent `Scaffold`, `GlassFilterRow` (`All` / `Pinned`), live keyword search (`plans_search_input`), categorized workspace sections (`Financial Overview`, `Planning & Budgets`, `Payments & Sharing`, `Community & Islamic Finance`, `Prayer & Daily`), persisted **Pinned Favorites** & **Recently Used** strips (`AppPreferencesStore.pinnedPlanRoutes` / `recentPlanRoutes`), and kept `Diagnostics` tucked inside Settings rather than crowding Plans.

### Transaction Entry, Detail & Ledger (`AddTransactionScreen.kt`, `TransactionDetailScreen.kt`, `LedgerScreen.kt`)
- Migrated `AddTransactionScreen` and `TransactionDetailScreen` to transparent `Scaffold`, `GlassTopBar`, `GlassCard`, `GlassSnackbar`, `GlassDialog`, and `>= 48.dp` touch targets; added in-flight `isSaving` duplicate-submission protection and explicit `onComplete` / `onError` callbacks so save confirmation triggers only after Room persistence completes.
- Upgraded `LedgerScreen` to Frosted Emerald Glass filter chrome, a `"More Filters"` `GlassBottomSheet` (`ledger_more_filters_button`) consolidating timeframe, wallet, category, and tag filters, and clear active filter pills.

### Karz Suite, Settings & Onboarding (`KarzScreen.kt`, `AddKarzScreen.kt`, `DebtDetailScreen.kt`, `ui/screens/debt/`, `ui/karz/`, `ui/screens/settings/`, `OnboardingScreen.kt`)
- Separated Cash (`DebtKind.MONEY`) and Item/Service (`DebtKind.ITEM_SERVICE`) Karz flows across `KarzScreen` (`kind_filter_*`), `AddKarzScreen` (item description/quantity/unit fields + non-cash cash-impact separation), `DebtDetailScreen` / `DebtDetailSections` (`debt_wallet_impact_badge`), `DebtCashDialogs` / `DebtManagementDialogs` (`GlassDialog`, defaulting non-cash repayments to ledger-only), and `KarzSlipGenerator` / `KarzSlipPreviewDialog` (3 slip modes: `REMINDER`, `REPAYMENT_RECEIPT`, `FINAL_SETTLEMENT`).
- Migrated `SettingsScreen`, `SettingsSectionCards`, `SettingsAppearanceCard`, `SettingsDataSections`, `SettingsVaultPinDialog`, and `OnboardingScreen` to Frosted Emerald Glass surfaces with `AmountStyle` numerals, dynamic `Locale.getDefault()` date formatting, explicit offline & encrypted-backup responsibility callouts, and zero-GPS manual prayer city explanation.
- Verified with `verifyManifestPermissions` (zero forbidden permissions), `33` test suites / `169` unit & Robolectric tests (`Phase5UiFlowsTest`, `0` failures), `:app:assembleDebug`, and `:app:lintDebug` (`BUILD SUCCESSFUL`).

---

## [Phase 4 — Frosted Emerald / Hisaab Glass Design System] (Completed)

### Theme, Glass Tokens & Dynamic Harmonization (`ui/theme/`, `data/repository/AppPreferencesStore.kt`, `HisaabViewModel.kt`)
- Evolved the palette and visual system into **Frosted Emerald / Hisaab Glass** while keeping semantic roles, Light/Dark/AMOLED themes, and all 4 `AccentPreset` palettes (`EMERALD_NOOR`, `AMBER_SAFFRON`, `SLATE_INDIGO`, `TERRACOTTA_CLAY`).
- Added `HisaabGlass.kt` (`computeGlassTokens`, `effectiveSurfaceColor`, `GlassAtmosphereBackdrop`, `GlassVariant`) with crisp opaque tonal fallback (`reduceTransparency` toggle in *Settings → Appearance*) and selective RenderEffect blur (`sdk >= 31`, `!reduceTransparency`, `!reduceMotion`, `!isAmoledCanvas`) applied strictly behind root backgrounds rather than on text/numbers/charts.
- Fixed `harmonizeWithDynamicScheme()` in `HisaabColors.kt` so `inkSecondary` meets `>= 4.5:1` contrast against `raised` as well as `canvas` and `surface`.

### Reusable Glass Component Library, Catalogue & Docs (`ui/components/`, `ui/navigation/`, `ui/screens/`)
- Delivered `GlassSurface` / `GlassCard` (`Modifier.hisaabGlass()`), `GlassTopBar`, `GlassBottomSheet`, `GlassDialog`, `GlassButton` / `GlassIconButton`, `GlassInput`, `GlassFilterRow` / `GlassFilterChip`, `GlassProgress` / `GlassCircularProgress`, `GlassChartContainer`, `GlassEmptyState`, `GlassSnackbar`, and `GlassNavigationBar` / `GlassNavigationRail` while keeping legacy `Clay*` / `Hisaab*` APIs delegating cleanly.
- Added debug-only `DesignSystemCatalogueScreen` (`NavScreen.DesignCatalogue`, reachable via *Diagnostics* in `BuildConfig.DEBUG`) with live Light/Dark/AMOLED/Opaque/Reduce-Motion/Accent switches, plus `docs/DESIGN_SYSTEM.md`.
- Verified cleanly with `verifyManifestPermissions`, `32` test suites / `162` passing unit & Robolectric tests (`DesignSystemContrastTest` + `GlassDesignSystemTest`, `0` failures), `assembleDebug`, and `lintDebug` (`0` errors, `200` warnings, `1` hint).

---

## [Phase 3 — Architecture Cleanup & Technical Debt Reduction] (Completed)

### Repository Modularization & Dead-Code Cleanup (`data/repository/`, `ui/`)
- Split cohesive domain operations out of `HisaabRepository.kt` (from 2,207+ lines down to 1,427 lines) into `AppPreferencesStore.kt`, `KarzLedgerRepository.kt`, `KametiZakatRepository.kt`, and `GoalsNeedsRepository.kt` while keeping `HisaabRepository` as the backward-compatible facade for ViewModels and existing tests.
- Removed 9 verified-unused legacy files after repository-wide reference checks: `AccountRepository.kt`, `TransactionRepository.kt`, `KarzRepository.kt`, `ExpressSpeedDialFAB.kt`, `BalanceCard.kt`, `MonthlySummaryCard.kt`, `BudgetSectionCard.kt`, `PendingRecurringCard.kt`, and `ClayAnalyticsSection.kt`.
- Retained and documented `ReceiptPathMigrator.kt` (actively wired into startup seeding, receipt viewing, and tests).

### UI-Data Decoupling, Navigation Scoping & Screen Decomposition
- Added `DiagnosticsViewModel.kt` so `DiagnosticsScreen.kt` no longer accesses `HisaabDao`, `DatabaseSelfCheck`, or `SecurityManager` directly.
- Refactored `DuesCalendarScreen.kt` off direct `DueRepository` calls onto reactive `observeDuesRange` passed from `HisaabViewModel`.
- Extracted `HisaabNavGraph.kt` and `RecoverySetNewPinDialog.kt` from `HisaabApp.kt` (slimming `HisaabApp.kt` from 1,167 to 278 lines) and scoped `StateFlow` collection to individual destination builders rather than collecting 28+ flows at the `NavHost` root.
- Decomposed the 4 largest screen files into focused sub-packages while preserving every existing `testTag` and behavior:
  - `PrayerScreen.kt` (1,321 → 360 lines) + `ui/prayer/components/` (`PrayerTimetableSections.kt`, `PrayerExtrasCards.kt`)
  - `ZakatScreen.kt` (1,242 → 193 lines) + `ui/screens/zakat/` (`ZakatCalculatorSection.kt`, `CharityLogSection.kt`)
  - `DebtDetailScreen.kt` (1,746 → 386 lines) + `ui/screens/debt/` (`DebtDetailSections.kt`, `DebtCashDialogs.kt`, `DebtManagementDialogs.kt`)
  - `SettingsScreen.kt` (1,814 → 617 lines) + `ui/screens/settings/` (`SettingsSectionCards.kt`, `SettingsAppearanceCard.kt`, `SettingsDataSections.kt`, `SettingsVaultPinDialog.kt`)

### Tooling, Adaptive Polish & Documentation Sync
- Renamed app theme resource from `Theme.MyApplication` to `Theme.HisaabDoBhai` (`res/values/themes.xml`, `AndroidManifest.xml`), simplified `WidgetColors.kt`, replaced hardcoded shadow color in `ClayEmptyState.kt`, migrated `ImportBankMessageDialog.kt` & `ReconciliationDialog.kt` to `MenuAnchorType.PrimaryNotEditable`, and added container-aware `ProvideContainerWindowDimensions` (`BoxWithConstraints`) in `WindowClass.kt`.
- Added repository `.editorconfig` and synchronized `README.md`, `CHANGELOG.md`, `docs/IMPROVEMENT_ROADMAP.md`, and `agent.md`.
- Verified cleanly with `verifyManifestPermissions`, `31` test suites / `157` passing unit & Robolectric tests (`0` failures), `assembleDebug`, and `lintDebug` (`0` errors, `199` warnings).

---

## [Phase 2 — Financial Correctness, Database Integrity & Migration Safety] (Completed)

### Accounting Atomicity, Transfers & Idempotency (`HisaabRepository`, `HisaabDao`, `HisaabViewModel`)
- Wrapped multi-table financial writes (`recordExpense`, `recordIncome`, `recordTransfer`, `updateTransaction`, `deleteTransactionGroup`, `batchDeleteTransactions`, `restoreTransactions`, `batchAddTagToTransactions`, `confirmRecurringPayment`, `skipRecurringPayment`, `createSavingsGoal`, `addGoalContribution`, `buyNeed`, `createDebt`, `recordDebtRepayment`, `recordAdditionalAdvance`, `settleDebtWithAdjustment`, `deleteDebt`, `splitDebtIntoInstallments`, `recordKarzInstallmentPayment`, `rescheduleInstallment`, `createKameti`, `recordKametiContribution`, `claimKametiPayout`, `recordCharityPayment`, `importBankTransaction`) inside `db.withTransaction {}` with in-transaction idempotency and duplicate-replay guards.
- Unified `HisaabRepository.recordTransfer()` to write paired debit/credit `TRANSFER` rows sharing a UUID `transferId`, updated `transactionsWithDetails` to coalesce active pairs into a single logical `TransactionItem`, and made `deleteTransactionGroup`, `restoreTransactions`, `batchAddTagToTransactions`, `getTransactionById`, `updateTransaction`, and `HisaabViewModel` undo act on both legs atomically.
- Fixed `HisaabDao.getTotalBalanceFlow()` to include `TRANSFER` inflows and outflows scoped to active (`isArchived = 0`) accounts so total active balance stays strictly conserved when transfers touch archived accounts.
- Fixed `HisaabRepository.deleteDebt()` to unlink referencing transactions and clear `karz_installment` rows (`ON DELETE RESTRICT`) before deleting the debt record.

### Partial Debts, Exports, Receipts & Migrations (`DueRepository`, `StatementExporter`, `ReceiptPathMigrator`, `HisaabDatabase`)
- Included `DebtStatus.PARTIALLY_PAID` alongside `ACTIVE` in `DueRepository`, `NetWorthCalculator`, `SmartAlertEngine`, and `KarzScreen`, computing remaining `outstandingPaisa` from `debt_events`.
- Updated `StatementExporter` to exclude voided transactions (`voidedAtEpochMs != null`) across filtering, CSV, and PDF generation, and switched `exportCsv()` to UTF-8 BOM (`CsvWriter.writeBom`), integer-paisa `CsvWriter.amount()`, and formula-safe `CsvWriter.safeText()`.
- Wired `ReceiptPathMigrator.runIfNeeded()` into startup initialization (`seedInitialDataIfNeeded`), switched `saveReceiptImage()` to unique relative filenames, and enforced safe sandbox path resolution (`resolveReceiptFile`) across receipt viewers.
- Consolidated `domain.Money` digit normalization, paisa scaling, and checked arithmetic onto `core.money.Money` helpers.
- Narrowed Room's destructive fallback in `HisaabDatabase` from unconditional `.fallbackToDestructiveMigration()` to `.fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)`.

### Diagnostics Safety & Tests (`DatabaseSelfCheck`, `DiagnosticsScreen`, docs & suites)
- Kept `DatabaseSelfCheck.runCheck()` strictly read-only, added `duplicate_confirmed_occurrences` detection/repair, and updated `DiagnosticsScreen` to require an explicit confirmation `AlertDialog` with `repairPreview` before running repairs while replacing hardcoded version/keystore claims with live `BuildConfig.VERSION_NAME`, honest unencrypted Room status, and live `SecurityManager` posture.
- Added `DatabaseMigration4To6Test`, `Phase2FinancialInvariantsTest`, and `StatementExporterAndReceiptTest`; published `docs/FINANCIAL_INVARIANTS.md` and `docs/DATABASE_AND_MIGRATIONS.md`.

---

## [Phase 1 — Security, Privacy & Vault Hardening] (Completed)

### Vault Authentication & Lockout (`SecurityManager`, `BiometricLockScreen`, `SettingsScreen`, `HisaabApp`)
- Replaced plaintext `vault_pin` storage with per-install 16-byte `SecureRandom` salted **PBKDF2-HMAC-SHA256** (`210,000` iterations) and constant-time `MessageDigest.isEqual` verification (`VaultPinCodec`), supporting 4–6 digit PINs.
- Added silent one-time migration from legacy plaintext `vault_pin` to salted `vault_pin_hash` with immediate plaintext removal.
- Removed the hardcoded `"1234"` default PIN fallback; `setLockConfigured(true)` refuses to enable lock until a custom PIN is configured, and changing the Vault PIN requires current PIN verification plus confirmation.
- Added persistent exponential failed-attempt lockout across restarts (`5 -> 30s`, `8 -> 2m`, `10+ -> 10m`) with wall-clock rollback clamping and live countdown UI.
- Switched the 15-second background lock grace window to monotonic `SystemClock.elapsedRealtime()`.
- Enforced `BIOMETRIC_STRONG` on Android 11+ (API 30+), explicit biometric enrollment/hardware/lockout error mapping, and `CancellationSignal` lifecycle cleanup.
- Added offline **"Forgot PIN?"** recovery: biometric recovery (`isRecovery = true`) followed by a mandatory **Set New Vault PIN** dialog before allowing navigation/deep links, or a 2-step destructive **Erase & Reset Vault** (`eraseVaultAndReset()`) with explicit backup warning and `RESET` confirmation.

### OS Privacy & Backup Hardening (`BackupManager`, `DatabaseBackupHelper`, `HisaabRepository`, XML rules)
- Populated `res/xml/data_extraction_rules.xml` and `res/xml/backup_rules.xml` to explicitly exclude `hisaab_security_prefs.xml`, `hisaab_prefs.xml`, `prayer_alarm_codes.xml`, `hisaab_database.db*`, `receipts`, and `exports`.
- Expanded `exportAllDataAsJson()` and `restoreAllDataFromJson()` to serialize and restore **all 26 Room tables** and previously omitted columns while maintaining v1 `.hisaab` / v2.1 JSON backward compatibility.
- Added `BackupJsonValidator`, `sanitizeReceiptEntryName` (Zip-Slip path traversal protection), manifest version via `BuildConfig.VERSION_NAME`, schema range validation (`1..6`), and receipt directory snapshot/rollback around atomic `db.withTransaction {}` restores.
- Unified `HisaabRepository.exportDataAsJsonFile()` and `restoreDataFromJson()` onto the validated 26-table transactional helper and added explicit data-replacement warning copy in `RestoreDataDialog`.
- Updated `SettingsScreen` version display to `BuildConfig.VERSION_NAME` and verified zero `Log` / `println` statements leak sensitive user data.
- Added `SecurityManagerTest` and `BackupManagerTest`; published `docs/SECURITY_AND_PRIVACY.md`.

---

## [Phase 0 — Engineering Audit & Baseline] (Completed)

- Recorded verified pre-change baseline (`verifyManifestPermissions`, 26 unit/Robolectric test suites / 135 tests passing, `assembleDebug`, and `lintDebug`).
- Published `docs/IMPROVEMENT_ROADMAP.md` and synchronized `agent.md` with factual findings across all modules.
