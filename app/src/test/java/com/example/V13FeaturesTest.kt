package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.exportAllDataAsJson
import com.example.core.backup.restoreAllDataFromJson
import com.example.core.csv.CsvRecurringDetector
import com.example.core.csv.ParsedCsvRow
import com.example.core.export.RamadanArchivePngRenderer
import com.example.core.finance.FxCurrencyHistorySummary
import com.example.core.finance.FxRateHistoryCalculator
import com.example.core.prayer.RamadanYearComparisonRow
import com.example.data.database.HisaabDatabase
import com.example.data.database.MIGRATION_11_12
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.CsvMappingProfileEntity
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.HisaabRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V13FeaturesTest {

    private lateinit var context: Context
    private lateinit var database: HisaabDatabase
    private lateinit var repository: HisaabRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HisaabRepository(context, database.dao(), database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun resolveSchemaFile(version: Int): File {
        val rel = "schemas/com.example.data.database.HisaabDatabase/$version.json"
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() }
            ?: error("Could not locate Room schema $rel from ${File(".").absolutePath}")
    }

    @Test
    fun migration_11_to_12_addsColumnsWithSafeDefaultsAndMatchesExportedSchema() {
        val dbName = "test_full_schema_v11_to_v12.db"
        context.deleteDatabase(dbName)

        val v11Json = JSONObject(resolveSchemaFile(11).readText()).getJSONObject("database")
        val v12Json = JSONObject(resolveSchemaFile(12).readText()).getJSONObject("database")

        val v11Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = v11Json.getJSONArray("entities")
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
                        "INSERT INTO `accounts` (`id`, `name`, `type`, `openingBalancePaisa`, `colorHex`, `isArchived`, `allowOverdraft`, `currencyCode`, `fxRateMicros`, `ledgerId`, `createdAtEpochMs`) " +
                            "VALUES (1, 'Cash', 'CASH_WALLET', 10000, '#10B981', 0, 1, 'PKR', 1000000, 1, 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `transactions` (`id`, `type`, `amountPaisa`, `fromAccountId`, `note`, `dateEpochMs`, `createdAtEpochMs`, `updatedAtEpochMs`, `fxRateMicrosSnapshot`, `ledgerId`) " +
                            "VALUES (1, 'EXPENSE', 5000, 1, 'Toaster', 1700000000000, 1700000000000, 1700000000000, 1000000, 1)"
                    )
                    db.execSQL(
                        "INSERT INTO `receipt_attachments` (`id`, `transactionId`, `localRelativePath`, `mimeType`, `fileSizeBytes`, `createdAtEpochMs`, `warrantyReminderEnabled`, `warrantyAlertLeadDays`) " +
                            "VALUES (1, 1, 'receipts/a.jpg', 'image/jpeg', 1024, 1700000000000, 0, 14)"
                    )
                    db.execSQL(
                        "INSERT INTO `csv_mapping_profiles` (`id`, `name`, `dateColumn`, `descriptionColumn`, `amountColumn`, `datePattern`, `hasHeaderRow`, `updatedAtEpochMs`) " +
                            "VALUES (1, 'Meezan', 0, 1, 2, 'yyyy-MM-dd', 1, 1700000000000)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v11Config).use { helper ->
            helper.writableDatabase.use { sqlDb ->
                sqlDb.execSQL("PRAGMA user_version = 11")
            }
        }

        val migrated = Room.databaseBuilder(context, HisaabDatabase::class.java, dbName)
            .addMigrations(MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()

        try {
            val writableDb = migrated.openHelper.writableDatabase
            val expectedEntities = v12Json.getJSONArray("entities")
            assertEquals(33, expectedEntities.length())

            writableDb.query("SELECT `warrantyClaimStatus`, `serviceLogNote` FROM `receipt_attachments` WHERE `id` = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("ACTIVE", c.getString(0))
                assertEquals("", c.getString(1))
            }
            writableDb.query("SELECT `defaultLedgerId`, `defaultAccountId` FROM `csv_mapping_profiles` WHERE `id` = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.isNull(0))
                assertTrue(c.isNull(1))
            }

            // Confirm schema columns exist for both modified tables
            listOf("receipt_attachments", "csv_mapping_profiles").forEach { table ->
                val expectedCols = mutableSetOf<String>()
                for (i in 0 until expectedEntities.length()) {
                    val entity = expectedEntities.getJSONObject(i)
                    if (entity.getString("tableName") == table) {
                        val fields = entity.getJSONArray("fields")
                        for (j in 0 until fields.length()) {
                            expectedCols.add(fields.getJSONObject(j).getString("columnName"))
                        }
                    }
                }
                val actualCols = mutableSetOf<String>()
                writableDb.query("PRAGMA table_info(`$table`)").use { c ->
                    while (c.moveToNext()) actualCols.add(c.getString(1))
                }
                assertEquals("Columns mismatch for $table", expectedCols, actualCols)
            }
        } finally {
            migrated.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun backupRoundTripsWarrantyAndCsvProfileV12Fields() = runBlocking {
        val dao = database.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 100_000L, colorHex = "#0EA5E9")
        )
        val txId = dao.insertTransaction(
            TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 25_000L, fromAccountId = accId, note = "AC")
        )
        dao.insertReceipt(
            ReceiptAttachmentEntity(
                transactionId = txId,
                localRelativePath = "receipts/ac.jpg",
                warrantyItemName = "Inverter AC",
                warrantyClaimStatus = "CLAIMED",
                serviceLogNote = "Compressor replaced May 2026"
            )
        )
        dao.upsertCsvMappingProfile(
            CsvMappingProfileEntity(
                name = "HBL Monthly",
                defaultLedgerId = 1L,
                defaultAccountId = accId
            )
        )

        val json = database.exportAllDataAsJson()

        val targetDb = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            targetDb.restoreAllDataFromJson(json)
            val restoredReceipt = targetDb.dao().getAllReceiptsOnce().single()
            assertEquals("CLAIMED", restoredReceipt.warrantyClaimStatus)
            assertEquals("Compressor replaced May 2026", restoredReceipt.serviceLogNote)

            val restoredProfile = targetDb.dao().getAllCsvMappingProfilesFlow().first().single()
            assertEquals(1L, restoredProfile.defaultLedgerId)
            assertEquals(accId, restoredProfile.defaultAccountId)
        } finally {
            targetDb.close()
        }
    }

    @Test
    fun fxCsvParseImportDedupAndComparisonSeriesWorkEndToEnd() = runBlocking {
        val csv = """
            date,currency,rate_pkr,note
            2026-01-01,usd,278.00,"SBP, interbank"
            2026-02-01,USD,283.56,Open market
            2026-01-01,pkr,1.00,Ignored base
            bad-date,EUR,300.00,Invalid row
            2026-01-01,EUR,300.00,Base EUR
            2026-02-01,EUR,294.00,Dip EUR
        """.trimIndent()

        val parsed = FxRateHistoryCalculator.parseCsv(csv)
        assertEquals(4, parsed.size)
        assertEquals("SBP, interbank", parsed[0].note)

        val firstImport = repository.importFxRateSnapshots(csv)
        assertEquals(4, firstImport)
        val secondImport = repository.importFxRateSnapshots(csv)
        assertEquals(0, secondImport)

        val snapshots = repository.fxRateSnapshots.first()
        val summaries = listOf("USD", "EUR").map { code ->
            val rows = snapshots.filter { it.currencyCode == code }.sortedByDescending { it.epochDay }
            FxCurrencyHistorySummary(
                currencyCode = code,
                latestSnapshot = rows.first(),
                previousSnapshot = rows.getOrNull(1),
                deltaPercent = 0.0,
                impliedUnrealizedDeltaPaisa = null,
                entries = rows
            )
        }
        val series = FxRateHistoryCalculator.buildComparisonSeries(
            summaries = summaries,
            windowDays = null,
            todayEpochDay = LocalDate.of(2026, 2, 10).toEpochDay()
        )
        assertEquals(2, series.size)
        val usdSeries = series.first { it.currencyCode == "USD" }
        assertEquals(0.0, usdSeries.points.first().percentChange, 0.001)
        assertEquals(2.0, usdSeries.points.last().percentChange, 0.05)

        val eurSeries = series.first { it.currencyCode == "EUR" }
        assertEquals(-2.0, eurSeries.points.last().percentChange, 0.05)
    }

    @Test
    fun updateReceiptWarrantyValidatesClaimStatusAndTrimsServiceLog() = runBlocking {
        val dao = database.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 50_000L, colorHex = "#10B981")
        )
        val txId = dao.insertTransaction(
            TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 15_000L, fromAccountId = accId, note = "Phone")
        )
        val receiptId = dao.insertReceipt(
            ReceiptAttachmentEntity(transactionId = txId, localRelativePath = "receipts/phone.jpg")
        )
        val initial = dao.getAllReceiptsOnce().first { it.id == receiptId }

        val longNote = "  " + "A".repeat(600) + "  "
        repository.v9Features.updateReceiptWarranty(
            receipt = initial,
            itemName = "Pixel",
            vendorName = "Store",
            expiryEpochDay = LocalDate.now().plusDays(60).toEpochDay(),
            reminderEnabled = false,
            claimStatus = "invalid_status",
            serviceLogNote = longNote
        )
        val afterInvalid = dao.getAllReceiptsOnce().first { it.id == receiptId }
        assertEquals("ACTIVE", afterInvalid.warrantyClaimStatus)
        assertEquals(500, afterInvalid.serviceLogNote.length)

        repository.v9Features.updateReceiptWarranty(
            receipt = afterInvalid,
            itemName = "Pixel",
            vendorName = "Store",
            expiryEpochDay = LocalDate.now().plusDays(60).toEpochDay(),
            reminderEnabled = false,
            claimStatus = "replaced",
            serviceLogNote = "  Swapped unit under warranty  "
        )
        val afterReplaced = dao.getAllReceiptsOnce().first { it.id == receiptId }
        assertEquals("REPLACED", afterReplaced.warrantyClaimStatus)
        assertEquals("Swapped unit under warranty", afterReplaced.serviceLogNote)
    }

    @Test
    fun csvRecurringDetectorFlagsBillDriftAndSkipsDuplicatesAndInactiveRules() {
        val zone = ZoneId.systemDefault()
        val ms = LocalDate.of(2026, 4, 5).atStartOfDay(zone).toInstant().toEpochMilli()

        val rules = listOf(
            RecurringRuleEntity(
                id = 1,
                title = "StormFiber Internet",
                type = TransactionType.EXPENSE,
                amountPaisa = 500_000L,
                accountId = 1,
                categoryId = 1,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = ms,
                nextDueEpochMs = ms,
                isActive = true
            ),
            RecurringRuleEntity(
                id = 2,
                title = "Old Gym",
                type = TransactionType.EXPENSE,
                amountPaisa = 300_000L,
                accountId = 1,
                categoryId = 1,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = ms,
                nextDueEpochMs = ms,
                isActive = false
            )
        )
        val rows = listOf(
            ParsedCsvRow(0, ms, "STORMFIBER INTERNET 202604", TransactionType.EXPENSE, 600_000L, "f1", isDuplicate = false),
            ParsedCsvRow(1, ms, "STORMFIBER INTERNET DUP", TransactionType.EXPENSE, 900_000L, "f2", isDuplicate = true),
            ParsedCsvRow(2, ms, "OLD GYM MEMBERSHIP", TransactionType.EXPENSE, 500_000L, "f3", isDuplicate = false)
        )

        val alerts = CsvRecurringDetector.detectDrift(rows, rules, thresholdPercent = 15.0)
        assertEquals(1, alerts.size)
        assertEquals(1L, alerts.first().ruleId)
        assertEquals(20.0, alerts.first().driftPercent, 0.01)
        assertFalse(alerts.any { it.ruleId == 2L })
    }

    @Test
    fun batchCategoryReassignmentUndoRestoresExactPriorCategories() = runBlocking {
        val dao = database.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Main", type = AccountType.CASH_WALLET, openingBalancePaisa = 100_000L, colorHex = "#10B981")
        )
        val food = dao.insertCategory(CategoryEntity(name = "Food", type = CategoryType.EXPENSE, iconKey = "food", colorHex = "#EF4444"))
        val travel = dao.insertCategory(CategoryEntity(name = "Travel", type = CategoryType.EXPENSE, iconKey = "car", colorHex = "#3B82F6"))

        val tx1 = dao.insertTransaction(TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 1_000L, fromAccountId = accId, categoryId = food, note = "Tea"))
        val tx2 = dao.insertTransaction(TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 2_000L, fromAccountId = accId, categoryId = null, note = "Misc"))
        val txAlreadyTravel = dao.insertTransaction(TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 3_000L, fromAccountId = accId, categoryId = travel, note = "Bus"))

        val undoMap = repository.batchUpdateTransactionCategoryWithUndo(setOf(tx1, tx2, txAlreadyTravel), travel)
        assertEquals(2, undoMap.size)
        assertEquals(food, undoMap[tx1])
        assertNull(undoMap[tx2])
        assertEquals(travel, dao.getTransactionById(tx1)?.categoryId)
        assertEquals(travel, dao.getTransactionById(tx2)?.categoryId)

        val restored = repository.restoreTransactionCategories(undoMap)
        assertEquals(2, restored)
        assertEquals(food, dao.getTransactionById(tx1)?.categoryId)
        assertNull(dao.getTransactionById(tx2)?.categoryId)
        assertEquals(travel, dao.getTransactionById(txAlreadyTravel)?.categoryId)
    }

    @Test
    fun ramadanArchivePngRendererComputesSignedDeltasAndRendersBitmap() {
        val rows = listOf(
            RamadanYearComparisonRow(1447, fastedDays = 29, taraweehNights = 26, charityDays = 20, completedJuz = 30, charityGoalPaisa = 2_000_000L, totalFitranaPaisa = 180_000L),
            RamadanYearComparisonRow(1446, fastedDays = 27, taraweehNights = 28, charityDays = 20, completedJuz = 22, charityGoalPaisa = 1_500_000L, totalFitranaPaisa = 160_000L)
        )
        val delta = RamadanArchivePngRenderer.computeLatestDelta(rows)!!
        assertEquals(2, delta.fastedDelta)
        assertEquals(-2, delta.taraweehDelta)
        assertEquals(0, delta.charityDelta)
        assertEquals(8, delta.juzDelta)
        assertEquals("+2", RamadanArchivePngRenderer.formatSignedDelta(delta.fastedDelta))
        assertEquals("-2", RamadanArchivePngRenderer.formatSignedDelta(delta.taraweehDelta))
        assertEquals("0", RamadanArchivePngRenderer.formatSignedDelta(delta.charityDelta))

        val bmp = RamadanArchivePngRenderer.render(context, rows, currentHijriYear = 1447, includeAmounts = false)
        assertEquals(1080, bmp.width)
        assertEquals(1350, bmp.height)
        bmp.recycle()
    }
}
