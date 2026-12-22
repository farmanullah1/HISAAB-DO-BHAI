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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KametiScheduleSheet(
    editingKameti: KametiEntity? = null,
    existingContributions: List<KametiContributionEntity> = emptyList(),
    existingPayout: KametiPayoutEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        memberCount: Int,
        contributionPaisa: Long,
        cadence: KametiCadence,
        customIntervalDays: Int?,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        memberNames: List<String>,
        note: String
    ) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    val initialCustomDays = remember(editingKameti) {
        editingKameti?.let { KametiCalculator.parseCustomIntervalDays(it) }
    }
    var name by remember(editingKameti) { mutableStateOf(editingKameti?.name.orEmpty()) }
    var memberCountText by remember(editingKameti) {
        mutableStateOf((editingKameti?.memberCount ?: 10).toString())
    }
    var totalInstallmentsText by remember(editingKameti) {
        mutableStateOf((editingKameti?.totalInstallments ?: 10).toString())
    }
    var contributionText by remember(editingKameti) {
        mutableStateOf(editingKameti?.let { PkrFormatter.toDecimalString(it.contributionPaisa) }.orEmpty())
    }
    var expectedPayoutText by remember(editingKameti) {
        mutableStateOf(editingKameti?.expectedPayoutPaisa?.let { PkrFormatter.toDecimalString(it) }.orEmpty())
    }
    var cadenceMode by remember(editingKameti) {
        mutableStateOf(
            when {
                initialCustomDays != null -> 2
                editingKameti?.cadence == KametiCadence.WEEKLY -> 1
                else -> 0
            }
        )
    }
    var customDaysText by remember(editingKameti) {
        mutableStateOf(initialCustomDays?.toString() ?: "15")
    }
    var startDateEpochDay by remember(editingKameti) {
        mutableStateOf(editingKameti?.startDateEpochDay ?: LocalDate.now().toEpochDay())
    }
    var myPayoutInstallmentText by remember(editingKameti) {
        mutableStateOf((editingKameti?.myPayoutInstallment ?: 1).toString())
    }
    var membersText by remember(editingKameti) {
        mutableStateOf(
            editingKameti?.let { KametiCalculator.parseRawMemberInputs(it).joinToString(", ") }.orEmpty()
        )
    }
    var note by remember(editingKameti) {
        mutableStateOf(editingKameti?.let { KametiCalculator.displayNote(it.note) }.orEmpty())
    }

    val members = memberCountText.toIntOrNull() ?: 0
    val totalInstallments = totalInstallmentsText.toIntOrNull() ?: 0
    val contributionPaisa = PkrFormatter.parsePaisa(contributionText) ?: 0L
    val expectedPayoutPaisa = PkrFormatter.parsePaisa(expectedPayoutText)?.takeIf { it > 0L }
    val myInstallment = myPayoutInstallmentText.toIntOrNull() ?: 0
    val customDays = if (cadenceMode == 2) customDaysText.toIntOrNull() else null
    val resolvedCadence = if (cadenceMode == 1) KametiCadence.WEEKLY else KametiCadence.MONTHLY

    val scheduleValidation = remember(
        editingKameti,
        existingContributions,
        existingPayout,
        totalInstallments,
        myInstallment,
        contributionPaisa,
        customDays,
        cadenceMode
    ) {
        if (editingKameti != null) {
            KametiCalculator.validateScheduleUpdate(
                kameti = editingKameti,
                contributions = existingContributions,
                payout = existingPayout,
                newTotalInstallments = totalInstallments,
                newMyPayoutInstallment = myInstallment,
                newContributionPaisa = contributionPaisa,
                customIntervalDays = customDays
            )
        } else {
            null
        }
    }

    val nameError = if (name.isBlank()) "Enter a committee pool name." else null
    val membersError = if (members < 2) "Needs at least 2 members." else null
    val installmentsError = if (totalInstallments !in 2..120) "Must be 2..120 installments." else null
    val amountError = if (contributionText.isNotBlank() && contributionPaisa <= 0L) "Enter a valid installment amount." else null
    val customDaysError = if (cadenceMode == 2 && (customDays == null || customDays !in 1..365)) "Enter 1..365 days." else null
    val turnError = if (totalInstallments >= 2 && myInstallment !in 1..totalInstallments) "Turn must be 1..$totalInstallments." else null
    val editValidationError = scheduleValidation?.takeIf { !it.isValid }?.errorMessage

    val isValid = nameError == null &&
        membersError == null &&
        installmentsError == null &&
        contributionPaisa > 0L &&
        customDaysError == null &&
        turnError == null &&
        editValidationError == null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceRaised
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingKameti == null) "New Committee" else "Edit Committee Schedule",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Committee Name *") },
                placeholder = { Text("e.g. Mohalla Committee, Office BC") },
                singleLine = true,
                isError = nameError != null,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("kameti_name_input"),
                shape = RoundedCornerShape(Radius.m)
            )
            InlineErrorText(nameError)

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackPairs = maxWidth < 310.dp
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (stackPairs) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = memberCountText,
                                onValueChange = {
                                    val clean = it.filter { ch -> ch.isDigit() }
                                    memberCountText = clean
                                    if (editingKameti == null) {
                                        totalInstallmentsText = clean
                                    }
                                },
                                enabled = editingKameti == null,
                                label = { Text("Members *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = membersError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(membersError)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = totalInstallmentsText,
                                onValueChange = { totalInstallmentsText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Rounds / Count *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = installmentsError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("kameti_total_installments_input"),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(installmentsError)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = contributionText,
                                onValueChange = { contributionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Installment (PKR) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                isError = amountError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("kameti_contribution_input"),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(amountError)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = myPayoutInstallmentText,
                                onValueChange = { myPayoutInstallmentText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("My Turn (No.) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = turnError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("kameti_my_turn_input"),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(turnError)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = memberCountText,
                                    onValueChange = {
                                        val clean = it.filter { ch -> ch.isDigit() }
                                        memberCountText = clean
                                        if (editingKameti == null) {
                                            totalInstallmentsText = clean
                                        }
                                    },
                                    enabled = editingKameti == null,
                                    label = { Text("Members *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = membersError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(membersError)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = totalInstallmentsText,
                                    onValueChange = { totalInstallmentsText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Rounds / Count *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = installmentsError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("kameti_total_installments_input"),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(installmentsError)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = contributionText,
                                    onValueChange = { contributionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("Installment (PKR) *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    isError = amountError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("kameti_contribution_input"),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(amountError)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = myPayoutInstallmentText,
                                    onValueChange = { myPayoutInstallmentText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("My Turn (No.) *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = turnError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("kameti_my_turn_input"),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(turnError)
                            }
                        }
                    }

                    Text(
                        text = "Schedule Cadence",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Monthly", "Weekly", "Custom Days").forEachIndexed { idx, label ->
                            val selected = cadenceMode == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) colors.primaryContainer else Color.Transparent)
                                    .clickable { cadenceMode = idx }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("kameti_cadence_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.onPrimaryContainer else colors.inkSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (cadenceMode == 2) {
                        OutlinedTextField(
                            value = customDaysText,
                            onValueChange = { customDaysText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Days Between Rounds (1-365) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = customDaysError != null,
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("kameti_custom_interval_input"),
                            shape = RoundedCornerShape(Radius.m)
                        )
                        InlineErrorText(customDaysError)
                    }

                    if (stackPairs) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .border(1.dp, colors.outline, RoundedCornerShape(Radius.m))
                                .clickable {
                                    val cur = runCatching { LocalDate.ofEpochDay(startDateEpochDay) }.getOrDefault(LocalDate.now())
                                    context.showDatePickerSafely(
                                        year = cur.year,
                                        monthZeroIndexed = cur.monthValue - 1,
                                        dayOfMonth = cur.dayOfMonth,
                                        onDateSet = { y, m, d ->
                                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                                .onSuccess { startDateEpochDay = it }
                                        }
                                    )
                                }
                                .padding(12.dp),
                            color = colors.surface
                        ) {
                            Column {
                                Text("Start Date", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text(
                                    text = runCatching {
                                        LocalDate.ofEpochDay(startDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                                    }.getOrDefault("Unknown date"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.ink
                                )
                            }
                        }

                        OutlinedTextField(
                            value = expectedPayoutText,
                            onValueChange = { expectedPayoutText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Expected Payout (Opt.)") },
                            placeholder = { Text("Auto: pool total") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.m)
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .border(1.dp, colors.outline, RoundedCornerShape(Radius.m))
                                    .clickable {
                                        val cur = runCatching { LocalDate.ofEpochDay(startDateEpochDay) }.getOrDefault(LocalDate.now())
                                        context.showDatePickerSafely(
                                            year = cur.year,
                                            monthZeroIndexed = cur.monthValue - 1,
                                            dayOfMonth = cur.dayOfMonth,
                                            onDateSet = { y, m, d ->
                                                runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                                    .onSuccess { startDateEpochDay = it }
                                            }
                                        )
                                    }
                                    .padding(12.dp),
                                color = colors.surface
                            ) {
                                Column {
                                    Text("Start Date", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    Text(
                                        text = runCatching {
                                            LocalDate.ofEpochDay(startDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                                        }.getOrDefault("Unknown date"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.ink
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = expectedPayoutText,
                                onValueChange = { expectedPayoutText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Expected Payout (Opt.)") },
                                placeholder = { Text("Auto: pool total") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(Radius.m)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = membersText,
                onValueChange = { membersText = it },
                label = { Text("Member Names by Turn (Comma-separated, Opt.)") },
                placeholder = { Text("e.g. Ali, You, Bilal, Usman") },
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("kameti_members_input"),
                shape = RoundedCornerShape(Radius.m)
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (Optional)") },
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.m)
            )

            InlineErrorText(editValidationError)

            Button(
                onClick = {
                    val memberNames = membersText.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    onSave(
                        name.trim(),
                        members,
                        contributionPaisa,
                        resolvedCadence,
                        customDays,
                        startDateEpochDay,
                        totalInstallments,
                        myInstallment,
                        expectedPayoutPaisa ?: (contributionPaisa * members),
                        memberNames,
                        note.trim()
                    )
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .testTag("save_kameti_schedule_button"),
                shape = RoundedCornerShape(Radius.m),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text(if (editingKameti == null) "Create Committee" else "Save Schedule Changes")
            }
        }
    }
}

