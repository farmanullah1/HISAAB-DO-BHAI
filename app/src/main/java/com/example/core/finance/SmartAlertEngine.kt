package com.example.core.finance

import com.example.core.money.PkrFormatter
import com.example.data.model.BudgetProgressItem
import com.example.data.model.DebtDirection
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.PendingRecurringItem
import com.example.data.repository.HisaabRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class SmartAlertSeverity {
    URGENT,
    WARNING,
    INFO
}

enum class SmartAlertTarget {
    DEBT_DETAIL,
    KARZ,
    DUES,
    LEDGER,
    GOALS
}

data class SmartAlertItem(
    val id: String,
    val severity: SmartAlertSeverity,
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val target: SmartAlertTarget,
    val targetId: Long? = null
)

object SmartAlertEngine {

    fun evaluate(
        debts: List<DebtWithDetails>,
        pendingRecurring: List<PendingRecurringItem>,
        budgets: List<BudgetProgressItem>,
        goals: List<HisaabRepository.SavingsGoalProgress>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<SmartAlertItem> {
        val alerts = mutableListOf<SmartAlertItem>()

        // 1. Overdue or due-soon debts (<= 3 days)
        debts
            .filter { it.debt.status == DebtStatus.ACTIVE && it.outstandingPaisa > 0L && it.debt.dueDateEpochMs != null }
            .forEach { details ->
                val dueDate = Instant.ofEpochMilli(details.debt.dueDateEpochMs!!)
                    .atZone(zoneId)
                    .toLocalDate()
                val daysDelta = ChronoUnit.DAYS.between(today, dueDate)
                val directionLabel = if (details.debt.direction == DebtDirection.I_GAVE) "owed by" else "owed to"
                val amountStr = PkrFormatter.format(details.outstandingPaisa)
                when {
                    daysDelta < 0 -> alerts.add(
                        SmartAlertItem(
                            id = "debt_overdue_${details.debt.id}",
                            severity = SmartAlertSeverity.URGENT,
                            title = "Overdue debt: ${details.debt.personName}",
                            subtitle = "$amountStr $directionLabel ${details.debt.personName} (${-daysDelta}d overdue)",
                            actionLabel = "Review",
                            target = SmartAlertTarget.DEBT_DETAIL,
                            targetId = details.debt.id
                        )
                    )
                    daysDelta in 0L..3L -> {
                        val whenStr = if (daysDelta == 0L) "due today" else "due in ${daysDelta}d"
                        alerts.add(
                            SmartAlertItem(
                                id = "debt_soon_${details.debt.id}",
                                severity = SmartAlertSeverity.WARNING,
                                title = "Upcoming debt: ${details.debt.personName}",
                                subtitle = "$amountStr $whenStr",
                                actionLabel = "Open",
                                target = SmartAlertTarget.DEBT_DETAIL,
                                targetId = details.debt.id
                            )
                        )
                    }
                }
            }

        // 2. Pending recurring bills waiting for confirmation
        if (pendingRecurring.isNotEmpty()) {
            val totalRecurring = pendingRecurring.sumOf { it.rule.amountPaisa }
            alerts.add(
                SmartAlertItem(
                    id = "pending_recurring_${pendingRecurring.size}",
                    severity = SmartAlertSeverity.WARNING,
                    title = "${pendingRecurring.size} recurring payment${if (pendingRecurring.size == 1) "" else "s"} due",
                    subtitle = "${PkrFormatter.format(totalRecurring)} waiting for confirmation",
                    actionLabel = "Calendar",
                    target = SmartAlertTarget.DUES
                )
            )
        }

        // 3. Budget pace alerts (>= 80% / >= 100%)
        val paceSummary = BudgetPaceCalculator.calculate(budgets, today)
        paceSummary.alerts
            .filter { it.status != BudgetAlertStatus.ON_TRACK }
            .take(3)
            .forEach { alert ->
                val isExceeded = alert.status == BudgetAlertStatus.EXCEEDED
                val pct = (alert.ratio * 100).toInt()
                val categoryName = alert.budget.category.name
                alerts.add(
                    SmartAlertItem(
                        id = "budget_$categoryName",
                        severity = if (isExceeded) SmartAlertSeverity.URGENT else SmartAlertSeverity.WARNING,
                        title = if (isExceeded) "$categoryName budget exceeded" else "$categoryName at $pct% of cap",
                        subtitle = "${PkrFormatter.format(alert.budget.spentPaisa)} spent of ${PkrFormatter.format(alert.budget.limitPaisa)}",
                        actionLabel = "Inspect",
                        target = SmartAlertTarget.LEDGER
                    )
                )
            }

        // 4. Completed savings jars ready to celebrate
        val completedGoals = goals.filter { it.isCompleted }
        if (completedGoals.isNotEmpty()) {
            val first = completedGoals.first()
            alerts.add(
                SmartAlertItem(
                    id = "goal_done_${first.goal.id}",
                    severity = SmartAlertSeverity.INFO,
                    title = "Savings goal reached: ${first.goal.name}",
                    subtitle = "${PkrFormatter.format(first.savedPaisa)} saved — target achieved",
                    actionLabel = "View Jars",
                    target = SmartAlertTarget.GOALS
                )
            )
        }

        return alerts.sortedBy { it.severity.ordinal }
    }
}
