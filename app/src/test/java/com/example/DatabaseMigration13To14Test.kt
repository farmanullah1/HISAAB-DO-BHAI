package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.finance.SplitDraftLine
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_10_11
import com.example.data.database.MIGRATION_11_12
import com.example.data.database.MIGRATION_12_13
import com.example.data.database.MIGRATION_13_14
import com.example.data.database.MIGRATION_8_9
import com.example.data.database.MIGRATION_9_10
import com.example.data.model.AutoCategoryRuleEntity
import com.example.data.repository.SmartRulesRepository
import com.example.data.repository.TransactionSplitsRepository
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
class DatabaseMigration13To14Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_8_through_14_createsSmartRulesAndSplitsWithCascade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_schema_v8_to_v14.db"
        context.deleteDatabase(dbName)

        // Start from checked-in 8.json so the test works even when intermediate schema JSONs aren't tracked.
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
                    db.execSQL(
                        "INSERT INTO `transactions` (`id`, `type`, `amountPaisa`, `fromAccountId`, `toAccountId`, `categoryId`, `note`, `dateEpochMs`, `createdAtEpochMs`, `updatedAtEpochMs`) " +
                            "VALUES (1, 'EXPENSE', 100000, 1, NULL, NULL, 'Supermarket', 1700000000000, 1700000000000, 1700000000000)"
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
                MIGRATION_13_14
            )
            .allowMainThreadQueries()
            .build()

        try {
            val dao = roomDb.dao()
            val rulesRepo = SmartRulesRepository(dao)
            val splitsRepo = TransactionSplitsRepository(dao) { roomDb }

            val ruleId = rulesRepo.saveRule(
                merchantPattern = "Imtiaz",
                matchMode = AutoCategoryRuleEntity.MATCH_CONTAINS,
                categoryId = 1L,
                transactionType = AutoCategoryRuleEntity.TYPE_EXPENSE,
                priority = 20
            )
            assertTrue(ruleId > 0L)
            assertEquals(1, rulesRepo.rules.first().size)

            val savedSplits = splitsRepo.replaceSplits(
                transactionId = 1L,
                parentAmountPaisa = 100_000L,
                lines = listOf(
                    SplitDraftLine(categoryId = 1L, amountPaisa = 60_000L, note = "Groceries"),
                    SplitDraftLine(categoryId = 2L, amountPaisa = 40_000L, note = "Pharmacy")
                )
            )
            assertTrue(savedSplits.isSuccess)
            assertEquals(2, splitsRepo.observeSplitsForTransaction(1L).first().size)

            // Reject mismatched sum
            val invalid = splitsRepo.replaceSplits(
                transactionId = 1L,
                parentAmountPaisa = 100_000L,
                lines = listOf(
                    SplitDraftLine(categoryId = 1L, amountPaisa = 10_000L),
                    SplitDraftLine(categoryId = 2L, amountPaisa = 20_000L)
                )
            )
            assertTrue(invalid.isFailure)

            // Deleting parent transaction cascades to child split lines
            roomDb.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON")
            roomDb.openHelper.writableDatabase.execSQL("DELETE FROM `transactions` WHERE `id` = 1")
            assertTrue(dao.getAllTransactionSplitsOnce().isEmpty())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
