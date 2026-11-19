package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.export.StatementExporter
import com.example.core.export.StatementFormat
import com.example.core.money.PkrFormatter
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

private enum class ExportPeriod(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Recorded Data")
}

@Composable
fun StatementExportDialog(
    allTransactions: List<TransactionItem>,
    onGenerateFile: suspend (periodLabel: String, filtered: List<TransactionItem>, format: StatementFormat) -> File,
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit = {},
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val scope = rememberCoroutineScope()

    var selectedPeriod by remember { mutableStateOf(ExportPeriod.THIS_MONTH) }
    var selectedFormat by remember { mutableStateOf(StatementFormat.PDF) }
    var isExporting by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }

    val filtered = remember(allTransactions, selectedPeriod) {
        val now = System.currentTimeMillis()
        val cutoff = when (selectedPeriod) {
            ExportPeriod.THIS_MONTH -> Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            ExportPeriod.LAST_30_DAYS -> now - 30L * 24L * 60L * 60L * 1000L
            ExportPeriod.ALL_TIME -> 0L
        }
        allTransactions.filter { it.transaction.dateEpochMs >= cutoff }
    }

    val totalIncome = remember(filtered) {
        filtered.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountPaisa }
    }
    val totalExpense = remember(filtered) {
        filtered.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountPaisa }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        if (destUri != null) {
            scope.launch {
                isExporting = true
                exportError = null
                runCatching {
                    val tempFile = onGenerateFile(selectedPeriod.label, filtered, selectedFormat)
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
                    enabled = !isExporting && filtered.isNotEmpty(),
                    onClick = {
                        exportError = null
                        val safeBase = selectedPeriod.label.lowercase().replace(' ', '_')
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
                    enabled = !isExporting && filtered.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            isExporting = true
                            exportError = null
                            runCatching {
                                val file = onGenerateFile(selectedPeriod.label, filtered, selectedFormat)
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

