package com.example.ui.screens.zakat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.money.PkrFormatter
import com.example.core.zakat.NisabCalculator
import com.example.core.zakat.ZakatProgressCalculator
import com.example.core.zakat.ZakatProgressSnapshot
import com.example.core.zakat.ZakatYearComparisonPoint
import com.example.data.model.ZakatCalculationEntity
import com.example.R
import com.example.ui.charts.ZakatHistoryComparisonChart
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.GlassProgress
import com.example.ui.components.InlineErrorText
import com.example.ui.components.SanctuaryHeroBanner
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ZakatCalculatorContent(
    totalCashPaisa: Long,
    receivablesPaisa: Long,
    payablesPaisa: Long,
    privacyMode: Boolean,
    zakatProgress: ZakatProgressSnapshot = ZakatProgressCalculator.calculate(emptyList(), emptyList()),
    recentCalculations: List<ZakatCalculationEntity> = emptyList(),
    comparisonPoints: List<ZakatYearComparisonPoint> = emptyList(),
    physicalAssets: List<com.example.data.model.PhysicalAssetEntity> = emptyList(),
    autoSyncAssets: Boolean = true,
    onSaveSnapshot: (ZakatCalculationEntity) -> Unit,
    onPayZakatNow: ((Long, Long?) -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current
    val zakatDefaults = com.example.ui.theme.LocalZakatDefaults.current
    val assetSummary = remember(physicalAssets) {
        com.example.core.finance.PhysicalAssetCalculator.summarize(physicalAssets)
    }
    val hasZakatableMetals = assetSummary.zakatableGoldPureMg > 0L || assetSummary.zakatableSilverPureMg > 0L
    val syncedMetalValuePaisa = remember(assetSummary) {
        if (!hasZakatableMetals) 0L else assetSummary.metalValuePaisa
    }
    var isSilverStandard by remember(zakatDefaults.nisabBasis) {
        mutableStateOf(zakatDefaults.nisabBasis != com.example.core.preferences.ZakatNisabBasis.GOLD)
    }
    var silverRateGramInput by remember(autoSyncAssets, assetSummary.avgSilverRatePerGramPaisa) {
        val synced = if (autoSyncAssets && assetSummary.avgSilverRatePerGramPaisa > 0L) {
            (assetSummary.avgSilverRatePerGramPaisa / 100L).toString()
        } else "320"
        mutableStateOf(synced)
    }
    var goldRateGramInput by remember(autoSyncAssets, assetSummary.avgGoldRatePerGramPaisa) {
        val synced = if (autoSyncAssets && assetSummary.avgGoldRatePerGramPaisa > 0L) {
            (assetSummary.avgGoldRatePerGramPaisa / 100L).toString()
        } else "26000"
        mutableStateOf(synced)
    }
    var additionalGoldSilverPaisaInput by remember(autoSyncAssets, syncedMetalValuePaisa) {
        val initial = if (autoSyncAssets && syncedMetalValuePaisa > 0L) {
            (syncedMetalValuePaisa / 100L).toString()
        } else ""
        mutableStateOf(initial)
    }
    var includeReceivables by remember { mutableStateOf(false) }
    var includePayables by remember { mutableStateOf(false) }
    var hawlConfirmed by remember { mutableStateOf(false) }
    var snapshotSavedMessage by remember { mutableStateOf<String?>(null) }

    val rateGramPaisa = remember(isSilverStandard, silverRateGramInput, goldRateGramInput) {
        val input = if (isSilverStandard) silverRateGramInput else goldRateGramInput
        (PkrFormatter.parsePaisa(input) ?: 0L)
    }

    val screenConfig = com.example.ui.theme.LocalScreenCustomization.current
    val weightMg = if (isSilverStandard) {
        screenConfig.customSilverNisabGrams?.let { (it * 1000f).toLong().coerceAtLeast(1L) } ?: NisabCalculator.DEFAULT_SILVER_NISAB_MG
    } else {
        screenConfig.customGoldNisabGrams?.let { (it * 1000f).toLong().coerceAtLeast(1L) } ?: NisabCalculator.DEFAULT_GOLD_NISAB_MG
    }
    val nisabThresholdPaisa = remember(weightMg, rateGramPaisa) {
        if (rateGramPaisa > 0L) NisabCalculator.nisabThresholdPaisa(weightMg, rateGramPaisa) else 0L
    }

    val additionalPaisa = PkrFormatter.parsePaisa(additionalGoldSilverPaisaInput) ?: 0L
    val effectiveReceivables = if (includeReceivables) receivablesPaisa else 0L
    val effectivePayables = if (includePayables) payablesPaisa else 0L
    val netEligibleWealth = (totalCashPaisa + effectiveReceivables - effectivePayables + additionalPaisa).coerceAtLeast(0L)
    val isNisabReached = NisabCalculator.isNisabReached(netEligibleWealth, nisabThresholdPaisa)
    val rateLabel = if (zakatDefaults.rateBasis == com.example.core.preferences.ZakatRateBasis.LUNAR_2_5) "2.5%" else "2.577%"
    val zakatPayablePaisa = if (isNisabReached) {
        if (zakatDefaults.rateBasis == com.example.core.preferences.ZakatRateBasis.LUNAR_2_5) {
            NisabCalculator.zakatPayablePaisa(netEligibleWealth)
        } else {
            java.math.BigDecimal.valueOf(netEligibleWealth)
                .multiply(java.math.BigDecimal.valueOf(2577L))
                .divide(java.math.BigDecimal.valueOf(100_000L), 0, java.math.RoundingMode.HALF_UP)
                .toLong()
        }
    } else 0L

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (isWideScreen) 24.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "zakat_hero_banner") {
                SanctuaryHeroBanner(
                    imageRes = R.drawable.img_hero_zakat_gold_1798366490936,
                    title = "Zakat & Nisab",
                    subtitle = "Private offline calculation with Gold & Silver standards",
                    icon = Icons.Default.Balance,
                    height = 116.dp,
                    badgeLabel = if (isSilverStandard) "Silver" else "Gold"
                )
            }
            if (zakatProgress.latestCalculation != null) {
                item(key = "zakat_fulfillment_progress") {
                    ZakatFulfillmentProgressCard(
                        progress = zakatProgress,
                        privacyMode = privacyMode,
                        onPayRemaining = if (onPayZakatNow != null && zakatProgress.remainingPaisa > 0L) {
                            {
                                onPayZakatNow(
                                    zakatProgress.remainingPaisa,
                                    zakatProgress.latestCalculation?.id
                                )
                            }
                        } else null
                    )
                }
            }

            item {
                val colors = HisaabTheme.colors
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(12.dp)),
                    color = colors.surfaceRaised
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSilverStandard) colors.primaryContainer else Color.Transparent)
                                .then(if (isSilverStandard) Modifier.border(1.dp, colors.primary, RoundedCornerShape(8.dp)) else Modifier)
                                .clickable { isSilverStandard = true }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Silver (612.36g)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSilverStandard) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSilverStandard) colors.onPrimaryContainer else colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (!isSilverStandard) colors.primaryContainer else Color.Transparent)
                                .then(if (!isSilverStandard) Modifier.border(1.dp, colors.primary, RoundedCornerShape(8.dp)) else Modifier)
                                .clickable { isSilverStandard = false }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Gold (87.48g)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (!isSilverStandard) FontWeight.Bold else FontWeight.Normal,
                                color = if (!isSilverStandard) colors.onPrimaryContainer else colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                val activeRateText = if (isSilverStandard) silverRateGramInput else goldRateGramInput
                val rateError = if (activeRateText.isBlank() || rateGramPaisa <= 0L) {
                    "Enter a valid rate per gram greater than 0."
                } else null
                Column {
                    OutlinedTextField(
                        value = activeRateText,
                        onValueChange = { input ->
                            val sanitized = input.filter { ch -> ch.isDigit() || ch == '.' }
                            if (isSilverStandard) silverRateGramInput = sanitized else goldRateGramInput = sanitized
                        },
                        label = { Text(if (isSilverStandard) "Silver Rate per Gram (PKR) · User-entered" else "Gold Rate per Gram (PKR) · User-entered") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        singleLine = true,
                        isError = rateError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    InlineErrorText(rateError)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (autoSyncAssets && hasZakatableMetals) {
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = HisaabTheme.colors.primaryContainer,
                            modifier = Modifier.testTag("zakat_synced_from_assets_badge")
                        ) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Synced from Assets · Gold %.2fg · Silver %.2fg",
                                    assetSummary.zakatableGoldPureGrams,
                                    assetSummary.zakatableSilverPureGrams
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HisaabTheme.colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = additionalGoldSilverPaisaInput,
                        onValueChange = { input ->
                            additionalGoldSilverPaisaInput = input.filter { ch -> ch.isDigit() || ch == '.' }
                        },
                        label = { Text("Gold / Jewelry / Merchandise Value (Optional)") },
                        placeholder = { Text("0.00") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        singleLine = true,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            item {
                val colors = HisaabTheme.colors
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.l))
                        .border(1.dp, colors.outline, RoundedCornerShape(Radius.l)),
                    color = colors.surfaceRaised
                ) {
                    Column(modifier = Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Wealth Breakdown & Checklist",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                            Text("Total Bank & Cash Balances", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary, modifier = Modifier.weight(1f))
                            Text(if (privacyMode) "Rs. •••••" else PkrFormatter.format(totalCashPaisa), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = colors.ink)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { includeReceivables = !includeReceivables }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (includeReceivables) "[✓]" else "[ ]"} Money owed to you",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (includeReceivables) colors.income else colors.inkSecondary,
                                    fontWeight = if (includeReceivables) FontWeight.Medium else FontWeight.Normal
                                )
                                Text(
                                    text = "Include receivables you expect to collect",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(receivablesPaisa),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (includeReceivables) colors.income else colors.inkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { includePayables = !includePayables }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (includePayables) "[✓]" else "[ ]"} Deduct money you owe",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (includePayables) colors.expense else colors.inkSecondary,
                                    fontWeight = if (includePayables) FontWeight.Medium else FontWeight.Normal
                                )
                                Text(
                                    text = "Payables due soon that reduce wealth",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = if (privacyMode) "Rs. •••••" else "- ${PkrFormatter.format(payablesPaisa)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (includePayables) colors.expense else colors.inkSecondary
                            )
                        }

                        if (additionalPaisa > 0L) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                                Text("(+) Additional Assets", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary, modifier = Modifier.weight(1f))
                                Text(PkrFormatter.format(additionalPaisa), style = MaterialTheme.typography.bodySmall, color = colors.ink)
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outline))
                        Spacer(modifier = Modifier.height(2.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                            Text("Net Eligible Wealth", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.ink, modifier = Modifier.weight(1f))
                            Text(if (privacyMode) "Rs. ••••••" else PkrFormatter.format(netEligibleWealth), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                            Text("Nisab Threshold (${if (isSilverStandard) "Silver" else "Gold"})", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary, modifier = Modifier.weight(1f))
                            Text(if (privacyMode) "Rs. ••••••" else PkrFormatter.format(nisabThresholdPaisa), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        }
                    }
                }
            }

            item {
                val colors = HisaabTheme.colors
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.l))
                        .border(1.dp, if (isNisabReached) colors.primary else colors.outline, RoundedCornerShape(Radius.l)),
                    color = if (isNisabReached) colors.primaryContainer else colors.surfaceRaised
                ) {
                    Column(modifier = Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val textColor = if (isNisabReached) colors.onPrimaryContainer else colors.inkSecondary
                        Text(
                            text = if (isNisabReached) "Zakat is Due ($rateLabel)" else "Below Nisab Threshold",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )

                        Text(
                            text = "Nisab reached: ${if (isNisabReached) "Yes" else "No"}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )

                        if (isNisabReached) {
                            AnimatedAmountText(
                                paisa = zakatPayablePaisa,
                                hidden = privacyMode,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = textColor,
                                format = { "$rateLabel of net eligible wealth: ${PkrFormatter.format(it)}" }
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { hawlConfirmed = !hawlConfirmed }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (hawlConfirmed) "[✓] " else "[ ] ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = textColor
                                )
                                Column {
                                    Text(
                                        text = "I have verified hawl (one lunar year)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = textColor
                                    )
                                    Text(
                                        text = "This wealth has been held for one full lunar year above Nisab.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    val snapshot = ZakatCalculationEntity(
                                        createdAtEpochMs = System.currentTimeMillis(),
                                        label = "Zakat Calculation (${LocalDate.now().year})",
                                        standard = if (isSilverStandard) "SILVER" else "GOLD",
                                        weightMgUsed = weightMg,
                                        ratePerGramPaisa = rateGramPaisa,
                                        rateEnteredDateEpochDay = LocalDate.now().toEpochDay(),
                                        nisabThresholdPaisa = nisabThresholdPaisa,
                                        eligibleWealthPaisa = netEligibleWealth,
                                        zakatPayablePaisa = zakatPayablePaisa,
                                        nisabReached = true,
                                        hawlConfirmedByUser = hawlConfirmed,
                                        assumptionsJson = "{\"includeReceivables\":$includeReceivables,\"includePayables\":$includePayables}",
                                        note = "Eligible: ${PkrFormatter.format(netEligibleWealth)}, Rate: ${rateGramPaisa / 100}/g"
                                    )
                                    onSaveSnapshot(snapshot)
                                    snapshotSavedMessage = "Snapshot saved to historical ledger"
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(Radius.m),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Save Calculation Snapshot")
                            }

                            if (onPayZakatNow != null && zakatPayablePaisa > 0L) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        onPayZakatNow(
                                            zakatPayablePaisa,
                                            zakatProgress.latestCalculation?.id
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.surfaceRaised,
                                        contentColor = colors.primary
                                    ),
                                    border = BorderStroke(1.dp, colors.primary),
                                    shape = RoundedCornerShape(Radius.m),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Pay & Log Zakat Now", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            snapshotSavedMessage?.let { savedMsg ->
                                Text(
                                    text = savedMsg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.income,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = "Your net wealth has not reached the threshold (${PkrFormatter.format(nisabThresholdPaisa)}). No Zakat is mandatory at this time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "This is an estimate based on the method and values you selected. Please verify with a qualified scholar for your specific circumstances.",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            if (comparisonPoints.isNotEmpty()) {
                item(key = "zakat_yoy_comparison_chart") {
                    ZakatHistoryComparisonChart(
                        points = comparisonPoints,
                        privacyMode = privacyMode
                    )
                }
            }

            if (recentCalculations.isNotEmpty()) {
                item(key = "zakat_saved_history") {
                    SavedNisabHistoryCard(
                        calculations = recentCalculations,
                        privacyMode = privacyMode
                    )
                }
            }
        }
    }
}

@Composable
fun ZakatFulfillmentProgressCard(
    progress: ZakatProgressSnapshot,
    privacyMode: Boolean,
    onPayRemaining: (() -> Unit)?
) {
    val colors = HisaabTheme.colors
    val calc = progress.latestCalculation ?: return
    val dateStr = remember(calc.createdAtEpochMs) {
        runCatching {
            Instant.ofEpochMilli(calc.createdAtEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US))
        }.getOrDefault("Unknown date")
    }

    fun maskOrFormat(paisa: Long): String =
        if (privacyMode) "Rs. •••••" else PkrFormatter.format(paisa)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .border(
                1.dp,
                if (progress.isFulfilled) colors.income.copy(alpha = 0.5f) else colors.primary.copy(alpha = 0.45f),
                RoundedCornerShape(Radius.l)
            )
            .testTag("zakat_fulfillment_card"),
        color = colors.surfaceRaised
    ) {
        Column(
            modifier = Modifier.padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Zakat Fulfillment Progress",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "${calc.label} · ${calc.standard} · $dateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = if (progress.isFulfilled) colors.income.copy(alpha = 0.14f) else colors.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (progress.isFulfilled) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (progress.isFulfilled) "Fulfilled" else "${(progress.progressFraction * 100f).toInt()}% Paid",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (progress.isFulfilled) colors.income else colors.onPrimaryContainer
                        )
                    }
                }
            }

            if (progress.obligationPaisa > 0L) {
                GlassProgress(
                    progress = progress.progressFraction,
                    indicatorColor = if (progress.isFulfilled) colors.income else colors.primary,
                    height = 8.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Obligation", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(
                            text = maskOrFormat(progress.obligationPaisa),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Paid", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(
                            text = maskOrFormat(progress.paidPaisa),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.income
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(
                            text = maskOrFormat(progress.remainingPaisa),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (progress.remainingPaisa == 0L) colors.income else colors.primary
                        )
                    }
                }

                if (onPayRemaining != null && progress.remainingPaisa > 0L) {
                    Button(
                        onClick = onPayRemaining,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(Radius.m),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .testTag("zakat_pay_remaining_button")
                    ) {
                        Text("Pay Remaining Zakat (${maskOrFormat(progress.remainingPaisa)})")
                    }
                }
            } else {
                Text(
                    text = "Latest saved assessment was below the Nisab threshold. No Zakat is due for this snapshot.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun SavedNisabHistoryCard(
    calculations: List<ZakatCalculationEntity>,
    privacyMode: Boolean
) {
    val colors = HisaabTheme.colors
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .border(1.dp, colors.outline, RoundedCornerShape(Radius.l))
            .testTag("zakat_saved_history_card"),
        color = colors.surfaceRaised
    ) {
        Column(
            modifier = Modifier.padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Text(
                text = "Saved Nisab History",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )

            calculations.forEachIndexed { idx, calc ->
                if (idx > 0) {
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.45f))
                }
                val dateLabel = remember(calc.createdAtEpochMs) {
                    runCatching {
                        Instant.ofEpochMilli(calc.createdAtEpochMs)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .format(dateFmt)
                    }.getOrDefault("Unknown date")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${calc.label} (${calc.standard.lowercase().replaceFirstChar { it.uppercase() }})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$dateLabel · Eligible ${if (privacyMode) "Rs. ••••" else PkrFormatter.format(calc.eligibleWealthPaisa)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                    Spacer(Modifier.width(Space.s))
                    Text(
                        text = if (!calc.nisabReached) {
                            "Below Nisab"
                        } else if (privacyMode) {
                            "Rs. ••••"
                        } else {
                            PkrFormatter.format(calc.zakatPayablePaisa)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (calc.nisabReached) colors.primary else colors.inkSecondary
                    )
                }
            }
        }
    }
}
