package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.finance.BudgetRebalanceValidator
import com.example.core.money.PkrFormatter
import com.example.data.model.BudgetProgressItem
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassProgress
import com.example.ui.components.InlineErrorText
import com.example.ui.components.LocalHaptics
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun RebalanceEnvelopeDialog(
    budgets: List<BudgetProgressItem>,
    onConfirm: (source: BudgetProgressItem, target: BudgetProgressItem, shiftPaisa: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val haptics = LocalHaptics.current

    val eligibleSources = remember(budgets) {
        budgets.filter { it.limitPaisa > it.spentPaisa }
    }
    var sourceId by remember(eligibleSources) { mutableStateOf(eligibleSources.firstOrNull()?.category?.id) }
    var targetId by remember(budgets, sourceId) {
        mutableStateOf(budgets.firstOrNull { it.category.id != sourceId }?.category?.id)
    }
    var amountText by remember { mutableStateOf("") }

    val source = budgets.firstOrNull { it.category.id == sourceId }
    val target = budgets.firstOrNull { it.category.id == targetId }
    val shiftPaisa = PkrFormatter.parsePaisa(amountText) ?: 0L
    val validation = if (source != null && target != null) {
        BudgetRebalanceValidator.validate(
            sourceCategoryId = source.category.id,
            targetCategoryId = target.category.id,
            sourceCurrentLimitPaisa = source.limitPaisa,
            sourceSpentPaisa = source.spentPaisa,
            targetCurrentLimitPaisa = target.limitPaisa,
            shiftAmountPaisa = shiftPaisa
        )
    } else null

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Rebalance Envelopes",
        actions = {
            GlassButton(onClick = onDismiss, variant = GlassButtonVariant.Quiet) {
                Text("Cancel")
            }
            GlassButton(
                onClick = {
                    if (source != null && target != null && validation?.isValid == true) {
                        haptics?.confirm()
                        onConfirm(source, target, shiftPaisa)
                    }
                },
                enabled = source != null && target != null && validation?.isValid == true,
                variant = GlassButtonVariant.Primary,
                testTag = "rebalance_confirm_btn"
            ) {
                Text("Move Funds")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            if (eligibleSources.isEmpty() || budgets.size < 2) {
                    Text(
                        text = "You need at least two budgeted categories and one with leftover funds to rebalance.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                } else {
                    Text("From (has leftover)", style = MaterialTheme.typography.labelLarge, color = colors.ink)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        eligibleSources.forEach { item ->
                            val selected = item.category.id == sourceId
                            val leftover = (item.limitPaisa - item.spentPaisa).coerceAtLeast(0L)
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) colors.primary else glass.borderEdge
                                ),
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .clickable {
                                        haptics?.tick()
                                        sourceId = item.category.id
                                        if (targetId == item.category.id) {
                                            targetId = budgets.firstOrNull { it.category.id != item.category.id }?.category?.id
                                        }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = item.category.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                    Text(
                                        text = "${PkrFormatter.format(leftover)} left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }

                    Text("To", style = MaterialTheme.typography.labelLarge, color = colors.ink)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        budgets.filter { it.category.id != sourceId }.forEach { item ->
                            val selected = item.category.id == targetId
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) colors.primary else glass.borderEdge
                                ),
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .clickable {
                                        haptics?.tick()
                                        targetId = item.category.id
                                    }
                            ) {
                                val targetDelta = item.limitPaisa - item.spentPaisa
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = item.category.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                    Text(
                                        text = if (targetDelta < 0L) {
                                            "Over ${PkrFormatter.format(-targetDelta)}"
                                        } else {
                                            "${PkrFormatter.format(targetDelta)} left"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (targetDelta < 0L) colors.error else colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount to move (Rs)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rebalance_amount_input")
                    )

                    if (source != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(25 to "25%", 50 to "50%", 100 to "Max").forEach { (pct, label) ->
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = glass.subtleFill,
                                    border = BorderStroke(1.dp, glass.borderEdge),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .clickable {
                                            haptics?.tick()
                                            val paisa = BudgetRebalanceValidator.fractionOfLeftover(
                                                source.limitPaisa,
                                                source.spentPaisa,
                                                pct
                                            )
                                            amountText = PkrFormatter.toDecimalString(paisa)
                                        }
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (validation != null && validation.isValid && source != null && target != null) {
                        val srcAfter = if (validation.sourceNewLimitPaisa > 0L) {
                            (source.spentPaisa.toFloat() / validation.sourceNewLimitPaisa.toFloat()).coerceIn(0f, 1f)
                        } else 1f
                        val dstAfter = if (validation.targetNewLimitPaisa > 0L) {
                            (target.spentPaisa.toFloat() / validation.targetNewLimitPaisa.toFloat()).coerceIn(0f, 1f)
                        } else 1f
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${source.category.name}: ${PkrFormatter.format(source.limitPaisa)} → ${PkrFormatter.format(validation.sourceNewLimitPaisa)}",
                                style = AmountStyle.small,
                                color = colors.inkSecondary
                            )
                            GlassProgress(progress = srcAfter, indicatorColor = colors.warning)
                            Text(
                                text = "${target.category.name}: ${PkrFormatter.format(target.limitPaisa)} → ${PkrFormatter.format(validation.targetNewLimitPaisa)}",
                                style = AmountStyle.small,
                                color = colors.inkSecondary
                            )
                            GlassProgress(progress = dstAfter, indicatorColor = colors.income)
                        }
                    } else if (shiftPaisa > 0L && validation?.errorMessage != null) {
                        InlineErrorText(validation.errorMessage)
                    }
                }
            }
    }
}
