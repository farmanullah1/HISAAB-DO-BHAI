package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.export.RamadanArchivePngRenderer
import com.example.core.export.RamadanSummaryCardData
import com.example.core.export.RamadanSummaryPngRenderer
import com.example.core.money.AmountParseResult
import com.example.core.money.Money
import com.example.core.prayer.FitranaCalculator
import com.example.data.model.FitranaCommodity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.QadaPrayerType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.RamadanPlanEntity
import com.example.ui.components.GlassTopBar
import com.example.ui.components.SanctuaryHeroBanner
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.LocalReduceMotion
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
    onNavigateBack: () -> Unit,
    ramadanDailyLogs: List<RamadanDailyLogEntity> = emptyList(),
    onUpsertDailyLog: (RamadanDailyLogEntity) -> Unit = {},
    onToggleKhatamJuz: (hijriYear: Int, juzNumber: Int) -> Unit = { _, _ -> },
    defaultPrivacyMode: Boolean = false
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = LocalMoneyFormat.current
    val context = LocalContext.current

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
    var showShareDialog by remember { mutableStateOf(false) }
    var showArchiveShareDialog by remember { mutableStateOf(false) }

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
                onBack = onNavigateBack,
                actions = {
                    IconButton(
                        onClick = { showShareDialog = true },
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("ramadan_share_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Ramadan summary card",
                            tint = colors.accent
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            // Unified Emerald Glass Sanctuary Hero
            item {
                SanctuaryHeroBanner(
                    imageRes = R.drawable.img_hero_ramadan_gold_1798366491928,
                    title = if (isRamadanNow) {
                        stringResource(R.string.ramadan_active_now)
                    } else {
                        pluralStringResource(R.plurals.ramadan_days_left, daysUntil, daysUntil)
                    },
                    subtitle = "Hijri Year $currentHijriYear AH · Fitrana & Qada Planner",
                    icon = Icons.Default.NightlightRound,
                    badgeLabel = "$currentHijriYear AH"
                )
            }

            // Tabbed 30-Day Checklist & Quran Khatam Tracker
            item {
                val reduceMotion = LocalReduceMotion.current
                var activeTab by remember { mutableIntStateOf(0) }
                var selectedDay by remember { mutableIntStateOf(1) }
                val yearLogs = remember(ramadanDailyLogs, currentHijriYear) {
                    ramadanDailyLogs.filter { it.hijriYear == currentHijriYear }.associateBy { it.dayOfMonth }
                }
                val fastedCount = remember(yearLogs) { yearLogs.values.count { it.fasted } }
                val taraweehCount = remember(yearLogs) { yearLogs.values.count { it.taraweeh } }
                val charityCount = remember(yearLogs) { yearLogs.values.count { it.charityDone } }
                val khatamMask = existingPlan?.khatamJuzMask ?: 0
                val completedJuzCount = remember(khatamMask) { Integer.bitCount(khatamMask and 0x3FFFFFFF) }
                val targetProgress = completedJuzCount / 30f
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(if (reduceMotion) 0 else 420),
                    label = "khatam_progress"
                )
                val goldColor = colors.accent

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hisaabGlass(shape = RoundedCornerShape(Radius.l), variant = GlassVariant.Card)
                        .padding(16.dp)
                        .testTag("ramadan_checklist_khatam_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("30-Day Checklist", "Khatam ($completedJuzCount/30)").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(Radius.pill),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .clickable { activeTab = idx }
                                    .testTag(if (idx == 0) "ramadan_tab_checklist" else "ramadan_tab_khatam")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                }
                            }
                        }
                    }

                    if (activeTab == 0) {
                        Text(
                            text = "Roza $fastedCount/30 · Taraweeh $taraweehCount/30 · Charity $charityCount/30",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..30).forEach { day ->
                                val log = yearLogs[day]
                                val anyDone = log != null && (log.fasted || log.taraweeh || log.charityDone)
                                val isSelected = selectedDay == day
                                Surface(
                                    shape = RoundedCornerShape(Radius.m),
                                    color = when {
                                        isSelected -> colors.primaryContainer
                                        anyDone -> colors.income.copy(alpha = 0.16f)
                                        else -> glass.subtleFill
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = when {
                                            isSelected -> colors.primary
                                            anyDone -> colors.income
                                            else -> glass.borderEdge
                                        }
                                    ),
                                    modifier = Modifier
                                        .size(Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.m))
                                        .clickable { selectedDay = day }
                                        .testTag("ramadan_day_$day")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$day",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected || anyDone) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.ink
                                        )
                                    }
                                }
                            }
                        }

                        val currentLog = yearLogs[selectedDay] ?: RamadanDailyLogEntity(
                            hijriYear = currentHijriYear,
                            dayOfMonth = selectedDay
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChecklistTogglePill(
                                label = "Roza",
                                checked = currentLog.fasted,
                                onToggle = { onUpsertDailyLog(currentLog.copy(fasted = !currentLog.fasted)) },
                                testTag = "ramadan_toggle_roza",
                                modifier = Modifier.weight(1f)
                            )
                            ChecklistTogglePill(
                                label = "Taraweeh",
                                checked = currentLog.taraweeh,
                                onToggle = { onUpsertDailyLog(currentLog.copy(taraweeh = !currentLog.taraweeh)) },
                                testTag = "ramadan_toggle_taraweeh",
                                modifier = Modifier.weight(1f)
                            )
                            ChecklistTogglePill(
                                label = "Charity",
                                checked = currentLog.charityDone,
                                onToggle = { onUpsertDailyLog(currentLog.copy(charityDone = !currentLog.charityDone)) },
                                testTag = "ramadan_toggle_charity",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(72.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val trackColor = glass.borderEdge
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        color = goldColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                Text(
                                    text = "$completedJuzCount/30",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (completedJuzCount == 30) "MashaAllah — Khatam Complete!" else "Quran Khatam Progress",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Tap any Juz (1–30) below to mark complete.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }

                        // 6 rows × 5 columns = 30 Juz buttons with >= 48dp touch target
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            (0 until 6).forEach { rowIdx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1..5).forEach { col ->
                                        val juz = rowIdx * 5 + col
                                        val done = (khatamMask and (1 shl (juz - 1))) != 0
                                        Surface(
                                            shape = RoundedCornerShape(Radius.s),
                                            color = if (done) goldColor.copy(alpha = 0.24f) else glass.subtleFill,
                                            border = BorderStroke(if (done) 1.5.dp else 1.dp, if (done) goldColor else glass.borderEdge),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = Sizes.minTouch)
                                                .clip(RoundedCornerShape(Radius.s))
                                                .clickable { onToggleKhatamJuz(currentHijriYear, juz) }
                                                .testTag("ramadan_juz_$juz")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (done) "✓ $juz" else "$juz",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (done) colors.ink else colors.inkSecondary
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
                                    fitranaCommodity = commodity.name,
                                    khatamJuzMask = existingPlan?.khatamJuzMask ?: 0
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

            // Multi-Year Ramadan Archive Comparison
            item {
                val archiveRows = remember(ramadanPlans, ramadanDailyLogs, currentHijriYear) {
                    com.example.core.prayer.RamadanArchiveComparator.summarize(
                        plans = ramadanPlans,
                        dailyLogs = ramadanDailyLogs,
                        currentHijriYear = currentHijriYear
                    )
                }
                if (archiveRows.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hisaabGlass(shape = RoundedCornerShape(Radius.l), variant = GlassVariant.Card)
                            .padding(16.dp)
                            .testTag("ramadan_archive_comparison_card"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Multi-Year Ramadan Archive",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showArchiveShareDialog = true },
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .testTag("ramadan_archive_share_button")
                            ) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = "Share archive comparison",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Share PNG")
                            }
                        }
                        Text(
                            text = if (archiveRows.size == 1) {
                                "Your $currentHijriYear AH snapshot is saved. Future years appear side-by-side here."
                            } else {
                                "Side-by-side comparison across ${archiveRows.size} Hijri years."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        archiveRows.forEach { row ->
                            val isCurrent = row.hijriYear == currentHijriYear
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = if (isCurrent) colors.primaryContainer.copy(alpha = 0.45f) else glass.subtleFill,
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) colors.primary else glass.borderEdge
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ramadan_archive_row_${row.hijriYear}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Ramadan ${row.hijriYear} AH${if (isCurrent) " · Current" else ""}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.ink
                                        )
                                        if (!defaultPrivacyMode && row.charityGoalPaisa > 0L) {
                                            Text(
                                                text = "Goal ${moneyFmt.format(row.charityGoalPaisa)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.primary
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ArchiveStatPill("Roza", "${row.fastedDays}/30", Modifier.weight(1f))
                                        ArchiveStatPill("Taraweeh", "${row.taraweehNights}/30", Modifier.weight(1f))
                                        ArchiveStatPill("Charity", "${row.charityDays}/30", Modifier.weight(1f))
                                        ArchiveStatPill("Juz", "${row.completedJuz}/30", Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareDialog) {
        var includeAmounts by remember { mutableStateOf(!defaultPrivacyMode) }
        val cardData = remember(existingPlan, ramadanDailyLogs, currentHijriYear, totalFitrana, headcount, includeAmounts) {
            RamadanSummaryCardData.fromEntities(
                hijriYear = currentHijriYear,
                plan = existingPlan,
                dailyLogs = ramadanDailyLogs,
                totalFitranaPaisa = totalFitrana,
                headcount = headcount,
                includeAmounts = includeAmounts
            )
        }
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Share Ramadan Card") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Emerald & Gold 1080×1350 PNG summary for Ramadan $currentHijriYear AH.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = "Fasted ${cardData.fastedDays}/30 · Taraweeh ${cardData.taraweehNights}/30 · Sadaqah ${cardData.charityDays}/30 · Khatam ${cardData.completedJuz}/30 Juz",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include PKR amounts", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        Switch(
                            checked = includeAmounts,
                            onCheckedChange = { includeAmounts = it },
                            colors = hisaabSwitchColors()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        RamadanSummaryPngRenderer.writeAndShare(context, cardData)
                        showShareDialog = false
                    },
                    modifier = Modifier.heightIn(min = Sizes.minTouch).testTag("ramadan_share_confirm_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PNG")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showShareDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showArchiveShareDialog) {
        var includeAmounts by remember { mutableStateOf(!defaultPrivacyMode) }
        val archiveRows = remember(ramadanPlans, ramadanDailyLogs, currentHijriYear) {
            com.example.core.prayer.RamadanArchiveComparator.summarize(
                plans = ramadanPlans,
                dailyLogs = ramadanDailyLogs,
                currentHijriYear = currentHijriYear
            )
        }
        AlertDialog(
            onDismissRequest = { showArchiveShareDialog = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Share Comparison Card") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Emerald & Gold 1080×1350 PNG comparing up to 4 Hijri years side by side with year-over-year deltas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = "${archiveRows.size} saved ${if (archiveRows.size == 1) "year" else "years"} included.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include PKR charity goals", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        Switch(
                            checked = includeAmounts,
                            onCheckedChange = { includeAmounts = it },
                            colors = hisaabSwitchColors()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        RamadanArchivePngRenderer.writeAndShare(
                            context = context,
                            rows = archiveRows,
                            currentHijriYear = currentHijriYear,
                            includeAmounts = includeAmounts
                        )
                        showArchiveShareDialog = false
                    },
                    enabled = archiveRows.isNotEmpty(),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("ramadan_archive_share_confirm_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PNG")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showArchiveShareDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ChecklistTogglePill(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Surface(
        shape = RoundedCornerShape(Radius.m),
        color = if (checked) colors.income.copy(alpha = 0.2f) else glass.subtleFill,
        border = BorderStroke(if (checked) 1.5.dp else 1.dp, if (checked) colors.income else glass.borderEdge),
        modifier = modifier
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.m))
            .clickable(onClick = onToggle)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (checked) {
                Icon(Icons.Default.Check, contentDescription = null, tint = colors.income, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = if (checked) colors.ink else colors.inkSecondary
            )
        }
    }
}

@Composable
private fun ArchiveStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary
        )
    }
}


