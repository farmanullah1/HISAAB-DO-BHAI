package com.example.ui.components

import android.app.DatePickerDialog
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.export.StatementExporter
import com.example.core.export.StatementFormat
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private val STATEMENT_DATE_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

private enum class ExportPeriod(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Recorded Data"),
    CUSTOM("Custom Range")
}

private data class StatementPreviewState(
    val filtered: List<TransactionItem> = emptyList(),
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L
)

@Composable
fun StatementExportDialog(
    allTransactions: List<TransactionItem>,
    onGenerateFile: suspend (
        periodLabel: String,
        filtered: List<TransactionItem>,
        format: StatementFormat,
        scopedAccountId: Long?
    ) -> File,
    onDismiss: () -> Unit,
    accounts: List<AccountEntity> = emptyList(),
    onSuccess: (String) -> Unit = {},
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val scope = rememberCoroutineScope()

    var selectedPeriod by remember { mutableStateOf(ExportPeriod.THIS_MONTH) }
    var customStartDate by remember { mutableStateOf(LocalDate.now().minusDays(30)) }
    var customEndDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedFormat by remember { mutableStateOf(StatementFormat.PDF) }
    var isExporting by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }

    val isInvalidCustomRange = selectedPeriod == ExportPeriod.CUSTOM && customStartDate.isAfter(customEndDate)

    val previewState by produceState(
        initialValue = StatementPreviewState(),
        allTransactions,
        selectedPeriod,
        customStartDate,
        customEndDate,
        selectedAccountId
    ) {
        value = withContext(Dispatchers.Default) {
            if (selectedPeriod == ExportPeriod.CUSTOM && customStartDate.isAfter(customEndDate)) {
                StatementPreviewState()
            } else {
                val zone = ZoneId.systemDefault()
                val now = System.currentTimeMillis()
                val (startMs, endMs) = when (selectedPeriod) {
                    ExportPeriod.THIS_MONTH -> {
                        val cal = Calendar.getInstance().apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        cal.timeInMillis to null
                    }
                    ExportPeriod.LAST_30_DAYS -> (now - 30L * 24L * 60L * 60L * 1000L) to null
                    ExportPeriod.ALL_TIME -> null to null
                    ExportPeriod.CUSTOM -> {
                        val start = customStartDate.atStartOfDay(zone).toInstant().toEpochMilli()
                        val end = customEndDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
                        start to end
                    }
                }
                val scoped = StatementExporter.filterTransactions(
                    transactions = allTransactions,
                    startEpochMs = startMs,
                    endEpochMs = endMs,
                    accountId = selectedAccountId
                )
                val income = scoped
                    .filter { it.transaction.type == TransactionType.INCOME }
                    .sumOf { it.transaction.amountPaisa }
                val expense = scoped
                    .filter { it.transaction.type == TransactionType.EXPENSE }
                    .sumOf { it.transaction.amountPaisa }
                StatementPreviewState(scoped, income, expense)
            }
        }
    }

    val filtered = previewState.filtered
    val totalIncome = previewState.totalIncome
    val totalExpense = previewState.totalExpense

    val selectedAccountName = remember(accounts, selectedAccountId) {
        accounts.firstOrNull { it.id == selectedAccountId }?.name
    }
    val effectivePeriodLabel = remember(selectedPeriod, customStartDate, customEndDate, selectedAccountName) {
        val baseLabel = if (selectedPeriod == ExportPeriod.CUSTOM) {
            "${customStartDate.format(STATEMENT_DATE_FMT)} - ${customEndDate.format(STATEMENT_DATE_FMT)}"
        } else {
            selectedPeriod.label
        }
        StatementExporter.buildPeriodLabel(baseLabel, selectedAccountName)
    }

    val walletOptions = remember(accounts) {
        listOf(FilterPillOption<Long?>(null, "All Wallets")) +
            accounts.map { FilterPillOption<Long?>(it.id, it.name) }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        if (destUri != null) {
            scope.launch {
                isExporting = true
                exportError = null
                runCatching {
                    val tempFile = onGenerateFile(effectivePeriodLabel, filtered, selectedFormat, selectedAccountId)
                    val out = context.contentResolver.openOutputStream(destUri)
                        ?: error("Could not open destination file")
                    out.use { stream ->
                        tempFile.inputStream().use { input -> input.copyTo(stream) }
                    }
                }.onSuccess {
                    onSuccess("${selectedFormat.label} statement saved to device")
                    onDismiss()
                }.onFailure { err ->
                    val msg = "Export failed: ${err.message ?: "Unknown error"}"
                    exportError = msg
                    onError(msg)
                }
                isExporting = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 520.dp),
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        shape = RoundedCornerShape(Radius.l),
        title = {
            Text(
                text = "Export Financial Statement",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                Text(
                    text = "DATE RANGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                HisaabFilterRow(
                    options = ExportPeriod.entries.map {
                        FilterPillOption(value = it, label = it.label)
                    },
                    selectedValue = selectedPeriod,
                    onSelect = {
                        selectedPeriod = it
                        exportError = null
                    },
                    contentPadding = PaddingValues(0.dp)
                )

                if (selectedPeriod == ExportPeriod.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        DateRangeButton(
                            label = "From",
                            value = customStartDate.format(STATEMENT_DATE_FMT),
                            onClick = {
                                openStatementDatePicker(context, customStartDate) { picked ->
                                    customStartDate = picked
                                    exportError = null
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("statement_custom_start_button")
                        )
                        DateRangeButton(
                            label = "To",
                            value = customEndDate.format(STATEMENT_DATE_FMT),
                            onClick = {
                                openStatementDatePicker(context, customEndDate) { picked ->
                                    customEndDate = picked
                                    exportError = null
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("statement_custom_end_button")
                        )
                    }
                    if (isInvalidCustomRange) {
                        InlineErrorText("Start date must be on or before end date.")
                    }
                }

                if (accounts.isNotEmpty()) {
                    Text(
                        text = "WALLET SCOPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    HisaabFilterRow(
                        options = walletOptions,
                        selectedValue = selectedAccountId,
                        onSelect = {
                            selectedAccountId = it
                            exportError = null
                        },
                        contentPadding = PaddingValues(0.dp)
                    )
                }

                Text(
                    text = "EXPORT FORMAT",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    StatementFormat.entries.forEach { fmt ->
                        HisaabFilterChip(
                            label = fmt.label,
                            selected = selectedFormat == fmt,
                            leadingIcon = if (fmt == StatementFormat.PDF) Icons.Default.PictureAsPdf else Icons.Default.TableChart,
                            onClick = {
                                selectedFormat = fmt
                                exportError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(Radius.m),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(Space.m),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${filtered.size} transactions in scope",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = "Income: ${PkrFormatter.format(totalIncome)}  ·  Expense: ${PkrFormatter.format(totalExpense)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }

                InlineErrorText(error = exportError)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                OutlinedButton(
                    enabled = !isExporting && !isInvalidCustomRange && filtered.isNotEmpty(),
                    onClick = {
                        exportError = null
                        val safeBase = effectivePeriodLabel.lowercase(Locale.US)
                            .replace(Regex("[^a-z0-9]+"), "_")
                            .trim('_')
                            .ifBlank { "statement" }
                        createDocumentLauncher.launch("hisaab_${safeBase}.${selectedFormat.extension}")
                    },
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.ink)
                    Spacer(Modifier.width(4.dp))
                    Text("Save", color = colors.ink)
                }

                Button(
                    enabled = !isExporting && !isInvalidCustomRange && filtered.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            isExporting = true
                            exportError = null
                            runCatching {
                                val file = onGenerateFile(effectivePeriodLabel, filtered, selectedFormat, selectedAccountId)
                                StatementExporter.shareFile(context, file, selectedFormat)
                            }.onSuccess {
                                onDismiss()
                            }.onFailure { err ->
                                val msg = "Could not share file: ${err.message ?: "Unknown error"}"
                                exportError = msg
                                onError(msg)
                            }
                            isExporting = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isExporting) "Working..." else "Share")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

@Composable
private fun DateRangeButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    Surface(
        shape = RoundedCornerShape(Radius.m),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.m))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(14.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
            }
        }
    }
}

private fun openStatementDatePicker(
    context: Context,
    initialDate: LocalDate,
    onPicked: (LocalDate) -> Unit
) {
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            onPicked(LocalDate.of(year, month + 1, dayOfMonth))
        },
        initialDate.year,
        initialDate.monthValue - 1,
        initialDate.dayOfMonth
    ).show()
}
