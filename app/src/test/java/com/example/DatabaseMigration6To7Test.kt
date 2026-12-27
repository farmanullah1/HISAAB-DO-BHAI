package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.finance.KametiCalculator
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_4_5
import com.example.data.database.MIGRATION_5_6
import com.example.data.database.MIGRATION_6_7
import com.example.data.database.MIGRATION_7_8
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigration6To7Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_6_to_7_preservesDataBackfillsTagsQuarantinesCorruptRowsAndEnforcesSqliteConstraints() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_full_schema_v6_to_v7.db"
        context.deleteDatabase(dbName)

        val v6Json = JSONObject(resolveSchemaFile(6).readText()).getJSONObject("database")
        val v7Json = JSONObject(resolveSchemaFile(7).readText()).getJSONObject("database")

        val v6Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v6Json.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val entity = entities.getJSONObject(i)
                        val tableName = entity.getString("tableName")
                        val createSql = entity.getString("createSql").replace("\${TABLE_NAME}", tableName)
                        db.execSQL(createSql)
                        val indices = entity.optJSONArray("indices")
                        if (indices != null) {
                            for (j in 0 until indices.length()) {
                                val idx = indices.getJSONObject(j)
                                val idxSql = idx.getString("createSql").replace("\${TABLE_NAME}", tableName)
                                db.execSQL(idxSql)
                            }
                        }
                    }
                    val setupQueries = v6Json.optJSONArray("setupQueries")
                    if (setupQueries != null) {
                        for (i in 0 until setupQueries.length()) {
                            db.execSQL(setupQueries.getString(i))
                        }
                    }

                    // Accounts & categories
                    db.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs) VALUES (1, 'Cash', 'CASH_WALLET', 100000, '#165B40', 0, 1000)")
                    db.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs) VALUES (2, 'Bank', 'BANK', 500000, '#2563EB', 0, 1000)")
                    db.execSQL("INSERT INTO categories (id, name, type, iconKey, colorHex, monthlyLimitPaisa, createdAtEpochMs) VALUES (1, 'Food', 'EXPENSE', 'restaurant', '#E07A5F', NULL, 1000)")

                    // Valid transactions + paired transfer + 1 corrupt zero-amount pre-v7 row
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, categoryId, note, dateEpochMs, createdAtEpochMs, updatedAtEpochMs) VALUES (1, 'EXPENSE', 25000, 1, NULL, 1, 'Dinner', 2000, 2000, 2000)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, note, transferId, dateEpochMs, createdAtEpochMs, updatedAtEpochMs) VALUES (2, 'TRANSFER', 15000, 1, NULL, 'Transfer out', 'tr-legacy-1', 2500, 2500, 2500)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, note, transferId, dateEpochMs, createdAtEpochMs, updatedAtEpochMs) VALUES (3, 'TRANSFER', 15000, NULL, 2, 'Transfer in', 'tr-legacy-1', 2500, 2500, 2500)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, note, dateEpochMs, createdAtEpochMs, updatedAtEpochMs) VALUES (4, 'EXPENSE', 0, 1, NULL, 'Corrupt zero row', 2600, 2600, 2600)")

                    // Itemized debt with legacy [qty:...] note tag
                    db.execSQL("""
                        INSERT INTO debts (id, personName, direction, originalPrincipalPaisa, dateEpochMs, description, phoneNumber, notes, status, isInterestEnabled, interestRatePercent, createdAtEpochMs, updatedAtEpochMs, kind, itemDescription, itemQuantity, itemUnit, estimatedValuePaisa)
                        VALUES (1, 'Bilal', 'I_GAVE', 100000, 3000, 'Flour bags', '', '', 'ACTIVE', 0, 0.0, 3000, 3000, 'ITEM', 'Wheat Flour', 10.0, 'kg', 100000)
                    """.trimIndent())
                    db.execSQL("""
                        INSERT INTO debt_events (id, debtId, type, amountPaisa, dateEpochMs, note, createdAtEpochMs)
                        VALUES (1, 1, 'REPAYMENT', 25000, 3500, 'Returned bag [qty:2.5]', 3500)
                    """.trimIndent())

                    // Kameti with legacy [members:...] and [interval_days:...] tags
                    db.execSQL("""
                        INSERT INTO kameti (id, name, memberCount, contributionPaisa, cadence, startDateEpochDay, totalInstallments, myPayoutInstallment, expectedPayoutPaisa, status, note, archived, createdAtEpochMs, updatedAtEpochMs)
                        VALUES (1, 'Office BC', 3, 50000, 'MONTHLY', 20000, 3, 2, 150000, 'ACTIVE', 'Office savings [members:Ali|You|Sara] [interval_days:15]', 0, 4000, 4000)
                    """.trimIndent())
                    db.execSQL("""
                        INSERT INTO kameti_contribution (id, kametiId, installmentIndex, dueDateEpochDay, expectedPaisa, paidPaisa, status, lastPaidDateEpochDay, note)
                        VALUES (1, 1, 1, 20000, 50000, 50000, 'PAID', 20000, 'Paid on time [receipt:receipts/k1.jpg]')
                    """.trimIndent())
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        // Create pre-v7 DB cleanly on disk
        FrameworkSQLiteOpenHelperFactory().create(v6Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                sqlDb.execSQL("PRAGMA user_version = 6")
            }
        }

        // Apply MIGRATION_6_7 directly first so v7 column schema is verified strictly against 7.json
        FrameworkSQLiteOpenHelperFactory().create(v6Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                MIGRATION_6_7.migrate(sqlDb)
                val expectedEntities = v7Json.getJSONArray("entities")
                assertEquals(26, expectedEntities.length())
                for (i in 0 until expectedEntities.length()) {
                    val entity = expectedEntities.getJSONObject(i)
                    val table = entity.getString("tableName")
                    val expectedCols = mutableSetOf<String>()
                    val fields = entity.getJSONArray("fields")
                    for (f in 0 until fields.length()) {
                        expectedCols.add(fields.getJSONObject(f).getString("columnName"))
                    }
                    val actualCols = mutableSetOf<String>()
                    sqlDb.query("PRAGMA table_info(`$table`)").use { c ->
                        val nameIdx = c.getColumnIndex("name")
                        while (c.moveToNext()) actualCols.add(c.getString(nameIdx))
                    }
                    assertEquals("Column mismatch on $table after MIGRATION_6_7", expectedCols, actualCols)
                }
                sqlDb.execSQL("PRAGMA user_version = 7")
            }
        }

        // Now open with current Room v10 (runs MIGRATION_7_8 -> 8_9 -> 9_10 + schema validation)
        val roomDb = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, com.example.data.database.MIGRATION_8_9, com.example.data.database.MIGRATION_9_10, com.example.data.database.MIGRATION_10_11)
            .allowMainThreadQueries()
            .build()

        try {
            val writableDb = roomDb.openHelper.writableDatabase

            writableDb.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Foreign key violations after v6->v7 migration", fk.moveToFirst())
            }

            runBlocking {
                val dao = roomDb.dao()

                // Accounts allowOverdraft defaulted false & balances conserved
                val accounts = dao.getAllAccountsList().associateBy { it.id }
                assertEquals(false, accounts[1L]?.allowOverdraft)
                assertEquals(false, accounts[2L]?.allowOverdraft)
                val txsForBal = dao.getAllTransactionsOnce()
                val cashBal = accounts[1L]!!.openingBalancePaisa + txsForBal.filter { it.voidedAtEpochMs == null }.sumOf { tx ->
                    when {
                        tx.toAccountId == 1L -> tx.amountPaisa
                        tx.fromAccountId == 1L -> -tx.amountPaisa
                        else -> 0L
                    }
                }
                val bankBal = accounts[2L]!!.openingBalancePaisa + txsForBal.filter { it.voidedAtEpochMs == null }.sumOf { tx ->
                    when {
                        tx.toAccountId == 2L -> tx.amountPaisa
                        tx.fromAccountId == 2L -> -tx.amountPaisa
                        else -> 0L
                    }
                }
                assertEquals(60_000L, cashBal) // 100k - 25k - 15k
                assertEquals(515_000L, bankBal) // 500k + 15k

                // Corrupt row quarantined into audit_log and removed from transactions
                val txs = dao.getAllTransactionsOnce()
                assertEquals(3, txs.size)
                val auditLogs = dao.getAllAuditLogsOnce()
                assertTrue(auditLogs.any { it.entityType == "MIGRATION_6_7_QUARANTINE" && it.entityId == 4L })

                // DebtEvent [qty:2.5] backfilled into typed itemQuantity/itemUnit & stripped from note
                val debtEvent = dao.getDebtEventsForDebt(1L).single()
                assertEquals(2.5, debtEvent.itemQuantity ?: 0.0, 0.0001)
                assertEquals("kg", debtEvent.itemUnit)
                assertEquals("Returned bag", debtEvent.note)

                // Kameti [members:...] and [interval_days:...] backfilled into typed fields & stripped from note
                val kameti = dao.getKametiById(1L)
                assertNotNull(kameti)
                assertEquals(listOf("Ali", "You", "Sara"), KametiCalculator.parseRawMemberInputs(kameti!!))
                assertEquals(15, KametiCalculator.parseCustomIntervalDays(kameti))
                assertEquals("Office savings", kameti.note)

                // Kameti contribution [receipt:...] backfilled into receiptRelativePath & stripped from note
                val contrib = dao.getAllKametiContributionsOnce().single()
                assertEquals("receipts/k1.jpg", contrib.receiptRelativePath)
                assertEquals("Paid on time", contrib.note)
            }

            // SQLite CHECK constraint blocks negative or zero amount inserts directly
            assertThrows(SQLiteConstraintException::class.java) {
                writableDb.execSQL(
                    "INSERT INTO `transactions` (`type`, `amountPaisa`, `fromAccountId`, `note`, `dateEpochMs`, `createdAtEpochMs`, `updatedAtEpochMs`) " +
                        "VALUES ('EXPENSE', -500, 1, 'bad', 5000, 5000, 5000)"
                )
            }
            // SQLite CHECK constraint blocks EXPENSE without fromAccountId
            assertThrows(SQLiteConstraintException::class.java) {
                writableDb.execSQL(
                    "INSERT INTO `transactions` (`type`, `amountPaisa`, `fromAccountId`, `toAccountId`, `note`, `dateEpochMs`, `createdAtEpochMs`, `updatedAtEpochMs`) " +
                        "VALUES ('EXPENSE', 500, NULL, 1, 'bad leg', 5000, 5000, 5000)"
                )
            }
            // SQLite TRIGGER blocks duplicate active debit leg for an existing transferId
            assertThrows(SQLiteConstraintException::class.java) {
                writableDb.execSQL(
                    "INSERT INTO `transactions` (`type`, `amountPaisa`, `fromAccountId`, `toAccountId`, `note`, `transferId`, `dateEpochMs`, `createdAtEpochMs`, `updatedAtEpochMs`) " +
                        "VALUES ('TRANSFER', 15000, 1, NULL, 'dup debit', 'tr-legacy-1', 5000, 5000, 5000)"
                )
            }
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun freshInstall_v7SchemaCallbackInstallsTransactionChecksAndTriggers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_fresh_v7_install.db"
        context.deleteDatabase(dbName)

        val freshDb = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addCallback(HisaabDatabase.schemaCallback())
            .allowMainThreadQueries()
            .build()
        try {
            val writableDb = freshDb.openHelper.writableDatabase
            writableDb.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs, allowOverdraft, ledgerId, currencyCode, fxRateMicros) VALUES (1, 'Cash', 'CASH_WALLET', 10000, '#165B40', 0, 1000, 0, 1, 'PKR', 1000000)")
            assertThrows(SQLiteConstraintException::class.java) {
                writableDb.execSQL(
                    "INSERT INTO `transactions` (`type`, `amountPaisa`, `fromAccountId`, `note`, `dateEpochMs`, `createdAtEpochMs`, `updatedAtEpochMs`) " +
                        "VALUES ('EXPENSE', 0, 1, 'zero blocked', 1000, 1000, 1000)"
                )
            }
        } finally {
            freshDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
