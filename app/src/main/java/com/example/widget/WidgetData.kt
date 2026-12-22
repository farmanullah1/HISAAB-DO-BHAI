package com.example.widget

import android.content.Context
import com.example.R
import com.example.core.dues.DueItem
import com.example.core.dues.DueKind
import com.example.core.dues.DueStatus
import com.example.core.money.PkrFormatter
import com.example.core.prayer.PrayerEngine
import com.example.core.prayer.PrayerSettings
import com.example.core.prayer.PrayerSnapshot
import com.example.data.database.CategorySpentRecord
import com.example.data.database.HisaabDatabase
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.toInfo
import com.example.data.model.toRule
import com.example.data.repository.DueRepository
import com.example.data.repository.RoomSettingsStore
import com.example.ui.prayer.TimeFormatMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class WidgetThemeStyle {
    AUTO,
    LIGHT,
    AMOLED;

    companion object {
        fun fromString(value: String?): WidgetThemeStyle =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: AUTO
    }
}

data class WidgetPrivacy(
    val showAmounts: Boolean,
    val showDueNames: Boolean,
    val showNeedNames: Boolean,
    val themeStyle: WidgetThemeStyle = WidgetThemeStyle.AUTO,
    val showHijri: Boolean = true,
    val compactMode: Boolean = false
)

data class PrayerWidgetData(
    val snapshot: PrayerSnapshot,
    val timeFormat: TimeFormatMode,
    val cityName: String,
    val hijriOffsetDays: Int = 0
)

data class NeedLine(
    val name: String,
    val priceText: String?
)

data class NeedsWidgetData(
    val totalOpen: Int,
    val lines: List<NeedLine>
)

data class DueLine(
    val kind: DueKind,
    val dateLabel: String,
    val title: String,
    val amountText: String?
)

data class DuesWidgetData(
    val dueCount: Int,
    val overdueCount: Int,
    val lines: List<DueLine>
)

data class TopBudgetPace(
    val categoryName: String,
    val percent: Int,
    val isOverLimit: Boolean
)

data class BalanceBudgetWidgetData(
    val totalBalanceText: String,
    val remainingBalanceText: String,
    val monthlyIncomeText: String,
    val monthlyExpenseText: String,
    val topBudgetName: String?,
    val topBudgetPercent: Int?,
    val topBudgetOverLimit: Boolean
)

fun genericTitleRes(kind: DueKind): Int = when (kind) {
    DueKind.KARZ_YOU_OWE -> R.string.due_kind_karz_you_owe
    DueKind.KARZ_OWES_YOU -> R.string.due_kind_karz_owes_you
    DueKind.BILL -> R.string.due_kind_bill
    DueKind.KAMETI_CONTRIBUTION, DueKind.KAMETI_PAYOUT -> R.string.due_kind_kameti
    DueKind.REMINDER -> R.string.due_kind_reminder
}

fun formatShortDate(dateEpochDay: Long): String = runCatching {
    val date = LocalDate.ofEpochDay(dateEpochDay)
    val today = LocalDate.now()
    when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
}.getOrDefault("")

object WidgetData {

