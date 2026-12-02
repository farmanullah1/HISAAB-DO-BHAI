# Database Architecture, Schema & Migrations

This document describes the Room SQLite schema, migration safety policy, integrity diagnostics, and receipt path normalization in **Hisaab Do Bhai (حساب دو بھائی)** as of Phase 2.

---

## 1. Storage Posture & Configuration

- **Database Engine:** Standard Android Room SQLite (`hisaab_database.db`, **version 6**, `exportSchema = true`).
- **Encryption Posture:** Kept as **standard unencrypted Room SQLite** per product decision. Data confidentiality at rest relies on Android File-Based Encryption (FBE), the device lockscreen, in-app PBKDF2/Biometric Vault Lock (`SecurityManager`), optional `FLAG_SECURE`, explicit OS backup exclusions (`data_extraction_rules.xml`, `backup_rules.xml`), and AES-256-GCM encrypted `.hisaab` portable backups (`BackupCrypto` / `BackupManager`).
- **DAOs (`app/src/main/java/com/example/data/database/`):** `HisaabDao`, `PrayerDao`, `SettingDao`, `TemplateDao`, `GoalDao`.
- **Exported Schemas:** `app/schemas/com.example.data.database.HisaabDatabase/5.json` and `6.json`.

---

## 2. Migration Policy & Safety

Implemented in `app/src/main/java/com/example/data/database/HisaabDatabase.kt`:

1. **Supported Upgrade Paths:**
   - `MIGRATION_4_5`: Adds `kind`, `itemDescription`, `itemQuantity`, `itemUnit`, `estimatedValuePaisa` (plus index) to `debts`; adds `sourceType`, `sourceId`, `transferId`, `reversalOfId`, `voidedAtEpochMs`, `updatedAtEpochMs` (plus indexes) to `transactions`; creates `kameti`, `kameti_contribution`, `kameti_payout`, `karz_installment`, `charity_record`, `zakat_calculation`, `category_budget`, `audit_log`, `user_reminder`, and `import_fingerprint`.
   - `MIGRATION_5_6`: Creates `mosque`, `mosque_jamaat` (`ON DELETE CASCADE`), `app_setting`, `txn_template`, `savings_goal`, and `goal_entry` (`ON DELETE CASCADE`).
2. **Narrowed Destructive Fallback:**
   - Replaced blind `.fallbackToDestructiveMigration()` with `.fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)`.
   - Only unsupported legacy schemas (`v1..v3`, predating `4.json` history) fall back destructively; `v4`, `v5`, and `v6` installations cannot be silently wiped on upgrade.

---

## 3. Schema Summary (26 Entities)

| Domain | Tables (26 Total) | Foreign Key / Special Behavior |
|---|---|---|
| **Core Ledger** | `accounts`, `categories`, `transactions`, `receipt_attachments`, `reserved_amounts` | Transfers use paired `TRANSFER` rows linked by UUID `transferId`; soft voids set `voidedAtEpochMs` |
| **Karz (Debts)** | `debts`, `debt_events`, `karz_installment` | `debt_events` cascades on `debts(id)`; `karz_installment` uses `ON DELETE RESTRICT` (handled safely inside `HisaabRepository.deleteDebt`) |
| **Kameti** | `kameti`, `kameti_contribution`, `kameti_payout` | Both child tables enforce `ON DELETE RESTRICT` on `kameti(id)` with unique `(kametiId, installmentIndex)` / `(kametiId)` |
| **Zakat & Charity** | `charity_record`, `zakat_calculation` | Immutable calculation snapshots optionally linked from `charity_record.zakatCalculationId` |
| **Budgets & Goals** | `category_budget`, `savings_goal`, `goal_entry` | `category_budget` unique `(categoryId, monthKey)`; `goal_entry` cascades on `savings_goal(id)` |
| **Scheduling & Reminders** | `recurring_rules`, `recurring_occurrences`, `needs`, `user_reminder` | `needs` holds wishlist items; `recurring_occurrences` links to posted `transactionId` |
| **Templates & Imports** | `txn_template`, `import_fingerprint`, `audit_log` | `import_fingerprint` enforces unique index on `fingerprint` for duplicate SMS suppression |
| **Prayer & Settings** | `mosque`, `mosque_jamaat`, `app_setting` | `mosque_jamaat` cascades on `mosque(id)` with unique `(mosqueId, prayer, effectiveFromEpochDay)` |

---

## 4. Startup Path Normalization & Read-Only Integrity Diagnostics

- **`ReceiptPathMigrator` (`app/src/main/java/com/example/core/receipt/ReceiptPathMigrator.kt`):**
  - Invoked during startup initialization inside `HisaabRepository.seedInitialDataIfNeeded()`.
  - Normalizes legacy absolute file paths in `receipt_attachments.localRelativePath`, `transactions.receiptPath`, and `debt_events.receiptPath` to relative filenames under `filesDir/receipts/` inside `db.withTransaction {}`, marking vanished files as `missing:<filename>`.
  - `resolveReceiptFile()` rejects `missing:` sentinels and any traversal path outside `filesDir`.
- **`DatabaseSelfCheck` (`app/src/main/java/com/example/core/diagnostics/DatabaseSelfCheck.kt`) & `DiagnosticsScreen.kt`:**
  - `runCheck()` is strictly **read-only** and scans for `negative_amounts`, `orphaned_transfers`, `orphaned_settlements`, `missing_receipts`, `duplicate_confirmed_occurrences`, and `invalid_jamaat_rules`.
  - Repairs run ONLY after the user taps a finding's repair action in `DiagnosticsScreen` and confirms inside an explicit `AlertDialog` previewing `repairPreview`; repairs execute inside `db.withTransaction {}` and record `AuditLogEntity` entries.

---

## 5. Automated Schema & Integrity Tests

- `app/src/test/java/com/example/DatabaseMigrationTest.kt` (`v4 -> v5`)
- `app/src/test/java/com/example/DatabaseMigration5To6Test.kt` (`v5 -> v6` + `PRAGMA foreign_key_check`)
- `app/src/test/java/com/example/DatabaseMigration4To6Test.kt` (full 10-table `v4 -> v5 -> v6` path, balances, 26 tables, FK checks)
- `app/src/test/java/com/example/core/DatabaseSelfCheckTest.kt` & `core/StatementExporterAndReceiptTest.kt`
