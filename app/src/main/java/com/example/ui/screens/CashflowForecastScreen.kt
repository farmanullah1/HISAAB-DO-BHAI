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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.finance.PaydayAllocationCalculator
import com.example.core.finance.PaydayAllocationItem
import com.example.core.finance.PaydayAllocationMode
import com.example.core.money.AmountParseResult
import com.example.core.money.Money
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.DebtEntity
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.RecurringRuleEntity
import com.example.ui.components.GlassTopBar
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalDatePrefs
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass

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
    onNavigateBack: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = LocalMoneyFormat.current
    val datePrefs = LocalDatePrefs.current
    var horizonDays by remember { mutableIntStateOf(30) }
    var showCreatePaydayDialog by remember { mutableStateOf(false) }

    val snapshot: CashflowForecastSnapshot = remember(
        startingBalancePaisa, reservedPaisa, horizonDays, recurringRules, kametiContributions, kametiPayouts, debts
    ) {
        CashflowForecastEngine.forecast(
            startingBalancePaisa = startingBalancePaisa,
            reservedPaisa = reservedPaisa,
            horizonDays = horizonDays,
            recurringRules = recurringRules,
            kametiContributions = kametiContributions,
            kametiPayouts = kametiPayouts,
            debts = debts
        )
    }

    fun fmt(paisa: Long): String = if (privacyMode) "••••" else moneyFmt.format(paisa)

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("cashflow_forecast_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.forecast_title),
                subtitle = stringResource(R.string.forecast_subtitle),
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
            // Horizon selector
            item {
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
                        ForecastLineChart(
                            points = snapshot.points.map { it.projectedBalancePaisa },
                            lineColor = if (snapshot.hasDeficitRisk) colors.expense else colors.primary,
                            gridColor = colors.outline.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("+${fmt(snapshot.totalProjectedInflowPaisa)}", style = MaterialTheme.typography.labelMedium, color = colors.income, fontWeight = FontWeight.SemiBold)
                        Text("−${fmt(snapshot.totalProjectedOutflowPaisa)}", style = MaterialTheme.typography.labelMedium, color = colors.expense, fontWeight = FontWeight.SemiBold)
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

            if (paydayRules.isEmpty()) {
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
                items(paydayRules, key = { it.id }) { rule ->
                    val allocations = remember(rule.allocationsJson) {
                        PaydayAllocationCalculator.decode(rule.allocationsJson)
                    }
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = glass.cardFill,
                        border = BorderStroke(1.dp, glass.borderEdge),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                            Button(
                                onClick = {
                                    val catId = incomeCategories.firstOrNull()?.id ?: return@Button
                                    onExecutePaydayRule(rule, rule.expectedIncomePaisa, catId)
                                },
                                modifier = Modifier.heightIn(min = Sizes.minTouch)
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.payday_run_now))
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
            accounts = accounts,
            activeLedgerId = activeLedgerId,
            onSave = {
                onSavePaydayRule(it)
                showCreatePaydayDialog = false
            },
            onDismiss = { showCreatePaydayDialog = false }
        )
    }
}

@Composable
private fun ForecastLineChart(
    points: List<Long>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val minVal = points.minOrNull() ?: 0L
        val maxVal = points.maxOrNull() ?: 1L
        val span = (maxVal - minVal).coerceAtLeast(1L).toFloat()
        val w = size.width
        val h = size.height
        val padY = 12f
        val usableH = (h - padY * 2f).coerceAtLeast(10f)

        // Baseline if 0 is in range
        if (0L in minVal..maxVal) {
            val zeroY = padY + usableH * (1f - (0L - minVal).toFloat() / span)
            drawLine(gridColor, Offset(0f, zeroY), Offset(w, zeroY), strokeWidth = 2f)
        } else {
            drawLine(gridColor, Offset(0f, h - padY), Offset(w, h - padY), strokeWidth = 1.5f)
        }

        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = if (points.size <= 1) 0f else w * idx.toFloat() / (points.size - 1).toFloat()
            val y = padY + usableH * (1f - (value - minVal).toFloat() / span)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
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
