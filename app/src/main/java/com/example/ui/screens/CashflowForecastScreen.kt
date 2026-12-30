package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.CashflowForecastEngine
import com.example.core.finance.CashflowForecastSnapshot
import com.example.core.finance.ForecastScenarioOptions
import com.example.core.finance.PaydayAllocationCalculator
import com.example.core.finance.PaydayAllocationItem
import com.example.core.finance.PaydayAllocationMode
import com.example.core.money.AmountParseResult
import com.example.core.money.Money
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryEntity
import com.example.data.model.DebtEntity
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionType
import com.example.ui.charts.CashflowForecastChart
import com.example.ui.charts.ForecastChartPoint
import com.example.ui.components.GlassTopBar
import com.example.ui.components.SanctuaryHeroBanner
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalDatePrefs
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass
import com.example.ui.theme.isShortHeight
import com.example.data.model.ForecastScenarioEntity

@Composable
fun CashflowForecastScreen(
    startingBalancePaisa: Long,
    reservedPaisa: Long,
    recurringRules: List<RecurringRuleEntity>,
    kametiContributions: List<KametiContributionEntity>,
    kametiPayouts: List<KametiPayoutEntity>,
    debts: List<DebtEntity>,
    paydayRules: List<PaydayRuleEntity>,
    accounts: List<AccountEntity>,
    incomeCategories: List<CategoryEntity>,
    activeLedgerId: Long,
    privacyMode: Boolean,
    onSavePaydayRule: (PaydayRuleEntity) -> Unit,
    onExecutePaydayRule: (rule: PaydayRuleEntity, actualIncomePaisa: Long, categoryId: Long) -> Unit,
    onNavigateBack: () -> Unit,
    accountsWithBalances: List<AccountWithBalance> = emptyList(),
    reservedAmounts: List<ReservedAmountEntity> = emptyList(),
    expenseCategories: List<CategoryEntity> = emptyList(),
    activeBookName: String? = null,
    onCreateRecurringRule: ((
        title: String,
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long,
        frequency: RecurringFrequency,
        startDateEpochMs: Long,
        note: String
    ) -> Unit)? = null,
    savedScenarios: List<ForecastScenarioEntity> = emptyList(),
    onSaveScenario: ((name: String, delayKametiDays: Int, bonusIncomePaisa: Long, bonusDayOffset: Int, oneTimeExpensePaisa: Long, oneTimeExpenseDayOffset: Int) -> Unit)? = null,
    onDeleteScenario: ((ForecastScenarioEntity) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = LocalMoneyFormat.current
    val datePrefs = LocalDatePrefs.current
    val compactLandscape = isShortHeight()
    var horizonDays by remember { mutableIntStateOf(30) }
    var scopeThisBook by remember { mutableStateOf(false) }
    var delayKametiDays by remember { mutableIntStateOf(0) }
    var bonusIncomePaisa by remember { mutableLongStateOf(0L) }
    var bonusDayOffset by remember { mutableIntStateOf(15) }
    var oneTimeExpensePaisa by remember { mutableLongStateOf(0L) }
    var oneTimeExpenseDayOffset by remember { mutableIntStateOf(10) }
    var showCreatePaydayDialog by remember { mutableStateOf(false) }
    var showSaveScenarioDialog by remember { mutableStateOf(false) }
    var billRuleSource by remember { mutableStateOf<PaydayRuleEntity?>(null) }

    val scopedAccountIds = remember(accounts, activeLedgerId) {
        accounts.filter { it.ledgerId == activeLedgerId }.mapTo(HashSet()) { it.id }
    }
    val effectiveAccounts = remember(accounts, scopeThisBook, activeLedgerId) {
        if (scopeThisBook) accounts.filter { it.ledgerId == activeLedgerId } else accounts
    }
    val effectiveStartingBalance = remember(scopeThisBook, startingBalancePaisa, accountsWithBalances, activeLedgerId) {
        if (scopeThisBook && accountsWithBalances.isNotEmpty()) {
            accountsWithBalances
                .filter { it.account.ledgerId == activeLedgerId && !it.account.isArchived }
                .sumOf { it.balancePaisa }
        } else {
            startingBalancePaisa
        }
    }
    val effectiveReservedPaisa = remember(scopeThisBook, reservedPaisa, reservedAmounts, activeLedgerId) {
        if (scopeThisBook && reservedAmounts.isNotEmpty()) {
            reservedAmounts
                .filter { it.isActive && it.ledgerId == activeLedgerId }
                .sumOf { it.amountPaisa }
        } else {
            reservedPaisa
        }
    }
    val effectiveRecurringRules = remember(scopeThisBook, recurringRules, scopedAccountIds) {
        if (scopeThisBook) recurringRules.filter { it.accountId in scopedAccountIds } else recurringRules
    }
    val effectiveDebts = remember(scopeThisBook, debts, activeLedgerId) {
        if (scopeThisBook) debts.filter { it.ledgerId == activeLedgerId } else debts
    }
    val effectivePaydayRules = remember(scopeThisBook, paydayRules, activeLedgerId) {
        if (scopeThisBook) paydayRules.filter { it.ledgerId == activeLedgerId } else paydayRules
    }

    val scenario = remember(delayKametiDays, bonusIncomePaisa, bonusDayOffset, oneTimeExpensePaisa, oneTimeExpenseDayOffset) {
        ForecastScenarioOptions(
            delayKametiDays = delayKametiDays,
            bonusIncomePaisa = bonusIncomePaisa,
            bonusDayOffset = bonusDayOffset,
            oneTimeExpensePaisa = oneTimeExpensePaisa,
            oneTimeExpenseDayOffset = oneTimeExpenseDayOffset
        )
    }

    val baselineSnapshot: CashflowForecastSnapshot = remember(
        effectiveStartingBalance,
        effectiveReservedPaisa,
        horizonDays,
        effectiveRecurringRules,
        kametiContributions,
        kametiPayouts,
        effectiveDebts
    ) {
        CashflowForecastEngine.forecast(
            startingBalancePaisa = effectiveStartingBalance,
            reservedPaisa = effectiveReservedPaisa,
            horizonDays = horizonDays,
            recurringRules = effectiveRecurringRules,
            kametiContributions = kametiContributions,
            kametiPayouts = kametiPayouts,
            debts = effectiveDebts
        )
    }

    val snapshot: CashflowForecastSnapshot = remember(
        baselineSnapshot,
        scenario,
        effectiveStartingBalance,
        effectiveReservedPaisa,
        horizonDays,
        effectiveRecurringRules,
        kametiContributions,
        kametiPayouts,
        effectiveDebts
    ) {
        if (!scenario.isActive) baselineSnapshot
        else CashflowForecastEngine.forecast(
            startingBalancePaisa = effectiveStartingBalance,
            reservedPaisa = effectiveReservedPaisa,
            horizonDays = horizonDays,
            recurringRules = effectiveRecurringRules,
            kametiContributions = kametiContributions,
            kametiPayouts = kametiPayouts,
            debts = effectiveDebts,
            scenario = scenario
        )
    }
    val scenarioDeltaPaisa = snapshot.endingBalancePaisa - baselineSnapshot.endingBalancePaisa

    fun fmt(paisa: Long): String = if (privacyMode) "••••" else moneyFmt.format(paisa)

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("cashflow_forecast_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.forecast_title),
                subtitle = if (scopeThisBook && !activeBookName.isNullOrBlank()) {
                    activeBookName
                } else {
                    stringResource(R.string.forecast_subtitle)
                },
                onBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            if (!compactLandscape) {
                item {
                    SanctuaryHeroBanner(
                        imageRes = R.drawable.img_hero_forecast_gold_1798366491738,
                        title = stringResource(R.string.forecast_title),
                        subtitle = stringResource(R.string.forecast_subtitle),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        badgeLabel = "${horizonDays}d"
                    )
                }
            }

            // Book scope toggle + horizon selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val bookLabel = activeBookName?.takeIf { it.isNotBlank() } ?: "This Book"
                        listOf(false to "All Books", true to bookLabel).forEach { (isScoped, label) ->
                            val selected = scopeThisBook == isScoped
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = if (selected) colors.accent.copy(alpha = 0.18f) else glass.subtleFill,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) colors.accent else glass.borderEdge
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .clickable { scopeThisBook = isScoped }
                                    .testTag(if (isScoped) "forecast_scope_book" else "forecast_scope_all")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.ink else colors.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30, 60, 90).forEach { days ->
                            val selected = horizonDays == days
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .clickable { horizonDays = days }
                                    .testTag("forecast_horizon_$days")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${days}d",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Summary KPI card + Canvas line chart
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hisaabGlass(shape = RoundedCornerShape(Radius.l), variant = GlassVariant.Hero)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(stringResource(R.string.forecast_projected_ending), style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Text(fmt(snapshot.endingBalancePaisa), style = AmountStyle.large, fontWeight = FontWeight.Bold, color = colors.ink)
                            if (scenario.isActive) {
                                val deltaPrefix = if (scenarioDeltaPaisa >= 0L) "+" else "−"
                                val absDelta = kotlin.math.abs(scenarioDeltaPaisa)
                                Text(
                                    text = "vs baseline: $deltaPrefix${fmt(absDelta)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (scenarioDeltaPaisa >= 0L) colors.income else colors.expense,
                                    modifier = Modifier.testTag("forecast_scenario_delta")
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(stringResource(R.string.forecast_lowest_day), style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Text(
                                fmt(snapshot.lowestProjectedBalancePaisa),
                                style = AmountStyle.small,
                                fontWeight = FontWeight.Bold,
                                color = if (snapshot.hasDeficitRisk) colors.expense else colors.income
                            )
                            Text(
                                datePrefs.formatDate(snapshot.lowestBalanceDate, "d MMM"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    if (!privacyMode && snapshot.points.size >= 2) {
                        val eventByDay = remember(snapshot.events) {
                            snapshot.events.groupBy { it.date.toEpochDay() }
                        }
                        val chartPoints = remember(snapshot.points, eventByDay) {
                            snapshot.points.map { pt ->
                                val dayEvents = eventByDay[pt.date.toEpochDay()].orEmpty()
                                ForecastChartPoint(
                                    epochDay = pt.date.toEpochDay(),
                                    balancePaisa = pt.projectedBalancePaisa,
                                    hasMilestone = dayEvents.isNotEmpty(),
                                    milestoneLabel = dayEvents.firstOrNull()?.title
                                )
                            }
                        }
                        val baselineChartPoints = remember(scenario.isActive, baselineSnapshot.points) {
                            if (!scenario.isActive) null
                            else baselineSnapshot.points.map { pt ->
                                ForecastChartPoint(
                                    epochDay = pt.date.toEpochDay(),
                                    balancePaisa = pt.projectedBalancePaisa
                                )
                            }
                        }
                        CashflowForecastChart(
                            points = chartPoints,
                            baselinePoints = baselineChartPoints,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("+${fmt(snapshot.totalProjectedInflowPaisa)}", style = MaterialTheme.typography.labelMedium, color = colors.income, fontWeight = FontWeight.SemiBold)
                        val dailyNetPaisa = if (horizonDays > 0) (snapshot.totalProjectedInflowPaisa - snapshot.totalProjectedOutflowPaisa) / horizonDays.toLong() else 0L
                        val dailyPrefix = if (dailyNetPaisa >= 0L) "+" else "−"
                        Text(
                            text = if (privacyMode) "avg •••/day" else "avg $dailyPrefix${fmt(kotlin.math.abs(dailyNetPaisa))}/d",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Text("−${fmt(snapshot.totalProjectedOutflowPaisa)}", style = MaterialTheme.typography.labelMedium, color = colors.expense, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // What-If Scenarios card
            item(key = "forecast_what_if_scenarios") {
                Surface(
                    shape = RoundedCornerShape(Radius.m),
                    color = glass.subtleFill,
                    border = BorderStroke(1.dp, if (scenario.isActive) colors.accent.copy(alpha = 0.6f) else glass.borderEdge),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forecast_what_if_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "What-If Scenarios",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (scenario.isActive && onSaveScenario != null) {
                                    TextButton(
                                        onClick = { showSaveScenarioDialog = true },
                                        modifier = Modifier
                                            .heightIn(min = Sizes.minTouch)
                                            .testTag("forecast_scenario_save_button")
                                    ) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save")
                                    }
                                }
                                if (scenario.isActive) {
                                    TextButton(
                                        onClick = {
                                            delayKametiDays = 0
                                            bonusIncomePaisa = 0L
                                            bonusDayOffset = 15
                                            oneTimeExpensePaisa = 0L
                                            oneTimeExpenseDayOffset = 10
                                        },
                                        modifier = Modifier
                                            .heightIn(min = Sizes.minTouch)
                                            .testTag("forecast_scenario_reset")
                                    ) {
                                        Text("Reset")
                                    }
                                }
                            }
                        }
                        if (savedScenarios.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                savedScenarios.forEach { sc ->
                                    val isApplied = delayKametiDays == sc.delayKametiDays &&
                                        bonusIncomePaisa == sc.bonusIncomePaisa &&
                                        oneTimeExpensePaisa == sc.oneTimeExpensePaisa
                                    Surface(
                                        shape = RoundedCornerShape(Radius.pill),
                                        color = if (isApplied) colors.accent.copy(alpha = 0.22f) else glass.cardFill,
                                        border = BorderStroke(
                                            if (isApplied) 1.5.dp else 1.dp,
                                            if (isApplied) colors.accent else glass.borderEdge
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = Sizes.minTouch)
                                            .clip(RoundedCornerShape(Radius.pill))
                                            .clickable {
                                                delayKametiDays = sc.delayKametiDays
                                                bonusIncomePaisa = sc.bonusIncomePaisa
                                                bonusDayOffset = sc.bonusDayOffset
                                                oneTimeExpensePaisa = sc.oneTimeExpensePaisa
                                                oneTimeExpenseDayOffset = sc.oneTimeExpenseDayOffset
                                            }
                                            .testTag("forecast_saved_scenario_${sc.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = if (onDeleteScenario != null) 2.dp else 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = sc.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isApplied) FontWeight.Bold else FontWeight.Medium,
                                                color = colors.ink,
                                                maxLines = 1
                                            )
                                            if (onDeleteScenario != null) {
                                                IconButton(
                                                    onClick = { onDeleteScenario(sc) },
                                                    modifier = Modifier.size(Sizes.minTouch)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Delete scenario ${sc.name}",
                                                        tint = colors.inkSecondary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Kameti payout delay",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "On time", 14 to "+14d", 30 to "+30d").forEach { (days, label) ->
                                val selected = delayKametiDays == days
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = if (selected) colors.primaryContainer else glass.cardFill,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) colors.primary else glass.borderEdge
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .clickable { delayKametiDays = days }
                                        .testTag("forecast_kameti_delay_$days")
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onPrimaryContainer else colors.ink
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "One-time inflow (day +15)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0L to "None",
                                2_500_000L to "+25k",
                                5_000_000L to "+50k",
                                10_000_000L to "+100k"
                            ).forEach { (amount, label) ->
                                val selected = bonusIncomePaisa == amount
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = if (selected) colors.income.copy(alpha = 0.2f) else glass.cardFill,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) colors.income else glass.borderEdge
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .clickable { bonusIncomePaisa = amount }
                                        .testTag("forecast_bonus_${amount / 100L}")
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.income else colors.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "One-time expense (day +10)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0L to "None",
                                1_000_000L to "−10k",
                                2_500_000L to "−25k",
                                5_000_000L to "−50k"
                            ).forEach { (amount, label) ->
                                val selected = oneTimeExpensePaisa == amount
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = if (selected) colors.expense.copy(alpha = 0.18f) else glass.cardFill,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) colors.expense else glass.borderEdge
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .clickable { oneTimeExpensePaisa = amount }
                                        .testTag("forecast_expense_${amount / 100L}")
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.expense else colors.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (snapshot.hasDeficitRisk) {
                item {
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = colors.expense.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.expense.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = colors.expense)
                            Text(
                                text = stringResource(
                                    R.string.forecast_deficit_warning,
                                    datePrefs.formatDate(snapshot.lowestBalanceDate, "d MMM")
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.ink
                            )
                        }
                    }
                }
            }

            // Payday Planner section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.payday_planner_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    TextButton(onClick = { showCreatePaydayDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.payday_add_rule))
                    }
                }
            }

            if (effectivePaydayRules.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = glass.subtleFill,
                        border = BorderStroke(1.dp, glass.borderEdge),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.payday_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(effectivePaydayRules, key = { it.id }) { rule ->
                    val allocations = remember(rule.allocationsJson) {
                        PaydayAllocationCalculator.decode(rule.allocationsJson)
                    }
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = glass.cardFill,
                        border = BorderStroke(1.dp, glass.borderEdge),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.ink)
                                    Text(
                                        "${fmt(rule.expectedIncomePaisa)} · Day ${rule.paydayDayOfMonth} · ${allocations.size} splits",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (onCreateRecurringRule != null && expenseCategories.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { billRuleSource = rule },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Sizes.minTouch)
                                            .testTag("payday_create_bill_rule_${rule.id}")
                                    ) {
                                        Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.payday_to_bill_rule), maxLines = 1)
                                    }
                                }
                                Button(
                                    onClick = {
                                        val catId = incomeCategories.firstOrNull()?.id ?: return@Button
                                        onExecutePaydayRule(rule, rule.expectedIncomePaisa, catId)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Sizes.minTouch)
                                ) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.payday_run_now), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming events timeline
            item {
                Text(
                    text = stringResource(R.string.forecast_upcoming_events, snapshot.events.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            }

            items(snapshot.events.take(40)) { ev ->
                Surface(
                    shape = RoundedCornerShape(Radius.m),
                    color = glass.subtleFill,
                    border = BorderStroke(1.dp, glass.borderEdge),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.ink)
                            Text(datePrefs.formatDate(ev.date, "d MMM yyyy"), style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                        Text(
                            text = (if (ev.isInflow) "+" else "−") + fmt(ev.amountPaisa),
                            style = AmountStyle.small,
                            fontWeight = FontWeight.Bold,
                            color = if (ev.isInflow) colors.income else colors.expense
                        )
                    }
                }
            }
        }
    }

    if (showCreatePaydayDialog) {
        CreatePaydayRuleDialog(
            accounts = effectiveAccounts.ifEmpty { accounts },
            activeLedgerId = activeLedgerId,
            onSave = {
                onSavePaydayRule(it)
                showCreatePaydayDialog = false
            },
            onDismiss = { showCreatePaydayDialog = false }
        )
    }

    billRuleSource?.let { sourceRule ->
        if (onCreateRecurringRule != null && expenseCategories.isNotEmpty()) {
            CreateBillRuleFromPaydayDialog(
                rule = sourceRule,
                accounts = accounts,
                expenseCategories = expenseCategories,
                onCreate = { title, amountPaisa, accountId, categoryId, note ->
                    val cal = java.util.Calendar.getInstance().apply {
                        val maxDay = getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
                        set(java.util.Calendar.DAY_OF_MONTH, sourceRule.paydayDayOfMonth.coerceIn(1, maxDay))
                        set(java.util.Calendar.HOUR_OF_DAY, 9)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    onCreateRecurringRule(
                        title,
                        TransactionType.EXPENSE,
                        amountPaisa,
                        accountId,
                        categoryId,
                        RecurringFrequency.MONTHLY,
                        cal.timeInMillis,
                        note
                    )
                    billRuleSource = null
                },
                onDismiss = { billRuleSource = null }
            )
        }
    }

    if (showSaveScenarioDialog && onSaveScenario != null) {
        var scenarioName by remember { mutableStateOf("") }
        var bonusDayText by remember { mutableStateOf(bonusDayOffset.toString()) }
        var expDayText by remember { mutableStateOf(oneTimeExpenseDayOffset.toString()) }
        AlertDialog(
            onDismissRequest = { showSaveScenarioDialog = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Save What-If Scenario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scenarioName,
                        onValueChange = { scenarioName = it.take(36) },
                        label = { Text("Scenario name (e.g. Eid Bonus)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forecast_save_scenario_name_input")
                    )
                    if (bonusIncomePaisa > 0L) {
                        OutlinedTextField(
                            value = bonusDayText,
                            onValueChange = { bonusDayText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Inflow day offset (0–90)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (oneTimeExpensePaisa > 0L) {
                        OutlinedTextField(
                            value = expDayText,
                            onValueChange = { expDayText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Expense day offset (0–90)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bDay = (bonusDayText.toIntOrNull() ?: bonusDayOffset).coerceIn(0, 90)
                        val eDay = (expDayText.toIntOrNull() ?: oneTimeExpenseDayOffset).coerceIn(0, 90)
                        bonusDayOffset = bDay
                        oneTimeExpenseDayOffset = eDay
                        onSaveScenario(
                            scenarioName.trim(),
                            delayKametiDays,
                            bonusIncomePaisa,
                            bDay,
                            oneTimeExpensePaisa,
                            eDay
                        )
                        showSaveScenarioDialog = false
                    },
                    enabled = scenarioName.trim().isNotEmpty(),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveScenarioDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun CreatePaydayRuleDialog(
    accounts: List<AccountEntity>,
    activeLedgerId: Long,
    onSave: (PaydayRuleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    var title by remember { mutableStateOf("Monthly Salary") }
    var incomeText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("1") }
    var savingsPctText by remember { mutableStateOf("20") }
    val targetAccount = accounts.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.payday_add_rule)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(36) },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = incomeText,
                    onValueChange = { incomeText = it },
                    label = { Text("Expected income (PKR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { dayText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Payday (1–28)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = savingsPctText,
                    onValueChange = { savingsPctText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Auto-reserve Savings (%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val accId = targetAccount?.id ?: return@Button
                    val parsed = Money.parse(incomeText, allowZero = false)
                    val incomePaisa = (parsed as? AmountParseResult.Success)?.paisa ?: return@Button
                    val day = (dayText.toIntOrNull() ?: 1).coerceIn(1, 28)
                    val pct = (savingsPctText.toLongOrNull() ?: 20L).coerceIn(0L, 100L)
                    val json = if (pct > 0L) {
                        PaydayAllocationCalculator.encode(
                            listOf(PaydayAllocationItem("Savings Reserve", PaydayAllocationMode.PERCENT_BPS, pct * 100L))
                        )
                    } else {
                        "[]"
                    }
                    onSave(
                        PaydayRuleEntity(
                            ledgerId = activeLedgerId,
                            title = title.trim().ifBlank { "Monthly Salary" },
                            expectedIncomePaisa = incomePaisa,
                            paydayDayOfMonth = day,
                            targetAccountId = accId,
                            allocationsJson = json
                        )
                    )
                },
                enabled = targetAccount != null && incomeText.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun CreateBillRuleFromPaydayDialog(
    rule: PaydayRuleEntity,
    accounts: List<AccountEntity>,
    expenseCategories: List<CategoryEntity>,
    onCreate: (title: String, amountPaisa: Long, accountId: Long, categoryId: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val firstSplit = remember(rule.allocationsJson, rule.expectedIncomePaisa) {
        val items = PaydayAllocationCalculator.decode(rule.allocationsJson)
        val preview = PaydayAllocationCalculator.compute(rule.expectedIncomePaisa, items)
        preview.splits.firstOrNull()
    }
    var title by remember { mutableStateOf(firstSplit?.label ?: "${rule.title} Bill") }
    var amountText by remember {
        val minor = firstSplit?.amountPaisa ?: 0L
        mutableStateOf(if (minor > 0L) (minor / 100L).toString() else "")
    }
    var selectedCategoryId by remember { mutableStateOf(expenseCategories.firstOrNull()?.id ?: 1L) }
    val targetAccountId = accounts.firstOrNull { it.id == rule.targetAccountId }?.id
        ?: accounts.firstOrNull()?.id

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.payday_bill_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Creates a monthly recurring bill rule aligned to day ${rule.paydayDayOfMonth} from ${rule.title}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("Bill title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Monthly amount (PKR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    expenseCategories.take(3).forEach { cat ->
                        val selected = selectedCategoryId == cat.id
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = if (selected) colors.primaryContainer else colors.surfaceSunken,
                            border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .clickable { selectedCategoryId = cat.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.onPrimaryContainer else colors.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val accId = targetAccountId ?: return@Button
                    val parsed = Money.parse(amountText, allowZero = false)
                    val paisa = (parsed as? AmountParseResult.Success)?.paisa ?: return@Button
                    onCreate(
                        title.trim().ifBlank { "${rule.title} Bill" },
                        paisa,
                        accId,
                        selectedCategoryId,
                        "From payday rule: ${rule.title}"
                    )
                },
                enabled = targetAccountId != null && amountText.isNotBlank() && title.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
