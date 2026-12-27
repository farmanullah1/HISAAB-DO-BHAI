package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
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
class DatabaseMigration5To6Test {

    @Test
    fun migration_5_to_6_preservesAllExistingTablesAndAddsMosqueAndSettingTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("test_migration_v5_v6.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Create v5 schema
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
                            isArchived INTEGER NOT NULL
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
                            createdAtEpochMs INTEGER NOT NULL,
                            sourceType TEXT DEFAULT NULL,
                            sourceId INTEGER DEFAULT NULL,
                            transferId TEXT DEFAULT NULL,
                            reversalOfId INTEGER DEFAULT NULL,
                            voidedAtEpochMs INTEGER DEFAULT NULL,
                            updatedAtEpochMs INTEGER NOT NULL DEFAULT 0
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
                            updatedAtEpochMs INTEGER NOT NULL,
                            kind TEXT NOT NULL DEFAULT 'MONEY',
                            itemDescription TEXT NOT NULL DEFAULT '',
                            itemQuantity REAL DEFAULT NULL,
                            itemUnit TEXT NOT NULL DEFAULT '',
                            estimatedValuePaisa INTEGER DEFAULT NULL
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
                            linkedTransactionId INTEGER
                        )
                    """.trimIndent())

                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS needs (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            expectedPricePaisa INTEGER,
                            targetDateEpochMs INTEGER,
                            priority TEXT NOT NULL,
                            isFulfilled INTEGER NOT NULL,
                            fulfilledDateEpochMs INTEGER,
                            note TEXT NOT NULL,
                            url TEXT NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL
                        )
                    """.trimIndent())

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

                    // Insert representative v5 rows
                    db.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs) VALUES (1, 'Cash', 'CASH_WALLET', 100000, '#2A2826', 0, 1000)")
                    db.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs) VALUES (2, 'Meezan Bank', 'BANK_ACCOUNT', 500000, '#1E40AF', 0, 1000)")
                    db.execSQL("INSERT INTO categories (id, name, type, iconKey, colorHex, isArchived) VALUES (1, 'Food', 'EXPENSE', 'restaurant', '#E07A5F', 0)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, categoryId, note, dateEpochMs, createdAtEpochMs) VALUES (1, 'EXPENSE', 25000, 1, NULL, 1, 'Lunch', 2000, 2000)")
                    db.execSQL("INSERT INTO transactions (id, type, amountPaisa, fromAccountId, toAccountId, categoryId, note, dateEpochMs, createdAtEpochMs) VALUES (2, 'INCOME', 50000, NULL, 2, NULL, 'Salary', 2500, 2500)")
                    db.execSQL("INSERT INTO debts (id, personName, direction, originalPrincipalPaisa, dateEpochMs, description, phoneNumber, notes, status, isInterestEnabled, interestRatePercent, createdAtEpochMs, updatedAtEpochMs, kind) VALUES (1, 'Zaid', 'I_GAVE', 30000, 3000, 'Hand loan', '', '', 'ACTIVE', 0, 0.0, 3000, 3000, 'MONEY')")
                    db.execSQL("INSERT INTO debt_events (id, debtId, type, amountPaisa, dateEpochMs, note) VALUES (1, 1, 'PARTIAL_REPAYMENT', 10000, 3500, 'Paid part')")
                    db.execSQL("INSERT INTO needs (id, name, expectedPricePaisa, priority, isFulfilled, note, url, createdAtEpochMs) VALUES (1, 'Winter Jacket', 450000, 'HIGH', 0, '', '', 4000)")
                    db.execSQL("INSERT INTO kameti (id, name, memberCount, contributionPaisa, cadence, startDateEpochDay, totalInstallments, myPayoutInstallment, expectedPayoutPaisa, status, note, archived, createdAtEpochMs, updatedAtEpochMs) VALUES (1, 'Office Kameti', 10, 500000, 'MONTHLY', 19800, 10, 5, 5000000, 'ACTIVE', '', 0, 5000, 5000)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        // Row counts before migration
        val accCountBefore = getCount(db, "accounts")
        val catCountBefore = getCount(db, "categories")
        val txCountBefore = getCount(db, "transactions")
        val debtCountBefore = getCount(db, "debts")
        val needCountBefore = getCount(db, "needs")
        val kametiCountBefore = getCount(db, "kameti")

        // Execute MIGRATION_5_6
        MIGRATION_5_6.migrate(db)

        // (a) Verify all row counts preserved
        assertEquals(accCountBefore, getCount(db, "accounts"))
        assertEquals(catCountBefore, getCount(db, "categories"))
        assertEquals(txCountBefore, getCount(db, "transactions"))
        assertEquals(debtCountBefore, getCount(db, "debts"))
        assertEquals(needCountBefore, getCount(db, "needs"))
        assertEquals(kametiCountBefore, getCount(db, "kameti"))

        // (b) Verify balances preserved
        val cashBalance = getAccountBalance(db, 1)
        assertEquals(75000L, cashBalance) // 100,000 opening - 25,000 expense
        val bankBalance = getAccountBalance(db, 2)
        assertEquals(550000L, bankBalance) // 500,000 opening + 50,000 income

        // (c) Verify new tables exist and are empty
        assertEquals(0, getCount(db, "mosque"))
        assertEquals(0, getCount(db, "mosque_jamaat"))
        assertEquals(0, getCount(db, "app_setting"))
        assertEquals(0, getCount(db, "txn_template"))
        assertEquals(0, getCount(db, "savings_goal"))
        assertEquals(0, getCount(db, "goal_entry"))

        // (d) Foreign key check
        val fkCursor = db.query("PRAGMA foreign_key_check")
        assertFalse("Foreign key check should return zero violations", fkCursor.moveToFirst())
        fkCursor.close()

        // (e) Insert mosque + mosque_jamaat and verify CASCADE delete
        db.execSQL("""
            INSERT INTO mosque (id, name, area, note, isPrimary, sortOrder, archived, createdAtEpochMs, updatedAtEpochMs)
            VALUES (1, 'Masjid Bilal', 'Gulshan', 'Sector 4', 1, 0, 0, 10000, 10000)
        """.trimIndent())
        assertEquals(1, getCount(db, "mosque"))

        db.execSQL("""
            INSERT INTO mosque_jamaat (mosqueId, prayer, mode, fixedMinute, offsetMinutes, effectiveFromEpochDay)
            VALUES (1, 'FAJR', 'FIXED', 330, NULL, 20750)
        """.trimIndent())
        assertEquals(1, getCount(db, "mosque_jamaat"))

        // App setting insertion
        db.execSQL("INSERT INTO app_setting (`key`, `value`) VALUES ('prayer.cityName', 'Karachi')")
        assertEquals(1, getCount(db, "app_setting"))

        // (f) Verify savings_goal and goal_entry insertion and cascade delete
        db.execSQL("INSERT INTO savings_goal (id, name, targetPaisa, createdAtEpochMs, archived) VALUES (1, 'Emergency Fund', 1000000, 10000, 0)")
        assertEquals(1, getCount(db, "savings_goal"))

        db.execSQL("INSERT INTO goal_entry (goalId, amountPaisa, epochDay, note) VALUES (1, 200000, 20750, 'First deposit')")
        assertEquals(1, getCount(db, "goal_entry"))

        // Verify txn_template insertion
        db.execSQL("INSERT INTO txn_template (label, type, amountPaisa, note, sortOrder, useCount, lastUsedEpochMs, archived) VALUES ('Chai', 'EXPENSE', 4000, '', 0, 0, 0, 0)")
        assertEquals(1, getCount(db, "txn_template"))

        // Cascade delete on mosque deletes mosque_jamaat
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("DELETE FROM mosque WHERE id = 1")
        assertEquals(0, getCount(db, "mosque"))
        assertEquals(0, getCount(db, "mosque_jamaat"))

        // Cascade delete on savings_goal deletes goal_entry
        db.execSQL("DELETE FROM savings_goal WHERE id = 1")
        assertEquals(0, getCount(db, "savings_goal"))
        assertEquals(0, getCount(db, "goal_entry"))

        db.close()
    }

    private fun getCount(db: SupportSQLiteDatabase, table: String): Int {
        val cursor = db.query("SELECT COUNT(*) FROM $table")
        cursor.moveToFirst()
        val count = cursor.getInt(0)
        cursor.close()
        return count
    }

    private fun getAccountBalance(db: SupportSQLiteDatabase, accountId: Long): Long {
        val accCursor = db.query("SELECT openingBalancePaisa FROM accounts WHERE id = $accountId")
        accCursor.moveToFirst()
        val opening = accCursor.getLong(0)
        accCursor.close()

        val txCursor = db.query("""
            SELECT type, amountPaisa, fromAccountId, toAccountId 
            FROM transactions 
            WHERE (fromAccountId = $accountId OR toAccountId = $accountId) AND voidedAtEpochMs IS NULL
        """.trimIndent())
        var total = opening
            while (txCursor.moveToNext()) {
                val type = txCursor.getString(0)
                val amount = txCursor.getLong(1)
                val from = if (txCursor.isNull(2)) null else txCursor.getLong(2)
                val to = if (txCursor.isNull(3)) null else txCursor.getLong(3)
                when (type) {
                    "INCOME" -> total += amount
                    "EXPENSE" -> total -= amount
                    "TRANSFER" -> {
                        if (from == accountId) total -= amount
                        if (to == accountId) total += amount
                    }
                }
            }
            txCursor.close()
            return total
        }

    @Test
    fun migration_5_to_6_matchesExportedRoomSchemasAndAllDaosSmokeTest() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_full_schema_v5_to_v6.db"
        context.deleteDatabase(dbName)

        fun resolveSchemaFile(version: Int): java.io.File {
            val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
            val candidates = listOf(java.io.File(rel), java.io.File("app/$rel"))
            return candidates.firstOrNull { it.exists() }
                ?: error("Could not locate Room schema $rel from ${java.io.File(".").absolutePath}")
        }

        val v5Json = org.json.JSONObject(resolveSchemaFile(5).readText()).getJSONObject("database")
        val v6Json = org.json.JSONObject(resolveSchemaFile(6).readText()).getJSONObject("database")

        // 1. Create exact v5 schema from exported 5.json
        val v5Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v5Json.getJSONArray("entities")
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
                    val setupQueries = v5Json.optJSONArray("setupQueries")
                    if (setupQueries != null) {
                        for (i in 0 until setupQueries.length()) {
                            db.execSQL(setupQueries.getString(i))
                        }
                    }
                    // Insert representative v5 records
                    db.execSQL("INSERT INTO accounts (id, name, type, openingBalancePaisa, colorHex, isArchived, createdAtEpochMs) VALUES (1, 'Cash', 'CASH_WALLET', 100000, '#7C9A6B', 0, 1000)")
                    db.execSQL("INSERT INTO kameti (id, name, memberCount, contributionPaisa, cadence, startDateEpochDay, totalInstallments, myPayoutInstallment, expectedPayoutPaisa, status, note, archived, createdAtEpochMs, updatedAtEpochMs) VALUES (1, 'Family BC', 4, 500000, 'MONTHLY', 20000, 4, 2, 2000000, 'ACTIVE', '', 0, 1000, 1000)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v5Config).use { rawHelper ->
            val v6SqlDb = rawHelper.writableDatabase
            MIGRATION_5_6.migrate(v6SqlDb)

            val expectedEntities = v6Json.getJSONArray("entities")
            assertEquals(26, expectedEntities.length())

            for (i in 0 until expectedEntities.length()) {
                val entity = expectedEntities.getJSONObject(i)
                val table = entity.getString("tableName")
                v6SqlDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { c ->
                    assertTrue("Missing migrated table: $table", c.moveToFirst())
                }
                val expectedCols = mutableSetOf<String>()
                val fields = entity.getJSONArray("fields")
                for (f in 0 until fields.length()) {
                    expectedCols.add(fields.getJSONObject(f).getString("columnName"))
                }
                val actualCols = mutableSetOf<String>()
                v6SqlDb.query("PRAGMA table_info(`$table`)").use { c ->
                    val nameIdx = c.getColumnIndex("name")
                    while (c.moveToNext()) {
                        actualCols.add(c.getString(nameIdx))
                    }
                }
                assertEquals("Column mismatch on $table", expectedCols, actualCols)
            }

            v6SqlDb.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Foreign key violations after full v5->v6 migration", fk.moveToFirst())
            }
            v6SqlDb.execSQL("PRAGMA user_version = 6")
            v6SqlDb.close()
        }

        // 2. Open with Room so MIGRATION_6_7 + RoomOpenHelper.onValidateSchema runs against all 26 entities
        val roomDb = androidx.room.Room.databaseBuilder(
            context,
            com.example.data.database.HisaabDatabase::class.java,
            dbName
        )
            .addMigrations(
                com.example.data.database.MIGRATION_4_5,
                MIGRATION_5_6,
                com.example.data.database.MIGRATION_6_7,
                com.example.data.database.MIGRATION_7_8,
                com.example.data.database.MIGRATION_8_9,
                com.example.data.database.MIGRATION_9_10,
                com.example.data.database.MIGRATION_10_11
            )
            .allowMainThreadQueries()
            .build()

        try {
            val writableDb = roomDb.openHelper.writableDatabase
            writableDb.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Foreign key violations after v5->v6->v7 migration", fk.moveToFirst())
            }

            // 3. DAO smoke tests on migrated tables & preserved v5 rows
            kotlinx.coroutines.runBlocking {
                val dao = roomDb.dao()
                assertEquals(1, dao.getAllAccountsList().size)
                assertEquals(1, dao.getKametiById(1L)?.let { 1 } ?: 0)

                val mosqueId = roomDb.prayerDao().insertMosque(
                    com.example.data.model.MosqueEntity(name = "Masjid Noor", area = "DHA", isPrimary = true)
                )
                assertTrue(mosqueId > 0L)
                roomDb.prayerDao().upsertRule(
                    com.example.data.model.MosqueJamaatEntity(
                        mosqueId = mosqueId,
                        prayer = "FAJR",
                        mode = "FIXED",
                        fixedMinute = 330,
                        effectiveFromEpochDay = 20000L
                    )
                )
                roomDb.settingDao().putAll(
                    listOf(com.example.data.model.AppSettingEntity("prayer.cityName", "Karachi"))
                )
                assertEquals("Karachi", roomDb.settingDao().getAll("prayer.").firstOrNull()?.value)

                val goalId = roomDb.goalDao().insertGoal(
                    com.example.data.model.SavingsGoalEntity(
                        name = "Hajj Fund",
                        targetPaisa = 5_000_000L,
                        createdAtEpochMs = System.currentTimeMillis()
                    )
                )
                assertTrue(goalId > 0L)
                roomDb.templateDao().insert(
                    com.example.data.model.TxnTemplateEntity(label = "Chai", type = "EXPENSE", amountPaisa = 15_000L)
                )
                assertEquals(1, roomDb.templateDao().allOnce().size)
            }
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
