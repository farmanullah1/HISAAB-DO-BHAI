package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.export.ZakatSummaryCsvExporter
import com.example.core.export.ZakatSummaryPngRenderer
import com.example.core.zakat.ZakatHistoryComparator
import com.example.core.zakat.ZakatProgressCalculator
import com.example.data.model.AccountEntity
import com.example.data.model.CharityCategory
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.screens.zakat.AddCharityPaymentDialog
import com.example.ui.screens.zakat.CharityLogContent
import com.example.ui.screens.zakat.ZakatCalculatorContent
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.viewmodel.HisaabViewModel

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
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(ZakatTab.CALCULATOR) }
    val charityRecords by viewModel.charityRecords.collectAsStateWithLifecycle()
    val zakatCalculations by viewModel.zakatCalculations.collectAsStateWithLifecycle()
    val totalBalancePaisa by viewModel.totalBalancePaisa.collectAsStateWithLifecycle()
    val karzSummary by viewModel.karzSummary.collectAsStateWithLifecycle()
    val physicalAssets by viewModel.physicalAssets.collectAsStateWithLifecycle()
    val zakatAutoSyncAssets by viewModel.zakatAutoSyncAssets.collectAsStateWithLifecycle()

    val zakatProgress = remember(zakatCalculations, charityRecords) {
        ZakatProgressCalculator.calculate(zakatCalculations, charityRecords)
    }
    val recentCalculations = remember(zakatCalculations) {
        zakatCalculations.sortedByDescending { it.createdAtEpochMs }.take(5)
    }
    val comparisonPoints = remember(zakatCalculations, charityRecords) {
        ZakatHistoryComparator.compareByYear(zakatCalculations, charityRecords)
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
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Zakat & Charity",
                subtitle = "Nisab calculator & giving log",
                onBack = onNavigateBack,
                actions = {
                    if (comparisonPoints.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                ZakatSummaryCsvExporter.exportAndShare(
                                    context = context,
                                    points = comparisonPoints,
                                    includeAmounts = !privacyMode
                                ).onFailure {
                                    Toast.makeText(context, "Could not export Zakat CSV", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("zakat_export_csv_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Export Zakat Summary CSV", tint = colors.primary)
                        }
                        IconButton(
                            onClick = {
                                ZakatSummaryPngRenderer.writeAndShare(
                                    context = context,
                                    points = comparisonPoints,
                                    includeAmounts = !privacyMode
                                ).onFailure {
                                    Toast.makeText(context, "Could not export Zakat summary card", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("zakat_share_png_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Zakat Summary PNG", tint = colors.primary)
                        }
                    }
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
                        comparisonPoints = comparisonPoints,
                        physicalAssets = physicalAssets,
                        autoSyncAssets = zakatAutoSyncAssets,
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