    suspend fun privacy(context: Context): WidgetPrivacy = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val store = RoomSettingsStore(db.settingDao())
        val m = store.getAll("widget.")
        WidgetPrivacy(
            showAmounts = m["widget.showAmounts"] == "true",
            showDueNames = m["widget.showDueNames"] == "true",
            showNeedNames = m["widget.showNeedNames"] != "false",
            themeStyle = WidgetThemeStyle.fromString(m["widget.themeStyle"]),
            showHijri = m["widget.showHijri"] != "false",
            compactMode = m["widget.compactMode"] == "true"
        )
    }

    suspend fun prayer(context: Context): PrayerWidgetData? = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val store = RoomSettingsStore(db.settingDao())
        val settings = PrayerSettings.fromMap(store.getAll("prayer."))
        val config = settings.toConfig() ?: return@withContext null
        val dao = db.prayerDao()
        val mosques = dao.allMosquesOnce().map { it.toInfo() }
        val rules = dao.rulesOnce().map { it.toRule() }
        val snap = PrayerEngine.build(LocalDateTime.now(), ZoneId.systemDefault(), config, mosques, rules)
        PrayerWidgetData(
            snapshot = snap,
            timeFormat = TimeFormatMode.fromString(settings.timeFormat),
            cityName = settings.cityName,
            hijriOffsetDays = settings.hijriOffsetDays
        )
    }

    suspend fun needs(context: Context, privacy: WidgetPrivacy): NeedsWidgetData = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val dao = db.dao()
        val total = dao.countOpenNeeds()
        val lines = dao.topOpenNeeds(limit = 4).map {
            NeedLine(
                name = if (privacy.showNeedNames) it.name else context.getString(R.string.widget_need_hidden),
                priceText = if (privacy.showAmounts && it.expectedPricePaisa != null) PkrFormatter.format(it.expectedPricePaisa) else null
            )
        }
        NeedsWidgetData(total, lines)
    }

    suspend fun dues(context: Context, privacy: WidgetPrivacy): DuesWidgetData = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val today = LocalDate.now().toEpochDay()
        val repo = DueRepository(db.dao())
        val items = repo.upcomingOnce(fromDay = today, toDay = today + 7, includeOverdue = true, limit = 50)
        val overdue = items.count { it.status == DueStatus.OVERDUE }
        val lines = items.take(3).map {
            DueLine(
                kind = it.kind,
                dateLabel = formatShortDate(it.dateEpochDay),
                title = if (privacy.showDueNames) it.title else context.getString(genericTitleRes(it.kind)),
                amountText = it.amountPaisa?.let { p -> if (privacy.showAmounts) PkrFormatter.format(p) else "₨ ••••" }
            )
        }
        DuesWidgetData(items.size, overdue, lines)
    }

    fun selectTopBudgetPace(
        categories: List<CategoryEntity>,
        spendings: List<CategorySpentRecord>
    ): TopBudgetPace? {
        val spentByCat = spendings.associateBy({ it.categoryId }, { it.spentPaisa })
        return categories
            .asSequence()
            .mapNotNull { cat ->
                val limit = cat.monthlyLimitPaisa?.takeIf { it > 0L } ?: return@mapNotNull null
                val spent = spentByCat[cat.id] ?: 0L
                val pct = ((spent * 100L) / limit).toInt().coerceAtLeast(0)
                TopBudgetPace(
                    categoryName = cat.name,
                    percent = pct,
                    isOverLimit = spent > limit
                )
            }
            .maxByOrNull { it.percent }
    }

    suspend fun financeSummary(context: Context, privacy: WidgetPrivacy): BalanceBudgetWidgetData = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val dao = db.dao()
        val totalBalance = dao.getTotalBalanceFlow().first() ?: 0L
        val reservedTotal = dao.getActiveReservedTotalFlow().first() ?: 0L
        val remainingBalance = totalBalance - reservedTotal

        val prefs = context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)
        val cycleStartDay = prefs.getInt("budget_cycle_start_day", 1).coerceIn(1, 28)
        val cycle = com.example.core.finance.BudgetCycleCalculator.currentCycle(
            today = LocalDate.now(),
            startDayOfMonth = cycleStartDay
        )
        val startOfCycleMs = cycle.startEpochMs
        val style = runCatching {
            com.example.core.money.CurrencyStyle.valueOf(
                prefs.getString("currency_style", com.example.core.money.CurrencyStyle.SYMBOL.name)
                    ?: com.example.core.money.CurrencyStyle.SYMBOL.name
            )
        }.getOrDefault(com.example.core.money.CurrencyStyle.SYMBOL)
        val grouping = runCatching {
            com.example.core.money.NumberGrouping.valueOf(
                prefs.getString("number_grouping", com.example.core.money.NumberGrouping.LAKH_CRORE.name)
                    ?: com.example.core.money.NumberGrouping.LAKH_CRORE.name
            )
        }.getOrDefault(com.example.core.money.NumberGrouping.LAKH_CRORE)
        val fmt = com.example.core.money.MoneyFormatConfig(
            style = style,
            grouping = grouping,
            showDecimals = prefs.getBoolean("show_decimals", false)
        )

        val monthlyIncome = dao.getPeriodIncomeSinceFlow(startOfCycleMs).first() ?: 0L
        val monthlyExpense = dao.getPeriodExpenseSinceFlow(startOfCycleMs).first() ?: 0L
        val expenseCategories = dao.getCategoriesByTypeFlow(CategoryType.EXPENSE).first()
        val categorySpendings = dao.getCategorySpendingSinceFlow(startOfCycleMs).first()
        val topPace = selectTopBudgetPace(expenseCategories, categorySpendings)

        val mask = "${style.prefix}••••"
        BalanceBudgetWidgetData(
            totalBalanceText = if (privacy.showAmounts) fmt.format(totalBalance) else mask,
            remainingBalanceText = if (privacy.showAmounts) fmt.format(remainingBalance) else mask,
            monthlyIncomeText = if (privacy.showAmounts) fmt.format(monthlyIncome) else mask,
            monthlyExpenseText = if (privacy.showAmounts) fmt.format(monthlyExpense) else mask,
            topBudgetName = topPace?.categoryName,
            topBudgetPercent = topPace?.percent,
            topBudgetOverLimit = topPace?.isOverLimit ?: false
        )
    }
}
