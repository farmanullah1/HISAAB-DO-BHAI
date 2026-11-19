package com.example.core.finance

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

data class InstallmentScheduleRow(
    val installmentNumber: Int,
    val amountPaisa: Long,
    val remainingAfterPaisa: Long
)

data class InstallmentPlanResult(
    val principalPaisa: Long,
    val downPaymentPaisa: Long,
    val financedPaisa: Long,
    val months: Int,
    val monthlyInstallmentPaisa: Long,
    val totalPayableWithMarkupPaisa: Long,
    val schedulePreview: List<InstallmentScheduleRow>,
    val error: String? = null
)

data class SavingsTargetResult(
    val goalPaisa: Long,
    val alreadySavedPaisa: Long,
    val remainingPaisa: Long,
    val months: Int,
    val monthlyContributionPaisa: Long,
    val weeklyContributionPaisa: Long,
    val dailyContributionPaisa: Long,
    val error: String? = null
)

data class DiscountSplitResult(
    val basePaisa: Long,
    val discountPercent: Float,
    val discountPaisa: Long,
    val taxPercent: Float,
    val taxPaisa: Long,
    val finalTotalPaisa: Long,
    val peopleCount: Int,
    val perPersonPaisa: Long,
    val error: String? = null
)

object FinancialCalculators {

    fun calculateInstallmentPlan(
        totalAmountPaisa: Long,
        downPaymentPaisa: Long,
        months: Int,
        markupPercent: Float = 0f
    ): InstallmentPlanResult {
        if (totalAmountPaisa <= 0L) {
            return InstallmentPlanResult(
                principalPaisa = 0L,
                downPaymentPaisa = 0L,
                financedPaisa = 0L,
                months = months,
                monthlyInstallmentPaisa = 0L,
                totalPayableWithMarkupPaisa = 0L,
                schedulePreview = emptyList(),
                error = "Enter a total amount greater than 0"
            )
        }
        if (downPaymentPaisa < 0L || downPaymentPaisa >= totalAmountPaisa) {
            return InstallmentPlanResult(
                principalPaisa = totalAmountPaisa,
                downPaymentPaisa = downPaymentPaisa,
                financedPaisa = 0L,
                months = months,
                monthlyInstallmentPaisa = 0L,
                totalPayableWithMarkupPaisa = 0L,
                schedulePreview = emptyList(),
                error = "Down payment must be less than total amount"
            )
        }
        if (months !in 1..120) {
            return InstallmentPlanResult(
                principalPaisa = totalAmountPaisa,
                downPaymentPaisa = downPaymentPaisa,
                financedPaisa = totalAmountPaisa - downPaymentPaisa,
                months = months,
                monthlyInstallmentPaisa = 0L,
                totalPayableWithMarkupPaisa = 0L,
                schedulePreview = emptyList(),
                error = "Installment tenure must be between 1 and 120 months"
            )
        }
        if (markupPercent < 0f || markupPercent > 200f) {
            return InstallmentPlanResult(
                principalPaisa = totalAmountPaisa,
                downPaymentPaisa = downPaymentPaisa,
                financedPaisa = totalAmountPaisa - downPaymentPaisa,
                months = months,
                monthlyInstallmentPaisa = 0L,
                totalPayableWithMarkupPaisa = 0L,
                schedulePreview = emptyList(),
                error = "Markup must be between 0% and 200%"
            )
        }

        val financed = totalAmountPaisa - downPaymentPaisa
        val markupPaisa = (financed * (markupPercent.toDouble() / 100.0)).roundToLong()
        val totalFinancedWithMarkup = financed + markupPaisa
        val baseMonthly = totalFinancedWithMarkup / months
        val remainder = (totalFinancedWithMarkup % months).toInt()

        var remaining = totalFinancedWithMarkup
        val preview = (1..months).map { idx ->
            val payment = baseMonthly + if (idx <= remainder) 1L else 0L
            remaining = max(0L, remaining - payment)
            InstallmentScheduleRow(
                installmentNumber = idx,
                amountPaisa = payment,
                remainingAfterPaisa = remaining
            )
        }

        return InstallmentPlanResult(
            principalPaisa = totalAmountPaisa,
            downPaymentPaisa = downPaymentPaisa,
            financedPaisa = financed,
            months = months,
            monthlyInstallmentPaisa = preview.first().amountPaisa,
            totalPayableWithMarkupPaisa = downPaymentPaisa + totalFinancedWithMarkup,
            schedulePreview = preview.take(12),
            error = null
        )
    }

