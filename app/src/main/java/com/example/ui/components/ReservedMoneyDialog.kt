package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ReservedAmountEntity
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun ReservedMoneyDialog(
    reservedAmounts: List<ReservedAmountEntity>,
    onAddReserve: (title: String, amountPaisa: Long, note: String) -> Unit,
    onToggleActive: (ReservedAmountEntity) -> Unit,
    onDelete: (ReservedAmountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    var showAddForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Reserved Money",
        subtitle = "Reserved money sets aside funds for upcoming bills or commitments. It lowers your Available Balance without logging an expense yet.",
        actions = {
            if (!showAddForm) {
                GlassButton(
                    onClick = { showAddForm = true },
                    variant = GlassButtonVariant.Tonal
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(Space.xs))
                    Text("Reserve")
                }
            }
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Primary
            ) {
                Text("Done")
            }
        }
    ) {
        if (showAddForm) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "New Reservation",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            errorText = null
                        },
                        label = { Text("Purpose * (e.g. Utility Bills)") },
                        singleLine = true,
                        isError = errorText != null && title.isBlank(),
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reserve_title_input")
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                amountText = input
                                errorText = null
                            }
                        },
                        label = { Text("Amount (PKR) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = errorText != null && (Money.parsePaisa(amountText) ?: 0L) <= 0L,
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reserve_amount_input")
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (optional)") },
                        maxLines = 2,
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    InlineErrorText(error = errorText)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End)
                    ) {
                        TextButton(
                            onClick = {
                                showAddForm = false
                                errorText = null
                            },
                            modifier = Modifier.heightIn(min = Sizes.minTouch)
                        ) {
                            Text("Cancel", color = colors.inkSecondary)
                        }
                        Button(
                            onClick = {
                                if (title.isBlank()) {
                                    errorText = "Purpose title is required"
                                    return@Button
                                }
                                val paisa = Money.parsePaisa(amountText)
                                if (paisa == null || paisa <= 0L) {
                                    errorText = "Enter a valid amount greater than 0"
                                    return@Button
                                }
                                onAddReserve(title.trim(), paisa, note.trim())
                                title = ""
                                amountText = ""
                                note = ""
                                errorText = null
                                showAddForm = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = Sizes.minTouch)
                        ) {
                            Text("Save Reserve")
                        }
                    }
                }
            }
        }

        if (reservedAmounts.isEmpty() && !showAddForm) {
            Text(
                text = "No active reserves. Your Remaining Balance equals Total Balance.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reservedAmounts.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (item.isActive) colors.ink else colors.inkSecondary
                            )
                            Text(
                                text = Money.formatPkr(item.amountPaisa),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary
                            )
                            if (item.note.isNotBlank()) {
                                Text(
                                    text = item.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Switch(
                                checked = item.isActive,
                                onCheckedChange = { onToggleActive(item) },
                                colors = hisaabSwitchColors()
                            )

                            IconButton(
                                onClick = { onDelete(item) },
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete reserve",
                                    tint = colors.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

