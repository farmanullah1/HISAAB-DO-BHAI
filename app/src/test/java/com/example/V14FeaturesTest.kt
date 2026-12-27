package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.csv.CsvRecurringDetector
import com.example.core.csv.ParsedCsvRow
import com.example.core.export.WarrantyInventoryCsvExporter
import com.example.core.finance.CashflowForecastEngine
import com.example.core.finance.ForecastEventKind
import com.example.core.finance.ForecastScenarioOptions
import com.example.core.zakat.ZakatHistoryComparator
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.CharityStatus
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PayoutStatus
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.ZakatCalculationEntity
import com.example.data.repository.HisaabRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V14FeaturesTest {

    private lateinit var context: Context
    private lateinit var database: HisaabDatabase
    private lateinit var repository: HisaabRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HisaabRepository(context, database.dao(), database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun warrantyInventoryCsvExporter_writesBomHeaderFormulaSafeFieldsAndAmounts() {
        val zone = ZoneId.of("UTC")
        val txDate = LocalDate.of(2026, 3, 15)
        val expiryDate = LocalDate.of(2027, 3, 15)
        val tx = TransactionEntity(
            id = 42L,
            type = TransactionType.EXPENSE,
            amountPaisa = 123456L,
            dateEpochMs = txDate.atStartOfDay(zone).toInstant().toEpochMilli(),
            note = "Laptop purchase"
        )
        val receipt = ReceiptAttachmentEntity(
            id = 7L,
            transactionId = 42L,
            localRelativePath = "receipts/laptop.jpg",
            warrantyItemName = "=SUM(A1:A2) Laptop",
            vendorName = "Tech, Inc.",
            warrantyClaimStatus = "CLAIMED",
            warrantyExpiryEpochDay = expiryDate.toEpochDay(),
            warrantyAlertLeadDays = 30,
            serviceLogNote = "Battery check\nReplaced cell"
        )

        val csv = WarrantyInventoryCsvExporter.buildCsv(
            receipts = listOf(receipt),
            transactionsById = mapOf(42L to tx),
            zoneId = zone
        )

        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").trim().split("\r\n")
        assertEquals(2, lines.size)
        assertEquals(
            "item_name,vendor,claim_status,expiry_date,alert_lead_days,amount_pkr,transaction_date,service_log_note",
            lines[0]
        )
        assertTrue(lines[1].contains("'=SUM(A1:A2) Laptop"))
        assertTrue(lines[1].contains("\"Tech, Inc.\""))
        assertTrue(lines[1].contains("CLAIMED"))
        assertTrue(lines[1].contains("2027-03-15"))
        assertTrue(lines[1].contains("30"))
        assertTrue(lines[1].contains("1234.56"))
        assertTrue(lines[1].contains("2026-03-15"))
        assertTrue(lines[1].contains("Battery check Replaced cell"))
    }

    @Test
    fun zakatHistoryComparator_ordersYearsAndAggregatesLinkedAndUnlinkedPayments() {
        val zone = ZoneId.of("UTC")
        val y2024 = LocalDate.of(2024, 4, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val y2025Early = LocalDate.of(2025, 3, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val y2025Late = LocalDate.of(2025, 4, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val y2026 = LocalDate.of(2026, 3, 20).atStartOfDay(zone).toInstant().toEpochMilli()

        val calcs = listOf(
            ZakatCalculationEntity(
                id = 3L, createdAtEpochMs = y2026, label = "2026", standard = "SILVER",
                weightMgUsed = 612360L, ratePerGramPaisa = 32000L, rateEnteredDateEpochDay = 0L,
                nisabThresholdPaisa = 200_000_00L, eligibleWealthPaisa = 150_000_00L,
                zakatPayablePaisa = 0L, nisabReached = false, hawlConfirmedByUser = false,
                assumptionsJson = "{}"
            ),
            ZakatCalculationEntity(
                id = 1L, createdAtEpochMs = y2024, label = "2024", standard = "SILVER",
                weightMgUsed = 612360L, ratePerGramPaisa = 25000L, rateEnteredDateEpochDay = 0L,
                nisabThresholdPaisa = 150_000_00L, eligibleWealthPaisa = 400_000_00L,
                zakatPayablePaisa = 10_000_00L, nisabReached = true, hawlConfirmedByUser = true,
                assumptionsJson = "{}"
            ),
            ZakatCalculationEntity(
                id = 20L, createdAtEpochMs = y2025Early, label = "2025 draft", standard = "SILVER",
                weightMgUsed = 612360L, ratePerGramPaisa = 30000L, rateEnteredDateEpochDay = 0L,
                nisabThresholdPaisa = 180_000_00L, eligibleWealthPaisa = 300_000_00L,
                zakatPayablePaisa = 7_500_00L, nisabReached = true, hawlConfirmedByUser = true,
                assumptionsJson = "{}"
            ),
            ZakatCalculationEntity(
                id = 21L, createdAtEpochMs = y2025Late, label = "2025 final", standard = "GOLD",
                weightMgUsed = 87480L, ratePerGramPaisa = 2600000L, rateEnteredDateEpochDay = 0L,
                nisabThresholdPaisa = 220_000_00L, eligibleWealthPaisa = 500_000_00L,
                zakatPayablePaisa = 12_500_00L, nisabReached = true, hawlConfirmedByUser = true,
                assumptionsJson = "{}"
            )
        )
        val charities = listOf(
            CharityRecordEntity(
                category = CharityCategory.ZAKAT, recipientName = "Edhi", amountPaisa = 6_000_00L,
                status = CharityStatus.PAID, zakatCalculationId = 21L,
                paidDateEpochDay = LocalDate.of(2025, 4, 2).toEpochDay()
            ),
            CharityRecordEntity(
                category = CharityCategory.ZAKAT, recipientName = "Saylani", amountPaisa = 4_000_00L,
                status = CharityStatus.PAID, zakatCalculationId = null,
                paidDateEpochDay = LocalDate.of(2025, 4, 10).toEpochDay()
            ),
            CharityRecordEntity(
                category = CharityCategory.SADQAH, recipientName = "Other", amountPaisa = 5_000_00L,
                status = CharityStatus.PAID, zakatCalculationId = 21L,
                paidDateEpochDay = LocalDate.of(2025, 4, 11).toEpochDay()
            )
        )

        val result = ZakatHistoryComparator.compareByYear(calcs, charities, zone)
        assertEquals(listOf(2024, 2025, 2026), result.map { it.year })
        assertEquals(21L, result[1].calculationId)
        assertEquals("GOLD", result[1].standard)
        assertEquals(12_500_00L, result[1].zakatPayablePaisa)
        assertEquals(10_000_00L, result[1].zakatPaidPaisa)
        assertFalse(result[2].nisabReached)
        assertEquals(0L, result[2].zakatPayablePaisa)
    }

    @Test
    fun cashflowForecastEngine_appliesKametiDelayAndBonusInflowScenarios() {
        val today = LocalDate.of(2026, 6, 1)
        val payout = KametiPayoutEntity(
            id = 1L,
            kametiId = 1L,
            expectedDateEpochDay = today.plusDays(20).toEpochDay(),
            expectedPaisa = 100_000_00L,
            status = PayoutStatus.EXPECTED
        )

        val baseline = CashflowForecastEngine.forecast(
            startingBalancePaisa = 50_000_00L,
            reservedPaisa = 0L,
            horizonDays = 30,
            recurringRules = emptyList(),
            kametiPayouts = listOf(payout),
            today = today
        )
        assertEquals(150_000_00L, baseline.endingBalancePaisa)

        // Delaying Kameti payout by +14d pushes it outside the 30-day window (day 34)
        val delayed = CashflowForecastEngine.forecast(
            startingBalancePaisa = 50_000_00L,
            reservedPaisa = 0L,
            horizonDays = 30,
            recurringRules = emptyList(),
            kametiPayouts = listOf(payout),
            today = today,
            scenario = ForecastScenarioOptions(delayKametiDays = 14)
        )
        assertEquals(50_000_00L, delayed.endingBalancePaisa)

        // Delay + bonus +25k adds SCENARIO_BONUS on day +15
        val delayedPlusBonus = CashflowForecastEngine.forecast(
            startingBalancePaisa = 50_000_00L,
            reservedPaisa = 0L,
            horizonDays = 30,
            recurringRules = emptyList(),
            kametiPayouts = listOf(payout),
            today = today,
            scenario = ForecastScenarioOptions(delayKametiDays = 14, bonusIncomePaisa = 25_000_00L, bonusDayOffset = 15)
        )
        assertEquals(75_000_00L, delayedPlusBonus.endingBalancePaisa)
        assertTrue(delayedPlusBonus.events.any { it.kind == ForecastEventKind.SCENARIO_BONUS })
    }

    @Test
    fun csvRecurringDetector_respectsCustomDriftThresholdPresets() {
        val rule = RecurringRuleEntity(
            id = 9L,
            title = "StormFiber Internet",
            type = TransactionType.EXPENSE,
            amountPaisa = 500_000L, // Rs 5,000
            accountId = 1L,
            categoryId = 1L,
            frequency = RecurringFrequency.MONTHLY,
            startDateEpochMs = 1_700_000_000_000L,
            nextDueEpochMs = 1_700_000_000_000L,
            isActive = true
        )
        val row = ParsedCsvRow(
            rowIndex = 0,
            dateEpochMs = 1_700_000_000_000L,
            description = "STORMFIBER INTERNET 99214",
            amountPaisa = 540_000L, // +8% drift
            type = TransactionType.EXPENSE,
            fingerprint = "fp_storm_8",
            isDuplicate = false
        )

        assertEquals(1, CsvRecurringDetector.detectDrift(listOf(row), listOf(rule), thresholdPercent = 5.0).size)
        assertTrue(CsvRecurringDetector.detectDrift(listOf(row), listOf(rule), thresholdPercent = 10.0).isEmpty())
        assertTrue(CsvRecurringDetector.detectDrift(listOf(row), listOf(rule), thresholdPercent = 25.0).isEmpty())
    }

    @Test
    fun moveTransactionsToLedgerWithUndo_restoresSelectedAndPairedTransferLegs() = runBlocking {
        val dao = database.dao()
        val book1 = dao.insertLedgerBook(LedgerBookEntity(name = "Personal"))
        val book2 = dao.insertLedgerBook(LedgerBookEntity(name = "Business"))
        val accId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 500_000L, colorHex = "#10B981", ledgerId = book1)
        )
        val legOutId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.TRANSFER, amountPaisa = 10_000L, fromAccountId = accId,
                note = "Transfer out", transferId = "tr_pair_1", ledgerId = book1
            )
        )
        val legInId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.TRANSFER, amountPaisa = 10_000L, toAccountId = accId,
                note = "Transfer in", transferId = "tr_pair_1", ledgerId = book1
            )
        )

        val undoMap = repository.moveTransactionsToLedgerWithUndo(setOf(legOutId), book2)
        assertEquals(mapOf(legOutId to book1, legInId to book1), undoMap)

        val movedRows = dao.getTransactionsByIdsOnce(listOf(legOutId, legInId))
        assertTrue(movedRows.all { it.ledgerId == book2 })

        val restored = repository.restoreTransactionLedgers(undoMap)
        assertEquals(2, restored)

        val restoredRows = dao.getTransactionsByIdsOnce(listOf(legOutId, legInId))
        assertTrue(restoredRows.all { it.ledgerId == book1 })
    }

    @Test
    fun csvDriftThresholdPreference_persistsAllowedValuesAndFallsBackToDefault() = runBlocking {
        assertEquals(15, repository.csvDriftThresholdPercent.first())
        repository.setCsvDriftThresholdPercent(5)
        assertEquals(5, repository.csvDriftThresholdPercent.first())
        repository.setCsvDriftThresholdPercent(42) // invalid -> fallback 15
        assertEquals(15, repository.csvDriftThresholdPercent.first())
        repository.setCsvDriftThresholdPercent(25)
        assertEquals(25, repository.csvDriftThresholdPercent.first())
    }
}