    fun calculateSavingsTarget(
        goalPaisa: Long,
        alreadySavedPaisa: Long,
        months: Int
    ): SavingsTargetResult {
        if (goalPaisa <= 0L) {
            return SavingsTargetResult(0L, alreadySavedPaisa, 0L, months, 0L, 0L, 0L, "Enter a goal amount greater than 0")
        }
        if (alreadySavedPaisa < 0L) {
            return SavingsTargetResult(goalPaisa, alreadySavedPaisa, 0L, months, 0L, 0L, 0L, "Saved amount cannot be negative")
        }
        if (months !in 1..240) {
            return SavingsTargetResult(goalPaisa, alreadySavedPaisa, 0L, months, 0L, 0L, 0L, "Target timeline must be 1 to 240 months")
        }
        val remaining = max(0L, goalPaisa - alreadySavedPaisa)
        if (remaining == 0L) {
            return SavingsTargetResult(goalPaisa, alreadySavedPaisa, 0L, months, 0L, 0L, 0L, null)
        }
        val monthly = ceil(remaining.toDouble() / months.toDouble()).toLong()
        val totalDays = months * 30
        val daily = ceil(remaining.toDouble() / totalDays.toDouble()).toLong()
        val weekly = ceil(remaining.toDouble() / max(1.0, months * 4.33)).toLong()
        return SavingsTargetResult(
            goalPaisa = goalPaisa,
            alreadySavedPaisa = alreadySavedPaisa,
            remainingPaisa = remaining,
            months = months,
            monthlyContributionPaisa = monthly,
            weeklyContributionPaisa = weekly,
            dailyContributionPaisa = daily,
            error = null
        )
    }

    fun calculateDiscountSplit(
        basePaisa: Long,
        discountPercent: Float,
        taxPercent: Float,
        peopleCount: Int
    ): DiscountSplitResult {
        if (basePaisa <= 0L) {
            return DiscountSplitResult(0L, discountPercent, 0L, taxPercent, 0L, 0L, peopleCount, 0L, "Enter a bill amount greater than 0")
        }
        if (discountPercent !in 0f..100f) {
            return DiscountSplitResult(basePaisa, discountPercent, 0L, taxPercent, 0L, 0L, peopleCount, 0L, "Discount must be between 0% and 100%")
        }
        if (taxPercent !in 0f..100f) {
            return DiscountSplitResult(basePaisa, discountPercent, 0L, taxPercent, 0L, 0L, peopleCount, 0L, "Tax / service charge must be between 0% and 100%")
        }
        if (peopleCount !in 1..100) {
            return DiscountSplitResult(basePaisa, discountPercent, 0L, taxPercent, 0L, 0L, peopleCount, 0L, "People count must be between 1 and 100")
        }

        val discountPaisa = (basePaisa * (discountPercent.toDouble() / 100.0)).roundToLong()
        val afterDiscount = max(0L, basePaisa - discountPaisa)
        val taxPaisa = (afterDiscount * (taxPercent.toDouble() / 100.0)).roundToLong()
        val finalTotal = afterDiscount + taxPaisa
        val perPerson = ceil(finalTotal.toDouble() / peopleCount.toDouble()).toLong()

        return DiscountSplitResult(
            basePaisa = basePaisa,
            discountPercent = discountPercent,
            discountPaisa = discountPaisa,
            taxPercent = taxPercent,
            taxPaisa = taxPaisa,
            finalTotalPaisa = finalTotal,
            peopleCount = peopleCount,
            perPersonPaisa = perPerson,
            error = null
        )
    }
}
