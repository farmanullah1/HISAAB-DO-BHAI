package com.example.ui.screens.debt

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.finance.KarzCalculator
import com.example.core.finance.KarzPersonSummary
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEventType
import com.example.data.model.DebtStatus
import com.example.core.money.PkrFormatter
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.InlineErrorText
import com.example.ui.karz.KarzSlipGenerator
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KarzPersonHistoryDialog(
    person: KarzPersonSummary,
    privacyMode: Boolean,
    onDismiss: () -> Unit,
    onOpenDebt: (Long) -> Unit,
    onAddNewRecord: (DebtDirection) -> Unit,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy", locale) }
    var isExportingCsv by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var showStatementDialog by remember { mutableStateOf(false) }

    val combinedEvents = remember(person) {
        person.debts.flatMap { detail ->
            detail.events.map { ev -> detail to ev }
        }.sortedByDescending { it.second.dateEpochMs }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .testTag("karz_person_history_dialog"),
            color = glass.sheetFill,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, glass.borderEdge),
            shadowElevation = Elev.sheet,
            shape = RoundedCornerShape(Radius.xl)
        ) {
            Column(
                modifier = Modifier
                    .padding(Space.l)
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = person.displayName.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = person.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            Text(
                                text = buildString {
                                    if (person.phoneNumber.isNotBlank()) {
                                        append(person.phoneNumber)
                                        append(" · ")
                                    }
                                    append("${person.debts.size} record(s)")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(Sizes.minTouch)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.inkSecondary)
                    }
                }

                // Net position breakdown card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.l))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.l))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Owes You", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Text(
                                text = if (privacyMode) "••••" else PkrFormatter.formatPaisa(person.totalReceivablePaisa),
                                style = AmountStyle.row,
                                color = colors.income,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("You Owe", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Text(
                                text = if (privacyMode) "••••" else PkrFormatter.formatPaisa(person.totalPayablePaisa),
                                style = AmountStyle.row,
                                color = colors.expense,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val netColor = when {
                        person.netBalancePaisa > 0L -> colors.income
                        person.netBalancePaisa < 0L -> colors.expense
                        else -> colors.inkSecondary
                    }
                    val netText = when {
                        privacyMode -> "Net Position: ••••••"
                        person.netBalancePaisa > 0L -> "Net Position: ${PkrFormatter.formatPaisa(person.netBalancePaisa)} owed to you"
                        person.netBalancePaisa < 0L -> "Net Position: ${PkrFormatter.formatPaisa(-person.netBalancePaisa)} owed by you"
                        else -> "Net Position: Balanced (Rs. 0)"
                    }
                    Text(
                        text = netText,
                        style = MaterialTheme.typography.labelMedium,
                        color = netColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Export / Add quick actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val reminderPrefix = com.example.ui.theme.LocalScreenCustomization.current.karzReminderPrefix.trim()
                    GlassButton(
                        onClick = {
                            runCatching {
                                val baseText = KarzCalculator.buildPersonStatementText(person)
                                val text = if (reminderPrefix.isNotBlank()) "$reminderPrefix\n\n$baseText" else baseText
                                KarzSlipGenerator.shareViaWhatsApp(context, text, null)
                            }.onFailure { err ->
                                val msg = err.message ?: "Unable to share person summary"
                                actionError = msg
                                onError(msg)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        variant = GlassButtonVariant.Primary,
                        testTag = "share_person_summary_button",
                        leadingIcon = {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    ) {
                        Text("Share", maxLines = 1)
                    }

                    GlassButton(
                        onClick = {
                            isExportingCsv = true
                            actionError = null
                            scope.launch {
                                try {
                                    val uri = withContext(Dispatchers.IO) {
                                        KarzSlipGenerator.generatePersonCsvStatement(context, person)
                                    }
                                    KarzSlipGenerator.shareCsv(context, uri, person.displayName)
                                } catch (e: Exception) {
                                    val msg = "CSV export failed: ${e.message ?: "Unable to export"}"
                                    actionError = msg
                                    onError(msg)
                                } finally {
                                    isExportingCsv = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        variant = GlassButtonVariant.Quiet,
                        loading = isExportingCsv,
                        enabled = !isExportingCsv,
                        testTag = "export_person_csv_button",
                        leadingIcon = {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    ) {
                        Text("CSV", maxLines = 1)
                    }

                    GlassButton(
                        onClick = { showStatementDialog = true },
                        modifier = Modifier.weight(1f),
                        variant = GlassButtonVariant.Tonal,
                        testTag = "open_party_statement_button"
                    ) {
                        Text("Statement", maxLines = 1)
                    }
                }

                InlineErrorText(actionError)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "RECORDS WITH ${person.displayName.uppercase(locale)} (${person.debts.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val defaultDirection = if (person.netBalancePaisa < 0L) DebtDirection.I_TOOK else DebtDirection.I_GAVE
                    TextButton(
                        onClick = {
                            onDismiss()
                            onAddNewRecord(defaultDirection)
                        },
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .testTag("person_history_new_entry_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Entry")
                    }
                }

                person.debts.forEach { item ->
                    val isGave = item.debt.direction == DebtDirection.I_GAVE
                    val breakdown = item.quantityBreakdown
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .background(glass.subtleFill)
                            .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                            .clickable {
                                onDismiss()
                                onOpenDebt(item.debt.id)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val title = item.debt.itemDescription.ifBlank { item.debt.description.ifBlank { "Cash Karz" } }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = buildString {
                                append(if (isGave) "Owes You" else "You Owe")
                                append(" · ")
                                append(dateFormatter.format(Date(item.debt.dateEpochMs)))
                                if (breakdown != null) {
                                    append(" · ${KarzCalculator.formatQuantity(breakdown.remainingQuantity)}/${KarzCalculator.formatQuantity(breakdown.totalQuantity)} ${breakdown.unit}".trim())
                                }
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (privacyMode) "••••" else PkrFormatter.formatPaisa(item.outstandingPaisa),
                                    style = AmountStyle.row,
                                    color = if (item.debt.status == DebtStatus.SETTLED) colors.income else if (isGave) colors.income else colors.expense,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.calculatedStatus.name.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = colors.inkSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open record",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (combinedEvents.isNotEmpty()) {
                    Text(
                        text = "RECENT TIMELINE (${combinedEvents.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        letterSpacing = 0.8.sp
                    )
                    combinedEvents.take(12).forEach { (detail, ev) ->
                        val typeLabel = when (ev.type) {
                            DebtEventType.ORIGINAL_ADVANCE -> "Initial"
                            DebtEventType.ADDITIONAL_ADVANCE -> "Added"
                            DebtEventType.REPAYMENT -> "Repayment"
                            DebtEventType.ADJUSTMENT -> "Adjustment"
                            DebtEventType.WRITE_OFF -> "Written Off"
                        }
                        val cleanNote = KarzCalculator.displayNote(ev.note)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$typeLabel · ${dateFormatter.format(Date(ev.dateEpochMs))}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.ink
                                )
                                if (cleanNote.isNotBlank()) {
                                    Text(
                                        text = cleanNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (privacyMode) "••••" else PkrFormatter.formatPaisa(ev.amountPaisa),
                                style = AmountStyle.small,
                                fontWeight = FontWeight.Bold,
                                color = if (ev.type == DebtEventType.REPAYMENT) colors.income else colors.ink
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStatementDialog) {
        PartyStatementPreviewDialog(
            person = person,
            defaultHidePrivateDetails = privacyMode,
            onDismiss = { showStatementDialog = false },
            onError = { msg ->
                actionError = msg
                onError(msg)
            }
        )
    }
}
