package com.example.ui.screens.kameti

import com.example.ui.util.showDatePickerSafely
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.finance.KametiAnalyticsSummary
import com.example.core.finance.KametiCalculator
import com.example.core.finance.KametiEffectiveStatus
import com.example.core.finance.KametiMemberTurnEntry
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)

@Composable
fun KametiRescheduleDialog(
    contribution: KametiContributionEntity,
    onDismiss: () -> Unit,
    onConfirm: (newDateEpochDay: Long, shiftFollowingPending: Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    var selectedDay by remember(contribution.id) { mutableStateOf(contribution.dueDateEpochDay) }
    var shiftFollowing by remember { mutableStateOf(false) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Reschedule Installment #${contribution.installmentIndex}",
        subtitle = "Adjust due date for irregular committee cycles",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = { onConfirm(selectedDay, shiftFollowing) },
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_kameti_reschedule_button"
            ) {
                Text("Save Date")
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                .clickable {
                    val cur = runCatching { LocalDate.ofEpochDay(selectedDay) }.getOrDefault(LocalDate.now())
                    context.showDatePickerSafely(
                        year = cur.year,
                        monthZeroIndexed = cur.monthValue - 1,
                        dayOfMonth = cur.dayOfMonth,
                        onDateSet = { y, m, d ->
                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                .onSuccess { selectedDay = it }
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Due Date: ${
                    runCatching {
                        LocalDate.ofEpochDay(selectedDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                    }.getOrDefault("Unknown date")
                }",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shift subsequent pending rounds",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink
                )
                Text(
                    text = "Moves later unpaid installments by the same day difference",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
            Switch(
                checked = shiftFollowing,
                onCheckedChange = { shiftFollowing = it },
                colors = hisaabSwitchColors()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)

@Composable
fun RecordKametiContributionDialog(
    contribution: KametiContributionEntity,
    accounts: List<AccountEntity>,
    onSaveReceiptImage: (suspend (Uri) -> String?)? = null,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, amountPaisa: Long, dateEpochDay: Long, note: String, receiptPath: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val remainingPaisa = (contribution.expectedPaisa - contribution.paidPaisa).coerceAtLeast(0L)
    var amountInput by remember(contribution.id) { mutableStateOf(PkrFormatter.toDecimalString(remainingPaisa)) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(accounts) {
        if (selectedAccountId == 0L || accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = accounts.firstOrNull()?.id ?: 0L
        }
    }
    var paymentDateEpochDay by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    var note by remember { mutableStateOf("") }
    var receiptPath by remember { mutableStateOf<String?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onSaveReceiptImage != null) {
            scope.launch {
                receiptPath = onSaveReceiptImage(uri)
            }
        }
    }

    val amountPaisa = PkrFormatter.parsePaisa(amountInput) ?: 0L
    val amountError = when {
        amountPaisa <= 0L -> "Enter an amount greater than zero"
        amountPaisa > remainingPaisa -> "Cannot exceed remaining ${PkrFormatter.format(remainingPaisa)}"
        else -> null
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Record Contribution #${contribution.installmentIndex}",
        subtitle = "Remaining due: ${PkrFormatter.format(remainingPaisa)} · Deducts from wallet atomically",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    if (amountError == null && selectedAccountId > 0L) {
                        onConfirm(selectedAccountId, amountPaisa, paymentDateEpochDay, note.trim(), receiptPath)
                    }
                },
                enabled = selectedAccountId > 0L && amountError == null,
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_kameti_contribution_button"
            ) {
                Text("Confirm Payment")
            }
        }
    ) {
        OutlinedTextField(
            value = amountInput,
            onValueChange = { input ->
                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                    amountInput = input
                }
            },
            label = { Text("Payment Amount (PKR) *") },
            singleLine = true,
            isError = amountError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = hisaabOutlinedTextFieldColors(),
            shape = RoundedCornerShape(Radius.m),
            modifier = Modifier.fillMaxWidth().testTag("kameti_contribution_amount_input")
        )
        InlineErrorText(amountError)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                .clickable {
                    val cur = runCatching { LocalDate.ofEpochDay(paymentDateEpochDay) }.getOrDefault(LocalDate.now())
                    context.showDatePickerSafely(
                        year = cur.year,
                        monthZeroIndexed = cur.monthValue - 1,
                        dayOfMonth = cur.dayOfMonth,
                        onDateSet = { y, m, d ->
                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                .onSuccess { paymentDateEpochDay = it }
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Paid Date: ${
                    runCatching {
                        LocalDate.ofEpochDay(paymentDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                    }.getOrDefault("Unknown date")
                }",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink
            )
        }

        if (accounts.isEmpty()) {
            InlineErrorText("Create an account in Settings first to record payments.")
        } else {
            Text("Wallet:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val isSelected = acc.id == selectedAccountId
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (isSelected) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.primaryContainer else glass.subtleFill)
                            .clickable { selectedAccountId = acc.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (onSaveReceiptImage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(10.dp))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (receiptPath != null) "Receipt attached" else "Attach Receipt (Opt.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink
                    )
                }
                if (receiptPath != null) {
                    IconButton(onClick = { receiptPath = null }, modifier = Modifier.size(Sizes.minTouch)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove receipt", tint = colors.inkSecondary)
                    }
                } else {
                    TextButton(
                        onClick = {
                            runCatching {
                                receiptPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text("Pick Photo", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ClaimKametiPayoutDialog(
    kameti: KametiEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, receivedPaisa: Long, dateEpochDay: Long, note: String) -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val expectedPaisa = kameti.expectedPayoutPaisa ?: (kameti.contributionPaisa * kameti.memberCount)
    var amountText by remember { mutableStateOf(PkrFormatter.toDecimalString(expectedPaisa)) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(accounts) {
        if (selectedAccountId == 0L || accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = accounts.firstOrNull()?.id ?: 0L
        }
    }
    var payoutDateEpochDay by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    var note by remember { mutableStateOf("") }
    val parsedAmount = PkrFormatter.parsePaisa(amountText)
    val amountError = if (parsedAmount == null || parsedAmount <= 0L) "Enter a valid payout amount." else null
    val variancePaisa = parsedAmount?.let { it - expectedPaisa }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Claim Committee Payout",
        subtitle = "Expected: ${PkrFormatter.format(expectedPaisa)} · Credits wallet as capital return",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    val parsed = parsedAmount ?: 0L
                    if (parsed > 0L && selectedAccountId > 0L) {
                        onConfirm(selectedAccountId, parsed, payoutDateEpochDay, note.trim())
                    }
                },
                enabled = selectedAccountId > 0L && parsedAmount != null && parsedAmount > 0L,
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_claim_payout_button"
            ) {
                Text("Claim Payout")
            }
        }
    ) {
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Actual Received Amount (PKR) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = amountError != null,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("claim_payout_amount_input")
        )
        InlineErrorText(amountError)

        if (variancePaisa != null && variancePaisa != 0L) {
            Text(
                text = "Expected vs Actual variance: ${if (variancePaisa > 0L) "+" else ""}${PkrFormatter.format(variancePaisa)}",
                style = MaterialTheme.typography.labelMedium,
                color = if (variancePaisa >= 0L) colors.income else colors.warning,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                .clickable {
                    val cur = runCatching { LocalDate.ofEpochDay(payoutDateEpochDay) }.getOrDefault(LocalDate.now())
                    context.showDatePickerSafely(
                        year = cur.year,
                        monthZeroIndexed = cur.monthValue - 1,
                        dayOfMonth = cur.dayOfMonth,
                        onDateSet = { y, m, d ->
                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                .onSuccess { payoutDateEpochDay = it }
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Received Date: ${
                    runCatching {
                        LocalDate.ofEpochDay(payoutDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                    }.getOrDefault("Unknown date")
                }",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink
            )
        }

        if (accounts.isEmpty()) {
            InlineErrorText("Create an account in Settings first to receive payouts.")
        } else {
            Text("Deposit Into Wallet:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val isSelected = acc.id == selectedAccountId
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (isSelected) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.primaryContainer else glass.subtleFill)
                            .clickable { selectedAccountId = acc.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (e.g. Organizer commission / Bonus)") },
            singleLine = true,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
