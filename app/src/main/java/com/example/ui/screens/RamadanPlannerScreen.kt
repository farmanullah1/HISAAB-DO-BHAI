package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.money.AmountParseResult
import com.example.core.money.Money
import com.example.core.prayer.FitranaCalculator
import com.example.data.model.FitranaCommodity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.QadaPrayerType
import com.example.data.model.RamadanPlanEntity
import com.example.ui.components.GlassTopBar
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

@Composable
fun RamadanPlannerScreen(
    ramadanPlans: List<RamadanPlanEntity>,
    qadaLogs: List<QadaPrayerLogEntity>,
    onSaveRamadanPlan: (RamadanPlanEntity) -> Unit,
    onLogQadaDelta: (QadaPrayerType, Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = LocalMoneyFormat.current

    val currentHijriYear = remember {
        runCatching { HijrahDate.from(LocalDate.now()).get(ChronoField.YEAR) }.getOrDefault(1448)
    }
    val existingPlan = remember(ramadanPlans, currentHijriYear) {
        ramadanPlans.firstOrNull { it.hijriYear == currentHijriYear }
    }
    val daysUntil = remember { FitranaCalculator.daysUntilRamadan() }
    val isRamadanNow = remember { FitranaCalculator.isRamadan() }
    val qadaCounts = remember(qadaLogs) { FitranaCalculator.aggregateQadaCounts(qadaLogs) }

    var headcount by remember(existingPlan) { mutableIntStateOf(existingPlan?.fitranaHeadcount ?: 1) }
    var commodity by remember(existingPlan) {
        mutableStateOf(FitranaCommodity.fromNameOrDefault(existingPlan?.fitranaCommodity))
    }
    var rateText by remember(existingPlan) {
        mutableStateOf(
            existingPlan?.fitranaRatePaisa?.takeIf { it > 0L }?.let { (it / 100L).toString() } ?: "300"
        )
    }
    var charityGoalText by remember(existingPlan) {
        mutableStateOf(
            existingPlan?.charityGoalPaisa?.takeIf { it > 0L }?.let { (it / 100L).toString() } ?: ""
        )
    }

    val ratePaisa = (Money.parse(rateText, allowZero = true) as? AmountParseResult.Success)?.paisa ?: 0L
    val totalFitrana = FitranaCalculator.totalFitranaPaisa(headcount, ratePaisa)

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("ramadan_planner_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.ramadan_title),
                subtitle = stringResource(R.string.ramadan_subtitle, currentHijriYear),
                onBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            // Countdown Hero
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hisaabGlass(shape = RoundedCornerShape(Radius.l), variant = GlassVariant.Hero)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.NightlightRound, contentDescription = null, tint = colors.primary, modifier = Modifier.size(36.dp))
                    Column {
                        Text(
                            text = if (isRamadanNow) {
                                stringResource(R.string.ramadan_active_now)
                            } else {
                                stringResource(R.string.ramadan_days_left, daysUntil)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Text(
                            text = "Hijri Year $currentHijriYear AH",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            // Fitrana & Charity Goal Planner
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hisaabGlass(shape = RoundedCornerShape(Radius.l), variant = GlassVariant.Card)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.fitrana_calculator_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FitranaCommodity.entries.forEach { item ->
                            val selected = commodity == item
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .clickable { commodity = item }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.fitrana_household_count), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { if (headcount > 1) headcount-- }) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease")
                            }
                            Text("$headcount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                            IconButton(onClick = { headcount = (headcount + 1).coerceAtMost(30) }) {
                                Icon(Icons.Default.Add, contentDescription = "Increase")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text(stringResource(R.string.fitrana_rate_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = charityGoalText,
                        onValueChange = { charityGoalText = it },
                        label = { Text(stringResource(R.string.ramadan_charity_goal_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = colors.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.fitrana_total_label), style = MaterialTheme.typography.labelLarge, color = colors.onPrimaryContainer)
                            Text(moneyFmt.format(totalFitrana), style = AmountStyle.small, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                        }
                    }

                    Button(
                        onClick = {
                            val goalPaisa = (Money.parse(charityGoalText, allowZero = true) as? AmountParseResult.Success)?.paisa ?: 0L
                            onSaveRamadanPlan(
                                RamadanPlanEntity(
                                    id = existingPlan?.id ?: 0L,
                                    hijriYear = currentHijriYear,
                                    charityGoalPaisa = goalPaisa,
                                    fitranaHeadcount = headcount,
                                    fitranaRatePaisa = ratePaisa,
                                    fitranaCommodity = commodity.name
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.minTouch)
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }

            // Qada Missed Prayer Tracker
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hisaabGlass(shape = RoundedCornerShape(Radius.l), variant = GlassVariant.Card)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.qada_tracker_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = stringResource(R.string.qada_tracker_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )

                    QadaPrayerType.entries.forEach { prayer ->
                        val count = qadaCounts[prayer] ?: 0
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = glass.subtleFill,
                            border = BorderStroke(1.dp, glass.borderEdge),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = prayer.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (count > 0) onLogQadaDelta(prayer, -1) },
                                        enabled = count > 0
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Mark prayed")
                                    }
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (count > 0) colors.warning else colors.income,
                                        modifier = Modifier.width(36.dp)
                                    )
                                    IconButton(onClick = { onLogQadaDelta(prayer, 1) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Add missed")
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
