package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.csv.CsvColumnMapping
import com.example.core.csv.CsvParseResult
import com.example.core.csv.CsvStatementParser
import com.example.core.csv.ParsedCsvRow
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CsvMappingProfileEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.RecurringRuleEntity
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
    onDismiss: () -> Unit,
    savedProfiles: List<CsvMappingProfileEntity> = emptyList(),
    onSaveProfile: ((CsvMappingProfileEntity) -> Unit)? = null,
    onDeleteProfile: ((CsvMappingProfileEntity) -> Unit)? = null,
    onCreateRecurringRule: ((title: String, amountPaisa: Long, accountId: Long, categoryId: Long, frequency: com.example.data.model.RecurringFrequency, startDateEpochMs: Long) -> Unit)? = null,
    ledgerBooks: List<LedgerBookEntity> = emptyList(),
    activeLedgerId: Long = 1L,
    recurringRules: List<RecurringRuleEntity> = emptyList(),
    onCommitWithLedger: ((rows: List<ParsedCsvRow>, accountId: Long, expenseCatId: Long, incomeCatId: Long, ledgerId: Long) -> Unit)? = null,
    driftThresholdPercent: Int = 15,
    onSelectDriftThreshold: ((Int) -> Unit)? = null,
    onUpdateRecurringRule: ((RecurringRuleEntity) -> Unit)? = null,
    categoryDriftThresholds: Map<Long, Int> = emptyMap(),
    onCommitted: ((importedCount: Int) -> Unit)? = null,
    autoCategoryRules: List<com.example.data.model.AutoCategoryRuleEntity> = emptyList()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = LocalMoneyFormat.current

    var rawCsvText by remember { mutableStateOf<String?>(null) }
    var activeMapping by remember { mutableStateOf<CsvColumnMapping?>(null) }
    var activeProfileId by remember { mutableStateOf<Long?>(null) }
    var parseResult by remember { mutableStateOf<CsvParseResult?>(null) }
    var fileLabel by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSaveProfileRow by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }
    var profileToDelete by remember { mutableStateOf<CsvMappingProfileEntity?>(null) }
    var addedSuggestionKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var updatedDriftRuleIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedLedgerId by remember { mutableStateOf(activeLedgerId) }
    var selectedAccountId by remember {
        mutableStateOf(accounts.firstOrNull { it.ledgerId == activeLedgerId }?.id ?: accounts.firstOrNull()?.id)
    }

    val targetAccountId = selectedAccountId?.takeIf { id -> accounts.any { it.id == id } } ?: accounts.firstOrNull()?.id
    val defaultExpCat = expenseCategories.firstOrNull()?.id
    val defaultIncCat = incomeCategories.firstOrNull()?.id

    fun reparseWithMapping(text: String, mapping: CsvColumnMapping) {
        scope.launch {
            errorMessage = null
            runCatching {
                val fps = loadExistingFingerprints()
                CsvStatementParser.parse(text, mapping, existingFingerprints = fps)
            }.onSuccess { result ->
                activeMapping = mapping
                parseResult = result
            }.onFailure { err ->
                errorMessage = err.message ?: "Failed to parse CSV"
            }
        }
    }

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
                val mapping = activeMapping ?: CsvStatementParser.autoDetectMapping(rawRows.first())
                val fps = loadExistingFingerprints()
                Triple(text, mapping, CsvStatementParser.parse(text, mapping, existingFingerprints = fps))
            }.onSuccess { (text, mapping, result) ->
                rawCsvText = text
                activeMapping = mapping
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

                if (savedProfiles.isNotEmpty()) {
                    Text(
                        text = "Saved Bank Profiles",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        savedProfiles.forEach { profile ->
                            val selected = activeProfileId == profile.id
                            Surface(
                                shape = RoundedCornerShape(Radius.pill),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.primary else glass.borderEdge
                                ),
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .clickable {
                                        val mapping = CsvColumnMapping(
                                            dateColumn = profile.dateColumn,
                                            descriptionColumn = profile.descriptionColumn,
                                            amountColumn = profile.amountColumn,
                                            debitColumn = profile.debitColumn,
                                            creditColumn = profile.creditColumn,
                                            datePattern = profile.datePattern,
                                            hasHeaderRow = profile.hasHeaderRow
                                        )
                                        activeProfileId = profile.id
                                        activeMapping = mapping
                                        profile.defaultLedgerId?.let { lid ->
                                            if (ledgerBooks.isEmpty() || ledgerBooks.any { it.id == lid }) {
                                                selectedLedgerId = lid
                                            }
                                        }
                                        profile.defaultAccountId?.let { aid ->
                                            if (accounts.any { it.id == aid }) {
                                                selectedAccountId = aid
                                            }
                                        }
                                        rawCsvText?.let { reparseWithMapping(it, mapping) }
                                    }
                                    .testTag("csv_profile_chip_${profile.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = if (onDeleteProfile != null) 2.dp else 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink,
                                        maxLines = 1
                                    )
                                    if (onDeleteProfile != null) {
                                        IconButton(
                                            onClick = { profileToDelete = profile },
                                            modifier = Modifier.size(Sizes.minTouch)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Delete profile ${profile.name}",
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

                if (ledgerBooks.size >= 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Book:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        ledgerBooks.forEach { book ->
                            val selected = selectedLedgerId == book.id
                            Surface(
                                shape = RoundedCornerShape(Radius.pill),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(1.dp, if (selected) colors.primary else glass.borderEdge),
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .clickable { selectedLedgerId = book.id }
                                    .testTag("csv_book_chip_${book.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = book.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                }
                            }
                        }
                    }
                }
                if (accounts.size >= 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Wallet:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        accounts.forEach { acc ->
                            val selected = targetAccountId == acc.id
                            Surface(
                                shape = RoundedCornerShape(Radius.pill),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(1.dp, if (selected) colors.primary else glass.borderEdge),
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .clickable { selectedAccountId = acc.id }
                                    .testTag("csv_wallet_chip_${acc.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeMapping != null && onSaveProfile != null) {
                    if (!showSaveProfileRow) {
                        TextButton(
                            onClick = { showSaveProfileRow = true },
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .testTag("csv_save_profile_toggle")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Profile")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = newProfileName,
                                onValueChange = { newProfileName = it.take(40) },
                                label = { Text("Profile name (e.g. Meezan)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("csv_profile_name_input")
                            )
                            TextButton(
                                onClick = {
                                    val mapping = activeMapping ?: return@TextButton
                                    val clean = newProfileName.trim()
                                    if (clean.isEmpty()) return@TextButton
                                    onSaveProfile(
                                        CsvMappingProfileEntity(
                                            name = clean,
                                            dateColumn = mapping.dateColumn,
                                            descriptionColumn = mapping.descriptionColumn,
                                            amountColumn = mapping.amountColumn,
                                            debitColumn = mapping.debitColumn,
                                            creditColumn = mapping.creditColumn,
                                            datePattern = mapping.datePattern,
                                            hasHeaderRow = mapping.hasHeaderRow,
                                            defaultLedgerId = selectedLedgerId,
                                            defaultAccountId = targetAccountId
                                        )
                                    )
                                    newProfileName = ""
                                    showSaveProfileRow = false
                                },
                                enabled = newProfileName.trim().isNotEmpty(),
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .testTag("csv_profile_save_confirm")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.expense)
                }

                parseResult?.let { result ->
                    Text(
                        text = pluralStringResource(R.plurals.csv_preview_summary, duplicateCount, newRows.size, duplicateCount, result.skippedCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )

                    if (autoCategoryRules.isNotEmpty() && newRows.isNotEmpty()) {
                        val matchedCount = remember(newRows, autoCategoryRules) {
                            com.example.core.finance.AutoCategoryMatcher.countMatches(
                                newRows.map { it.description to it.type },
                                autoCategoryRules
                            )
                        }
                        if (matchedCount > 0) {
                            Text(
                                text = "Auto-categorized $matchedCount of ${newRows.size} new rows via Smart Rules",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.income,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("csv_auto_categorized_badge")
                            )
                        }
                    }

                    val driftAlerts = remember(result.parsedRows, recurringRules, driftThresholdPercent, categoryDriftThresholds) {
                        com.example.core.csv.CsvRecurringDetector.detectDrift(
                            rows = result.parsedRows,
                            activeRules = recurringRules,
                            thresholdPercent = driftThresholdPercent.toDouble(),
                            categoryThresholds = categoryDriftThresholds
                        )
                    }
                    if (recurringRules.isNotEmpty() && onSelectDriftThreshold != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Drift:",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                            listOf(5, 10, 15, 25).forEach { pct ->
                                val selected = driftThresholdPercent == pct
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = if (selected) colors.warning.copy(alpha = 0.2f) else glass.subtleFill,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) colors.warning else glass.borderEdge
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .clickable { onSelectDriftThreshold(pct) }
                                        .testTag("csv_drift_threshold_$pct")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.warning else colors.ink
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (driftAlerts.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(Radius.s),
                            color = colors.warning.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("csv_drift_alerts_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = colors.warning, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Bill drift detected (${driftAlerts.size}) · ≥$driftThresholdPercent%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.warning
                                    )
                                }
                                driftAlerts.take(3).forEach { alert ->
                                    val matchingRule = recurringRules.firstOrNull { it.id == alert.ruleId }
                                    val isUpdated = alert.ruleId in updatedDriftRuleIds
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${alert.ruleTitle}: ${moneyFmt.format(alert.actualAmountPaisa)} vs ${moneyFmt.format(alert.expectedAmountPaisa)} (+${String.format(java.util.Locale.US, "%.0f%%", alert.driftPercent)} · limit ${alert.appliedThresholdPercent.toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (onUpdateRecurringRule != null && matchingRule != null) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(Radius.pill),
                                                color = if (isUpdated) colors.income.copy(alpha = 0.18f) else colors.primaryContainer,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isUpdated) colors.income else colors.primary.copy(alpha = 0.6f)
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = Sizes.minTouch)
                                                    .clip(RoundedCornerShape(Radius.pill))
                                                    .clickable(enabled = !isUpdated) {
                                                        onUpdateRecurringRule(
                                                            matchingRule.copy(amountPaisa = alert.actualAmountPaisa)
                                                        )
                                                        updatedDriftRuleIds = updatedDriftRuleIds + alert.ruleId
                                                    }
                                                    .testTag("csv_drift_update_rule_${alert.ruleId}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isUpdated) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = colors.income, modifier = Modifier.size(14.dp))
                                                    }
                                                    Text(
                                                        text = if (isUpdated) "Updated" else "Update rule",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isUpdated) colors.income else colors.onPrimaryContainer,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val suggestions = remember(result.parsedRows) {
                        com.example.core.csv.CsvRecurringDetector.detect(result.parsedRows)
                    }
                    if (suggestions.isNotEmpty() && onCreateRecurringRule != null && targetAccountId != null && defaultExpCat != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Repeat,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Repeated bills detected — tap to track",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                suggestions.forEach { s ->
                                    val added = s.merchantKey in addedSuggestionKeys
                                    Surface(
                                        shape = RoundedCornerShape(Radius.pill),
                                        color = if (added) colors.income.copy(alpha = 0.2f) else colors.primaryContainer.copy(alpha = 0.6f),
                                        border = BorderStroke(1.dp, if (added) colors.income else colors.primary.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .heightIn(min = Sizes.minTouch)
                                            .clip(RoundedCornerShape(Radius.pill))
                                            .clickable(enabled = !added) {
                                                onCreateRecurringRule(
                                                    s.displayTitle,
                                                    s.averageAmountPaisa,
                                                    targetAccountId,
                                                    defaultExpCat,
                                                    s.suggestedFrequency,
                                                    s.latestDateEpochMs
                                                )
                                                addedSuggestionKeys = addedSuggestionKeys + s.merchantKey
                                            }
                                            .testTag("csv_recurring_suggestion_${s.merchantKey}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (added) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = colors.income, modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                text = "${s.displayTitle.take(18)} · ${s.suggestedFrequency.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.ink,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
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
                    if (onCommitWithLedger != null) {
                        onCommitWithLedger(newRows, acc, exp, inc, selectedLedgerId)
                    } else {
                        onCommit(newRows, acc, exp, inc)
                    }
                    onCommitted?.invoke(newRows.size)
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

    profileToDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            containerColor = colors.surfaceRaised,
            title = { Text("Delete Profile?") },
            text = { Text("Remove saved CSV mapping profile \"${profile.name}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProfile?.invoke(profile)
                        if (activeProfileId == profile.id) activeProfileId = null
                        profileToDelete = null
                    },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Delete", color = colors.expense)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { profileToDelete = null },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
