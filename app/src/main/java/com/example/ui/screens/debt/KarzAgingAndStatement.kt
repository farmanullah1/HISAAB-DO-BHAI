package com.example.ui.screens.debt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.export.PartyStatementData
import com.example.core.export.PartyStatementRenderer
import com.example.core.finance.KarzAgingBucket
import com.example.core.finance.KarzAgingSummary
import com.example.core.finance.KarzPersonSummary
import com.example.core.money.PkrFormatter
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.launch

@Composable
fun KarzAgingStrip(
    summary: KarzAgingSummary,
    selectedBucket: KarzAgingBucket,
    onSelectBucket: (KarzAgingBucket) -> Unit,
    horizontalGutter: PaddingValues,
    modifier: Modifier = Modifier
) {
    val options = remember(summary) {
        KarzAgingBucket.entries.map { bucket ->
            FilterPillOption(
                value = bucket,
                label = bucket.label,
                count = summary.countFor(bucket),
                testTag = "karz_aging_${bucket.name.lowercase()}"
            )
        }
    }
    GlassFilterRow(
        options = options,
        selectedValue = selectedBucket,
        onSelect = onSelectBucket,
        contentPadding = horizontalGutter,
        modifier = modifier.testTag("karz_aging_strip")
    )
}

@Composable
fun PartyStatementPreviewDialog(
    person: KarzPersonSummary,
    defaultHidePrivateDetails: Boolean,
    onDismiss: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = HisaabTheme.colors

    val privacyExtras = com.example.ui.theme.LocalPrivacyExtras.current
    var hidePrivateDetails by remember(defaultHidePrivateDetails, privacyExtras.defaultShareHideDetails) {
        mutableStateOf(defaultHidePrivateDetails || privacyExtras.defaultShareHideDetails)
    }
    var isExportingPng by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val statementData = remember(person, hidePrivateDetails) {
        PartyStatementData.build(
            personName = person.displayName,
            debts = person.debts,
            hidePrivateDetails = hidePrivateDetails
        )
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Party Statement · ${person.displayName}",
        actions = {
            GlassButton(onClick = onDismiss, variant = GlassButtonVariant.Quiet) {
                Text("Close")
            }
            GlassButton(
                onClick = {
                    isExportingPng = true
                    errorMessage = null
                    scope.launch {
                        PartyStatementRenderer.exportAndSharePng(context, statementData)
                            .onFailure {
                                val msg = "PNG export failed: ${it.message ?: "Unknown error"}"
                                errorMessage = msg
                                onError(msg)
                            }
                        isExportingPng = false
                    }
                },
                enabled = !isExportingPng && !isExportingPdf,
                loading = isExportingPng,
                variant = GlassButtonVariant.Tonal,
                testTag = "party_statement_export_png",
                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text("PNG Card")
            }
            GlassButton(
                onClick = {
                    isExportingPdf = true
                    errorMessage = null
                    scope.launch {
                        PartyStatementRenderer.exportAndSharePdf(context, statementData)
                            .onFailure {
                                val msg = "PDF export failed: ${it.message ?: "Unknown error"}"
                                errorMessage = msg
                                onError(msg)
                            }
                        isExportingPdf = false
                    }
                },
                enabled = !isExportingPng && !isExportingPdf,
                loading = isExportingPdf,
                variant = GlassButtonVariant.Primary,
                testTag = "party_statement_export_pdf",
                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text("PDF")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hide private details",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink
                    )
                    Text(
                        text = "Mask phone number and loan descriptions",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
                Spacer(Modifier.width(Space.s))
                Switch(
                    checked = hidePrivateDetails,
                    onCheckedChange = { hidePrivateDetails = it },
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("party_statement_privacy_switch")
                )
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Owes you", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    Text(
                        text = PkrFormatter.format(statementData.totalReceivablePaisa),
                        style = AmountStyle.row,
                        color = colors.income,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("You owe", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    Text(
                        text = PkrFormatter.format(statementData.totalPayablePaisa),
                        style = AmountStyle.row,
                        color = colors.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "${statementData.activeCount} open · ${statementData.settledCount} closed · ${statementData.lines.size} total entries",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )

            InlineErrorText(errorMessage)
        }
    }
}
