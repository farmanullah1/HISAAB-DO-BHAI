package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.R
import com.example.core.finance.BudgetAlertStatus
import com.example.core.finance.BudgetEnvelopeCalculator
import com.example.core.finance.BudgetPaceCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategorySpendingItem
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassProgress
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

private data class BudgetEditTarget(
    val category: CategoryEntity,
    val spentPaisa: Long,
    val currentLimitPaisa: Long?
)

@Composable
fun BudgetsCard(
    budgets: List<BudgetProgressItem>,
    categorySpending: List<CategorySpendingItem> = emptyList(),
    privacyMode: Boolean,
    categoryBudgets: List<CategoryBudgetEntity> = emptyList(),
    onUpdateBudgetCap: ((CategoryEntity, Long?) -> Unit)? = null,
    onSaveBudgetEnvelope: ((categoryId: Long, monthKey: String, limitPaisa: Long, rolloverEnabled: Boolean, carryoverPaisa: Long) -> Unit)? = null,
    onRebalanceBudgets: ((source: BudgetProgressItem, target: BudgetProgressItem, shiftPaisa: Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currentMonthKey = remember { BudgetEnvelopeCalculator.monthKey() }
    val colors = HisaabTheme.colors
    if (budgets.isEmpty() && categorySpending.isEmpty()) return

    var editingTarget by remember { mutableStateOf<BudgetEditTarget?>(null) }
    var showRebalanceDialog by remember { mutableStateOf(false) }

    val budgetThresholdPct = com.example.ui.theme.LocalScreenCustomization.current.budgetAlertThresholdPct
    val paceSummary = remember(budgets, budgetThresholdPct) {
        if (budgets.isNotEmpty()) {
            BudgetPaceCalculator.calculate(budgets, approachingThresholdPct = budgetThresholdPct)
        } else null
    }
    val unbudgetedTop = remember(categorySpending) {
        categorySpending
            .filter { (it.category.monthlyLimitPaisa ?: 0L) <= 0L }
            .take(3)
    }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Budgets & Daily Pace",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onRebalanceBudgets != null && budgets.size >= 2) {
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = colors.primaryContainer,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .clickable { showRebalanceDialog = true }
                        .testTag("budgets_rebalance_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Rebalance",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                    }
                }
            }

            if (paceSummary != null && (paceSummary.exceededCount > 0 || paceSummary.approachingCount > 0)) {
                val isOver = paceSummary.exceededCount > 0
                val alertColor = if (isOver) colors.error else colors.warning
                val badgeText = if (isOver) {
                    "${paceSummary.exceededCount} Over Limit"
                } else {
                    "${paceSummary.approachingCount} Near Limit"
                }
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = alertColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, alertColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = alertColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Daily Safe-to-Spend Pace Banner
        if (paceSummary != null && paceSummary.totalLimitPaisa > 0L) {
            Spacer(Modifier.height(Space.m))
            val statusColor = when (paceSummary.overallStatus) {
                BudgetAlertStatus.EXCEEDED -> colors.error
                BudgetAlertStatus.APPROACHING -> colors.warning
                BudgetAlertStatus.ON_TRACK -> colors.primary
            }
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = statusColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.m, vertical = Space.s),
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Daily Safe-to-Spend",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${paceSummary.daysRemainingInMonth} days left this month",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val dailyStr = if (privacyMode) "Rs. ••••" else PkrFormatter.format(paceSummary.dailySafeToSpendPaisa)
                    Text(
                        text = "$dailyStr / day",
                        style = AmountStyle.row,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }
        }

        // Proportional Multi-Color Category Spending Stacked Bar
        if (categorySpending.isNotEmpty()) {
            Spacer(Modifier.height(Space.m))

            val themeOverrides = com.example.ui.theme.LocalCustomThemeOverrides.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(colors.surfaceSunken)
            ) {
                categorySpending.take(5).forEach { item ->
                    val defaultColor = runCatching {
                        Color(item.category.colorHex.toColorInt())
                    }.getOrDefault(colors.primary)
                    val color = com.example.ui.theme.resolveCategoryColor(item.category.name, defaultColor, themeOverrides)

                    if (item.percentageOfTotal > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(item.percentageOfTotal)
                                .height(10.dp)
                                .background(color)
                        )
                    }
                }
            }

            Spacer(Modifier.height(Space.s))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categorySpending.take(3).forEach { item ->
                    val defaultCatColor = runCatching {
                        Color(item.category.colorHex.toColorInt())
                    }.getOrDefault(colors.primary)
                    val catColor = com.example.ui.theme.resolveCategoryColor(item.category.name, defaultCatColor, themeOverrides)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Text(
                                text = item.category.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val pct = (item.percentageOfTotal * 100).toInt()
                            Text(
                                text = "($pct%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }

                        Text(
                            text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(item.spentPaisa),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                    }
                }
            }
        }

        // Category Budget Limits & Threshold Alerts
        if (paceSummary != null && paceSummary.alerts.isNotEmpty()) {
            if (categorySpending.isNotEmpty()) {
                Spacer(Modifier.height(Space.m))
                HorizontalDivider(color = colors.outline.copy(alpha = 0.4f))
                Spacer(Modifier.height(Space.s))
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                paceSummary.alerts.take(4).forEach { alert ->
                    val item = alert.budget
                    val fraction = alert.ratio.coerceIn(0f, 1f)
                    val isOver = alert.status == BudgetAlertStatus.EXCEEDED
                    val isWarn = alert.status == BudgetAlertStatus.APPROACHING
                    val barColor = when (alert.status) {
                        BudgetAlertStatus.EXCEEDED -> colors.danger
                        BudgetAlertStatus.APPROACHING -> colors.warning
                        BudgetAlertStatus.ON_TRACK -> colors.primary
                    }
                    val diffPaisa = kotlin.math.abs(alert.remainingPaisa)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.s))
                            .then(
                                if (onUpdateBudgetCap != null) {
                                    Modifier
                                        .clickable {
                                            editingTarget = BudgetEditTarget(
                                                category = item.category,
                                                spentPaisa = item.spentPaisa,
                                                currentLimitPaisa = item.limitPaisa
                                            )
                                        }
                                        .heightIn(min = Sizes.minTouch)
                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                } else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.s),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.category.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (onUpdateBudgetCap != null) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit ${item.category.name} budget cap",
                                        tint = colors.inkSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                val envelope = remember(item.category.id, categoryBudgets, item.limitPaisa, currentMonthKey) {
                                    BudgetEnvelopeCalculator.resolveEnvelope(
                                        categoryId = item.category.id,
                                        fallbackCategoryLimitPaisa = item.limitPaisa,
                                        budgets = categoryBudgets,
                                        targetMonthKey = currentMonthKey
                                    )
                                }
                                if (envelope != null && envelope.carryoverPaisa > 0L) {
                                    Surface(
                                        shape = RoundedCornerShape(Radius.pill),
                                        color = colors.income.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (privacyMode) "Rollover" else stringResource(
                                                R.string.budget_carryover_chip,
                                                PkrFormatter.format(envelope.carryoverPaisa)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.income,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (isWarn || isOver) {
                                    Surface(
                                        shape = RoundedCornerShape(Radius.pill),
                                        color = barColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "${(alert.ratio * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = barColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOver || isWarn) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = barColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                val diffText = if (privacyMode) "Rs. ••••" else PkrFormatter.format(diffPaisa)
                                Text(
                                    text = if (isOver) "$diffText over" else "$diffText left",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = barColor
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        GlassProgress(
                            progress = fraction,
                            indicatorColor = barColor,
                            height = 6.dp
                        )
                    }
                }
            }
        }

        if (onUpdateBudgetCap != null && unbudgetedTop.isNotEmpty()) {
            Spacer(Modifier.height(Space.m))
            HorizontalDivider(color = colors.outline.copy(alpha = 0.4f))
            Spacer(Modifier.height(Space.s))
            Text(
                text = "Set monthly cap for top categories",
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary
            )
            Spacer(Modifier.height(Space.xs))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                unbudgetedTop.forEach { catItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.s))
                            .clickable {
                                editingTarget = BudgetEditTarget(
                                    category = catItem.category,
                                    spentPaisa = catItem.spentPaisa,
                                    currentLimitPaisa = null
                                )
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = catItem.category.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = colors.ink
                            )
                            Text(
                                text = if (privacyMode) "Spent: Rs. ••••" else "Spent: ${PkrFormatter.format(catItem.spentPaisa)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = colors.primaryContainer,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("set_cap_category_${catItem.category.id}")
                        ) {
                            Text(
                                text = "+ Set Cap",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val activeTarget = editingTarget
    if (activeTarget != null && onUpdateBudgetCap != null) {
        val existingEnvelope = remember(activeTarget.category.id, categoryBudgets, currentMonthKey) {
            BudgetEnvelopeCalculator.resolveEnvelope(
                categoryId = activeTarget.category.id,
                fallbackCategoryLimitPaisa = activeTarget.currentLimitPaisa,
                budgets = categoryBudgets,
                targetMonthKey = currentMonthKey
            )
        }
        val suggestedRupees = (existingEnvelope?.baseLimitPaisa ?: activeTarget.currentLimitPaisa)?.let { (it / 100L).toString() }
            ?: if (activeTarget.spentPaisa >= 100L) (activeTarget.spentPaisa / 100L).toString() else ""
        var amountInput by remember(activeTarget.category.id, activeTarget.currentLimitPaisa) {
            mutableStateOf(suggestedRupees)
        }
        var rolloverEnabled by remember(activeTarget.category.id, existingEnvelope?.rolloverEnabled) {
            mutableStateOf(existingEnvelope?.rolloverEnabled ?: false)
        }
        var applyThisMonthOnly by remember(activeTarget.category.id, existingEnvelope?.isMonthOverride) {
            mutableStateOf(existingEnvelope?.isMonthOverride ?: false)
        }
        var validationError by remember(activeTarget.category.id) { mutableStateOf<String?>(null) }

        GlassDialog(
            onDismissRequest = { editingTarget = null },
            title = "Monthly Cap · ${activeTarget.category.name}",
            subtitle = "Spent so far: ${PkrFormatter.format(activeTarget.spentPaisa)}",
            actions = {
                TextButton(
                    onClick = { editingTarget = null },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text(stringResource(R.string.action_cancel), color = colors.inkSecondary)
                }
                GlassButton(
                    onClick = {
                        val parsed = PkrFormatter.parsePaisa(amountInput)
                        if (parsed == null || parsed <= 0L) {
                            validationError = "Enter a cap greater than Rs. 0"
                        } else {
                            if (onSaveBudgetEnvelope != null) {
                                val targetMonthKey = if (applyThisMonthOnly) currentMonthKey else "*"
                                onSaveBudgetEnvelope(
                                    activeTarget.category.id,
                                    targetMonthKey,
                                    parsed,
                                    rolloverEnabled,
                                    if (rolloverEnabled) (existingEnvelope?.carryoverPaisa ?: 0L) else 0L
                                )
                            }
                            onUpdateBudgetCap(activeTarget.category, parsed)
                            editingTarget = null
                        }
                    },
                    variant = GlassButtonVariant.Primary,
                    testTag = "save_budget_cap_button"
                ) {
                    Text("Save Cap")
                }
            }
        ) {
            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                    validationError = null
                },
                label = { Text("Monthly limit (Rs.)") },
                singleLine = true,
                isError = validationError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("budget_cap_input")
            )
            validationError?.let { InlineErrorText(it) }
            if (onSaveBudgetEnvelope != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.budget_rollover_label),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink
                        )
                        Text(
                            text = stringResource(R.string.budget_rollover_sub),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                    Switch(
                        checked = rolloverEnabled,
                        onCheckedChange = { rolloverEnabled = it },
                        colors = hisaabSwitchColors(),
                        modifier = Modifier.testTag("budget_rollover_switch")
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.budget_override_chip),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink
                        )
                        Text(
                            text = "Apply only to $currentMonthKey",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                    Switch(
                        checked = applyThisMonthOnly,
                        onCheckedChange = { applyThisMonthOnly = it },
                        colors = hisaabSwitchColors(),
                        modifier = Modifier.testTag("budget_month_override_switch")
                    )
                }
            }
            if (activeTarget.currentLimitPaisa != null) {
                TextButton(
                    onClick = {
                        onUpdateBudgetCap(activeTarget.category, null)
                        editingTarget = null
                    },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Remove Cap", color = colors.error)
                }
            }
        }
    }

    if (showRebalanceDialog && onRebalanceBudgets != null) {
        RebalanceEnvelopeDialog(
            budgets = budgets,
            onConfirm = { source, target, shiftPaisa ->
                onRebalanceBudgets(source, target, shiftPaisa)
                showRebalanceDialog = false
            },
            onDismiss = { showRebalanceDialog = false }
        )
    }
}
