package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.ui.platform.LocalContext
import com.example.ui.charts.MiniSparkline
import com.example.ui.charts.MultiCurrencyTrendChart
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassFilterRow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import com.example.core.finance.CurrencyExposureCalculator
import com.example.core.finance.FxRateHistoryCalculator
import com.example.core.finance.NetWorthSnapshot
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.data.model.FxRateSnapshotEntity
import com.example.ui.components.AddAccountDialog
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassProgress
import com.example.R
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTopBar
import com.example.ui.components.SanctuaryHeroBanner
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlin.math.max

@Composable
fun NetWorthScreen(
    snapshot: NetWorthSnapshot,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenDebts: () -> Unit,
    accounts: List<AccountWithBalance> = emptyList(),
    onUpdateAccount: ((AccountEntity) -> Unit)? = null,
    fxRateSnapshots: List<FxRateSnapshotEntity> = emptyList(),
    onLogFxRate: ((currencyCode: String, fxRateMicros: Long, epochDay: Long, note: String) -> Unit)? = null,
    onUpdateFxRateSnapshot: ((snapshot: FxRateSnapshotEntity, fxRateMicros: Long, epochDay: Long, note: String) -> Unit)? = null,
    onDeleteFxRateSnapshot: ((FxRateSnapshotEntity) -> Unit)? = null,
    onImportFxRatesCsv: ((String) -> Unit)? = null,
    physicalAssets: List<com.example.data.model.PhysicalAssetEntity> = emptyList(),
    onSavePhysicalAsset: ((com.example.data.model.PhysicalAssetEntity) -> Unit)? = null,
    onDeletePhysicalAsset: ((com.example.data.model.PhysicalAssetEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    var editingFxAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showLogFxRateDialog by remember { mutableStateOf(false) }
    var editingSnapshot by remember { mutableStateOf<FxRateSnapshotEntity?>(null) }
    var deletingSnapshot by remember { mutableStateOf<FxRateSnapshotEntity?>(null) }
    var compareWindowDays by remember { mutableStateOf<Int?>(90) }
    val fxCsvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && onImportFxRatesCsv != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()?.let { csvText ->
                if (csvText.isNotBlank()) onImportFxRatesCsv(csvText)
            }
        }
    }
    val showCurrencyExposure = remember(accounts) {
        CurrencyExposureCalculator.hasForeignCurrency(accounts.map { it.account })
    }
    val exposureRows = remember(accounts) {
        if (!showCurrencyExposure) emptyList()
        else CurrencyExposureCalculator.calculate(
            accounts = accounts.map { it.account },
            balancesByAccountId = accounts.associate { it.account.id to it.balancePaisa }
        )
    }
    val fxHistorySummaries = remember(fxRateSnapshots, accounts) {
        FxRateHistoryCalculator.summarize(
            snapshots = fxRateSnapshots,
            accounts = accounts.map { it.account },
            balancesByAccountId = accounts.associate { it.account.id to it.balancePaisa }
        )
    }
    val comparisonSeries = remember(fxHistorySummaries, compareWindowDays) {
        FxRateHistoryCalculator.buildComparisonSeries(fxHistorySummaries, windowDays = compareWindowDays)
    }
    val physicalAssetSummary = remember(physicalAssets) {
        com.example.core.finance.PhysicalAssetCalculator.summarize(physicalAssets)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            GlassTopBar(
                title = "Net Worth",
                subtitle = "Assets minus payables without double counting",
                onBack = onNavigateBack,
                backTestTag = "net_worth_back_button"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Sizes.maxFormWidth)
                    .padding(horizontal = Space.l)
                    .testTag("net_worth_list"),
                contentPadding = PaddingValues(top = Space.m, bottom = Space.xxl),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                item(key = "net_worth_hero_banner") {
                    SanctuaryHeroBanner(
                        imageRes = R.drawable.img_hero_networth_gold_1798366491578,
                        title = "Net Worth",
                        subtitle = "Combined wallets, jars, receivables & FX holdings",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        height = 116.dp,
                        badgeLabel = if (showCurrencyExposure) "Multi-FX" else "PKR"
                    )
                }

                item {
                    GlassCard(
                        variant = GlassVariant.Hero,
                        shape = RoundedCornerShape(Radius.xl),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "TOTAL NET WORTH",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(snapshot.netWorthPaisa),
                            style = AmountStyle.hero,
                            color = if (snapshot.netWorthPaisa >= 0) colors.ink else colors.expense
                        )
                        Spacer(Modifier.height(Space.m))

                        val totalMagnitude = max(1L, snapshot.totalAssetsPaisa + snapshot.totalLiabilitiesPaisa)
                        val assetShare = (snapshot.totalAssetsPaisa.toFloat() / totalMagnitude).coerceIn(0f, 1f)

                        GlassProgress(
                            progress = assetShare,
                            indicatorColor = colors.income,
                            trackColor = if (snapshot.totalLiabilitiesPaisa > 0L) colors.expense else colors.surfaceSunken,
                            height = 8.dp
                        )
                        Spacer(Modifier.height(Space.m))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.m)
                        ) {
                            SummaryStatChip(
                                label = "Total Assets",
                                value = if (privacyMode) "Rs. ••••" else PkrFormatter.format(snapshot.totalAssetsPaisa),
                                tone = colors.income,
                                icon = Icons.Default.ArrowDownward,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatChip(
                                label = "Total Liabilities",
                                value = if (privacyMode) "Rs. ••••" else PkrFormatter.format(snapshot.totalLiabilitiesPaisa),
                                tone = colors.expense,
                                icon = Icons.Default.ArrowUpward,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    GlassCard(
                        variant = GlassVariant.Card,
                        shape = RoundedCornerShape(Radius.xl),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Asset & Liability Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.m))
                        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            BreakdownLineRow(
                                label = "Cash & Bank Wallets",
                                subtitle = "${snapshot.accountShares.size} active accounts",
                                amountPaisa = snapshot.liquidAssetsPaisa,
                                privacyMode = privacyMode,
                                tone = colors.income,
                                icon = Icons.Default.AccountBalanceWallet,
                                actionLabel = null,
                                onAction = null
                            )
                            if (snapshot.deductedSavingsGoalsPaisa > 0L) {
                                BreakdownLineRow(
                                    label = "Wallet-Deducted Jars",
                                    subtitle = "Transferred out of wallets into dedicated jars",
                                    amountPaisa = snapshot.deductedSavingsGoalsPaisa,
                                    privacyMode = privacyMode,
                                    tone = colors.primary,
                                    icon = Icons.Default.Savings,
                                    actionLabel = "Jars",
                                    onAction = onOpenGoals
                                )
                            }
                            if (snapshot.virtualSavingsGoalsPaisa > 0L || snapshot.deductedSavingsGoalsPaisa == 0L) {
                                BreakdownLineRow(
                                    label = "Virtual Jars (Inside Wallets)",
                                    subtitle = "Earmarked inside wallet balances — not added twice",
                                    amountPaisa = snapshot.virtualSavingsGoalsPaisa,
                                    privacyMode = privacyMode,
                                    tone = colors.inkSecondary,
                                    icon = Icons.Default.Savings,
                                    actionLabel = "Jars",
                                    onAction = onOpenGoals
                                )
                            }
                            BreakdownLineRow(
                                label = "Money Lent (Receivables)",
                                subtitle = "Active amounts owed to you",
                                amountPaisa = snapshot.receivablesPaisa,
                                privacyMode = privacyMode,
                                tone = colors.debt,
                                icon = Icons.Default.Handshake,
                                actionLabel = "Debts",
                                onAction = onOpenDebts
                            )
                            BreakdownLineRow(
                                label = "Money Borrowed (Payables)",
                                subtitle = "Active debts you owe",
                                amountPaisa = -snapshot.payablesPaisa,
                                privacyMode = privacyMode,
                                tone = colors.expense,
                                icon = Icons.Default.Handshake,
                                actionLabel = "Review",
                                onAction = onOpenDebts
                            )
                            if (physicalAssetSummary.totalValuePaisa > 0L) {
                                BreakdownLineRow(
                                    label = "Physical Assets & Metals",
                                    subtitle = "${physicalAssetSummary.activeCount} non-cash holdings (tracked separately)",
                                    amountPaisa = physicalAssetSummary.totalValuePaisa,
                                    privacyMode = privacyMode,
                                    tone = colors.accent,
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    actionLabel = null,
                                    onAction = null
                                )
                            }
                        }
                    }
                }

                if (onSavePhysicalAsset != null && onDeletePhysicalAsset != null) {
                    item(key = "net_worth_physical_assets") {
                        com.example.ui.components.PhysicalAssetsSectionCard(
                            assets = physicalAssets,
                            privacyMode = privacyMode,
                            onSaveAsset = onSavePhysicalAsset,
                            onDeleteAsset = onDeletePhysicalAsset
                        )
                    }
                }

                if (showCurrencyExposure && exposureRows.isNotEmpty()) {
                    item {
                        GlassCard(
                            variant = GlassVariant.Card,
                            shape = RoundedCornerShape(Radius.xl),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("net_worth_currency_exposure_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CurrencyExchange,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Currency Exposure (Offline FX)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                            Spacer(Modifier.height(Space.s))
                            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                                exposureRows.forEach { row ->
                                    val nativeLabel = if (privacyMode) {
                                        "${row.currencyCode} ••••"
                                    } else {
                                        val units = row.nativeTotalMinor / 100.0
                                        String.format(java.util.Locale.US, "%s %,.2f", row.currencyCode, units)
                                    }
                                    val rateNote = if (row.currencyCode == "PKR") {
                                        "${row.walletCount} wallet(s) · Base currency"
                                    } else {
                                        val staleness = if (row.isRateStale) " · Stale >30d" else ""
                                        "1 ${row.currencyCode} ≈ ${CurrencyExposureCalculator.formatRatePerUnit(row.fxRateMicros)}$staleness"
                                    }
                                    GlassSurface(
                                        variant = GlassVariant.Subtle,
                                        shape = RoundedCornerShape(Radius.m),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = Space.m, vertical = Space.s),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${row.currencyCode} · $nativeLabel",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.ink
                                                )
                                                Text(
                                                    text = rateNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (row.isRateStale) colors.warning else colors.inkSecondary
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(row.pkrEquivalentPaisa),
                                                    style = AmountStyle.small,
                                                    color = colors.ink
                                                )
                                                if (row.currencyCode != "PKR" && onUpdateAccount != null) {
                                                    TextButton(
                                                        onClick = {
                                                            editingFxAccount = accounts.firstOrNull {
                                                                it.account.id == row.primaryAccountId
                                                            }?.account
                                                        },
                                                        contentPadding = PaddingValues(horizontal = Space.s, vertical = 0.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = Sizes.minTouch)
                                                            .testTag("fx_update_rate_${row.currencyCode}")
                                                    ) {
                                                        Text("Update Rate", style = MaterialTheme.typography.labelSmall, color = colors.primary)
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

                if ((showCurrencyExposure || fxHistorySummaries.isNotEmpty()) && (onLogFxRate != null || fxHistorySummaries.isNotEmpty())) {
                    item {
                        GlassCard(
                            variant = GlassVariant.Card,
                            shape = RoundedCornerShape(Radius.xl),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("net_worth_fx_history_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timeline,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "FX Rate History",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (onImportFxRatesCsv != null) {
                                        IconButton(
                                            onClick = { fxCsvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) },
                                            modifier = Modifier
                                                .size(Sizes.minTouch)
                                                .testTag("fx_import_csv_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.UploadFile,
                                                contentDescription = "Import FX history CSV",
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (fxRateSnapshots.isNotEmpty()) {
                                        IconButton(
                                            onClick = { FxRateHistoryCalculator.writeAndShareCsv(context, fxRateSnapshots) },
                                            modifier = Modifier
                                                .size(Sizes.minTouch)
                                                .testTag("fx_export_csv_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FileDownload,
                                                contentDescription = "Export FX history CSV",
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (onLogFxRate != null) {
                                        TextButton(
                                            onClick = { showLogFxRateDialog = true },
                                            modifier = Modifier
                                                .heightIn(min = Sizes.minTouch)
                                                .testTag("fx_log_rate_button")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Log")
                                        }
                                    }
                                }
                            }
                            if (fxHistorySummaries.isEmpty()) {
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = "Update a foreign-currency wallet rate, import a CSV, or tap Log to track dated FX history offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            } else {
                                if (fxHistorySummaries.count { it.entries.size >= 2 } >= 2) {
                                    Spacer(Modifier.height(Space.s))
                                    val windowOptions = listOf(
                                        FilterPillOption<Int?>(30, "30d"),
                                        FilterPillOption<Int?>(90, "90d"),
                                        FilterPillOption<Int?>(365, "1y"),
                                        FilterPillOption<Int?>(null, "All")
                                    )
                                    GlassFilterRow(
                                        options = windowOptions,
                                        selectedValue = compareWindowDays,
                                        onSelect = { compareWindowDays = it },
                                        modifier = Modifier.testTag("fx_compare_window_row")
                                    )
                                    if (comparisonSeries.isNotEmpty()) {
                                        Spacer(Modifier.height(Space.xs))
                                        GlassSurface(
                                            variant = GlassVariant.Subtle,
                                            shape = RoundedCornerShape(Radius.m),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("fx_multi_currency_chart")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(Space.m),
                                                verticalArrangement = Arrangement.spacedBy(Space.xs)
                                            ) {
                                                Text(
                                                    text = "Multi-currency trend (% vs start of window)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.inkSecondary
                                                )
                                                MultiCurrencyTrendChart(series = comparisonSeries)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(Space.s))
                                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                                    fxHistorySummaries.forEach { summary ->
                                        GlassSurface(
                                            variant = GlassVariant.Subtle,
                                            shape = RoundedCornerShape(Radius.m),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(Space.m),
                                                verticalArrangement = Arrangement.spacedBy(Space.xs)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${summary.currencyCode} · ${CurrencyExposureCalculator.formatRatePerUnit(summary.latestSnapshot.rateMicros)}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.ink
                                                    )
                                                    summary.deltaPercent?.let { pct ->
                                                        val deltaColor = if (pct >= 0.0) colors.income else colors.expense
                                                        Text(
                                                            text = FxRateHistoryCalculator.formatDeltaPercent(pct),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = deltaColor
                                                        )
                                                    }
                                                }
                                                summary.impliedUnrealizedDeltaPaisa?.let { impact ->
                                                    if (!privacyMode && impact != 0L) {
                                                        val sign = if (impact > 0L) "+" else ""
                                                        Text(
                                                            text = "Holdings impact: $sign${PkrFormatter.format(impact)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (impact > 0L) colors.income else colors.expense
                                                        )
                                                    }
                                                }
                                                if (summary.entries.size >= 2) {
                                                    val sparkValues = remember(summary.entries) {
                                                        summary.entries.reversed().map { it.rateMicros }
                                                    }
                                                    MiniSparkline(
                                                        values = sparkValues,
                                                        lineColor = if ((summary.deltaPercent ?: 0.0) >= 0.0) colors.income else colors.expense,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(40.dp)
                                                            .padding(vertical = 2.dp)
                                                            .testTag("fx_sparkline_${summary.currencyCode}")
                                                    )
                                                }
                                                summary.entries.take(6).forEach { entry ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "${FxRateHistoryCalculator.formatEpochDay(entry.epochDay)} · ${CurrencyExposureCalculator.formatRatePerUnit(entry.rateMicros)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.ink
                                                            )
                                                            if (entry.note.isNotBlank()) {
                                                                Text(
                                                                    text = entry.note,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = colors.inkSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            if (onUpdateFxRateSnapshot != null) {
                                                                IconButton(
                                                                    onClick = { editingSnapshot = entry },
                                                                    modifier = Modifier
                                                                        .size(Sizes.minTouch)
                                                                        .testTag("fx_edit_snapshot_${entry.id}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Edit,
                                                                        contentDescription = "Edit ${summary.currencyCode} snapshot",
                                                                        tint = colors.primary,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                            if (onDeleteFxRateSnapshot != null) {
                                                                IconButton(
                                                                    onClick = { deletingSnapshot = entry },
                                                                    modifier = Modifier
                                                                        .size(Sizes.minTouch)
                                                                        .testTag("fx_delete_snapshot_${entry.id}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Delete,
                                                                        contentDescription = "Delete ${summary.currencyCode} snapshot",
                                                                        tint = colors.inkSecondary,
                                                                        modifier = Modifier.size(16.dp)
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
                        }
                    }
                }

                if (snapshot.accountShares.isNotEmpty()) {
                    item {
                        Text(
                            text = "WALLET ALLOCATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(top = Space.xs)
                        )
                    }
                    items(snapshot.accountShares, key = { it.accountId }) { acc ->
                        GlassSurface(
                            variant = GlassVariant.Subtle,
                            shape = RoundedCornerShape(Radius.m),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Space.l, vertical = Space.m),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val dotColor = runCatching {
                                        Color(acc.colorHex.toColorInt())
                                    }.getOrDefault(colors.primary)
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(acc.balancePaisa),
                                    style = AmountStyle.small,
                                    color = if (acc.balancePaisa >= 0) colors.ink else colors.expense
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingFxAccount?.let { acc ->
        AddAccountDialog(
            initialAccount = acc,
            onDismiss = { editingFxAccount = null },
            onSave = { name, type, opening, colorHex, allowOverdraft ->
                onUpdateAccount?.invoke(
                    acc.copy(
                        name = name,
                        type = type,
                        openingBalancePaisa = opening,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft
                    )
                )
                editingFxAccount = null
            },
            onSaveWithCurrency = { name, type, opening, colorHex, allowOverdraft, currencyCode, fxRateMicros ->
                onUpdateAccount?.invoke(
                    acc.copy(
                        name = name,
                        type = type,
                        openingBalancePaisa = opening,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft,
                        currencyCode = currencyCode,
                        fxRateMicros = fxRateMicros,
                        rateUpdatedEpochDay = java.time.LocalDate.now().toEpochDay()
                    )
                )
                editingFxAccount = null
            }
        )
    }

    if (showLogFxRateDialog && onLogFxRate != null) {
        LogFxRateSnapshotDialog(
            knownCurrencies = exposureRows.map { it.currencyCode }.filter { it != "PKR" }.ifEmpty { listOf("USD", "SAR", "AED", "GBP", "EUR") },
            onDismiss = { showLogFxRateDialog = false },
            onSave = { code, rateMicros, epochDay, note ->
                onLogFxRate(code, rateMicros, epochDay, note)
                showLogFxRateDialog = false
            }
        )
    }

    editingSnapshot?.let { snap ->
        if (onUpdateFxRateSnapshot != null) {
            EditFxRateSnapshotDialog(
                snapshot = snap,
                onDismiss = { editingSnapshot = null },
                onSave = { rateMicros, epochDay, note ->
                    onUpdateFxRateSnapshot(snap, rateMicros, epochDay, note)
                    editingSnapshot = null
                }
            )
        }
    }

    deletingSnapshot?.let { snap ->
        if (onDeleteFxRateSnapshot != null) {
            GlassDialog(
                onDismissRequest = { deletingSnapshot = null },
                title = "Delete FX Snapshot?",
                actions = {
                    TextButton(
                        onClick = { deletingSnapshot = null },
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text("Cancel", color = colors.inkSecondary)
                    }
                    GlassButton(
                        onClick = {
                            onDeleteFxRateSnapshot(snap)
                            deletingSnapshot = null
                        },
                        variant = GlassButtonVariant.Danger,
                        testTag = "fx_delete_confirm_button"
                    ) {
                        Text("Delete")
                    }
                }
            ) {
                Text(
                    text = "Remove ${snap.currencyCode} rate ${CurrencyExposureCalculator.formatRatePerUnit(snap.rateMicros)} recorded on ${FxRateHistoryCalculator.formatEpochDay(snap.epochDay)}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink
                )
            }
        }
    }
}

@Composable
private fun LogFxRateSnapshotDialog(
    knownCurrencies: List<String>,
    onDismiss: () -> Unit,
    onSave: (currencyCode: String, fxRateMicros: Long, epochDay: Long, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var currencyCode by remember { mutableStateOf(knownCurrencies.firstOrNull() ?: "USD") }
    var rateText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(java.time.LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }
    val parsedMicros = remember(rateText) { FxRateHistoryCalculator.parseRateToMicros(rateText) }
    val parsedDay = remember(dateText) {
        runCatching { java.time.LocalDate.parse(dateText.trim()).toEpochDay() }.getOrNull()
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Log FX Rate Snapshot",
        actions = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Sizes.minTouch)) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    val micros = parsedMicros ?: return@GlassButton
                    val day = parsedDay ?: java.time.LocalDate.now().toEpochDay()
                    onSave(currencyCode.trim().uppercase(), micros, day, note)
                },
                enabled = parsedMicros != null && parsedDay != null && currencyCode.trim().length >= 3 && !currencyCode.trim().equals("PKR", ignoreCase = true),
                variant = GlassButtonVariant.Primary,
                testTag = "fx_log_rate_confirm"
            ) {
                Text("Save")
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            knownCurrencies.take(4).forEach { code ->
                val selected = currencyCode.equals(code, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = if (selected) colors.primaryContainer else colors.surfaceSunken,
                    border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .clickable { currencyCode = code }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.onPrimaryContainer else colors.ink
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = currencyCode,
            onValueChange = { currencyCode = it.uppercase().take(6) },
            label = { Text("Currency code (e.g. USD)") },
            singleLine = true,
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = rateText,
            onValueChange = { rateText = it },
            label = { Text("Rate (PKR per 1 unit)") },
            singleLine = true,
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("fx_log_rate_input")
        )
        OutlinedTextField(
            value = dateText,
            onValueChange = { dateText = it.take(10) },
            label = { Text("Date (YYYY-MM-DD)") },
            singleLine = true,
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("fx_log_date_input")
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(80) },
            label = { Text("Note (optional)") },
            singleLine = true,
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EditFxRateSnapshotDialog(
    snapshot: FxRateSnapshotEntity,
    onDismiss: () -> Unit,
    onSave: (fxRateMicros: Long, epochDay: Long, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var rateText by remember(snapshot) {
        mutableStateOf(String.format(java.util.Locale.US, "%.2f", snapshot.rateMicros / 1_000_000.0))
    }
    var dateText by remember(snapshot) {
        mutableStateOf(java.time.LocalDate.ofEpochDay(snapshot.epochDay).toString())
    }
    var note by remember(snapshot) { mutableStateOf(snapshot.note) }
    val parsedMicros = remember(rateText) { FxRateHistoryCalculator.parseRateToMicros(rateText) }
    val parsedDay = remember(dateText) {
        runCatching { java.time.LocalDate.parse(dateText.trim()).toEpochDay() }.getOrNull()
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Edit ${snapshot.currencyCode} Snapshot",
        actions = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Sizes.minTouch)) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    val micros = parsedMicros ?: return@GlassButton
                    val day = parsedDay ?: return@GlassButton
                    onSave(micros, day, note)
                },
                enabled = parsedMicros != null && parsedDay != null,
                variant = GlassButtonVariant.Primary,
                testTag = "fx_edit_rate_confirm"
            ) {
                Text("Update")
            }
        }
    ) {
        OutlinedTextField(
            value = rateText,
            onValueChange = { rateText = it },
            label = { Text("Rate (PKR per 1 unit)") },
            singleLine = true,
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("fx_edit_rate_input")
        )
        OutlinedTextField(
            value = dateText,
            onValueChange = { dateText = it.take(10) },
            label = { Text("Date (YYYY-MM-DD)") },
            singleLine = true,
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("fx_edit_date_input")
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(80) },
            label = { Text("Note (optional)") },
            singleLine = true,
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SummaryStatChip(
    label: String,
    value: String,
    tone: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    GlassSurface(
        variant = GlassVariant.Subtle,
        shape = RoundedCornerShape(Radius.m),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(Space.m)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(14.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = AmountStyle.row,
                color = tone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownLineRow(
    label: String,
    subtitle: String,
    amountPaisa: Long,
    privacyMode: Boolean,
    tone: Color,
    icon: ImageVector,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    val colors = HisaabTheme.colors
    GlassSurface(
        variant = GlassVariant.Subtle,
        shape = RoundedCornerShape(Radius.m),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.m, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tone.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(Space.m))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(amountPaisa),
                    style = AmountStyle.small,
                    color = tone
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(
                        onClick = onAction,
                        contentPadding = PaddingValues(horizontal = Space.s, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text(actionLabel, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    }
                }
            }
        }
    }
}
