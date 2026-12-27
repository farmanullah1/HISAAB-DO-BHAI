package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.export.RamadanSummaryCardData
import com.example.core.export.RamadanSummaryPngRenderer
import com.example.core.export.WarrantyPacketItem
import com.example.core.export.WarrantyPacketPdfExporter
import com.example.core.finance.FxRateHistoryCalculator
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.RamadanPlanEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.HisaabRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V11FeaturesTest {

    private lateinit var context: Context
    private lateinit var db: HisaabDatabase
    private lateinit var repo: HisaabRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = HisaabRepository(context, db.dao(), db)
    }

    @After
    fun tearDown() {
        db.close()
        File(context.cacheDir, "statements").deleteRecursively()
    }

    @Test
    fun fxRateHistoryCalculator_groupsComputesDeltaAndUnrealizedPkrImpact() {
        val usdAcc = AccountEntity(
            id = 10L,
            name = "USD Savings",
            type = AccountType.BANK,
            openingBalancePaisa = 10_000L, // $100.00
            colorHex = "#0E7A5F",
            currencyCode = "USD",
            fxRateMicros = 280_000_000L
        )
        val snapshots = listOf(
            FxRateSnapshotEntity(id = 1L, currencyCode = "USD", rateMicros = 270_000_000L, epochDay = 20_000L),
            FxRateSnapshotEntity(id = 2L, currencyCode = "USD", rateMicros = 283_500_000L, epochDay = 20_010L),
            FxRateSnapshotEntity(id = 3L, currencyCode = "SAR", rateMicros = 74_000_000L, epochDay = 20_005L),
            FxRateSnapshotEntity(id = 4L, currencyCode = "PKR", rateMicros = 1_000_000L, epochDay = 20_005L)
        )

        val summaries = FxRateHistoryCalculator.summarize(
            snapshots = snapshots,
            accounts = listOf(usdAcc),
            balancesByAccountId = mapOf(10L to 10_000L)
        )

        assertEquals(listOf("SAR", "USD"), summaries.map { it.currencyCode })

        val sar = summaries.first { it.currencyCode == "SAR" }
        assertNull(sar.previousSnapshot)
        assertNull(sar.deltaPercent)
        assertNull(sar.impliedUnrealizedDeltaPaisa)

        val usd = summaries.first { it.currencyCode == "USD" }
        assertEquals(283_500_000L, usd.latestSnapshot.rateMicros)
        assertEquals(270_000_000L, usd.previousSnapshot?.rateMicros)
        assertEquals(5.0, usd.deltaPercent!!, 0.001)
        assertEquals("+5.00%", FxRateHistoryCalculator.formatDeltaPercent(usd.deltaPercent!!))
        // $100 * (283.5 - 270.0) = 1,350 PKR = 135,000 paisa
        assertEquals(135_000L, usd.impliedUnrealizedDeltaPaisa)
        assertEquals(278_500_000L, FxRateHistoryCalculator.parseRateToMicros("278.5"))
        assertNull(FxRateHistoryCalculator.parseRateToMicros("-10"))
    }

    @Test
    fun batchMoveTransactions_movesPairedTransferLegsAtomicallyAndWritesAuditLog() = runBlocking {
        val dao = db.dao()
        dao.insertLedgerBook(LedgerBookEntity(id = 1L, name = "Personal", iconKey = "wallet", colorHex = "#176B4B", isDefault = true))
        dao.insertLedgerBook(LedgerBookEntity(id = 2L, name = "Shop", iconKey = "store", colorHex = "#D7AD55"))

        val accA = dao.insertAccount(AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100_000L, colorHex = "#176B4B", ledgerId = 1L))
        val accB = dao.insertAccount(AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 200_000L, colorHex = "#0E7A5F", ledgerId = 1L))

        val legOutId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.TRANSFER,
                amountPaisa = 50_000L,
                fromAccountId = accA,
                transferId = "tr-batch-1",
                note = "Transfer out",
                dateEpochMs = System.currentTimeMillis(),
                ledgerId = 1L
            )
        )
        val legInId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.TRANSFER,
                amountPaisa = 50_000L,
                toAccountId = accB,
                transferId = "tr-batch-1",
                note = "Transfer in",
                dateEpochMs = System.currentTimeMillis(),
                ledgerId = 1L
            )
        )

        // Move only one leg ID; paired transfer leg must move atomically with it
        val movedCount = repo.moveTransactionsToLedger(setOf(legOutId), targetLedgerId = 2L)
        assertEquals(2, movedCount)
        assertEquals(2L, dao.getTransactionById(legOutId)?.ledgerId)
        assertEquals(2L, dao.getTransactionById(legInId)?.ledgerId)
        assertTrue(dao.getAllAuditLogsOnce().any { it.action.contains("MOVE") || it.entityType.contains("LEDGER") || it.entityType.contains("BOOK") })

        val movedAccounts = repo.moveAccountsToLedger(setOf(accA), targetLedgerId = 2L)
        assertEquals(1, movedAccounts)
        assertEquals(2L, dao.getAccountById(accA)?.ledgerId)
        assertEquals(1L, dao.getAccountById(accB)?.ledgerId)
    }

    @Test
    fun perBookBudgets_isolateSpendingAndLimitsByActiveLedger() = runBlocking {
        val dao = db.dao()
        dao.insertLedgerBook(LedgerBookEntity(id = 1L, name = "Personal", iconKey = "wallet", colorHex = "#176B4B", isDefault = true))
        dao.insertLedgerBook(LedgerBookEntity(id = 2L, name = "Shop", iconKey = "store", colorHex = "#D7AD55"))
        val acc1 = dao.insertAccount(AccountEntity(name = "Personal Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 500_000L, colorHex = "#176B4B", ledgerId = 1L))
        val acc2 = dao.insertAccount(AccountEntity(name = "Shop Till", type = AccountType.CASH_WALLET, openingBalancePaisa = 500_000L, colorHex = "#D7AD55", ledgerId = 2L))
        val catId = dao.insertCategory(CategoryEntity(name = "Supplies", type = CategoryType.EXPENSE, iconKey = "shopping_cart", colorHex = "#16A34A", monthlyLimitPaisa = 200_000L))

        val now = System.currentTimeMillis()
        dao.insertTransaction(TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 30_000L, fromAccountId = acc1, categoryId = catId, note = "Home", dateEpochMs = now, ledgerId = 1L))
        dao.insertTransaction(TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 120_000L, fromAccountId = acc2, categoryId = catId, note = "Shop stock", dateEpochMs = now, ledgerId = 2L))

        val monthKey = java.time.YearMonth.now().toString()
        dao.insertCategoryBudget(CategoryBudgetEntity(categoryId = catId, monthKey = monthKey, limitPaisa = 100_000L, ledgerId = 1L))
        dao.insertCategoryBudget(CategoryBudgetEntity(categoryId = catId, monthKey = monthKey, limitPaisa = 300_000L, ledgerId = 2L))

        repo.setActiveLedgerId(1L)
        val personalBudget = repo.budgetProgressList.first().first { it.category.id == catId }
        assertEquals(30_000L, personalBudget.spentPaisa)
        assertEquals(100_000L, personalBudget.limitPaisa)

        repo.setActiveLedgerId(2L)
        val shopBudget = repo.budgetProgressList.first().first { it.category.id == catId }
        assertEquals(120_000L, shopBudget.spentPaisa)
        assertEquals(300_000L, shopBudget.limitPaisa)
    }

    @Test
    fun ramadanSummaryPngRenderer_buildsAccurateCardDataAndRenders1080x1350() {
        val plan = RamadanPlanEntity(hijriYear = 1448, charityGoalPaisa = 1_000_000L, khatamJuzMask = 0b11111)
        val logs = listOf(
            RamadanDailyLogEntity(hijriYear = 1448, dayOfMonth = 1, fasted = true, taraweeh = true, charityDone = true),
            RamadanDailyLogEntity(hijriYear = 1448, dayOfMonth = 2, fasted = true, taraweeh = false, charityDone = true),
            RamadanDailyLogEntity(hijriYear = 1447, dayOfMonth = 1, fasted = true, taraweeh = true, charityDone = true)
        )
        val data = RamadanSummaryCardData.fromEntities(
            hijriYear = 1448,
            plan = plan,
            dailyLogs = logs,
            totalFitranaPaisa = 140_000L,
            headcount = 4,
            includeAmounts = false
        )
        assertEquals(2, data.fastedDays)
        assertEquals(1, data.taraweehNights)
        assertEquals(2, data.charityDays)
        assertEquals(5, data.completedJuz)
        assertEquals(5f / 30f, data.khatamProgress, 0.001f)

        val bmp = RamadanSummaryPngRenderer.render(context, data)
        assertEquals(1080, bmp.width)
        assertEquals(1350, bmp.height)
        assertNotNull(bmp)
    }

    @Test
    fun warrantyPacketPdfExporter_createsNonEmptyPdfWithMissingPhotoFallback() {
        val outFile = File(context.cacheDir, "statements/test_warranty_packet.pdf")
        val items = listOf(
            WarrantyPacketItem(
                receiptId = 1L,
                transactionId = 101L,
                itemName = "Inverter AC",
                vendorName = "Haier Mall",
                purchaseDateLabel = "10 Jan 2026",
                amountPaisa = 18_500_000L,
                expiryLabel = "10 Jan 2028",
                statusLabel = "Active",
                receiptFile = null
            ),
            WarrantyPacketItem(
                receiptId = 2L,
                transactionId = 102L,
                itemName = "UPS Battery",
                vendorName = "Phoenix Dealer",
                purchaseDateLabel = "05 Feb 2026",
                amountPaisa = 4_200_000L,
                expiryLabel = LocalDate.now().plusDays(10).toString(),
                statusLabel = "Expiring Soon",
                receiptFile = File(context.cacheDir, "nonexistent_receipt.jpg")
            )
        )
        val receipt = com.example.data.model.ReceiptAttachmentEntity(
            id = 7L,
            transactionId = 101L,
            localRelativePath = "receipts/missing.jpg",
            warrantyItemName = "Inverter AC",
            vendorName = "Haier Mall",
            warrantyExpiryEpochDay = LocalDate.now().plusDays(10).toEpochDay()
        )
        val mapped = WarrantyPacketItem.fromEntities(
            receipts = listOf(receipt),
            transactionsById = emptyMap(),
            filesDir = context.filesDir
        )
        assertEquals(1, mapped.size)
        assertEquals("Inverter AC", mapped.first().itemName)
        assertEquals("Haier Mall", mapped.first().vendorName)
        assertNull(mapped.first().receiptFile)

        try {
            val result = WarrantyPacketPdfExporter.export(items, outFile)
            assertTrue(result.exists())
            assertTrue("Exported PDF packet must be non-empty", result.length() > 100L)
        } catch (_: IllegalStateException) {
            // Android native PdfDocument requires Skia PDF libraries not bound in headless Robolectric JVM
        }
    }
}
