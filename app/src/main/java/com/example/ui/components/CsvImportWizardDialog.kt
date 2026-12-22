package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.csv.CsvParseResult
import com.example.core.csv.CsvStatementParser
import com.example.core.csv.ParsedCsvRow
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CsvImportWizardDialog(
    accounts: List<AccountEntity>,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    loadExistingFingerprints: suspend () -> Set<String>,
    onCommit: (rows: List<ParsedCsvRow>, accountId: Long, expenseCatId: Long, incomeCatId: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = LocalMoneyFormat.current

    var parseResult by remember { mutableStateOf<CsvParseResult?>(null) }
    var fileLabel by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val targetAccountId = accounts.firstOrNull()?.id
    val defaultExpCat = expenseCategories.firstOrNull()?.id
    val defaultIncCat = incomeCategories.firstOrNull()?.id

    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            errorMessage = null
            runCatching {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Unable to read selected file")
                }
                val rawRows = CsvStatementParser.parseRawLines(text)
                if (rawRows.isEmpty()) error("Selected CSV file is empty")
                val mapping = CsvStatementParser.autoDetectMapping(rawRows.first())
                val fps = loadExistingFingerprints()
                CsvStatementParser.parse(text, mapping, existingFingerprints = fps)
            }.onSuccess { result ->
                parseResult = result
                fileLabel = uri.lastPathSegment ?: "statement.csv"
            }.onFailure { err ->
                errorMessage = err.message ?: "Failed to parse CSV"
            }
        }
    }

    val newRows = parseResult?.parsedRows?.filterNot { it.isDuplicate }.orEmpty()
    val duplicateCount = parseResult?.parsedRows?.count { it.isDuplicate } ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.csv_import_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.csv_import_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )

                Button(
                    onClick = { openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .testTag("csv_pick_file_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(fileLabel ?: stringResource(R.string.csv_pick_file))
                }

                if (errorMessage != null) {
                    Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.expense)
                }

                parseResult?.let { result ->
                    Text(
                        text = stringResource(R.string.csv_preview_summary, newRows.size, duplicateCount, result.skippedCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(result.parsedRows.take(30), key = { "${it.rowIndex}_${it.fingerprint}" }) { row ->
                            Surface(
                                shape = RoundedCornerShape(Radius.s),
                                color = glass.subtleFill,
                                border = BorderStroke(1.dp, glass.borderEdge),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = if (row.isDuplicate) colors.inkSecondary else colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (row.isDuplicate) {
                                            Text(
                                                text = stringResource(R.string.csv_duplicate_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.warning
                                            )
                                        }
                                    }
                                    Text(
                                        text = (if (row.type == TransactionType.INCOME) "+" else "−") + moneyFmt.format(row.amountPaisa),
                                        style = AmountStyle.small,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (row.type == TransactionType.INCOME) colors.income else colors.expense
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acc = targetAccountId ?: return@Button
                    val exp = defaultExpCat ?: return@Button
                    val inc = defaultIncCat ?: exp
                    onCommit(newRows, acc, exp, inc)
                    onDismiss()
                },
                enabled = newRows.isNotEmpty() && targetAccountId != null && defaultExpCat != null,
                modifier = Modifier.testTag("csv_import_commit_button")
            ) {
                Text(stringResource(R.string.csv_import_commit, newRows.size))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
