package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_4_5
import com.example.data.database.MIGRATION_5_6
import com.example.data.database.MIGRATION_6_7
import com.example.data.database.MIGRATION_7_8
import com.example.data.database.MIGRATION_8_9
import com.example.data.database.MIGRATION_9_10
import com.example.data.database.MIGRATION_10_11
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.RamadanPlanEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigration8To9Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_8_to_9_preservesDataMatchesSchemaAndSeedsPersonalBook() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_full_schema_v8_to_v9.db"
        context.deleteDatabase(dbName)

        val v8Json = JSONObject(resolveSchemaFile(8).readText()).getJSONObject("database")
        val v9Json = JSONObject(resolveSchemaFile(9).readText()).getJSONObject("database")

        val v8Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v8Json.getJSONArray("entities")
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
                        "INSERT INTO `accounts` (`id`, `name`, `type`, `openingBalancePaisa`, `colorHex`, `isArchived`, `createdAtEpochMs`, `allowOverdraft`) " +
                            "VALUES (1, 'Meezan Bank', 'BANK', 500000, '#0E7A5F', 0, 1700000000000, 0)"
                    )
                    db.execSQL(
                        "INSERT INTO `categories` (`id`, `name`, `type`, `iconKey`, `colorHex`, `monthlyLimitPaisa`, `createdAtEpochMs`) " +
                            "VALUES (1, 'Groceries', 'EXPENSE', 'shopping_cart', '#16A34A', 300000, 1700000000000)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v8Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                sqlDb.execSQL("PRAGMA user_version = 8")
            }
        }

        val roomDb = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .allowMainThreadQueries()
            .build()

        try {
            val writableDb = roomDb.openHelper.writableDatabase

            val expectedEntities = v9Json.getJSONArray("entities")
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
                assertTrue(
                    "Missing v9 columns on $table after v8->v9->v10 migration: expected $expectedCols in $actualCols",
                    actualCols.containsAll(expectedCols)
                )
            }

            writableDb.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Foreign key violations after v8->v9 migration", fk.moveToFirst())
            }

            runBlocking {
                val dao = roomDb.dao()
                val books = dao.getAllLedgerBooksFlow().first()
                assertTrue("Expected default Personal book seeded", books.any { it.id == 1L && it.name == "Personal" })

                val account = dao.getAccountById(1L)
                assertEquals(1L, account?.ledgerId)
                assertEquals("PKR", account?.currencyCode)
                assertEquals(1_000_000L, account?.fxRateMicros)

                val newBookId = dao.insertLedgerBook(LedgerBookEntity(name = "Shop", iconKey = "store", colorHex = "#0E7A5F"))
                assertTrue(newBookId > 0L)

                val ruleId = dao.insertPaydayRule(
                    PaydayRuleEntity(
                        ledgerId = 1L,
                        title = "Monthly Salary",
                        expectedIncomePaisa = 15_000_000L,
                        paydayDayOfMonth = 1,
                        targetAccountId = 1L,
                        allocationsJson = "[]"
                    )
                )
                assertTrue(ruleId > 0L)

                val qadaId = dao.insertQadaLog(
                    QadaPrayerLogEntity(prayer = "FAJR", delta = 2, epochDay = 20000L, note = "Missed")
                )
                assertTrue(qadaId > 0L)

                val planId = dao.upsertRamadanPlan(
                    RamadanPlanEntity(hijriYear = 1448, fitranaHeadcount = 4, fitranaRatePaisa = 35_000L)
                )
                assertTrue(planId > 0L)
            }
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
