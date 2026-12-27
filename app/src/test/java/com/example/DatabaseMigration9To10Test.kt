package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.exportAllDataAsJson
import com.example.core.backup.restoreAllDataFromJson
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_4_5
import com.example.data.database.MIGRATION_5_6
import com.example.data.database.MIGRATION_6_7
import com.example.data.database.MIGRATION_7_8
import com.example.data.database.MIGRATION_8_9
import com.example.data.database.MIGRATION_9_10
import com.example.data.database.MIGRATION_10_11
import com.example.data.model.CsvMappingProfileEntity
import com.example.data.model.RamadanDailyLogEntity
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
class DatabaseMigration9To10Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_9_to_10_matchesExportedSchemaAndRoundTripsBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_full_schema_v9_to_v10.db"
        context.deleteDatabase(dbName)

        val v9Json = JSONObject(resolveSchemaFile(9).readText()).getJSONObject("database")
        val v10Json = JSONObject(resolveSchemaFile(10).readText()).getJSONObject("database")

        val v9Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v9Json.getJSONArray("entities")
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
                        "INSERT INTO `accounts` (`id`, `name`, `type`, `openingBalancePaisa`, `colorHex`, `isArchived`, `createdAtEpochMs`, `allowOverdraft`, `ledgerId`, `currencyCode`, `fxRateMicros`) " +
                            "VALUES (1, 'Meezan Bank', 'BANK', 500000, '#0E7A5F', 0, 1700000000000, 0, 1, 'PKR', 1000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `categories` (`id`, `name`, `type`, `iconKey`, `colorHex`, `monthlyLimitPaisa`, `createdAtEpochMs`) " +
                            "VALUES (1, 'Groceries', 'EXPENSE', 'shopping_cart', '#16A34A', 300000, 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `ramadan_plan` (`id`, `hijriYear`, `charityGoalPaisa`, `fitranaHeadcount`, `fitranaRatePaisa`, `fitranaCommodity`, `note`, `updatedAtEpochMs`) " +
                            "VALUES (1, 1448, 500000, 4, 35000, 'WHEAT', '', 1700000000000)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v9Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                sqlDb.execSQL("PRAGMA user_version = 9")
            }
        }

        val roomDb = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .allowMainThreadQueries()
            .build()

        try {
            val writableDb = roomDb.openHelper.writableDatabase
            val expectedEntities = v10Json.getJSONArray("entities")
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
                assertEquals("Column mismatch on $table after MIGRATION_9_10", expectedCols, actualCols)
            }

            writableDb.query("PRAGMA foreign_key_check").use { fk ->
                assertFalse("Foreign key violations after v9->v10 migration", fk.moveToFirst())
            }

            runBlocking {
                val dao = roomDb.dao()
                val existingPlan = dao.getRamadanPlanForYear(1448)!!
                assertEquals(0, existingPlan.khatamJuzMask)

                dao.upsertRamadanPlan(existingPlan.copy(khatamJuzMask = 0b10101))
                dao.upsertRamadanDailyLog(
                    RamadanDailyLogEntity(hijriYear = 1448, dayOfMonth = 3, fasted = true, taraweeh = true, charityDone = false)
                )
                dao.upsertCsvMappingProfile(
                    CsvMappingProfileEntity(name = "Meezan CSV", dateColumn = 0, descriptionColumn = 1, debitColumn = 2, creditColumn = 3)
                )

                val exported = roomDb.exportAllDataAsJson()
                assertEquals(11, exported.getInt("schemaVersion"))
                assertEquals(1, exported.getJSONArray("ramadanDailyLogs").length())
                assertEquals(1, exported.getJSONArray("csvMappingProfiles").length())

                // Wipe and restore v10 backup
                roomDb.restoreAllDataFromJson(exported)
                val restoredLogs = dao.getAllRamadanDailyLogsFlow().first()
                assertEquals(1, restoredLogs.size)
                assertTrue(restoredLogs.first().fasted)
                assertEquals(0b10101, dao.getRamadanPlanForYear(1448)?.khatamJuzMask)
                val restoredProfiles = dao.getAllCsvMappingProfilesFlow().first()
                assertEquals("Meezan CSV", restoredProfiles.first().name)

                // Backward-compatible restore of a v9 backup (no v10 arrays/fields)
                exported.put("schemaVersion", 9)
                exported.remove("ramadanDailyLogs")
                exported.remove("csvMappingProfiles")
                roomDb.restoreAllDataFromJson(exported)
                assertTrue(dao.getAllRamadanDailyLogsFlow().first().isEmpty())
                assertTrue(dao.getAllCsvMappingProfilesFlow().first().isEmpty())
            }
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
