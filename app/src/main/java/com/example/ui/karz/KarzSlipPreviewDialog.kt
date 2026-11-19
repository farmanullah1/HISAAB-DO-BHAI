package com.example.ui.karz

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.DebtWithDetails
import com.example.domain.Money
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.InlineErrorText
import com.example.ui.theme.HisaabTheme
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

    var selectedTone by remember { mutableStateOf(KarzSlipGenerator.ReminderTone.POLITE_BILINGUAL) }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var isSharingSlip by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(2000)
            copiedNotice = false
        }
    }

    val reminderText = remember(debtDetails, selectedTone) {
        KarzSlipGenerator.generateReminderText(debtDetails, selectedTone)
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
                .clip(RoundedCornerShape(24.dp))
                .border(1.5.dp, colors.outline, RoundedCornerShape(24.dp))
                .testTag("karz_slip_preview_dialog"),
            color = colors.surfaceRaised,
            contentColor = colors.ink,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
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
                            text = "Polite reminder for ${debtDetails.debt.personName}",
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

                // Unified Reminder Tone Selector
                HisaabFilterRow(
                    options = toneOptions,
                    selectedValue = selectedTone,
                    onSelect = { selectedTone = it },
                    contentPadding = PaddingValues(0.dp)
                )

                // Message Text Preview Box with Copy
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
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
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Karz Reminder", reminderText))
                                    }.onSuccess {
                                        copiedNotice = true
                                        actionError = null
                                    }.onFailure { err ->
                                        val msg = err.message ?: "Unable to copy reminder text"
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
                }

                // Digital Slip Summary Box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Outstanding Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = Money.formatPkr(debtDetails.outstandingPaisa),
                            style = MaterialTheme.typography.titleMedium,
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
                            text = "PNG Slip Attached",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                    }
                }

                InlineErrorText(error = actionError)

                // Actions Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Main WhatsApp Action Button
                    Button(
                        onClick = {
                            isSharingSlip = true
                            actionError = null
                            coroutineScope.launch {
                                try {
                                    val slipUri = withContext(Dispatchers.IO) {
                                        KarzSlipGenerator.saveSlipToCache(context, debtDetails)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("share_whatsapp_slip_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        enabled = !isSharingSlip && !isGeneratingPdf
                    ) {
                        if (isSharingSlip) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Share via WhatsApp (Slip + Text)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // PDF Statement Export Button
                    OutlinedButton(
                        onClick = {
                            isGeneratingPdf = true
                            actionError = null
                            coroutineScope.launch {
                                try {
                                    val pdfUri = withContext(Dispatchers.IO) {
                                        KarzSlipGenerator.generatePdfStatement(context, debtDetails)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .testTag("export_pdf_statement_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                        enabled = !isSharingSlip && !isGeneratingPdf
                    ) {
                        if (isGeneratingPdf) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.ink,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = colors.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Export A4 PDF Statement",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                        }
                    }
                }
            }
        }
    }
}

