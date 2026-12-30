package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_10_11
import com.example.data.database.MIGRATION_11_12
import com.example.data.database.MIGRATION_12_13
import com.example.data.database.MIGRATION_13_14
import com.example.data.database.MIGRATION_14_15
import com.example.data.database.MIGRATION_8_9
import com.example.data.database.MIGRATION_9_10
import com.example.data.model.PhysicalAssetEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.SubscriptionPriceLogEntity
import com.example.data.model.TransactionType
import com.example.data.repository.PhysicalAssetsRepository
import com.example.data.repository.SubscriptionLogRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigration14To15Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_8_through_15_createsPhysicalAssetsAndPriceLogsWithCascade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_schema_v8_to_v15.db"
        context.deleteDatabase(dbName)

        val v8Json = JSONObject(resolveSchemaFile(8).readText()).getJSONObject("database")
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
                            "VALUES (1, 'Cash', 'CASH_WALLET', 500000, '#D7AD55', 0, 1700000000000, 0)"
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
            .addMigrations(
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15
            )
            .allowMainThreadQueries()
            .build()

        try {
            val dao = roomDb.dao()
            val assetsRepo = PhysicalAssetsRepository(dao)
            val priceLogRepo = SubscriptionLogRepository(dao)

            val assetId = assetsRepo.saveAsset(
                PhysicalAssetEntity(
                    name = "Gold Chain",
                    category = PhysicalAssetEntity.CATEGORY_GOLD,
                    quantityMg = PhysicalAssetEntity.MG_PER_TOLA,
                    unit = PhysicalAssetEntity.UNIT_TOLA,
                    purityKarat = 22,
                    ratePerGramPaisa = 2_400_000L,
                    isZakatable = true
                )
            )
            assertTrue(assetId > 0L)
            assertEquals(1, assetsRepo.activeAssetsFlow.first().size)

            val ruleId = dao.insertRecurringRule(
                RecurringRuleEntity(
                    title = "Internet Fiber",
                    type = TransactionType.EXPENSE,
                    amountPaisa = 500_000L,
                    accountId = 1L,
                    categoryId = 1L,
                    frequency = RecurringFrequency.MONTHLY,
                    startDateEpochMs = 1_700_000_000_000L,
                    nextDueEpochMs = 1_700_000_000_000L,
                    isActive = true,
                    note = ""
                )
            )
            assertTrue(ruleId > 0L)

            priceLogRepo.logChangeIfDifferent(
                ruleId = ruleId,
                previousAmountPaisa = 500_000L,
                newAmountPaisa = 575_000L,
                source = SubscriptionPriceLogEntity.SOURCE_CSV_DRIFT,
                note = "Detected hike"
            )
            assertEquals(1, priceLogRepo.allLogsFlow.first().size)

            // Deleting parent recurring rule cascades to price logs
            roomDb.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON")
            roomDb.openHelper.writableDatabase.execSQL("DELETE FROM `recurring_rules` WHERE `id` = $ruleId")
            assertTrue(dao.getAllSubscriptionPriceLogsOnce().isEmpty())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
