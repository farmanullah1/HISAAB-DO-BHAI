package com.example

import com.example.core.export.PartyStatementData
import com.example.core.finance.BudgetRebalanceValidator
import com.example.core.finance.KarzAgingBucket
import com.example.core.finance.KarzAgingCalculator
import com.example.core.finance.PhysicalAssetCalculator
import com.example.core.finance.SafeToSpendCalculator
import com.example.core.finance.SafeToSpendStatus
import com.example.core.finance.SubscriptionAnalyticsEngine
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.PhysicalAssetEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.SubscriptionPriceLogEntity
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V20FeaturesTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    @Test
    fun safeToSpendCalculator_floorsDailyAllowanceAndRespectsBillsAndBuffer() {
        val today = LocalDate.of(2026, 6, 21) // 10 days left through June 30
        val dueInCycleMs = LocalDate.of(2026, 6, 25).atStartOfDay(utc).toInstant().toEpochMilli()
        val dueOutsideMs = LocalDate.of(2026, 7, 15).atStartOfDay(utc).toInstant().toEpochMilli()

        val rules = listOf(
            RecurringRuleEntity(
                id = 1L,
                title = "Rent",
                type = TransactionType.EXPENSE,
                amountPaisa = 200_000L, // Rs 2,000
                accountId = 1L,
                categoryId = 1L,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = dueInCycleMs,
                nextDueEpochMs = dueInCycleMs,
                isActive = true
            ),
            RecurringRuleEntity(
                id = 2L,
                title = "Next Month Bill",
                type = TransactionType.EXPENSE,
                amountPaisa = 500_000L,
                accountId = 1L,
                categoryId = 1L,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = dueOutsideMs,
                nextDueEpochMs = dueOutsideMs,
                isActive = true
            )
        )

        val result = SafeToSpendCalculator.calculate(
            currentBalancePaisa = 1_500_000L, // Rs 15,000
            reservedPaisa = 300_000L,         // Rs 3,000 -> 1,200,000 left
            activeRecurringRules = rules,     // -200,000 bill -> 1,000,000 left
            cycleStartDay = 1,
            includeUpcomingBills = true,
            bufferPercent = 10,               // -100,000 buffer -> 900,000 pool
            today = today,
            zoneId = utc
        )

        assertEquals(1_200_000L, result.availableBalancePaisa)
        assertEquals(200_000L, result.upcomingBillsPaisa)
        assertEquals(100_000L, result.bufferPaisa)
        assertEquals(900_000L, result.spendablePoolPaisa)
        assertEquals(10, result.daysRemainingInCycle)
        assertEquals(90_000L, result.dailyAllowancePaisa) // Rs 900/day
        assertEquals(SafeToSpendStatus.HEALTHY, result.status)

        val tight = SafeToSpendCalculator.calculate(
            currentBalancePaisa = 400_000L,
            reservedPaisa = 0L,
            activeRecurringRules = emptyList(),
            cycleStartDay = 1,
            includeUpcomingBills = false,
            bufferPercent = 0,
            today = today,
            zoneId = utc
        )
        assertEquals(SafeToSpendStatus.TIGHT, tight.status)

        val overPace = SafeToSpendCalculator.calculate(
            currentBalancePaisa = 100_000L,
            reservedPaisa = 200_000L,
            activeRecurringRules = emptyList(),
            cycleStartDay = 1,
            includeUpcomingBills = false,
            bufferPercent = 10,
            today = today,
            zoneId = utc
        )
        assertEquals(0L, overPace.dailyAllowancePaisa)
        assertEquals(SafeToSpendStatus.OVER_PACE, overPace.status)
    }

    @Test
    fun budgetRebalanceValidator_enforcesDistinctCategoriesAndLeftoverCap() {
        val valid = BudgetRebalanceValidator.validate(
            sourceCategoryId = 1L,
            targetCategoryId = 2L,
            sourceCurrentLimitPaisa = 1_000_000L,
            sourceSpentPaisa = 400_000L,
            targetCurrentLimitPaisa = 500_000L,
            shiftAmountPaisa = 250_000L
        )
        assertTrue(valid.isValid)
        assertEquals(750_000L, valid.sourceNewLimitPaisa)
        assertEquals(750_000L, valid.targetNewLimitPaisa)

        val sameCategory = BudgetRebalanceValidator.validate(1L, 1L, 1_000_000L, 0L, 1_000_000L, 100_000L)
        assertFalse(sameCategory.isValid)

        val tooHigh = BudgetRebalanceValidator.validate(1L, 2L, 1_000_000L, 800_000L, 500_000L, 250_000L)
        assertFalse(tooHigh.isValid)

        assertEquals(300_000L, BudgetRebalanceValidator.fractionOfLeftover(1_000_000L, 400_000L, 50))
    }

    @Test
    fun physicalAssetCalculator_handlesTolaConversionKaratPurityAndZakatTotals() {
        val oneTolaMg = PhysicalAssetCalculator.toMilligrams(1.0, PhysicalAssetEntity.UNIT_TOLA)
        assertEquals(11_664L, oneTolaMg)

        val gold22k = PhysicalAssetEntity(
            id = 1L,
            name = "22K Bangles",
            category = PhysicalAssetEntity.CATEGORY_GOLD,
            quantityMg = PhysicalAssetEntity.MG_PER_TOLA,
            unit = PhysicalAssetEntity.UNIT_TOLA,
            purityKarat = 22,
            ratePerGramPaisa = 2_400_000L, // Rs 24,000/g
            isZakatable = true
        )
        val expectedPureMg = (11_664L * 22L) / 24L
        assertEquals(expectedPureMg, PhysicalAssetCalculator.pureMetalMg(gold22k))

        val property = PhysicalAssetEntity(
            id = 2L,
            name = "Plot",
            category = PhysicalAssetEntity.CATEGORY_PROPERTY,
            estimatedTotalPaisa = 500_000_000L,
            isZakatable = false
        )
        val archivedGold = gold22k.copy(id = 3L, archived = true)

        val summary = PhysicalAssetCalculator.summarize(listOf(gold22k, property, archivedGold))
        assertEquals(2, summary.activeCount)
        assertEquals(expectedPureMg, summary.zakatableGoldPureMg)
        assertEquals(2_400_000L, summary.avgGoldRatePerGramPaisa)
        assertEquals(500_000_000L, summary.propertyVehicleOtherValuePaisa)
        assertEquals(PhysicalAssetCalculator.assetValuePaisa(gold22k) + 500_000_000L, summary.totalValuePaisa)
    }

    @Test
    fun subscriptionAnalyticsEngine_annualizesRulesAndTracksPriceHikeImpact() {
        val today = LocalDate.of(2026, 6, 1)
        val dueIn5DaysMs = today.plusDays(5).atStartOfDay(utc).toInstant().toEpochMilli()
        val dueIn20DaysMs = today.plusDays(20).atStartOfDay(utc).toInstant().toEpochMilli()

        val rules = listOf(
            RecurringRuleEntity(
                id = 1L,
                title = "Fiber Internet",
                type = TransactionType.EXPENSE,
                amountPaisa = 500_000L, // Rs 5,000/mo -> Rs 60,000/yr
                accountId = 1L,
                categoryId = 1L,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = dueIn5DaysMs,
                nextDueEpochMs = dueIn5DaysMs,
                isActive = true
            ),
            RecurringRuleEntity(
                id = 2L,
                title = "Domain Renewal",
                type = TransactionType.EXPENSE,
                amountPaisa = 400_000L, // Rs 4,000/yr
                accountId = 1L,
                categoryId = 1L,
                frequency = RecurringFrequency.YEARLY,
                startDateEpochMs = dueIn20DaysMs,
                nextDueEpochMs = dueIn20DaysMs,
                isActive = true
            ),
            RecurringRuleEntity(
                id = 3L,
                title = "Salary",
                type = TransactionType.INCOME,
                amountPaisa = 10_000_000L,
                accountId = 1L,
                categoryId = 1L,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = dueIn5DaysMs,
                nextDueEpochMs = dueIn5DaysMs,
                isActive = true
            )
        )
        val logs = listOf(
            SubscriptionPriceLogEntity(
                id = 1L,
                recurringRuleId = 1L,
                previousAmountPaisa = 450_000L,
                newAmountPaisa = 500_000L,
                source = SubscriptionPriceLogEntity.SOURCE_CSV_DRIFT
            )
        )

        val summary = SubscriptionAnalyticsEngine.summarize(rules, logs, today = today, zoneId = utc)
        assertEquals(2, summary.activeExpenseRuleCount)
        assertEquals(6_400_000L, summary.annualExpenseTotalPaisa)
        assertEquals(533_333L, summary.monthlyAveragePaisa)
        assertEquals(120_000_000L, summary.annualIncomeTotalPaisa)
        assertEquals("Fiber Internet", summary.nextRenewalTitle)
        assertEquals(5, summary.nextRenewalDaysAway)
        assertEquals(1, summary.totalPriceHikeCount)
        assertEquals(600_000L, summary.netAnnualHikeImpactPaisa)
    }

    @Test
    fun karzAgingCalculator_classifiesActiveBucketsAndIgnoresSettled() {
        val today = LocalDate.of(2026, 6, 30)
        fun debtWithDueDaysAgo(id: Long, daysAgo: Long, amount: Long, status: DebtStatus = DebtStatus.ACTIVE): DebtWithDetails {
            val dueMs = today.minusDays(daysAgo).atStartOfDay(utc).toInstant().toEpochMilli()
            return DebtWithDetails(
                debt = DebtEntity(
                    id = id,
                    personName = "Person $id",
                    direction = DebtDirection.I_GAVE,
                    originalPrincipalPaisa = amount,
                    dueDateEpochMs = dueMs,
                    status = status
                )
            )
        }

        val items = listOf(
            debtWithDueDaysAgo(1L, -5, 100_000L), // Current
            debtWithDueDaysAgo(2L, 15, 200_000L), // 1-30d
            debtWithDueDaysAgo(3L, 45, 300_000L), // 31-60d
            debtWithDueDaysAgo(4L, 90, 400_000L), // 60+d
            debtWithDueDaysAgo(5L, 90, 999_000L, status = DebtStatus.SETTLED)
        )

        val summary = KarzAgingCalculator.summarize(items, today = today, zoneId = utc)
        assertEquals(1, summary.currentCount)
        assertEquals(100_000L, summary.currentPaisa)
        assertEquals(1, summary.days1To30Count)
        assertEquals(200_000L, summary.days1To30Paisa)
        assertEquals(1, summary.days31To60Count)
        assertEquals(300_000L, summary.days31To60Paisa)
        assertEquals(1, summary.days60PlusCount)
        assertEquals(400_000L, summary.days60PlusPaisa)
        assertEquals(4, summary.countFor(KarzAgingBucket.ALL))
        assertEquals(90, KarzAgingCalculator.daysOverdue(items[3], today = today, zoneId = utc))
    }

    @Test
    fun partyStatementData_masksPrivateDetailsAndTracksOverdueTotals() {
        val today = LocalDate.of(2026, 6, 30)
        val pastDueMs = today.minusDays(20).atStartOfDay(utc).toInstant().toEpochMilli()
        val debts = listOf(
            DebtWithDetails(
                debt = DebtEntity(
                    id = 1L,
                    personName = "Ali",
                    direction = DebtDirection.I_GAVE,
                    originalPrincipalPaisa = 500_000L,
                    description = "Medical advance",
                    phoneNumber = "0300-1234567",
                    dueDateEpochMs = pastDueMs,
                    status = DebtStatus.ACTIVE
                )
            ),
            DebtWithDetails(
                debt = DebtEntity(
                    id = 2L,
                    personName = "Ali",
                    direction = DebtDirection.I_TOOK,
                    kind = DebtKind.ITEM_SERVICE,
                    itemDescription = "Drill machine",
                    originalPrincipalPaisa = 150_000L,
                    status = DebtStatus.ACTIVE
                )
            ),
            DebtWithDetails(
                debt = DebtEntity(
                    id = 3L,
                    personName = "Ali",
                    direction = DebtDirection.I_GAVE,
                    originalPrincipalPaisa = 100_000L,
                    status = DebtStatus.SETTLED
                )
            )
        )

        val visible = PartyStatementData.build("Ali", debts, hidePrivateDetails = false, today = today, zoneId = utc)
        assertEquals("0300-1234567", visible.phoneNumber)
        assertEquals(500_000L, visible.totalReceivablePaisa)
        assertEquals(150_000L, visible.totalPayablePaisa)
        assertEquals(350_000L, visible.netBalancePaisa)
        assertEquals(2, visible.activeCount)
        assertEquals(1, visible.settledCount)
        assertTrue(visible.lines.any { it.title == "Medical advance" && it.overdueDays == 20 })
        assertTrue(visible.lines.any { it.title == "Drill machine" })

        val masked = PartyStatementData.build("Ali", debts, hidePrivateDetails = true, today = today, zoneId = utc)
        assertEquals("", masked.phoneNumber)
        assertTrue(masked.lines.none { it.title == "Medical advance" || it.title == "Drill machine" })
        assertTrue(masked.lines.any { it.title == "Item/Service Entry" })
        assertTrue(masked.lines.any { it.title == "Cash Entry" })
    }
}
