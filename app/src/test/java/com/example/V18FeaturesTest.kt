package com.example

import com.example.core.csv.CsvRecurringDetector
import com.example.core.csv.ParsedCsvRow
import com.example.core.export.MonthlySnapshotArchive
import com.example.core.export.MonthlySnapshotData
import com.example.core.export.SnapshotCategoryTotal
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import com.example.ui.screens.ledger.DateWindowFilter
import com.example.ui.screens.ledger.LedgerFilterStateHolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V18FeaturesTest {

    @Test
    fun detectDrift_usesCategoryThresholdOverrideWhenPresent() {
        val internetRule = RecurringRuleEntity(
            id = 1L,
            title = "StormFiber Internet",
            type = TransactionType.EXPENSE,
            amountPaisa = 500_000L, // Rs 5,000
            accountId = 1L,
            categoryId = 10L,
            frequency = RecurringFrequency.MONTHLY,
            startDateEpochMs = 1_699_000_000_000L,
            nextDueEpochMs = 1_700_000_000_000L,
            isActive = true
        )
        val electricityRule = RecurringRuleEntity(
            id = 2L,
            title = "KE Electricity",
            type = TransactionType.EXPENSE,
            amountPaisa = 1_000_000L, // Rs 10,000
            accountId = 1L,
            categoryId = 20L,
            frequency = RecurringFrequency.MONTHLY,
            startDateEpochMs = 1_699_000_000_000L,
            nextDueEpochMs = 1_700_000_000_000L,
            isActive = true
        )

        val rows = listOf(
            ParsedCsvRow(
                rowIndex = 0,
                dateEpochMs = 1_700_000_100_000L,
                description = "StormFiber Internet Bill",
                amountPaisa = 540_000L, // +8% drift (below global 15%, above category 5%)
                type = TransactionType.EXPENSE,
                fingerprint = "fp1",
                isDuplicate = false
            ),
            ParsedCsvRow(
                rowIndex = 1,
                dateEpochMs = 1_700_000_200_000L,
                description = "KE Electricity Utility",
                amountPaisa = 1_200_000L, // +20% drift (above global 15%, below category 25%)
                type = TransactionType.EXPENSE,
                fingerprint = "fp2",
                isDuplicate = false
            )
        )

        // With global 15% only, electricity triggers and internet does not.
        val defaultAlerts = CsvRecurringDetector.detectDrift(
            rows = rows,
            activeRules = listOf(internetRule, electricityRule),
            thresholdPercent = 15.0
        )
        assertEquals(listOf(2L), defaultAlerts.map { it.ruleId })

        // With per-category overrides (Internet 5%, Electricity 25%), internet triggers and electricity does not.
        val overrideAlerts = CsvRecurringDetector.detectDrift(
            rows = rows,
            activeRules = listOf(internetRule, electricityRule),
            thresholdPercent = 15.0,
            categoryThresholds = mapOf(10L to 5, 20L to 25)
        )
        assertEquals(listOf(1L), overrideAlerts.map { it.ruleId })
        assertEquals(5.0, overrideAlerts.first().appliedThresholdPercent, 0.001)
    }

    @Test
    fun monthlySnapshotArchive_saveListDeleteRoundTrip() {
        val tempDir = Files.createTempDirectory("hisaab_snapshot_test").toFile()
        try {
            val saved = MonthlySnapshotArchive.saveSnapshot(
                filesDir = tempDir,
                data = MonthlySnapshotData(
                    period = "2026-12",
                    createdAtEpochMs = 1_766_800_000_000L,
                    transactionCount = 42,
                    incomePaisa = 15_000_000L,
                    expensePaisa = 9_000_000L,
                    netPaisa = 6_000_000L,
                    topCategories = listOf(
                        SnapshotCategoryTotal("Groceries", 3_500_000L),
                        SnapshotCategoryTotal("Bills", 2_000_000L)
                    )
                )
            )
            assertTrue(saved.file.exists())
            assertEquals("snapshot_2026-12.json", saved.fileName)

            val listed = MonthlySnapshotArchive.listSnapshots(tempDir)
            assertEquals(1, listed.size)
            assertEquals("2026-12", listed.first().period)
            assertEquals(42, listed.first().transactionCount)
            assertEquals(6_000_000L, listed.first().netPaisa)

            // Reject unsafe path traversal deletes
            assertFalse(MonthlySnapshotArchive.deleteSnapshot(tempDir, "../evil.json"))
            assertTrue(MonthlySnapshotArchive.deleteSnapshot(tempDir, saved.fileName))
            assertTrue(MonthlySnapshotArchive.listSnapshots(tempDir).isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun ledgerFilterStateHolder_appliesInitialUncategorizedAndPersistedDefaults() {
        val holder = LedgerFilterStateHolder(
            initialSearch = "",
            initialCategoryFilter = null,
            initialTag = null,
            initialOnlyUncategorized = true,
            initialDateWindow = DateWindowFilter.DAYS_30,
            initialAccountId = 7L
        )
        assertTrue(holder.onlyUncategorized)
        assertEquals(DateWindowFilter.DAYS_30, holder.selectedDateWindow)
        assertEquals(7L, holder.selectedAccountId)
        assertTrue(holder.hasActiveFilters)
        assertEquals(3, holder.advancedFilterCount)

        holder.resetAllFilters()
        assertFalse(holder.onlyUncategorized)
        assertEquals(DateWindowFilter.ALL, holder.selectedDateWindow)
        assertEquals(null, holder.selectedAccountId)
    }
}
