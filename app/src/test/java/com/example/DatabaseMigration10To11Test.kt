package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.exportAllDataAsJson
import com.example.core.backup.restoreAllDataFromJson
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_10_11
import com.example.data.database.MIGRATION_4_5
import com.example.data.database.MIGRATION_5_6
import com.example.data.database.MIGRATION_6_7
import com.example.data.database.MIGRATION_7_8
import com.example.data.database.MIGRATION_8_9
import com.example.data.database.MIGRATION_9_10
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.FxRateSnapshotEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigration10To11Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_10_to_11_matchesExportedSchemaEnforcesPerBookBudgetUniquenessAndRoundTripsBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_full_schema_v10_to_v11.db"
        context.deleteDatabase(dbName)

        val v10Json = JSONObject(resolveSchemaFile(10).readText()).getJSONObject("database")
        val v11Json = JSONObject(resolveSchemaFile(11).readText()).getJSONObject("database")

        val v10Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v10Json.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val entity = entities.getJSONObject(i)
                        val tableName = entity.getString("tableName")
                        val sql = entity.getString("createSql").replace("\${TABLE_NAME}", tableName)
                        db.execSQL(sql)
                        val indices = entity.optJSONArray("indices")
                        if (indices != null) {
                            for (j in 0 until indices.length()) {
                                val idxSql = indices.getJSONObject(j).getString("createSql")
                                    .replace("\${TABLE_NAME}", tableName)
                                db.execSQL(idxSql)
                            }
                        }
                    }
                    db.execSQL(
                        "INSERT INTO `ledger_books` (`id`, `name`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `archived`, `createdAtEpochMs`) " +
                            "VALUES (1, 'Personal', 'wallet', '#176B4B', 0, 1, 0, 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `ledger_books` (`id`, `name`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `archived`, `createdAtEpochMs`) " +
                            "VALUES (2, 'Shop', 'store', '#D7AD55', 1, 0, 0, 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `categories` (`id`, `name`, `type`, `iconKey`, `colorHex`, `monthlyLimitPaisa`, `createdAtEpochMs`) " +
                            "VALUES (1, 'Groceries', 'EXPENSE', 'shopping_cart', '#16A34A', 300000, 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `category_budget` (`id`, `categoryId`, `monthKey`, `limitPaisa`, `rolloverEnabled`, `carryoverPaisa`, `ledgerId`) " +
                            "VALUES (1, 1, '2026-12', 450000, 1, 0, 1)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v10Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                sqlDb.execSQL("PRAGMA user_version = 10")
            }
        }

        val roomDb = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addMigrations(
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11
            )
            .allowMainThreadQueries()
            .build()

        try {
            val writableDb = roomDb.openHelper.writableDatabase
            val expectedEntities = v11Json.getJSONArray("entities")
            assertEquals(33, expectedEntities.length())
            for (i in 0 until expectedEntities.length()) {
                val entity = expectedEntities.getJSONObject(i)
                val table = entity.getString("tableName")
                val expectedCols = mutableSetOf<String>()
                val fields = entity.getJSONArray("fields")
                for (f in 0 until fields.length()) {
                    expectedCols.add(fields.getJSONObject(f).getString("columnName"))
                }
                val actualCols = mutableSetOf<String>()
                writableDb.query("PRAGMA table_info(`$table`)").use { c ->
                    val nameIdx = c.getColumnIndex("name")
                    while (c.moveToNext()) actualCols.add(c.getString(nameIdx))
                }
                assertEquals("Column mismatch on $table after MIGRATION_10_11", expectedCols, actualCols)
            }

            writableDb.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Foreign key violations after v10->v11 migration", fk.moveToFirst())
            }

            // Duplicate (categoryId, monthKey, ledgerId) must fail at SQLite index level
            assertThrows(SQLiteConstraintException::class.java) {
                writableDb.execSQL(
                    "INSERT INTO `category_budget` (`categoryId`, `monthKey`, `limitPaisa`, `rolloverEnabled`, `carryoverPaisa`, `ledgerId`) " +
                        "VALUES (1, '2026-12', 500000, 0, 0, 1)"
                )
            }

            runBlocking {
                val dao = roomDb.dao()
                // Same category + month with a DIFFERENT ledgerId must succeed
                val shopBudgetId = dao.insertCategoryBudget(
                    CategoryBudgetEntity(
                        categoryId = 1L,
                        monthKey = "2026-12",
                        limitPaisa = 900_000L,
                        rolloverEnabled = false,
                        ledgerId = 2L
                    )
                )
                assertTrue(shopBudgetId > 0L)
                assertEquals(450_000L, dao.getBudgetForCategory(1L, "2026-12", 1L)?.limitPaisa)
                assertEquals(900_000L, dao.getBudgetForCategory(1L, "2026-12", 2L)?.limitPaisa)

                // fx_rate_snapshots CRUD
                val snapId = dao.insertFxRateSnapshot(
                    FxRateSnapshotEntity(
                        currencyCode = "USD",
                        rateMicros = 278_500_000L,
                        epochDay = 20_400L,
                        note = "Bank rate"
                    )
                )
                assertTrue(snapId > 0L)
                val allSnaps = dao.getAllFxRateSnapshotsFlow().first()
                assertEquals(1, allSnaps.size)
                assertEquals("USD", allSnaps.first().currencyCode)

                // Backup v11 export & round-trip restore
                val exported = roomDb.exportAllDataAsJson()
                assertEquals(11, exported.getInt("schemaVersion"))
                assertEquals(1, exported.getJSONArray("fxRateSnapshots").length())

                roomDb.restoreAllDataFromJson(exported)
                assertEquals(1, dao.getAllFxRateSnapshotsFlow().first().size)
                assertEquals(450_000L, dao.getBudgetForCategory(1L, "2026-12", 1L)?.limitPaisa)
                assertEquals(900_000L, dao.getBudgetForCategory(1L, "2026-12", 2L)?.limitPaisa)

                // Backward-compatible restore of a v10 backup (no fxRateSnapshots array)
                exported.put("schemaVersion", 10)
                exported.remove("fxRateSnapshots")
                roomDb.restoreAllDataFromJson(exported)
                assertTrue(dao.getAllFxRateSnapshotsFlow().first().isEmpty())
            }
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
