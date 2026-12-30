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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.core.export.SnapshotArchiveEntry
import com.example.core.export.SnapshotComparator
import com.example.core.money.PkrFormatter
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

/**
 * Detail and side-by-side comparison dialog for archived `snapshot_YYYY-MM.json` files.
 */
@Composable
fun SnapshotCompareDialog(
    selectedEntry: SnapshotArchiveEntry,
    allEntries: List<SnapshotArchiveEntry>,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val baseData = remember(selectedEntry) { SnapshotComparator.loadSnapshotData(selectedEntry.file) }
    val otherEntries = remember(allEntries, selectedEntry) {
        allEntries.filter { it.period != selectedEntry.period }
    }
    var compareEntry by remember(otherEntries) { mutableStateOf(otherEntries.firstOrNull()) }
    var compareMenuOpen by remember { mutableStateOf(false) }
    val compareData = remember(compareEntry) { compareEntry?.let { SnapshotComparator.loadSnapshotData(it.file) } }
    val diff = remember(baseData, compareData) {
        if (baseData != null && compareData != null) SnapshotComparator.compare(baseData, compareData) else null
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Snapshot ${selectedEntry.period}",
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet,
                testTag = "snapshot_compare_close_button"
            ) {
                Text("Close", color = colors.inkSecondary)
            }
        }
    ) {
        if (baseData == null) {
            Text(
                text = "Could not read snapshot file details.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.error
            )
            return@GlassDialog
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = HisaabTheme.glass.subtleFill,
                border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Income", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Text(PkrFormatter.formatPaisa(baseData.incomePaisa), fontWeight = FontWeight.SemiBold, color = colors.income)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expense", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Text(PkrFormatter.formatPaisa(baseData.expensePaisa), fontWeight = FontWeight.SemiBold, color = colors.expense)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net (${baseData.transactionCount} txns)", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Text(PkrFormatter.formatPaisa(baseData.netPaisa), fontWeight = FontWeight.Bold, color = colors.ink)
                    }
                }
            }

            if (otherEntries.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COMPARE WITH",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Surface(
                        onClick = { compareMenuOpen = true },
                        shape = RoundedCornerShape(Radius.pill),
                        color = colors.primaryContainer,
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = compareEntry?.period ?: "Select",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer
                            )
                        }
                        DropdownMenu(
                            expanded = compareMenuOpen,
                            onDismissRequest = { compareMenuOpen = false }
                        ) {
                            otherEntries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.period) },
                                    onClick = {
                                        haptics?.tick()
                                        compareEntry = option
                                        compareMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (diff != null) {
                Surface(
                    shape = RoundedCornerShape(Radius.m),
                    color = colors.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${diff.basePeriod} vs ${diff.comparePeriod}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        DeltaRow("Income Δ", diff.incomeDeltaPaisa, positiveIsGood = true)
                        DeltaRow("Expense Δ", diff.expenseDeltaPaisa, positiveIsGood = false)
                        DeltaRow("Net Δ", diff.netDeltaPaisa, positiveIsGood = true)
                    }
                }

                if (diff.categoryDeltas.isNotEmpty()) {
                    Text(
                        text = "TOP CATEGORY DELTAS",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(diff.categoryDeltas.take(6), key = { it.categoryName }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.categoryName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                val sign = if (item.deltaPaisa > 0L) "+" else ""
                                Text(
                                    text = "$sign${PkrFormatter.formatPaisa(item.deltaPaisa)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (item.deltaPaisa <= 0L) colors.income else colors.expense
                                )
                            }
                        }
                    }
                }
            } else if (baseData.topCategories.isNotEmpty()) {
                Spacer(Modifier.height(Space.xs))
                Text(
                    text = "TOP CATEGORIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                baseData.topCategories.forEach { cat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cat.name, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                        Text(PkrFormatter.formatPaisa(cat.spentPaisa), style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaRow(label: String, deltaPaisa: Long, positiveIsGood: Boolean) {
    val colors = HisaabTheme.colors
    val sign = if (deltaPaisa > 0L) "+" else ""
    val tint = when {
        deltaPaisa == 0L -> colors.inkSecondary
        (deltaPaisa > 0L) == positiveIsGood -> colors.income
        else -> colors.expense
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        Text("$sign${PkrFormatter.formatPaisa(deltaPaisa)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tint)
    }
}
