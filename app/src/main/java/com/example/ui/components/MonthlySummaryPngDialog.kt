package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.export.MonthlySummaryCardData
import com.example.core.export.MonthlySummaryPngRenderer
import com.example.core.export.SummaryCardTemplate
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes

@Composable
fun MonthlySummaryPngDialog(
    data: MonthlySummaryCardData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = LocalMoneyFormat.current

    var template by remember { mutableStateOf(SummaryCardTemplate.EMERALD_HERO) }
    var hideAmounts by remember { mutableStateOf(data.hideExactAmounts) }

    val previewBitmap = remember(data, template, hideAmounts, moneyFmt) {
        MonthlySummaryPngRenderer.render(
            data = data.copy(hideExactAmounts = hideAmounts),
            template = template,
            moneyFormat = moneyFmt
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.share_summary_card_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryCardTemplate.entries.forEach { t ->
                        val selected = template == t
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = if (selected) colors.primaryContainer else glass.subtleFill,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .clickable { template = t }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = t.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimaryContainer else colors.ink
                                )
                            }
                        }
                    }
                }

                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Monthly summary card preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(Radius.m))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.share_summary_hide_amounts), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    Switch(checked = hideAmounts, onCheckedChange = { hideAmounts = it }, colors = hisaabSwitchColors())
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                runCatching { MonthlySummaryPngRenderer.writeAndShare(context, previewBitmap) }
                onDismiss()
            }) {
                Text(stringResource(R.string.action_share))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
