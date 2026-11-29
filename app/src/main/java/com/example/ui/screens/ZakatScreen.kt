package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.money.PkrFormatter
import com.example.core.zakat.NisabCalculator
import com.example.core.zakat.ZakatProgressCalculator
import com.example.core.zakat.ZakatProgressSnapshot
import com.example.data.model.AccountEntity
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.ZakatCalculationEntity
import com.example.domain.Money
import com.example.ui.components.EmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.viewmodel.HisaabViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ZakatTab(val label: String) {
    CALCULATOR("Nisab & Estimate"),
    CHARITY_LOG("Charity & Sadqah")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZakatScreen(
    viewModel: HisaabViewModel,
    accounts: List<AccountEntity>,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    var selectedTab by remember { mutableStateOf(ZakatTab.CALCULATOR) }
    val charityRecords by viewModel.charityRecords.collectAsStateWithLifecycle()
    val zakatCalculations by viewModel.zakatCalculations.collectAsStateWithLifecycle()
    val totalBalancePaisa by viewModel.totalBalancePaisa.collectAsStateWithLifecycle()
    val karzSummary by viewModel.karzSummary.collectAsStateWithLifecycle()

    val zakatProgress = remember(zakatCalculations, charityRecords) {
        ZakatProgressCalculator.calculate(zakatCalculations, charityRecords)
    }
    val recentCalculations = remember(zakatCalculations) {
        zakatCalculations.sortedByDescending { it.createdAtEpochMs }.take(5)
    }

    var showCharityDialog by remember { mutableStateOf(false) }
    var dialogInitialCategory by remember { mutableStateOf(CharityCategory.SADQAH) }
    var dialogInitialAmount by remember { mutableStateOf("") }
    var dialogInitialNote by remember { mutableStateOf("") }
    var dialogZakatCalculationId by remember { mutableStateOf<Long?>(null) }

    fun formatInputAmount(amountPaisa: Long): String {
        val whole = amountPaisa / 100L
        val cents = (amountPaisa % 100L).toInt()
        return if (cents == 0) whole.toString() else "$whole.${cents.toString().padStart(2, '0')}"
    }

    fun openCharityDialog(
        category: CharityCategory = CharityCategory.SADQAH,
        amountText: String = "",
        note: String = "",
        zakatCalculationId: Long? = null
    ) {
        dialogInitialCategory = category
        dialogInitialAmount = amountText
        dialogInitialNote = note
        dialogZakatCalculationId = zakatCalculationId
        showCharityDialog = true
    }

    val tabOptions = remember {
        ZakatTab.entries.map { FilterPillOption(it, it.label) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Zakat & Charity",
                subtitle = "Nisab calculator & giving log",
                onBack = onNavigateBack,
                actions = {
                    if (selectedTab == ZakatTab.CHARITY_LOG) {
                        IconButton(
                            onClick = { openCharityDialog() },
                            modifier = Modifier.size(Sizes.minTouch)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Charity", tint = colors.primary)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HisaabFilterRow(
                options = tabOptions,
                selectedValue = selectedTab,
                onSelect = { selectedTab = it }
            )

            when (selectedTab) {
                ZakatTab.CALCULATOR -> {
                    ZakatCalculatorContent(
                        totalCashPaisa = totalBalancePaisa,
                        receivablesPaisa = karzSummary.totalGavePaisa,
                        payablesPaisa = karzSummary.totalTookPaisa,
                        privacyMode = privacyMode,
                        zakatProgress = zakatProgress,
                        recentCalculations = recentCalculations,
                        onSaveSnapshot = { calculation ->
                            viewModel.saveZakatCalculation(calculation)
                        },
                        onPayZakatNow = { amountPaisa, linkedCalcId ->
                            openCharityDialog(
                                category = CharityCategory.ZAKAT,
                                amountText = formatInputAmount(amountPaisa),
                                note = "Annual Zakat payment",
                                zakatCalculationId = linkedCalcId
                            )
                        }
                    )
                }
                ZakatTab.CHARITY_LOG -> {
                    CharityLogContent(
                        records = charityRecords,
                        zakatProgress = zakatProgress,
                        privacyMode = privacyMode,
                        onAddClick = { openCharityDialog() },
                        onPayRemainingZakat = { remainingPaisa, calcId ->
                            openCharityDialog(
                                category = CharityCategory.ZAKAT,
                                amountText = formatInputAmount(remainingPaisa),
                                note = "Annual Zakat payment",
                                zakatCalculationId = calcId
                            )
                        }
                    )
                }
            }
        }

        if (showCharityDialog) {
            AddCharityPaymentDialog(
                accounts = accounts,
                initialCategory = dialogInitialCategory,
                initialAmountText = dialogInitialAmount,
                initialNote = dialogInitialNote,
                onDismiss = { showCharityDialog = false },
                onConfirm = { cat, recipient, amount, dateEpochDay, accId, trackCash, note ->
                    val linkedId = if (cat == CharityCategory.ZAKAT) {
                        dialogZakatCalculationId ?: zakatProgress.latestCalculation?.id
                    } else null
                    viewModel.recordCharityPayment(
                        category = cat,
                        recipientName = recipient,
                        amountPaisa = amount,
                        dateEpochDay = dateEpochDay,
                        accountId = accId,
                        recordCashMovement = trackCash,
                        note = note,
                        zakatCalculationId = linkedId
                    )
                    showCharityDialog = false
                    selectedTab = ZakatTab.CHARITY_LOG
                }
            )
        }
    }
}

@Composable
fun ZakatCalculatorContent(
    totalCashPaisa: Long,
    receivablesPaisa: Long,
    payablesPaisa: Long,
    privacyMode: Boolean,
    zakatProgress: ZakatProgressSnapshot = ZakatProgressCalculator.calculate(emptyList(), emptyList()),
    recentCalculations: List<ZakatCalculationEntity> = emptyList(),
    onSaveSnapshot: (ZakatCalculationEntity) -> Unit,
    onPayZakatNow: ((Long, Long?) -> Unit)? = null
) {
    var isSilverStandard by remember { mutableStateOf(true) }
    var silverRateGramInput by remember { mutableStateOf("320") } // e.g. PKR 320/gram default reference
    var goldRateGramInput by remember { mutableStateOf("26000") } // e.g. PKR 26,000/gram default reference
    var additionalGoldSilverPaisaInput by remember { mutableStateOf("") }
    var includeReceivables by remember { mutableStateOf(false) } // unchecked by default per §15.4
    var includePayables by remember { mutableStateOf(false) }    // unchecked by default per §15.4
    var hawlConfirmed by remember { mutableStateOf(false) }      // stored but never inferred per §15.4
    var snapshotSavedMessage by remember { mutableStateOf<String?>(null) }

    val rateGramPaisa = remember(isSilverStandard, silverRateGramInput, goldRateGramInput) {
        val input = if (isSilverStandard) silverRateGramInput else goldRateGramInput
        (Money.parsePaisa(input) ?: 0L)
    }

    val weightMg = if (isSilverStandard) NisabCalculator.DEFAULT_SILVER_NISAB_MG else NisabCalculator.DEFAULT_GOLD_NISAB_MG
    val nisabThresholdPaisa = remember(weightMg, rateGramPaisa) {
        if (rateGramPaisa > 0L) NisabCalculator.nisabThresholdPaisa(weightMg, rateGramPaisa) else 0L
    }

    val additionalPaisa = Money.parsePaisa(additionalGoldSilverPaisaInput) ?: 0L
    val effectiveReceivables = if (includeReceivables) receivablesPaisa else 0L
    val effectivePayables = if (includePayables) payablesPaisa else 0L
    val netEligibleWealth = (totalCashPaisa + effectiveReceivables - effectivePayables + additionalPaisa).coerceAtLeast(0L)
    val isNisabReached = NisabCalculator.isNisabReached(netEligibleWealth, nisabThresholdPaisa)
    val zakatPayablePaisa = if (isNisabReached) NisabCalculator.zakatPayablePaisa(netEligibleWealth) else 0L

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val isWideScreen = maxWidth >= 600.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (isWideScreen) 24.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
        // Standard Selector: Silver vs Gold
        item {
            val colors = HisaabTheme.colors
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp)),
                color = colors.surfaceRaised
            ) {
                Row(modifier = Modifier.padding(6.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSilverStandard) colors.primaryContainer else Color.Transparent)
                            .then(if (isSilverStandard) Modifier.border(1.dp, colors.primary, RoundedCornerShape(8.dp)) else Modifier)
                            .clickable { isSilverStandard = true }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Silver Standard (612.36g)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSilverStandard) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSilverStandard) colors.onPrimaryContainer else colors.inkSecondary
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
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Gold Standard (87.48g)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (!isSilverStandard) FontWeight.Bold else FontWeight.Normal,
                            color = if (!isSilverStandard) colors.onPrimaryContainer else colors.inkSecondary
                        )
                    }
                }
            }
        }

        // Metal rate input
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = rateError != null,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                InlineErrorText(rateError)
            }
        }

        // Additional Gold / Silver Ornaments
        item {
            OutlinedTextField(
                value = additionalGoldSilverPaisaInput,
                onValueChange = { input ->
                    additionalGoldSilverPaisaInput = input.filter { ch -> ch.isDigit() || ch == '.' }
                },
                label = { Text("Gold / Jewelry / Merchandise Value (Optional)") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Summary Breakdown Card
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

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Total Bank & Cash Balances", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("(+) Additional Assets", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            Text(PkrFormatter.format(additionalPaisa), style = MaterialTheme.typography.bodySmall, color = colors.ink)
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outline))
                    Spacer(modifier = Modifier.height(2.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Eligible Wealth", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                        Text(if (privacyMode) "Rs. ••••••" else PkrFormatter.format(netEligibleWealth), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Nisab Threshold (${if (isSilverStandard) "Silver" else "Gold"})", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Text(if (privacyMode) "Rs. ••••••" else PkrFormatter.format(nisabThresholdPaisa), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }
        }

        // Zakat Obligation Result Card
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
                        text = if (isNisabReached) "Zakat is Due (2.5%)" else "Below Nisab Threshold",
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
                        Text(
                            text = "2.5% of net eligible wealth: ${if (privacyMode) "Rs. ••••••" else PkrFormatter.format(zakatPayablePaisa)}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = textColor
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
                                    note = "Eligible: ${PkrFormatter.format(netEligibleWealth)}, Rate: ${rateGramPaisa/100}/g"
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

                        if (snapshotSavedMessage != null) {
                            Text(
                                text = snapshotSavedMessage!!,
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
private fun ZakatFulfillmentProgressCard(
    progress: ZakatProgressSnapshot,
    privacyMode: Boolean,
    onPayRemaining: (() -> Unit)?
) {
    val colors = HisaabTheme.colors
    val calc = progress.latestCalculation ?: return
    val dateStr = remember(calc.createdAtEpochMs) {
        Instant.ofEpochMilli(calc.createdAtEpochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US))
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
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(Radius.pill)),
                    color = if (progress.isFulfilled) colors.income else colors.primary,
                    trackColor = colors.surfaceSunken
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
                    Instant.ofEpochMilli(calc.createdAtEpochMs)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .format(dateFmt)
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

@Composable
fun CharityLogContent(
    records: List<CharityRecordEntity>,
    zakatProgress: ZakatProgressSnapshot = ZakatProgressCalculator.calculate(emptyList(), emptyList()),
    privacyMode: Boolean,
    onAddClick: () -> Unit,
    onPayRemainingZakat: ((Long, Long?) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp
        if (records.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = if (isWideScreen) 24.dp else Space.l,
                    vertical = Space.l
                ),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                if (zakatProgress.obligationPaisa > 0L) {
                    item(key = "charity_log_empty_zakat_progress") {
                        ZakatFulfillmentProgressCard(
                            progress = zakatProgress,
                            privacyMode = privacyMode,
                            onPayRemaining = if (onPayRemainingZakat != null && zakatProgress.remainingPaisa > 0L) {
                                {
                                    onPayRemainingZakat(
                                        zakatProgress.remainingPaisa,
                                        zakatProgress.latestCalculation?.id
                                    )
                                }
                            } else null
                        )
                    }
                }
                item(key = "charity_log_empty_state") {
                    EmptyState(
                        icon = Icons.Default.VolunteerActivism,
                        title = "No Charity or Sadqah Recorded",
                        body = "Record and keep private logs of your Zakat, Sadqah, Fitrana, and Khairat disbursements.",
                        actionLabel = "Record Charity Payment",
                        onAction = onAddClick
                    )
                }
            }
        } else {
            val totalCharity = records.sumOf { it.amountPaisa }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = if (isWideScreen) 24.dp else Space.l,
                    vertical = Space.m
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (zakatProgress.obligationPaisa > 0L) {
                    item(key = "charity_log_zakat_progress") {
                        ZakatFulfillmentProgressCard(
                            progress = zakatProgress,
                            privacyMode = privacyMode,
                            onPayRemaining = if (onPayRemainingZakat != null && zakatProgress.remainingPaisa > 0L) {
                                {
                                    onPayRemainingZakat(
                                        zakatProgress.remainingPaisa,
                                        zakatProgress.latestCalculation?.id
                                    )
                                }
                            } else null
                        )
                    }
                }
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.m))
                            .border(1.dp, colors.outline, RoundedCornerShape(Radius.m)),
                        color = colors.surfaceRaised
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Space.l),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Total Recorded Charity", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text(
                                    text = if (privacyMode) "Rs. ••••••" else PkrFormatter.format(totalCharity),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                            Button(
                                onClick = onAddClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(Radius.s),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Record")
                            }
                        }
                    }
                }

                items(records, key = { it.id }) { record ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.m))
                            .border(1.dp, colors.outline, RoundedCornerShape(Radius.m)),
                        color = colors.surfaceRaised
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = record.recipientName.ifEmpty { record.category.name },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                                Text(
                                    text = "${record.category.name}" + if (record.note.isNotBlank()) " · ${record.note}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(record.amountPaisa),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.income
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddCharityPaymentDialog(
    accounts: List<AccountEntity>,
    initialCategory: CharityCategory = CharityCategory.SADQAH,
    initialAmountText: String = "",
    initialNote: String = "",
    onDismiss: () -> Unit,
    onConfirm: (
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String
    ) -> Unit
) {
    val colors = HisaabTheme.colors
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var recipient by remember { mutableStateOf("") }
    var amountText by remember(initialAmountText) { mutableStateOf(initialAmountText) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var recordCashMovement by remember(accounts) { mutableStateOf(accounts.isNotEmpty()) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }

    val parsedAmount = Money.parsePaisa(amountText)
    val amountError = if (amountText.isNotBlank() && (parsedAmount == null || parsedAmount <= 0L)) {
        "Enter an amount greater than Rs. 0."
    } else null
    val categoryOptions = remember {
        CharityCategory.entries.take(4).map { FilterPillOption(it, it.name.lowercase().replaceFirstChar { c -> c.uppercase() }) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(Radius.l),
        containerColor = colors.surfaceRaised,
        title = {
            Text(
                "Record Charity Disbursement",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HisaabFilterRow(
                    options = categoryOptions,
                    selectedValue = category,
                    onSelect = { category = it },
                    contentPadding = PaddingValues(0.dp)
                )

                Column {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount (PKR) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = amountError != null,
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(amountError)
                }

                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient or Organization (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.m),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (accounts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clickable { recordCashMovement = !recordCashMovement },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Deduct from Wallet", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.ink)
                            Text("Also log an expense in your ledger", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                        Switch(
                            checked = recordCashMovement,
                            onCheckedChange = { recordCashMovement = it }
                        )
                    }

                    if (recordCashMovement) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            accounts.forEach { acc ->
                                val isSelected = acc.id == selectedAccountId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.primary else colors.outline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedAccountId = acc.id },
                                    color = if (isSelected) colors.primaryContainer else colors.surface
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = if (isSelected) "●" else "○",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.inkSecondary,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        Text(
                                            text = acc.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.m),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parsedAmount ?: 0L
                    if (amount > 0L) {
                        onConfirm(
                            category,
                            recipient.trim(),
                            amount,
                            LocalDate.now().toEpochDay(),
                            selectedAccountId,
                            recordCashMovement,
                            note.trim()
                        )
                    }
                },
                enabled = parsedAmount != null && parsedAmount > 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Confirm & Record")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}
