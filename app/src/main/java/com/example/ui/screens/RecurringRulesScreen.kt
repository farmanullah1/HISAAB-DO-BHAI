package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.AddRecurringRuleDialog
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun RecurringRulesScreen(
    rules: List<RecurringRuleEntity>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    highlightRuleId: Long? = null,
    onAddRule: (
        title: String,
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long,
        frequency: RecurringFrequency,
        startDateEpochMs: Long,
        note: String
    ) -> Unit,
    onUpdateRule: (RecurringRuleEntity) -> Unit,
    onToggleActive: (RecurringRuleEntity) -> Unit,
    onDeleteRule: (RecurringRuleEntity) -> Unit,
    onLogNow: (RecurringRuleEntity) -> Unit = {},
    onNavigateBack: () -> Unit,
    driftThresholdPercent: Int = 15,
    onSelectDriftThreshold: ((Int) -> Unit)? = null,
    categoryDriftThresholds: Map<Long, Int> = emptyMap(),
    onSetCategoryDriftThreshold: ((categoryId: Long, percent: Int?) -> Unit)? = null,
    priceLogs: List<com.example.data.model.SubscriptionPriceLogEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }
    var historyRuleId by remember { mutableStateOf<Long?>(null) }
    var showAllHistory by remember { mutableStateOf(false) }
    val subscriptionSummary = remember(rules, priceLogs) {
        com.example.core.finance.SubscriptionAnalyticsEngine.summarize(rules, priceLogs)
    }
    val logsByRuleId = remember(priceLogs) { priceLogs.groupBy { it.recurringRuleId } }
    val rulesById = remember(rules) { rules.associateBy { it.id } }

    val accountNames = remember(accounts) { accounts.associate { it.id to it.name } }
    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }
    val activeRules = remember(rules) { rules.filter { it.isActive } }
    val pausedRules = remember(rules) { rules.filterNot { it.isActive } }
    val orderedRules = remember(activeRules, pausedRules) { activeRules + pausedRules }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = stringResource(R.string.recurring_screen_title),
                subtitle = "${activeRules.size} active · ${pausedRules.size} paused",
                onBack = onNavigateBack,
                backTestTag = "recurring_back_button"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.testTag("recurring_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.recurring_add_rule))
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (orderedRules.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Repeat,
                    title = stringResource(R.string.recurring_empty_title),
                    body = stringResource(R.string.recurring_empty_body),
                    actionLabel = stringResource(R.string.recurring_add_rule),
                    illustrationRes = R.drawable.img_empty_liquid_gold_1798366510551,
                    onAction = { showAddDialog = true },
                    actionTestTag = "recurring_empty_add_button"
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = Sizes.maxFormWidth)
                        .testTag("recurring_rules_list"),
                    contentPadding = PaddingValues(
                        start = Space.l,
                        end = Space.l,
                        top = Space.m,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(Space.m)
                ) {
                    item(key = "subscription_annual_summary") {
                        com.example.ui.components.SubscriptionAnalyticsCard(
                            summary = subscriptionSummary,
                            onOpenAllLogs = { showAllHistory = true }
                        )
                    }
                    if (onSelectDriftThreshold != null) {
                        item(key = "drift_threshold_presets") {
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = HisaabTheme.glass.subtleFill,
                                border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recurring_drift_threshold_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
                                    verticalArrangement = Arrangement.spacedBy(Space.xs)
                                ) {
                                    Text(
                                        text = "CSV Bill Drift Alert Threshold",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Flag imported bills that jump above budgeted amount by at least $driftThresholdPercent%.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Space.xs)
                                    ) {
                                        listOf(5, 10, 15, 25).forEach { pct ->
                                            val selected = driftThresholdPercent == pct
                                            Surface(
                                                shape = RoundedCornerShape(Radius.pill),
                                                color = if (selected) colors.primaryContainer else HisaabTheme.glass.cardFill,
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) colors.primary else HisaabTheme.glass.borderEdge
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = Sizes.minTouch)
                                                    .clip(RoundedCornerShape(Radius.pill))
                                                    .clickable { onSelectDriftThreshold(pct) }
                                                    .testTag("recurring_drift_preset_$pct")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "$pct%",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(orderedRules, key = { it.id }) { rule ->
                        val isHighlighted = highlightRuleId != null && rule.id == highlightRuleId
                        val isIncome = rule.type == TransactionType.INCOME
                        val accent = if (isIncome) colors.income else colors.expense
                        val nextDate = remember(rule.nextDueEpochMs) {
                            Instant.ofEpochMilli(rule.nextDueEpochMs)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                                .format(dateFmt)
                        }
                        Surface(
                            shape = RoundedCornerShape(Radius.l),
                            color = if (isHighlighted) {
                                colors.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                HisaabTheme.glass.cardFill
                            },
                            border = BorderStroke(
                                width = if (isHighlighted) 2.dp else 1.dp,
                                color = if (isHighlighted) colors.primary else HisaabTheme.glass.borderEdge
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recurring_rule_card_${rule.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Space.m),
                                verticalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Space.xs)
                                        ) {
                                            Text(
                                                text = rule.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (rule.isActive) colors.ink else colors.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!rule.isActive) {
                                                Surface(
                                                    shape = RoundedCornerShape(Radius.pill),
                                                    color = colors.warning.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "Paused",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.warning,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        val walletName = accountNames[rule.accountId] ?: "Wallet"
                                        val catName = categoryNames[rule.categoryId] ?: "Category"
                                        Text(
                                            text = "${rule.frequency.name.lowercase().replaceFirstChar { it.uppercase() }} · Next $nextDate · $walletName · $catName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkSecondary
                                        )
                                        if (rule.note.isNotBlank()) {
                                            Text(
                                                text = rule.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!isIncome && onSetCategoryDriftThreshold != null) {
                                            val catOverride = categoryDriftThresholds[rule.categoryId]
                                            val cycleOrder = listOf<Int?>(null, 5, 10, 15, 25)
                                            val nextThreshold = cycleOrder[(cycleOrder.indexOf(catOverride) + 1) % cycleOrder.size]
                                            Spacer(Modifier.height(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(Radius.pill),
                                                color = if (catOverride != null) colors.primaryContainer else HisaabTheme.glass.subtleFill,
                                                border = BorderStroke(
                                                    width = if (catOverride != null) 1.5.dp else 1.dp,
                                                    color = if (catOverride != null) colors.primary else HisaabTheme.glass.borderEdge
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = Sizes.minTouch)
                                                    .clip(RoundedCornerShape(Radius.pill))
                                                    .clickable { onSetCategoryDriftThreshold(rule.categoryId, nextThreshold) }
                                                    .testTag("recurring_cat_drift_${rule.id}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                ) {
                                                    Text(
                                                        text = if (catOverride != null) "Drift: $catOverride% ($catName)" else "Drift: Default $driftThresholdPercent%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (catOverride != null) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (catOverride != null) colors.onPrimaryContainer else colors.inkSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(Space.s))
                                    Text(
                                        text = (if (isIncome) "+" else "−") + PkrFormatter.formatPaisa(rule.amountPaisa),
                                        style = AmountStyle.row,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rule.isActive) accent else colors.inkSecondary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                                        GlassButton(
                                            onClick = { onToggleActive(rule) },
                                            variant = GlassButtonVariant.Tonal,
                                            testTag = "recurring_toggle_${rule.id}"
                                        ) {
                                            Icon(
                                                imageVector = if (rule.isActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(
                                                    if (rule.isActive) R.string.recurring_pause else R.string.recurring_resume
                                                )
                                            )
                                        }
                                        if (rule.isActive) {
                                            GlassButton(
                                                onClick = { onLogNow(rule) },
                                                variant = GlassButtonVariant.Primary,
                                                testTag = "recurring_log_${rule.id}"
                                            ) {
                                                Text(stringResource(R.string.recurring_log_now))
                                            }
                                        }
                                    }
                                    Row {
                                        val ruleLogs = logsByRuleId[rule.id].orEmpty()
                                        if (ruleLogs.isNotEmpty()) {
                                            TextButton(
                                                onClick = { historyRuleId = rule.id },
                                                modifier = Modifier
                                                    .heightIn(min = Sizes.minTouch)
                                                    .testTag("recurring_history_${rule.id}")
                                            ) {
                                                Text(
                                                    text = "${ruleLogs.size} change${if (ruleLogs.size == 1) "" else "s"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { editingRule = rule },
                                            modifier = Modifier.size(Sizes.minTouch)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit rule",
                                                tint = colors.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteRule(rule) },
                                            modifier = Modifier.size(Sizes.minTouch)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete rule",
                                                tint = colors.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddRecurringRuleDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showAddDialog = false },
            onSave = { title, type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note ->
                onAddRule(title, type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note)
                showAddDialog = false
            }
        )
    }

    editingRule?.let { rule ->
        AddRecurringRuleDialog(
            accounts = accounts,
            categories = categories,
            editingRule = rule,
            onDismiss = { editingRule = null },
            onSave = { title, type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note ->
                onUpdateRule(
                    rule.copy(
                        title = title,
                        type = type,
                        amountPaisa = amountPaisa,
                        accountId = accountId,
                        categoryId = categoryId,
                        frequency = frequency,
                        nextDueEpochMs = startDateEpochMs,
                        note = note
                    )
                )
                editingRule = null
            }
        )
    }

    if (showAllHistory) {
        com.example.ui.components.PriceHikeHistoryDialog(
            title = "All Price Changes",
            logs = priceLogs,
            rulesById = rulesById,
            onDismiss = { showAllHistory = false }
        )
    }

    historyRuleId?.let { ruleId ->
        val ruleTitle = rulesById[ruleId]?.title ?: "Recurring Bill"
        com.example.ui.components.PriceHikeHistoryDialog(
            title = "$ruleTitle · Price History",
            logs = logsByRuleId[ruleId].orEmpty(),
            rulesById = rulesById,
            onDismiss = { historyRuleId = null }
        )
    }
}
