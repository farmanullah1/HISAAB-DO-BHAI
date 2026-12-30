package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.AutoCategoryMatcher
import com.example.data.model.AutoCategoryRuleEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.TransactionType
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

/**
 * Compact dialog for managing unified offline CSV & bank SMS auto-categorization rules.
 */
@Composable
fun SmartRulesDialog(
    rules: List<AutoCategoryRuleEntity>,
    categories: List<CategoryEntity>,
    prefillPattern: String = "",
    prefillCategoryId: Long? = null,
    prefillType: String = AutoCategoryRuleEntity.TYPE_EXPENSE,
    onDismiss: () -> Unit,
    onSaveRule: (
        merchantPattern: String,
        matchMode: String,
        categoryId: Long,
        transactionType: String,
        priority: Int
    ) -> Unit,
    onToggleEnabled: (AutoCategoryRuleEntity, Boolean) -> Unit,
    onAdjustPriority: (AutoCategoryRuleEntity, Int) -> Unit,
    onDeleteRule: (AutoCategoryRuleEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current

    var pattern by remember(prefillPattern) { mutableStateOf(prefillPattern) }
    var matchMode by remember { mutableStateOf(AutoCategoryRuleEntity.MATCH_CONTAINS) }
    var txType by remember(prefillType) { mutableStateOf(prefillType) }
    val matchingCategories = remember(categories, txType) {
        val target = if (txType == AutoCategoryRuleEntity.TYPE_INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        categories.filter { it.type == target }
    }
    var selectedCategoryId by remember(matchingCategories, prefillCategoryId) {
        mutableStateOf(
            prefillCategoryId?.takeIf { id -> matchingCategories.any { it.id == id } }
                ?: matchingCategories.firstOrNull()?.id
                ?: 0L
        )
    }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var testInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }
    val testMatch = remember(testInput, txType, rules) {
        if (testInput.isBlank()) null
        else {
            val type = if (txType == AutoCategoryRuleEntity.TYPE_INCOME) TransactionType.INCOME else TransactionType.EXPENSE
            AutoCategoryMatcher.match(testInput, type, rules)
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Smart Categorization Rules",
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet,
                testTag = "smart_rules_close_button"
            ) {
                Text("Done", color = colors.inkSecondary)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Shared by CSV & bank SMS imports (100% offline)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }

            OutlinedTextField(
                value = pattern,
                onValueChange = {
                    pattern = it
                    errorText = null
                },
                label = { Text("Merchant keyword") },
                placeholder = { Text("e.g. Imtiaz, Careem, KE") },
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_rule_pattern_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                AutoCategoryRuleEntity.ALL_MATCH_MODES.forEach { mode ->
                    val label = when (mode) {
                        AutoCategoryRuleEntity.MATCH_STARTS_WITH -> "Starts with"
                        AutoCategoryRuleEntity.MATCH_EXACT -> "Exact"
                        else -> "Contains"
                    }
                    val selected = matchMode == mode
                    Surface(
                        onClick = {
                            haptics?.tick()
                            matchMode = mode
                        },
                        shape = RoundedCornerShape(Radius.pill),
                        color = if (selected) colors.primaryContainer else HisaabTheme.glass.subtleFill,
                        border = BorderStroke(1.dp, if (selected) colors.primary else HisaabTheme.glass.borderEdge),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = Space.xs)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onPrimaryContainer else colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val selectedCatName = matchingCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: "Category"
                Surface(
                    onClick = { showCategoryMenu = true },
                    shape = RoundedCornerShape(Radius.m),
                    color = HisaabTheme.glass.subtleFill,
                    border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("smart_rule_category_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = selectedCatName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        matchingCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    showCategoryMenu = false
                                    errorText = null
                                }
                            )
                        }
                    }
                }

                GlassButton(
                    onClick = {
                        val clean = pattern.trim()
                        if (clean.isEmpty()) {
                            errorText = "Enter a merchant keyword."
                            haptics?.reject()
                        } else if (selectedCategoryId <= 0L) {
                            errorText = "Select a category."
                            haptics?.reject()
                        } else {
                            haptics?.confirm()
                            val nextPriority = (rules.maxOfOrNull { it.priority } ?: 90) + 10
                            onSaveRule(clean, matchMode, selectedCategoryId, txType, nextPriority.coerceAtMost(999))
                            pattern = ""
                            errorText = null
                        }
                    },
                    variant = GlassButtonVariant.Primary,
                    testTag = "smart_rule_add_button"
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                listOf(AutoCategoryRuleEntity.TYPE_EXPENSE to "Expense", AutoCategoryRuleEntity.TYPE_INCOME to "Income").forEach { (typeKey, label) ->
                    val active = txType == typeKey
                    OutlinedButton(
                        onClick = {
                            haptics?.tick()
                            txType = typeKey
                        },
                        shape = RoundedCornerShape(Radius.pill),
                        border = BorderStroke(1.dp, if (active) colors.primary else colors.outline),
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.primary else colors.inkSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            InlineErrorText(error = errorText)

            OutlinedTextField(
                value = testInput,
                onValueChange = { testInput = it },
                label = { Text("Test merchant description") },
                placeholder = { Text("Preview which rule matches") },
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_rule_test_input")
            )
            if (testInput.isNotBlank()) {
                val matchText = if (testMatch != null) {
                    "Matches \"${testMatch.rule.merchantPattern}\" → ${categoryNames[testMatch.categoryId] ?: "Category"}"
                } else {
                    "No active rule matches this description."
                }
                Text(
                    text = matchText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (testMatch != null) colors.income else colors.inkSecondary,
                    fontWeight = if (testMatch != null) FontWeight.SemiBold else FontWeight.Normal
                )
            }

            Spacer(Modifier.height(Space.xs))

            if (rules.isEmpty()) {
                Text(
                    text = "No smart rules yet. Add keywords above or tap “Always categorize like this” in Ledger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    items(rules, key = { it.id }) { rule ->
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = HisaabTheme.glass.subtleFill,
                            border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_rule_row_${rule.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Space.s, vertical = Space.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.merchantPattern,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${rule.matchMode.replace('_', ' ')} → ${categoryNames[rule.categoryId] ?: "Category"} · P${rule.priority}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics?.tick()
                                        onAdjustPriority(rule, (rule.priority - 10).coerceAtLeast(1))
                                    },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Higher priority", tint = colors.inkSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        haptics?.tick()
                                        onAdjustPriority(rule, (rule.priority + 10).coerceAtMost(999))
                                    },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Lower priority", tint = colors.inkSecondary, modifier = Modifier.size(16.dp))
                                }
                                Switch(
                                    checked = rule.isEnabled,
                                    onCheckedChange = {
                                        haptics?.tick()
                                        onToggleEnabled(rule, it)
                                    }
                                )
                                IconButton(
                                    onClick = {
                                        haptics?.tick()
                                        onDeleteRule(rule)
                                    },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete rule", tint = colors.expense, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
