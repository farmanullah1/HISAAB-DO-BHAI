package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CharityRecordEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.ImportFingerprintEntity
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.NeedEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringOccurrenceEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserReminderEntity
import com.example.data.model.ZakatCalculationEntity
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.data.model.AppSettingEntity
import com.example.data.model.TxnTemplateEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.GoalEntryEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.RamadanPlanEntity
import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.CsvMappingProfileEntity
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.ReceiptServiceLogEntity
import com.example.data.model.ForecastScenarioEntity
import com.example.data.model.AutoCategoryRuleEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.PhysicalAssetEntity
import com.example.data.model.SubscriptionPriceLogEntity
import com.example.data.database.PrayerDao
import com.example.data.database.SettingDao
import com.example.data.database.TemplateDao
import com.example.data.database.GoalDao

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Extend debts table
        db.execSQL("ALTER TABLE debts ADD COLUMN kind TEXT NOT NULL DEFAULT 'MONEY'")
        db.execSQL("ALTER TABLE debts ADD COLUMN itemDescription TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE debts ADD COLUMN itemQuantity REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE debts ADD COLUMN itemUnit TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE debts ADD COLUMN estimatedValuePaisa INTEGER DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_kind ON debts (kind)")

        // 2. Extend transactions table
        db.execSQL("ALTER TABLE transactions ADD COLUMN sourceType TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE transactions ADD COLUMN sourceId INTEGER DEFAULT NULL")
        db.execSQL("ALTER TABLE transactions ADD COLUMN transferId TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE transactions ADD COLUMN reversalOfId INTEGER DEFAULT NULL")
        db.execSQL("ALTER TABLE transactions ADD COLUMN voidedAtEpochMs INTEGER DEFAULT NULL")
        db.execSQL("ALTER TABLE transactions ADD COLUMN updatedAtEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_transferId ON transactions (transferId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_sourceType ON transactions (sourceType)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_voidedAtEpochMs ON transactions (voidedAtEpochMs)")

        // 3. Create kameti tables
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS kameti (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                memberCount INTEGER NOT NULL,
                contributionPaisa INTEGER NOT NULL,
                cadence TEXT NOT NULL,
                startDateEpochDay INTEGER NOT NULL,
                totalInstallments INTEGER NOT NULL,
                myPayoutInstallment INTEGER NOT NULL,
                expectedPayoutPaisa INTEGER,
                status TEXT NOT NULL,
                note TEXT NOT NULL,
                archived INTEGER NOT NULL,
                createdAtEpochMs INTEGER NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_kameti_status ON kameti (status)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_kameti_archived ON kameti (archived)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS kameti_contribution (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                kametiId INTEGER NOT NULL,
                installmentIndex INTEGER NOT NULL,
                dueDateEpochDay INTEGER NOT NULL,
                expectedPaisa INTEGER NOT NULL,
                paidPaisa INTEGER NOT NULL,
                status TEXT NOT NULL,
                lastPaidDateEpochDay INTEGER,
                note TEXT NOT NULL,
                FOREIGN KEY (kametiId) REFERENCES kameti(id) ON DELETE RESTRICT
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_kameti_contribution_kametiId ON kameti_contribution (kametiId)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_kameti_contribution_kametiId_installmentIndex ON kameti_contribution (kametiId, installmentIndex)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_kameti_contribution_dueDateEpochDay ON kameti_contribution (dueDateEpochDay)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS kameti_payout (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                kametiId INTEGER NOT NULL,
                expectedDateEpochDay INTEGER NOT NULL,
                expectedPaisa INTEGER,
                receivedPaisa INTEGER,
                receivedDateEpochDay INTEGER,
                status TEXT NOT NULL,
                transactionId INTEGER,
                FOREIGN KEY (kametiId) REFERENCES kameti(id) ON DELETE RESTRICT
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_kameti_payout_kametiId ON kameti_payout (kametiId)")

        // 4. Create karz_installment table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS karz_installment (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                debtId INTEGER NOT NULL,
                number INTEGER NOT NULL,
                totalCount INTEGER NOT NULL,
                dueDateEpochDay INTEGER NOT NULL,
                scheduledPaisa INTEGER NOT NULL,
                paidPaisa INTEGER NOT NULL,
                status TEXT NOT NULL,
                note TEXT NOT NULL,
                FOREIGN KEY (debtId) REFERENCES debts(id) ON DELETE RESTRICT
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_karz_installment_debtId ON karz_installment (debtId)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_karz_installment_debtId_number ON karz_installment (debtId, number)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_karz_installment_dueDateEpochDay ON karz_installment (dueDateEpochDay)")

        // 5. Create charity_record and zakat_calculation tables
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS charity_record (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                category TEXT NOT NULL,
                customCategoryName TEXT,
                recipientName TEXT NOT NULL,
                amountPaisa INTEGER NOT NULL,
                status TEXT NOT NULL,
                plannedDateEpochDay INTEGER,
                paidDateEpochDay INTEGER,
                accountId INTEGER,
                transactionId INTEGER,
                zakatCalculationId INTEGER,
                note TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_charity_record_paidDateEpochDay ON charity_record (paidDateEpochDay)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_charity_record_zakatCalculationId ON charity_record (zakatCalculationId)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS zakat_calculation (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                createdAtEpochMs INTEGER NOT NULL,
                label TEXT NOT NULL,
                standard TEXT NOT NULL,
                weightMgUsed INTEGER NOT NULL,
                ratePerGramPaisa INTEGER NOT NULL,
                rateEnteredDateEpochDay INTEGER NOT NULL,
                rateSource TEXT NOT NULL,
                nisabThresholdPaisa INTEGER NOT NULL,
                eligibleWealthPaisa INTEGER NOT NULL,
                zakatPayablePaisa INTEGER NOT NULL,
                nisabReached INTEGER NOT NULL,
                hawlConfirmedByUser INTEGER NOT NULL,
                assumptionsJson TEXT NOT NULL,
                note TEXT NOT NULL
            )
        """.trimIndent())

        // 6. Create category_budget table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS category_budget (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                categoryId INTEGER NOT NULL,
                monthKey TEXT NOT NULL,
                limitPaisa INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_category_budget_categoryId_monthKey ON category_budget (categoryId, monthKey)")

        // 7. Create audit_log table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS audit_log (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                createdAtEpochMs INTEGER NOT NULL,
                entityType TEXT NOT NULL,
                entityId INTEGER NOT NULL,
                action TEXT NOT NULL,
                amountPaisa INTEGER
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_log_createdAtEpochMs ON audit_log (createdAtEpochMs)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_log_entityType ON audit_log (entityType)")

        // 8. Create user_reminder table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS user_reminder (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                done INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_user_reminder_dateEpochDay ON user_reminder (dateEpochDay)")

        // 9. Create import_fingerprint table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS import_fingerprint (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                fingerprint TEXT NOT NULL,
                transactionId INTEGER NOT NULL,
                createdAtEpochMs INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_import_fingerprint_fingerprint ON import_fingerprint (fingerprint)")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `mosque` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `area` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `isPrimary` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `archived` INTEGER NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mosque_archived` ON `mosque` (`archived`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `mosque_jamaat` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `mosqueId` INTEGER NOT NULL,
                `prayer` TEXT NOT NULL,
                `mode` TEXT NOT NULL,
                `fixedMinute` INTEGER,
                `offsetMinutes` INTEGER,
                `effectiveFromEpochDay` INTEGER NOT NULL,
                FOREIGN KEY(`mosqueId`) REFERENCES `mosque`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mosque_jamaat_mosqueId` ON `mosque_jamaat` (`mosqueId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_mosque_jamaat_mosqueId_prayer_effectiveFromEpochDay` ON `mosque_jamaat` (`mosqueId`, `prayer`, `effectiveFromEpochDay`)")

        db.execSQL("CREATE TABLE IF NOT EXISTS `app_setting` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))")

        // v5.1 tables (§21) — created now so there is ONE migration; the screens that use them arrive in Phase 10
        db.execSQL("CREATE TABLE IF NOT EXISTS `txn_template` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `type` TEXT NOT NULL, `amountPaisa` INTEGER, `accountId` INTEGER, `categoryId` INTEGER, `note` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `useCount` INTEGER NOT NULL, `lastUsedEpochMs` INTEGER NOT NULL, `archived` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_txn_template_sortOrder` ON `txn_template` (`sortOrder`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `savings_goal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `targetPaisa` INTEGER NOT NULL, `targetEpochDay` INTEGER, `createdAtEpochMs` INTEGER NOT NULL, `archived` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `goal_entry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `amountPaisa` INTEGER NOT NULL, `epochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `savings_goal`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_entry_goalId` ON `goal_entry` (`goalId`)")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    private val qtyTagRegex = Regex("""\s*\[qty:(\d+(?:\.\d+)?)\]\s*$""")
    private val membersTagRegex = Regex("""\s*\[members:([^\]]*)\]""")
    private val intervalTagRegex = Regex("""\s*\[interval_days:(\d+)\]""")
    private val receiptTagRegex = Regex("""\s*\[receipt:([^\]]+)\]""")

    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Add allowOverdraft column to accounts (defaults to false / 0)
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `allowOverdraft` INTEGER NOT NULL DEFAULT 0")

        // 2. Add typed itemQuantity and itemUnit columns to debt_events and backfill [qty:...] notes
        db.execSQL("ALTER TABLE `debt_events` ADD COLUMN `itemQuantity` REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE `debt_events` ADD COLUMN `itemUnit` TEXT NOT NULL DEFAULT ''")

        val debtEventUpdates = mutableListOf<Array<Any?>>()
        db.query(
            """
            SELECT de.id, de.note, COALESCE(d.itemUnit, '')
            FROM debt_events de
            LEFT JOIN debts d ON d.id = de.debtId
            """.trimIndent()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val rawNote = cursor.getString(1) ?: ""
                val parentUnit = (cursor.getString(2) ?: "").trim()
                val qtyMatch = qtyTagRegex.find(rawNote)
                val qty = qtyMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.takeIf { it > 0.0 }
                val cleanNote = rawNote.replace(qtyTagRegex, "").trim()
                if (qty != null || parentUnit.isNotEmpty() || cleanNote != rawNote) {
                    debtEventUpdates += arrayOf(qty, parentUnit, cleanNote, id)
                }
            }
        }
        debtEventUpdates.forEach { params ->
            db.execSQL(
                "UPDATE `debt_events` SET `itemQuantity` = ?, `itemUnit` = ?, `note` = ? WHERE `id` = ?",
                params
            )
        }

        // 3. Add typed memberRosterJson and customIntervalDays columns to kameti and backfill note tags
        db.execSQL("ALTER TABLE `kameti` ADD COLUMN `memberRosterJson` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `kameti` ADD COLUMN `customIntervalDays` INTEGER DEFAULT NULL")

        val kametiUpdates = mutableListOf<Array<Any?>>()
        db.query("SELECT id, note FROM kameti").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val rawNote = cursor.getString(1) ?: ""
                val membersMatch = membersTagRegex.find(rawNote)
                val rawMembers = membersMatch?.groupValues?.getOrNull(1)
                    ?.split("|")
                    ?.map { it.trim() }
                    .orEmpty()
                val rosterJson = if (rawMembers.any { it.isNotBlank() }) {
                    org.json.JSONArray(rawMembers).toString()
                } else {
                    null
                }
                val intervalMatch = intervalTagRegex.find(rawNote)
                val intervalDays = intervalMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..365 }
                val cleanNote = rawNote
                    .replace(membersTagRegex, "")
                    .replace(intervalTagRegex, "")
                    .trim()
                if (rosterJson != null || intervalDays != null || cleanNote != rawNote) {
                    kametiUpdates += arrayOf(rosterJson, intervalDays, cleanNote, id)
                }
            }
        }
        kametiUpdates.forEach { params ->
            db.execSQL(
                "UPDATE `kameti` SET `memberRosterJson` = ?, `customIntervalDays` = ?, `note` = ? WHERE `id` = ?",
                params
            )
        }

        // 4. Add typed receiptRelativePath column to kameti_contribution and backfill [receipt:...]
        db.execSQL("ALTER TABLE `kameti_contribution` ADD COLUMN `receiptRelativePath` TEXT DEFAULT NULL")

        val contribUpdates = mutableListOf<Array<Any?>>()
        db.query("SELECT id, note FROM kameti_contribution").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val rawNote = cursor.getString(1) ?: ""
                val receiptMatch = receiptTagRegex.find(rawNote)
                val receiptPath = receiptMatch?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
                val cleanNote = rawNote.replace(receiptTagRegex, "").trim()
                if (receiptPath != null || cleanNote != rawNote) {
                    contribUpdates += arrayOf(receiptPath, cleanNote, id)
                }
            }
        }
        contribUpdates.forEach { params ->
            db.execSQL(
                "UPDATE `kameti_contribution` SET `receiptRelativePath` = ?, `note` = ? WHERE `id` = ?",
                params
            )
        }

        // 5. Audit & clean any corrupt pre-v7 transactions that would violate CHECK constraints
        val now = System.currentTimeMillis()
        val corruptTxIds = mutableListOf<Pair<Long, Long>>()
        db.query(
            """
            SELECT id, amountPaisa FROM `transactions`
            WHERE `amountPaisa` <= 0
               OR (`type` IN ('EXPENSE', 'DEBT_LENT', 'DEBT_REPAYMENT_OUT') AND (`fromAccountId` IS NULL OR `toAccountId` IS NOT NULL))
               OR (`type` IN ('INCOME', 'DEBT_BORROWED', 'DEBT_REPAYMENT_IN') AND (`toAccountId` IS NULL OR `fromAccountId` IS NOT NULL))
               OR (`type` = 'TRANSFER' AND (`fromAccountId` IS NULL AND `toAccountId` IS NULL))
               OR (`type` = 'TRANSFER' AND `fromAccountId` IS NOT NULL AND `toAccountId` IS NOT NULL AND `fromAccountId` = `toAccountId`)
            """.trimIndent()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                corruptTxIds += (cursor.getLong(0) to cursor.getLong(1))
            }
        }
        corruptTxIds.forEach { (txId, amount) ->
            db.execSQL(
                "INSERT INTO `audit_log` (`createdAtEpochMs`, `entityType`, `entityId`, `action`, `amountPaisa`) VALUES (?, 'MIGRATION_6_7_QUARANTINE', ?, 'DROPPED_INVALID_TX', ?)",
                arrayOf<Any?>(now, txId, amount)
            )
            db.execSQL("DELETE FROM `transactions` WHERE `id` = ?", arrayOf<Any?>(txId))
        }

        // 6. Rebuild transactions with CHECK constraints and active transfer-leg uniqueness triggers
        HisaabDatabase.installTransactionConstraintsAndTriggers(db, preserveExistingRows = true)
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Wallet-scoped reserved funds (NULL = global across all accounts)
        db.execSQL("ALTER TABLE `reserved_amounts` ADD COLUMN `accountId` INTEGER DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reserved_amounts_accountId` ON `reserved_amounts` (`accountId`)")

        // 2. Monthly category budget envelope rollover fields
        db.execSQL("ALTER TABLE `category_budget` ADD COLUMN `rolloverEnabled` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `category_budget` ADD COLUMN `carryoverPaisa` INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Multi-ledger books table with default Personal book (#1)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ledger_books` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `iconKey` TEXT NOT NULL,
                `colorHex` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `isDefault` INTEGER NOT NULL,
                `archived` INTEGER NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO `ledger_books`
                (`id`, `name`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `archived`, `createdAtEpochMs`)
            VALUES (1, 'Personal', 'wallet', '#176B4B', 0, 1, 0, ${System.currentTimeMillis()})
            """.trimIndent()
        )

        // 2. Payday allocation rules
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `payday_rules` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `ledgerId` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `expectedIncomePaisa` INTEGER NOT NULL,
                `paydayDayOfMonth` INTEGER NOT NULL,
                `targetAccountId` INTEGER NOT NULL,
                `allocationsJson` TEXT NOT NULL,
                `isActive` INTEGER NOT NULL,
                `lastExecutedMonthKey` TEXT,
                `createdAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payday_rules_ledgerId` ON `payday_rules` (`ledgerId`)")

        // 3. Qada missed prayer log
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `qada_prayer_log` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `prayer` TEXT NOT NULL,
                `delta` INTEGER NOT NULL,
                `epochDay` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_qada_prayer_log_prayer` ON `qada_prayer_log` (`prayer`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_qada_prayer_log_epochDay` ON `qada_prayer_log` (`epochDay`)")

        // 4. Ramadan & Fitrana planner
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ramadan_plan` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `hijriYear` INTEGER NOT NULL,
                `charityGoalPaisa` INTEGER NOT NULL,
                `fitranaHeadcount` INTEGER NOT NULL,
                `fitranaRatePaisa` INTEGER NOT NULL,
                `fitranaCommodity` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_ramadan_plan_hijriYear` ON `ramadan_plan` (`hijriYear`)")

        // 5. Extend accounts with ledgerId + multi-currency offline FX rate fields
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `ledgerId` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `currencyCode` TEXT NOT NULL DEFAULT 'PKR'")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `fxRateMicros` INTEGER NOT NULL DEFAULT 1000000")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `rateUpdatedEpochDay` INTEGER DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_ledgerId` ON `accounts` (`ledgerId`)")

        // 6. Extend transactions with ledgerId + FX rate snapshot (preserves CHECK constraints & triggers)
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `ledgerId` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `fxRateMicrosSnapshot` INTEGER DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_ledgerId` ON `transactions` (`ledgerId`)")

        // 7. Extend debts, category_budget, recurring_rules, reserved_amounts with ledgerId
        db.execSQL("ALTER TABLE `debts` ADD COLUMN `ledgerId` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_ledgerId` ON `debts` (`ledgerId`)")

        db.execSQL("ALTER TABLE `category_budget` ADD COLUMN `ledgerId` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_budget_ledgerId` ON `category_budget` (`ledgerId`)")

        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `ledgerId` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_ledgerId` ON `recurring_rules` (`ledgerId`)")

        db.execSQL("ALTER TABLE `reserved_amounts` ADD COLUMN `ledgerId` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reserved_amounts_ledgerId` ON `reserved_amounts` (`ledgerId`)")

        // 8. Extend receipt_attachments with warranty metadata
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `warrantyItemName` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `vendorName` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `warrantyExpiryEpochDay` INTEGER DEFAULT NULL")
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `warrantyReminderEnabled` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `linkedReminderId` INTEGER DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_receipt_attachments_warrantyExpiryEpochDay` ON `receipt_attachments` (`warrantyExpiryEpochDay`)")
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Ramadan Daily Checklist log (Roza, Taraweeh, Charity)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ramadan_daily_log` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `hijriYear` INTEGER NOT NULL,
                `dayOfMonth` INTEGER NOT NULL,
                `fasted` INTEGER NOT NULL,
                `taraweeh` INTEGER NOT NULL,
                `charityDone` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_ramadan_daily_log_hijriYear_dayOfMonth` ON `ramadan_daily_log` (`hijriYear`, `dayOfMonth`)")

        // 2. Saved CSV bank statement mapping profiles
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `csv_mapping_profiles` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `dateColumn` INTEGER NOT NULL,
                `descriptionColumn` INTEGER NOT NULL,
                `amountColumn` INTEGER,
                `debitColumn` INTEGER,
                `creditColumn` INTEGER,
                `datePattern` TEXT NOT NULL,
                `hasHeaderRow` INTEGER NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_csv_mapping_profiles_name` ON `csv_mapping_profiles` (`name`)")

        // 3. Extend ramadan_plan with 30-Juz Quran Khatam bitmask
        db.execSQL("ALTER TABLE `ramadan_plan` ADD COLUMN `khatamJuzMask` INTEGER NOT NULL DEFAULT 0")

        // 4. Extend receipt_attachments with warranty pre-expiry alert lead days
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `warrantyAlertLeadDays` INTEGER NOT NULL DEFAULT 14")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Dated offline FX exchange rate snapshot history
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `fx_rate_snapshots` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `currencyCode` TEXT NOT NULL,
                `rateMicros` INTEGER NOT NULL,
                `epochDay` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fx_rate_snapshots_currencyCode_epochDay` ON `fx_rate_snapshots` (`currencyCode`, `epochDay`)")

        // 2. Rebuild category_budget with unique index (categoryId, monthKey, ledgerId) for per-book budgets
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `category_budget_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `categoryId` INTEGER NOT NULL,
                `monthKey` TEXT NOT NULL,
                `limitPaisa` INTEGER NOT NULL,
                `rolloverEnabled` INTEGER NOT NULL,
                `carryoverPaisa` INTEGER NOT NULL,
                `ledgerId` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO `category_budget_new` (`id`, `categoryId`, `monthKey`, `limitPaisa`, `rolloverEnabled`, `carryoverPaisa`, `ledgerId`)
            SELECT `id`, `categoryId`, `monthKey`, `limitPaisa`, `rolloverEnabled`, `carryoverPaisa`, `ledgerId` FROM `category_budget`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE IF EXISTS `category_budget`")
        db.execSQL("ALTER TABLE `category_budget_new` RENAME TO `category_budget`")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_category_budget_categoryId_monthKey_ledgerId` ON `category_budget` (`categoryId`, `monthKey`, `ledgerId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_budget_ledgerId` ON `category_budget` (`ledgerId`)")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `warrantyClaimStatus` TEXT NOT NULL DEFAULT 'ACTIVE'")
        db.execSQL("ALTER TABLE `receipt_attachments` ADD COLUMN `serviceLogNote` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `csv_mapping_profiles` ADD COLUMN `defaultLedgerId` INTEGER DEFAULT NULL")
        db.execSQL("ALTER TABLE `csv_mapping_profiles` ADD COLUMN `defaultAccountId` INTEGER DEFAULT NULL")
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `receipt_service_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `receiptId` INTEGER NOT NULL,
                `epochDay` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `costPaisa` INTEGER NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL,
                FOREIGN KEY(`receiptId`) REFERENCES `receipt_attachments`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_receipt_service_logs_receiptId` ON `receipt_service_logs` (`receiptId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_receipt_service_logs_epochDay` ON `receipt_service_logs` (`epochDay`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `forecast_scenarios` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `ledgerId` INTEGER NOT NULL,
                `delayKametiDays` INTEGER NOT NULL,
                `bonusIncomePaisa` INTEGER NOT NULL,
                `bonusDayOffset` INTEGER NOT NULL,
                `oneTimeExpensePaisa` INTEGER NOT NULL,
                `oneTimeExpenseDayOffset` INTEGER NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_forecast_scenarios_ledgerId` ON `forecast_scenarios` (`ledgerId`)")
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `auto_category_rules` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `merchantPattern` TEXT NOT NULL,
                `matchMode` TEXT NOT NULL,
                `categoryId` INTEGER NOT NULL,
                `transactionType` TEXT NOT NULL,
                `priority` INTEGER NOT NULL,
                `isEnabled` INTEGER NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_auto_category_rules_priority` ON `auto_category_rules` (`priority`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_auto_category_rules_isEnabled` ON `auto_category_rules` (`isEnabled`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `transaction_splits` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `transactionId` INTEGER NOT NULL,
                `categoryId` INTEGER NOT NULL,
                `amountPaisa` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_splits_transactionId` ON `transaction_splits` (`transactionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_splits_categoryId` ON `transaction_splits` (`categoryId`)")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `physical_assets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `quantityMg` INTEGER NOT NULL,
                `unit` TEXT NOT NULL,
                `purityKarat` INTEGER NOT NULL,
                `ratePerGramPaisa` INTEGER NOT NULL,
                `estimatedTotalPaisa` INTEGER NOT NULL,
                `isZakatable` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `archived` INTEGER NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_physical_assets_category` ON `physical_assets` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_physical_assets_archived` ON `physical_assets` (`archived`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `subscription_price_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `recurringRuleId` INTEGER NOT NULL,
                `previousAmountPaisa` INTEGER NOT NULL,
                `newAmountPaisa` INTEGER NOT NULL,
                `effectiveEpochMs` INTEGER NOT NULL,
                `source` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                FOREIGN KEY(`recurringRuleId`) REFERENCES `recurring_rules`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscription_price_logs_recurringRuleId` ON `subscription_price_logs` (`recurringRuleId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscription_price_logs_effectiveEpochMs` ON `subscription_price_logs` (`effectiveEpochMs`)")
    }
}

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        NeedEntity::class,
        ReceiptAttachmentEntity::class,
        RecurringRuleEntity::class,
        RecurringOccurrenceEntity::class,
        ReservedAmountEntity::class,
        DebtEntity::class,
        DebtEventEntity::class,
        KametiEntity::class,
        KametiContributionEntity::class,
        KametiPayoutEntity::class,
        KarzInstallmentEntity::class,
        CharityRecordEntity::class,
        ZakatCalculationEntity::class,
        CategoryBudgetEntity::class,
        AuditLogEntity::class,
        UserReminderEntity::class,
        ImportFingerprintEntity::class,
        MosqueEntity::class,
        MosqueJamaatEntity::class,
        AppSettingEntity::class,
        TxnTemplateEntity::class,
        SavingsGoalEntity::class,
        GoalEntryEntity::class,
        LedgerBookEntity::class,
        PaydayRuleEntity::class,
        QadaPrayerLogEntity::class,
        RamadanPlanEntity::class,
        RamadanDailyLogEntity::class,
        CsvMappingProfileEntity::class,
        FxRateSnapshotEntity::class,
        ReceiptServiceLogEntity::class,
        ForecastScenarioEntity::class,
        AutoCategoryRuleEntity::class,
        TransactionSplitEntity::class,
        PhysicalAssetEntity::class,
        SubscriptionPriceLogEntity::class
    ],
    version = 15,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class HisaabDatabase : RoomDatabase() {

    abstract fun dao(): HisaabDao
    abstract fun prayerDao(): PrayerDao
    abstract fun settingDao(): SettingDao
    abstract fun templateDao(): TemplateDao
    abstract fun goalDao(): GoalDao

    companion object {
        @Volatile
        private var INSTANCE: HisaabDatabase? = null

        fun schemaCallback(): Callback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `ledger_books`
                        (`id`, `name`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `archived`, `createdAtEpochMs`)
                    VALUES (1, 'Personal', 'wallet', '#176B4B', 0, 1, 0, ${System.currentTimeMillis()})
                    """.trimIndent()
                )
                installTransactionConstraintsAndTriggers(db, preserveExistingRows = false)
            }
        }

        internal fun installTransactionConstraintsAndTriggers(
            db: SupportSQLiteDatabase,
            preserveExistingRows: Boolean,
            includeV9Columns: Boolean = !preserveExistingRows
        ) {
            val v9ColsSql = if (includeV9Columns) {
                """
                    `ledgerId` INTEGER NOT NULL DEFAULT 1,
                    `fxRateMicrosSnapshot` INTEGER,
                """.trimIndent() + "\n"
            } else {
                ""
            }
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transactions_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `type` TEXT NOT NULL,
                    `amountPaisa` INTEGER NOT NULL,
                    `fromAccountId` INTEGER,
                    `toAccountId` INTEGER,
                    `categoryId` INTEGER,
                    `note` TEXT NOT NULL,
                    `receiptPath` TEXT,
                    `recurringOccurrenceId` INTEGER,
                    `debtId` INTEGER,
                    `sourceType` TEXT,
                    `sourceId` INTEGER,
                    `transferId` TEXT,
                    `reversalOfId` INTEGER,
                    `voidedAtEpochMs` INTEGER,
                    `dateEpochMs` INTEGER NOT NULL,
                    `createdAtEpochMs` INTEGER NOT NULL,
                    `updatedAtEpochMs` INTEGER NOT NULL,
                    $v9ColsSql
                    CHECK (`amountPaisa` > 0),
                    CHECK ((`type` NOT IN ('EXPENSE', 'DEBT_LENT', 'DEBT_REPAYMENT_OUT')) OR (`fromAccountId` IS NOT NULL AND `toAccountId` IS NULL)),
                    CHECK ((`type` NOT IN ('INCOME', 'DEBT_BORROWED', 'DEBT_REPAYMENT_IN')) OR (`toAccountId` IS NOT NULL AND `fromAccountId` IS NULL)),
                    CHECK ((`type` != 'TRANSFER') OR (`fromAccountId` IS NOT NULL OR `toAccountId` IS NOT NULL)),
                    CHECK ((`type` != 'TRANSFER') OR (`fromAccountId` IS NULL OR `toAccountId` IS NULL OR `fromAccountId` != `toAccountId`))
                )
                """.trimIndent()
            )
            if (preserveExistingRows) {
                db.execSQL(
                    """
                    INSERT INTO `transactions_new` (
                        `id`, `type`, `amountPaisa`, `fromAccountId`, `toAccountId`, `categoryId`,
                        `note`, `receiptPath`, `recurringOccurrenceId`, `debtId`, `sourceType`,
                        `sourceId`, `transferId`, `reversalOfId`, `voidedAtEpochMs`, `dateEpochMs`,
                        `createdAtEpochMs`, `updatedAtEpochMs`
                    )
                    SELECT
                        `id`, `type`, `amountPaisa`, `fromAccountId`, `toAccountId`, `categoryId`,
                        `note`, `receiptPath`, `recurringOccurrenceId`, `debtId`, `sourceType`,
                        `sourceId`, `transferId`, `reversalOfId`, `voidedAtEpochMs`, `dateEpochMs`,
                        `createdAtEpochMs`, `updatedAtEpochMs`
                    FROM `transactions`
                    """.trimIndent()
                )
            }
            db.execSQL("DROP TABLE IF EXISTS `transactions`")
            db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_fromAccountId` ON `transactions` (`fromAccountId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_dateEpochMs` ON `transactions` (`dateEpochMs`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_recurringOccurrenceId` ON `transactions` (`recurringOccurrenceId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_debtId` ON `transactions` (`debtId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_transferId` ON `transactions` (`transferId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_sourceType` ON `transactions` (`sourceType`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_voidedAtEpochMs` ON `transactions` (`voidedAtEpochMs`)")
            if (includeV9Columns) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_ledgerId` ON `transactions` (`ledgerId`)")
            }

            // Enforce at most one active debit leg and one active credit leg per transferId
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS `trg_transactions_unique_transfer_debit_insert`
                BEFORE INSERT ON `transactions`
                WHEN NEW.`type` = 'TRANSFER' AND NEW.`transferId` IS NOT NULL AND NEW.`voidedAtEpochMs` IS NULL AND NEW.`fromAccountId` IS NOT NULL
                BEGIN
                    SELECT RAISE(ABORT, 'Duplicate active transfer debit leg')
                    WHERE EXISTS (
                        SELECT 1 FROM `transactions`
                        WHERE `type` = 'TRANSFER'
                          AND `transferId` = NEW.`transferId`
                          AND `voidedAtEpochMs` IS NULL
                          AND `fromAccountId` IS NOT NULL
                    );
                END
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS `trg_transactions_unique_transfer_credit_insert`
                BEFORE INSERT ON `transactions`
                WHEN NEW.`type` = 'TRANSFER' AND NEW.`transferId` IS NOT NULL AND NEW.`voidedAtEpochMs` IS NULL AND NEW.`toAccountId` IS NOT NULL
                BEGIN
                    SELECT RAISE(ABORT, 'Duplicate active transfer credit leg')
                    WHERE EXISTS (
                        SELECT 1 FROM `transactions`
                        WHERE `type` = 'TRANSFER'
                          AND `transferId` = NEW.`transferId`
                          AND `voidedAtEpochMs` IS NULL
                          AND `toAccountId` IS NOT NULL
                    );
                END
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS `trg_transactions_unique_transfer_debit_update`
                BEFORE UPDATE ON `transactions`
                WHEN NEW.`type` = 'TRANSFER' AND NEW.`transferId` IS NOT NULL AND NEW.`voidedAtEpochMs` IS NULL AND NEW.`fromAccountId` IS NOT NULL
                BEGIN
                    SELECT RAISE(ABORT, 'Duplicate active transfer debit leg')
                    WHERE EXISTS (
                        SELECT 1 FROM `transactions`
                        WHERE `id` != NEW.`id`
                          AND `type` = 'TRANSFER'
                          AND `transferId` = NEW.`transferId`
                          AND `voidedAtEpochMs` IS NULL
                          AND `fromAccountId` IS NOT NULL
                    );
                END
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS `trg_transactions_unique_transfer_credit_update`
                BEFORE UPDATE ON `transactions`
                WHEN NEW.`type` = 'TRANSFER' AND NEW.`transferId` IS NOT NULL AND NEW.`voidedAtEpochMs` IS NULL AND NEW.`toAccountId` IS NOT NULL
                BEGIN
                    SELECT RAISE(ABORT, 'Duplicate active transfer credit leg')
                    WHERE EXISTS (
                        SELECT 1 FROM `transactions`
                        WHERE `id` != NEW.`id`
                          AND `type` = 'TRANSFER'
                          AND `transferId` = NEW.`transferId`
                          AND `voidedAtEpochMs` IS NULL
                          AND `toAccountId` IS NOT NULL
                    );
                END
                """.trimIndent()
            )
        }

        fun getInstance(context: Context): HisaabDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HisaabDatabase::class.java,
                    "hisaab_database.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15)
                    .addCallback(schemaCallback())
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun resetForTesting() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
