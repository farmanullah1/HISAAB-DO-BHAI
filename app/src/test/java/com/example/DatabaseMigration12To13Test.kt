package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_12_13
import com.example.data.model.ForecastScenarioEntity
import com.example.data.model.ReceiptServiceLogEntity
import com.example.data.repository.ForecastScenarioRepository
import com.example.data.repository.FxReceiptRepository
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
class DatabaseMigration12To13Test {

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_12_to_13_createsServiceLogsAndScenariosTablesAndSupportsCrud() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_schema_v12_to_v13.db"
        context.deleteDatabase(dbName)

        val v12Json = JSONObject(resolveSchemaFile(12).readText()).getJSONObject("database")
        val v12Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v12Json.getJSONArray("entities")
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
                    // Seed minimal FK parent chain for receipt_service_logs
                    db.execSQL(
                        "INSERT INTO `ledger_books` (`id`, `name`, `iconKey`, `colorHex`, `sortOrder`, `isDefault`, `archived`, `createdAtEpochMs`) " +
                            "VALUES (1, 'Personal', 'wallet', '#D7AD55', 0, 1, 0, 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `accounts` (`id`, `name`, `type`, `openingBalancePaisa`, `colorHex`, `isArchived`, `createdAtEpochMs`, `allowOverdraft`, `ledgerId`, `currencyCode`, `fxRateMicros`) " +
                            "VALUES (1, 'Cash', 'CASH', 100000, '#D7AD55', 0, 1700000000000, 0, 1, 'PKR', 1000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `transactions` (`id`, `type`, `amountPaisa`, `fromAccountId`, `toAccountId`, `categoryId`, `note`, `dateEpochMs`, `createdAtEpochMs`, `updatedAtEpochMs`, `ledgerId`) " +
                            "VALUES (1, 'EXPENSE', 50000, 1, NULL, NULL, 'Laptop', 1700000000000, 1700000000000, 1700000000000, 1)"
                    )
                    db.execSQL(
                        "INSERT INTO `receipt_attachments` (`id`, `transactionId`, `localRelativePath`, `mimeType`, `fileSizeBytes`, `createdAtEpochMs`, `warrantyReminderEnabled`, `warrantyAlertLeadDays`, `warrantyClaimStatus`, `serviceLogNote`) " +
                            "VALUES (1, 1, 'receipts/laptop.jpg', 'image/jpeg', 1234, 1700000000000, 0, 14, 'ACTIVE', '')"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v12Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                sqlDb.execSQL("PRAGMA user_version = 12")
            }
        }

        val roomDb = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addMigrations(MIGRATION_12_13)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = roomDb.dao()
            val scenarioRepo = ForecastScenarioRepository(dao)
            val fxReceiptRepo = FxReceiptRepository(dao, dbProvider = { roomDb })

            val scId = scenarioRepo.saveScenario(
                name = "Eid Bonus",
                ledgerId = 1L,
                delayKametiDays = 14,
                bonusIncomePaisa = 5_000_000L,
                bonusDayOffset = 10,
                oneTimeExpensePaisa = 1_500_000L,
                oneTimeExpenseDayOffset = 20
            )
            assertTrue(scId > 0L)
            val scenarios = scenarioRepo.scenarios.first()
            assertEquals(1, scenarios.size)
            assertEquals("Eid Bonus", scenarios.first().name)
            scenarioRepo.deleteScenario(scenarios.first())
            assertTrue(scenarioRepo.scenarios.first().isEmpty())

            val logId = fxReceiptRepo.addReceiptServiceLog(
                receiptId = 1L,
                epochDay = 20_800L,
                status = "REPAIRED",
                note = "Replaced hinge under warranty",
                costPaisa = 0L
            )
            assertTrue(logId > 0L)
            val logs = fxReceiptRepo.allReceiptServiceLogs.first()
            assertEquals(1, logs.size)
            assertEquals("REPAIRED", logs.first().status)
            assertEquals("Replaced hinge under warranty", logs.first().note)
            fxReceiptRepo.deleteReceiptServiceLog(logs.first())
            assertTrue(fxReceiptRepo.allReceiptServiceLogs.first().isEmpty())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
