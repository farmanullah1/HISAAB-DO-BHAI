package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.MIGRATION_4_5
import com.example.data.database.MIGRATION_5_6
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigration4To6Test {

    @Test
    fun migration_4_to_5_to_6_preservesAllV4TablesBalancesAndConstraints() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_v4_v6.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS accounts (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            type TEXT NOT NULL,
                            openingBalancePaisa INTEGER NOT NULL,
                            colorHex TEXT NOT NULL,
                            isArchived INTEGER NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS categories (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            type TEXT NOT NULL,
                            iconKey TEXT NOT NULL,
                            colorHex TEXT NOT NULL,
                            monthlyLimitPaisa INTEGER,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS transactions (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            type TEXT NOT NULL,
                            amountPaisa INTEGER NOT NULL,
                            fromAccountId INTEGER,
                            toAccountId INTEGER,
                            categoryId INTEGER,
                            note TEXT NOT NULL,
                            receiptPath TEXT,
                            recurringOccurrenceId INTEGER,
                            debtId INTEGER,
                            dateEpochMs INTEGER NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS needs (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            expectedPricePaisa INTEGER,
                            whereToGet TEXT NOT NULL,
                            externalUrl TEXT NOT NULL,
                            note TEXT NOT NULL,
                            isDone INTEGER NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL,
                            doneAtEpochMs INTEGER
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS receipt_attachments (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            transactionId INTEGER NOT NULL,
                            localRelativePath TEXT NOT NULL,
                            mimeType TEXT NOT NULL,
                            fileSizeBytes INTEGER NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS recurring_rules (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            title TEXT NOT NULL,
                            type TEXT NOT NULL,
                            amountPaisa INTEGER NOT NULL,
                            accountId INTEGER NOT NULL,
                            categoryId INTEGER NOT NULL,
                            frequency TEXT NOT NULL,
                            startDateEpochMs INTEGER NOT NULL,
                            nextDueEpochMs INTEGER NOT NULL,
                            isActive INTEGER NOT NULL,
                            note TEXT NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS recurring_occurrences (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            ruleId INTEGER NOT NULL,
                            occurrenceDateEpochMs INTEGER NOT NULL,
                            status TEXT NOT NULL,
                            transactionId INTEGER,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS reserved_amounts (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            title TEXT NOT NULL,
                            amountPaisa INTEGER NOT NULL,
                            targetDateEpochMs INTEGER,
                            note TEXT NOT NULL,
                            isActive INTEGER NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS debts (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            personName TEXT NOT NULL,
                            direction TEXT NOT NULL,
                            originalPrincipalPaisa INTEGER NOT NULL,
                            dateEpochMs INTEGER NOT NULL,
                            dueDateEpochMs INTEGER,
                            description TEXT NOT NULL,
                            phoneNumber TEXT NOT NULL,
                            notes TEXT NOT NULL,
                            status TEXT NOT NULL,
                            linkedAccountId INTEGER,
                            isInterestEnabled INTEGER NOT NULL,
                            interestRatePercent REAL NOT NULL,
                            settledAtEpochMs INTEGER,
                            writtenOffReason TEXT,
                            createdAtEpochMs INTEGER NOT NULL,
                            updatedAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS debt_events (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            debtId INTEGER NOT NULL,
                            type TEXT NOT NULL,
                            amountPaisa INTEGER NOT NULL,
                            dateEpochMs INTEGER NOT NULL,
                            note TEXT NOT NULL,
                            accountId INTEGER,
                            transactionId INTEGER,
                            receiptPath TEXT,
                            createdAtEpochMs INTEGER NOT NULL,
                            FOREIGN KEY(debtId) REFERENCES debts(id) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                    """.trimIndent())

                    // Seed representative v4 records
                    db.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs) VALUES (1, 'Cash', 'CASH_WALLET', 100000, '#165B40', 0, 1000)")
                    db.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs) VALUES (2, 'Meezan', 'BANK', 500000, '#2563EB', 0, 1000)")
                    db.execSQL("INSERT INTO categories (id, name, type, iconKey, colorHex, monthlyLimitPaisa, createdAtEpochMs) VALUES (1, 'Groceries', 'EXPENSE', 'cart', '#C84630', 50000, 1000)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, categoryId, note, receiptPath, dateEpochMs, createdAtEpochMs) VALUES (1, 'EXPENSE', 25000, 1, NULL, 1, 'Ration', 'receipt_v4.jpg', 2000, 2000)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, categoryId, note, dateEpochMs, createdAtEpochMs) VALUES (2, 'INCOME', 150000, NULL, 2, NULL, 'Salary', 2500, 2500)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, categoryId, note, dateEpochMs, createdAtEpochMs) VALUES (3, 'TRANSFER', 50000, 2, 1, NULL, 'ATM', 2800, 2800)")
                    db.execSQL("INSERT INTO receipt_attachments (id, transactionId, localRelativePath, mimeType, fileSizeBytes, createdAtEpochMs) VALUES (1, 1, 'receipt_v4.jpg', 'image/jpeg', 1024, 2000)")
                    db.execSQL("INSERT INTO needs (id, name, expectedPricePaisa, whereToGet, externalUrl, note, isDone, createdAtEpochMs) VALUES (1, 'Inverter', 3500000, 'Market', '', '', 0, 3000)")
                    db.execSQL("INSERT INTO recurring_rules (id, title, type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, nextDueEpochMs, isActive, note, createdAtEpochMs) VALUES (1, 'Fiber', 'EXPENSE', 450000, 2, 1, 'MONTHLY', 1000, 5000, 1, '', 1000)")
                    db.execSQL("INSERT INTO recurring_occurrences (id, ruleId, occurrenceDateEpochMs, status, transactionId, createdAtEpochMs) VALUES (1, 1, 5000, 'PENDING', NULL, 1000)")
                    db.execSQL("INSERT INTO reserved_amounts (id, title, amountPaisa, targetDateEpochMs, note, isActive, createdAtEpochMs) VALUES (1, 'Emergency', 100000, 9000, '', 1, 1000)")
                    db.execSQL("INSERT INTO debts (id, personName, direction, originalPrincipalPaisa, dateEpochMs, description, phoneNumber, notes, status, linkedAccountId, isInterestEnabled, interestRatePercent, createdAtEpochMs, updatedAtEpochMs) VALUES (1, 'Tariq', 'I_GAVE', 80000, 2000, 'Loan', '', '', 'PARTIALLY_PAID', 1, 0, 0.0, 2000, 2000)")
                    db.execSQL("INSERT INTO debt_events (id, debtId, type, amountPaisa, dateEpochMs, note, accountId, transactionId, createdAtEpochMs) VALUES (1, 1, 'REPAYMENT', 30000, 2500, 'First part', 1, NULL, 2500)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        try {
            MIGRATION_4_5.migrate(db)
            MIGRATION_5_6.migrate(db)

            // Verify all v4 row counts survived 4 -> 5 -> 6 untouched
            assertEquals(2, countRows(db, "accounts"))
            assertEquals(1, countRows(db, "categories"))
            assertEquals(3, countRows(db, "transactions"))
            assertEquals(1, countRows(db, "receipt_attachments"))
            assertEquals(1, countRows(db, "needs"))
            assertEquals(1, countRows(db, "recurring_rules"))
            assertEquals(1, countRows(db, "recurring_occurrences"))
            assertEquals(1, countRows(db, "reserved_amounts"))
            assertEquals(1, countRows(db, "debts"))
            assertEquals(1, countRows(db, "debt_events"))

            // Verify all 26 tables exist after migration 4 -> 5 -> 6
            val expected26Tables = listOf(
                "accounts", "categories", "transactions", "needs", "receipt_attachments",
                "recurring_rules", "recurring_occurrences", "reserved_amounts", "debts", "debt_events",
                "kameti", "kameti_contribution", "kameti_payout", "karz_installment",
                "charity_record", "zakat_calculation", "category_budget", "audit_log",
                "user_reminder", "import_fingerprint", "mosque", "mosque_jamaat",
                "app_setting", "txn_template", "savings_goal", "goal_entry"
            )
            for (table in expected26Tables) {
                assertTrue("Table $table must exist after 4->5->6 migration", tableExists(db, table))
            }

            // Verify v5 column defaults on existing v4 debt & transaction rows
            db.query("SELECT kind, itemDescription FROM debts WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("MONEY", c.getString(0))
                assertEquals("", c.getString(1))
            }
            db.query("SELECT receiptPath, sourceType, updatedAtEpochMs FROM transactions WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("receipt_v4.jpg", c.getString(0))
                assertTrue(c.isNull(1))
                assertEquals(0L, c.getLong(2))
            }

            // Verify exact paisa balance preservation across v4 -> v6:
            // Cash: 100,000 - 25,000 + 50,000 (transfer in) = 125,000
            // Meezan: 500,000 + 150,000 - 50,000 (transfer out) = 600,000
            assertEquals(125_000L, computeBalance(db, 1L))
            assertEquals(600_000L, computeBalance(db, 2L))

            // Verify foreign key integrity across the migrated schema
            db.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Migration 4->5->6 must leave zero FK violations", fk.moveToFirst())
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    private fun countRows(db: SupportSQLiteDatabase, table: String): Int =
        db.query("SELECT COUNT(*) FROM $table").use { c ->
            c.moveToFirst()
            c.getInt(0)
        }

    private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean =
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { c ->
            c.moveToFirst()
        }

    private fun computeBalance(db: SupportSQLiteDatabase, accountId: Long): Long {
        val opening = db.query("SELECT openingBalancePaisa FROM accounts WHERE id = ?", arrayOf(accountId)).use { c ->
            c.moveToFirst()
            c.getLong(0)
        }
        var net = opening
        db.query(
            "SELECT type, amountPaisa, fromAccountId, toAccountId FROM transactions WHERE (fromAccountId = ? OR toAccountId = ?) AND voidedAtEpochMs IS NULL",
            arrayOf(accountId, accountId)
        ).use { c ->
            while (c.moveToNext()) {
                val type = c.getString(0)
                val amt = c.getLong(1)
                val from = if (c.isNull(2)) null else c.getLong(2)
                val to = if (c.isNull(3)) null else c.getLong(3)
                when (type) {
                    "INCOME", "DEBT_BORROWED", "DEBT_REPAYMENT_IN" -> net += amt
                    "EXPENSE", "DEBT_LENT", "DEBT_REPAYMENT_OUT" -> net -= amt
                    "TRANSFER" -> {
                        if (from == accountId) net -= amt
                        if (to == accountId) net += amt
                    }
                }
            }
        }
        return net
    }
}
