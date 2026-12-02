package com.example.ui.screens.zakat

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.money.PkrFormatter
import com.example.core.zakat.ZakatProgressCalculator
import com.example.core.zakat.ZakatProgressSnapshot
import com.example.data.model.AccountEntity
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.domain.Money
import com.example.ui.components.EmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.time.LocalDate

@Composable
fun CharityLogContent(
    records: List<CharityRecordEntity>,
    zakatProgress: ZakatProgressSnapshot = ZakatProgressCalculator.calculate(emptyList(), emptyList()),
    privacyMode: Boolean,
    onAddClick: () -> Unit,
    onPayRemainingZakat: ((Long, Long?) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp
        if (records.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = if (isWideScreen) 24.dp else Space.l,
                    vertical = Space.l
                ),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                if (zakatProgress.obligationPaisa > 0L) {
                    item(key = "charity_log_empty_zakat_progress") {
                        ZakatFulfillmentProgressCard(
                            progress = zakatProgress,
                            privacyMode = privacyMode,
                            onPayRemaining = if (onPayRemainingZakat != null && zakatProgress.remainingPaisa > 0L) {
                                {
                                    onPayRemainingZakat(
                                        zakatProgress.remainingPaisa,
                                        zakatProgress.latestCalculation?.id
                                    )
                                }
                            } else null
                        )
                    }
                }
                item(key = "charity_log_empty_state") {
                    EmptyState(
                        icon = Icons.Default.VolunteerActivism,
                        title = "No Charity or Sadqah Recorded",
                        body = "Record and keep private logs of your Zakat, Sadqah, Fitrana, and Khairat disbursements.",
                        actionLabel = "Record Charity Payment",
                        onAction = onAddClick
                    )
                }
            }
        } else {
            val totalCharity = records.sumOf { it.amountPaisa }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = if (isWideScreen) 24.dp else Space.l,
                    vertical = Space.m
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (zakatProgress.obligationPaisa > 0L) {
                    item(key = "charity_log_zakat_progress") {
                        ZakatFulfillmentProgressCard(
                            progress = zakatProgress,
                            privacyMode = privacyMode,
                            onPayRemaining = if (onPayRemainingZakat != null && zakatProgress.remainingPaisa > 0L) {
                                {
                                    onPayRemainingZakat(
                                        zakatProgress.remainingPaisa,
                                        zakatProgress.latestCalculation?.id
                                    )
                                }
                            } else null
                        )
                    }
                }
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.m))
                            .border(1.dp, colors.outline, RoundedCornerShape(Radius.m)),
                        color = colors.surfaceRaised
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Space.l),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Total Recorded Charity", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text(
                                    text = if (privacyMode) "Rs. ••••••" else PkrFormatter.format(totalCharity),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                            Button(
                                onClick = onAddClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(Radius.s),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Record")
                            }
                        }
                    }
                }

                items(records, key = { it.id }) { record ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.m))
                            .border(1.dp, colors.outline, RoundedCornerShape(Radius.m)),
                        color = colors.surfaceRaised
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = record.recipientName.ifEmpty { record.category.name },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                                Text(
                                    text = "${record.category.name}" + if (record.note.isNotBlank()) " · ${record.note}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(record.amountPaisa),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.income
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddCharityPaymentDialog(
    accounts: List<AccountEntity>,
    initialCategory: CharityCategory = CharityCategory.SADQAH,
    initialAmountText: String = "",
    initialNote: String = "",
    onDismiss: () -> Unit,
    onConfirm: (
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String
    ) -> Unit
) {
    val colors = HisaabTheme.colors
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var recipient by remember { mutableStateOf("") }
    var amountText by remember(initialAmountText) { mutableStateOf(initialAmountText) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var recordCashMovement by remember(accounts) { mutableStateOf(accounts.isNotEmpty()) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }

    val parsedAmount = Money.parsePaisa(amountText)
    val amountError = if (amountText.isNotBlank() && (parsedAmount == null || parsedAmount <= 0L)) {
        "Enter an amount greater than Rs. 0."
    } else null
    val categoryOptions = remember {
        CharityCategory.entries.take(4).map { FilterPillOption(it, it.name.lowercase().replaceFirstChar { c -> c.uppercase() }) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(Radius.l),
        containerColor = colors.surfaceRaised,
        title = {
            Text(
                "Record Charity Disbursement",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HisaabFilterRow(
                    options = categoryOptions,
                    selectedValue = category,
                    onSelect = { category = it },
                    contentPadding = PaddingValues(0.dp)
                )

                Column {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount (PKR) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = amountError != null,
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(amountError)
                }

                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient or Organization (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.m),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (accounts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clickable { recordCashMovement = !recordCashMovement },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Deduct from Wallet", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.ink)
                            Text("Also log an expense in your ledger", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                        Switch(
                            checked = recordCashMovement,
                            onCheckedChange = { recordCashMovement = it }
                        )
                    }

                    if (recordCashMovement) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            accounts.forEach { acc ->
                                val isSelected = acc.id == selectedAccountId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.primary else colors.outline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedAccountId = acc.id },
                                    color = if (isSelected) colors.primaryContainer else colors.surface
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = if (isSelected) "●" else "○",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.inkSecondary,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        Text(
                                            text = acc.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.m),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parsedAmount ?: 0L
                    if (amount > 0L) {
                        onConfirm(
                            category,
                            recipient.trim(),
                            amount,
                            LocalDate.now().toEpochDay(),
                            selectedAccountId,
                            recordCashMovement,
                            note.trim()
                        )
                    }
                },
                enabled = parsedAmount != null && parsedAmount > 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Confirm & Record")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}
