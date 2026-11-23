package com.example.ui.charts

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.KarzSummary
import com.example.data.model.MonthlySummary
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.theme.HisaabTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ANALYTICS_WEEK_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.US)

private val ANALYTICS_PALETTE = listOf(
    Color(0xFFE07A5F), Color(0xFF81B29A), Color(0xFFF2CC8F),
    Color(0xFF5B8DEF), Color(0xFF9B5DE5), Color(0xFFE76F51),
    Color(0xFF2A9D8F), Color(0xFFF4A261), Color(0xFF6BA88A)
)

private data class ClayAnalyticsComputed(
    val categorySlices: List<ChartSlice> = emptyList(),
    val totalWindowExpense: Long = 0L,
    val barGroups: List<BarGroup> = emptyList()
)

enum class AnalyticsWindow(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Time")
}

@Composable
fun ClayAnalyticsSection(
    transactions: List<TransactionItem>,
    monthlySummary: MonthlySummary,
    karzSummary: KarzSummary?,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    var selectedWindow by remember { mutableStateOf(AnalyticsWindow.THIS_MONTH) }

    val computed by produceState(
        initialValue = ClayAnalyticsComputed(),
        key1 = transactions,
        key2 = selectedWindow
    ) {
        value = withContext(Dispatchers.Default) {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val nowMs = System.currentTimeMillis()
            val startOfMonthMs = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val thirtyDaysAgoMs = today.minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()

            val activeTransactions = transactions.filter { it.transaction.voidedAtEpochMs == null }
            val filteredTransactions = when (selectedWindow) {
                AnalyticsWindow.THIS_MONTH -> activeTransactions.filter { it.transaction.dateEpochMs >= startOfMonthMs }
                AnalyticsWindow.LAST_30_DAYS -> activeTransactions.filter { it.transaction.dateEpochMs >= thirtyDaysAgoMs }
                AnalyticsWindow.ALL_TIME -> activeTransactions
            }

            val expenseByCategory = filteredTransactions
                .filter { it.transaction.type == TransactionType.EXPENSE }
                .groupBy { it.categoryName ?: "Other" }

            val categorySlices = expenseByCategory.entries.mapIndexed { index, entry ->
                val total = entry.value.sumOf { it.transaction.amountPaisa }
                val color = try {
                    val hex = entry.value.firstOrNull()?.categoryColorHex
                    if (hex != null && hex.startsWith("#")) Color(android.graphics.Color.parseColor(hex))
                    else ANALYTICS_PALETTE[index % ANALYTICS_PALETTE.size]
                } catch (_: Exception) {
                    ANALYTICS_PALETTE[index % ANALYTICS_PALETTE.size]
                }
                ChartSlice(
                    label = entry.key,
                    valuePaisa = total,
                    color = color
                )
            }.sortedByDescending { it.valuePaisa }

            val totalWindowExpense = categorySlices.sumOf { it.valuePaisa }

            val barGroups = (3 downTo 0).map { i ->
                val startDay = today.minusDays(((i + 1) * 7L) - 1L)
                val endDay = today.minusDays(i * 7L)
                val startMs = startDay.atStartOfDay(zone).toInstant().toEpochMilli()
                val endMs = if (i == 0) nowMs else endDay.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L

                var inc = 0L
                var exp = 0L
                for (item in filteredTransactions) {
                    val tx = item.transaction
                    if (tx.dateEpochMs in startMs..endMs) {
                        when (tx.type) {
                            TransactionType.INCOME -> inc += tx.amountPaisa
                            TransactionType.EXPENSE -> exp += tx.amountPaisa
                            else -> Unit
                        }
                    }
                }
                val startLabel = Instant.ofEpochMilli(startMs).atZone(zone).format(ANALYTICS_WEEK_DATE_FMT)
                BarGroup(
                    label = "W${4 - i} ($startLabel)",
                    incomePaisa = inc,
                    expensePaisa = exp
                )
            }

            ClayAnalyticsComputed(
                categorySlices = categorySlices,
                totalWindowExpense = totalWindowExpense,
                barGroups = barGroups
            )
        }
    }

    val categorySlices = computed.categorySlices
    val totalWindowExpense = computed.totalWindowExpense
    val barGroups = computed.barGroups

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("clay_analytics_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HisaabFilterRow(
            options = AnalyticsWindow.entries.map { window ->
                FilterPillOption(
                    value = window,
                    label = window.label,
                    testTag = "window_${window.name.lowercase()}"
                )
            },
            selectedValue = selectedWindow,
            onSelect = { selectedWindow = it },
            contentPadding = PaddingValues(0.dp)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(20.dp)),
            color = colors.surfaceRaised,
            contentColor = colors.ink,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "CATEGORY EXPENSE DISTRIBUTION",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Breakdown of spending by category",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (categorySlices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No expenses recorded in this period",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                } else {
                    ClayDonutChart(
                        slices = categorySlices,
                        totalExpensePaisa = totalWindowExpense
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(20.dp)),
            color = colors.surfaceRaised,
            contentColor = colors.ink,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "CASH FLOW TRENDS (INCOME VS EXPENSE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Weekly comparison of inflows vs outflows",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                ClayBarChart(barGroups = barGroups)
            }
        }

        KarzLiabilityGauge(karzSummary = karzSummary)
    }
}

