package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.finance.HomeHeroMetricsCalculator
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_4_5
import com.example.data.database.MIGRATION_5_6
import com.example.data.database.MIGRATION_6_7
import com.example.data.database.MIGRATION_7_8
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.ReservedAmountEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigration7To8Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_7_to_8_preservesDataAddsTypedColumnsAndIndex() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_full_schema_v7_to_v8.db"
        context.deleteDatabase(dbName)

        val v7Json = JSONObject(resolveSchemaFile(7).readText()).getJSONObject("database")
        val v8Json = JSONObject(resolveSchemaFile(8).readText()).getJSONObject("database")

        val v7Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v7Json.getJSONArray("entities")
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

                    // Seed representative v7 rows
                    db.execSQL(
                        "INSERT INTO `accounts` (`id`, `name`, `type`, `openingBalancePaisa`, `colorHex`, `isArchived`, `createdAtEpochMs`, `allowOverdraft`) " +
                            "VALUES (1, 'Meezan Bank', 'BANK', 500000, '#0E7A5F', 0, 1700000000000, 0)"
                    )
                    db.execSQL(
                        "INSERT INTO `categories` (`id`, `name`, `type`, `iconKey`, `colorHex`, `monthlyLimitPaisa`, `createdAtEpochMs`) " +
                            "VALUES (1, 'Groceries', 'EXPENSE', 'shopping_cart', '#16A34A', 300000, 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `reserved_amounts` (`id`, `title`, `amountPaisa`, `targetDateEpochMs`, `note`, `isActive`, `createdAtEpochMs`) " +
                            "VALUES (1, 'School Fees', 120000, NULL, 'Spring term', 1, 1700000001000)"
                    )
                    db.execSQL(
                        "INSERT INTO `category_budget` (`id`, `categoryId`, `monthKey`, `limitPaisa`) " +
                            "VALUES (1, 1, '2026-12', 450000)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v7Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                sqlDb.execSQL("PRAGMA user_version = 7")
                MIGRATION_7_8.migrate(sqlDb)

                // Verify every table matches exported 8.json column-for-column
                val expectedEntities = v8Json.getJSONArray("entities")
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
                    assertEquals("Column mismatch on $table after MIGRATION_7_8", expectedCols, actualCols)
                }
                sqlDb.execSQL("PRAGMA user_version = 8")
            }
        }

        val roomDb = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, com.example.data.database.MIGRATION_8_9, com.example.data.database.MIGRATION_9_10, com.example.data.database.MIGRATION_10_11)
            .allowMainThreadQueries()
            .build()

        try {
            val writableDb = roomDb.openHelper.writableDatabase

            // Confirm reserved_amounts.accountId index exists
            val indexNames = mutableSetOf<String>()
            writableDb.query("PRAGMA index_list(`reserved_amounts`)").use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) indexNames.add(c.getString(nameIdx))
            }
            assertTrue(
                "Expected index_reserved_amounts_accountId, got $indexNames",
                indexNames.contains("index_reserved_amounts_accountId")
            )

            writableDb.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Foreign key violations after v7->v8 migration", fk.moveToFirst())
            }

            runBlocking {
                val dao = roomDb.dao()
                val reserved = dao.getAllReservedAmountsFlow().first().single()
                assertEquals("School Fees", reserved.title)
                assertEquals(120_000L, reserved.amountPaisa)
                assertNull(reserved.accountId)

                val budget = dao.getBudgetForCategory(1L, "2026-12")
                assertEquals(450_000L, budget?.limitPaisa)
                assertEquals(false, budget?.rolloverEnabled)
                assertEquals(0L, budget?.carryoverPaisa)

                // Verify new v8 columns round-trip cleanly
                val scopedId = dao.insertReservedAmount(
                    ReservedAmountEntity(
                        title = "Rent",
                        amountPaisa = 200_000L,
                        targetDateEpochMs = null,
                        accountId = 1L,
                        note = "Meezan wallet"
                    )
                )
                assertTrue(scopedId > 0L)
                val allReserved = dao.getAllReservedAmountsFlow().first()
                assertEquals(320_000L, HomeHeroMetricsCalculator.computeReservedTotalPaisa(allReserved, null))
                assertEquals(320_000L, HomeHeroMetricsCalculator.computeReservedTotalPaisa(allReserved, 1L))
                assertEquals(120_000L, HomeHeroMetricsCalculator.computeReservedTotalPaisa(allReserved, 99L))

                dao.insertCategoryBudget(
                    CategoryBudgetEntity(
                        id = budget!!.id,
                        categoryId = 1L,
                        monthKey = "2026-12",
                        limitPaisa = 450_000L,
                        rolloverEnabled = true,
                        carryoverPaisa = 50_000L
                    )
                )
                val updatedBudget = dao.getBudgetForCategory(1L, "2026-12")
                assertEquals(true, updatedBudget?.rolloverEnabled)
                assertEquals(50_000L, updatedBudget?.carryoverPaisa)
            }
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
