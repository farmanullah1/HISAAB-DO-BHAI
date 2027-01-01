package com.example.ui.karz

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.core.money.PkrFormatter
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.InlineErrorText
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun KarzSlipPreviewDialog(
    debtDetails: DebtWithDetails,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass

    val defaultMode = remember(debtDetails.debt.id, debtDetails.outstandingPaisa, debtDetails.totalRepaidPaisa) {
        when {
            debtDetails.outstandingPaisa == 0L || debtDetails.debt.status == DebtStatus.SETTLED ->
                KarzSlipGenerator.SlipMode.FINAL_SETTLEMENT
            debtDetails.totalRepaidPaisa > 0L ->
                KarzSlipGenerator.SlipMode.REPAYMENT_RECEIPT
            else ->
                KarzSlipGenerator.SlipMode.REMINDER
        }
    }

    var selectedMode by remember(defaultMode) { mutableStateOf(defaultMode) }
    var selectedTone by remember { mutableStateOf(KarzSlipGenerator.ReminderTone.POLITE_BILINGUAL) }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var isGeneratingCsv by remember { mutableStateOf(false) }
    var isGeneratingPng by remember { mutableStateOf(false) }
    var isSharingSlip by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(2000)
            copiedNotice = false
        }
    }

    val reminderPrefix = com.example.ui.theme.LocalScreenCustomization.current.karzReminderPrefix.trim()
    val reminderText = remember(debtDetails, selectedTone, selectedMode, reminderPrefix) {
        val base = KarzSlipGenerator.generateReminderText(debtDetails, selectedTone, selectedMode)
        if (reminderPrefix.isNotBlank()) "$reminderPrefix\n\n$base" else base
    }

    val modeOptions = remember {
        listOf(
            FilterPillOption(KarzSlipGenerator.SlipMode.REMINDER, "Reminder", testTag = "mode_reminder"),
            FilterPillOption(KarzSlipGenerator.SlipMode.REPAYMENT_RECEIPT, "Receipt", testTag = "mode_receipt"),
            FilterPillOption(KarzSlipGenerator.SlipMode.FINAL_SETTLEMENT, "Settled", testTag = "mode_settlement"),
            FilterPillOption(KarzSlipGenerator.SlipMode.FULL_STATEMENT, "Statement", testTag = "mode_statement")
        )
    }

    val toneOptions = remember {
        listOf(
            FilterPillOption(KarzSlipGenerator.ReminderTone.POLITE_BILINGUAL, "Polite", testTag = "tone_polite"),
            FilterPillOption(KarzSlipGenerator.ReminderTone.FORMAL_BUSINESS, "Formal", testTag = "tone_formal"),
            FilterPillOption(KarzSlipGenerator.ReminderTone.DETAILED_BREAKDOWN, "Detailed", testTag = "tone_detailed")
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 540.dp)
                .testTag("karz_slip_preview_dialog"),
            color = glass.sheetFill,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, glass.borderEdge),
            shadowElevation = Elev.sheet,
            shape = RoundedCornerShape(Radius.xl)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = Space.s)) {
                        Text(
                            text = "Shareable Debt Slip & Statement",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Text(
                            text = "${selectedMode.label} for ${debtDetails.debt.personName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("close_slip_dialog_button")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.inkSecondary
                        )
                    }
                }

                // Slip Purpose / Mode Selector
                GlassFilterRow(
                    options = modeOptions,
                    selectedValue = selectedMode,
                    onSelect = { selectedMode = it },
                    contentPadding = PaddingValues(0.dp)
                )

                // Tone Selector
                GlassFilterRow(
                    options = toneOptions,
                    selectedValue = selectedTone,
                    onSelect = { selectedTone = it },
                    contentPadding = PaddingValues(0.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (copiedNotice) "COPIED TO CLIPBOARD" else "MESSAGE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (copiedNotice) colors.primary else colors.inkSecondary,
                            fontWeight = if (copiedNotice) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.8.sp
                        )
                        IconButton(
                            onClick = {
                                runCatching {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Karz Slip", reminderText))
                                }.onSuccess {
                                    copiedNotice = true
                                    actionError = null
                                }.onFailure { err ->
                                    val msg = err.message ?: "Unable to copy slip text"
                                    actionError = msg
                                    onError(msg)
                                }
                            },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("copy_reminder_text_button")
                        ) {
                            Icon(
                                imageVector = if (copiedNotice) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = if (copiedNotice) "Copied" else "Copy text",
                                tint = if (copiedNotice) colors.primary else colors.ink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = reminderText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (debtDetails.debt.kind == DebtKind.ITEM_SERVICE) "Remaining Est. Value" else "Outstanding Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = PkrFormatter.formatPaisa(debtDetails.outstandingPaisa),
                            style = AmountStyle.row,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "PNG Slip · ${selectedMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                    }
                }

                InlineErrorText(error = actionError)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassButton(
                        onClick = {
                            isSharingSlip = true
                            actionError = null
                            coroutineScope.launch {
                                try {
                                    val slipUri = withContext(Dispatchers.IO) {
                                        KarzSlipGenerator.saveSlipToCache(context, debtDetails, selectedMode)
                                    }
                                    KarzSlipGenerator.shareViaWhatsApp(context, reminderText, slipUri)
                                } catch (e: Exception) {
                                    val msg = "Sharing failed: ${e.message ?: "Unable to share slip"}"
                                    actionError = msg
                                    onError(msg)
                                } finally {
                                    isSharingSlip = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        variant = GlassButtonVariant.Primary,
                        loading = isSharingSlip,
                        enabled = !isSharingSlip && !isGeneratingPdf,
                        testTag = "share_whatsapp_slip_button",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    ) {
                        Text(
                            text = "Share via WhatsApp (Slip + Text)",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassButton(
                            onClick = {
                                isGeneratingPdf = true
                                actionError = null
                                coroutineScope.launch {
                                    try {
                                        val pdfUri = withContext(Dispatchers.IO) {
                                            KarzSlipGenerator.generatePdfStatement(context, debtDetails, selectedMode)
                                        }
                                        KarzSlipGenerator.sharePdf(context, pdfUri, debtDetails.debt.personName)
                                    } catch (e: Exception) {
                                        val msg = "PDF generation failed: ${e.message ?: "Unable to generate PDF"}"
                                        actionError = msg
                                        onError(msg)
                                    } finally {
                                        isGeneratingPdf = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            variant = GlassButtonVariant.Quiet,
                            loading = isGeneratingPdf,
                            enabled = !isSharingSlip && !isGeneratingPdf && !isGeneratingCsv,
                            testTag = "export_pdf_statement_button",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text(
                                text = "PDF",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        GlassButton(
                            onClick = {
                                isGeneratingCsv = true
                                actionError = null
                                coroutineScope.launch {
                                    try {
                                        val csvUri = withContext(Dispatchers.IO) {
                                            KarzSlipGenerator.generateCsvStatement(context, debtDetails)
                                        }
                                        KarzSlipGenerator.shareCsv(context, csvUri, debtDetails.debt.personName)
                                    } catch (e: Exception) {
                                        val msg = "CSV export failed: ${e.message ?: "Unable to export CSV"}"
                                        actionError = msg
                                        onError(msg)
                                    } finally {
                                        isGeneratingCsv = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            variant = GlassButtonVariant.Quiet,
                            loading = isGeneratingCsv,
                            enabled = !isSharingSlip && !isGeneratingPdf && !isGeneratingCsv,
                            testTag = "export_csv_statement_button",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.TableChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text(
                                text = "CSV",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        GlassButton(
                            onClick = {
                                isGeneratingPng = true
                                actionError = null
                                coroutineScope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        com.example.core.export.KarzReceiptPngRenderer.exportAndSharePng(context, debtDetails)
                                    }
                                    result.onFailure { e ->
                                        val msg = "Receipt card failed: ${e.message ?: "Unable to render PNG"}"
                                        actionError = msg
                                        onError(msg)
                                    }
                                    isGeneratingPng = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            variant = GlassButtonVariant.Quiet,
                            loading = isGeneratingPng,
                            enabled = !isSharingSlip && !isGeneratingPdf && !isGeneratingCsv && !isGeneratingPng,
                            testTag = "export_png_receipt_card_button"
                        ) {
                            Text(
                                text = "PNG Card",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
