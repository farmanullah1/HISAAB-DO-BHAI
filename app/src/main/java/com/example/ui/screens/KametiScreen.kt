package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.PayoutStatus
import com.example.domain.Money
import com.example.ui.components.EmptyState
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.viewmodel.HisaabViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KametiScreen(
    viewModel: HisaabViewModel,
    accounts: List<AccountEntity>,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val kametis by viewModel.allKametis.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }
    var selectedKametiId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Committee Pools",
                subtitle = "${kametis.size} registered pools",
                onBack = onNavigateBack,
                actions = {
                    IconButton(
                        onClick = { showAddSheet = true },
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("add_kameti_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Committee",
                            tint = colors.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (kametis.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Space.l),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Default.Savings,
                    title = "No Committees Registered",
                    body = "Track your monthly or weekly committee savings, payout turns, and contribution records.",
                    actionLabel = "Create Committee",
                    onAction = { showAddSheet = true }
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideScreen = maxWidth >= 600.dp
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = if (isWideScreen) 24.dp else Space.l, vertical = Space.m),
                    verticalArrangement = Arrangement.spacedBy(Space.m)
                ) {
                    items(kametis, key = { it.id }) { kameti ->
                        KametiCard(
                            kameti = kameti,
                            viewModel = viewModel,
                            accounts = accounts,
                            privacyMode = privacyMode,
                            isExpanded = selectedKametiId == kameti.id,
                            onToggleExpand = {
                                selectedKametiId = if (selectedKametiId == kameti.id) null else kameti.id
                            }
                        )
                    }
                }
            }
        }

        if (showAddSheet) {
            AddKametiSheet(
                onDismiss = { showAddSheet = false },
                onSave = { name, count, amount, cadence, startDay, total, myInstallment, payoutPaisa, note ->
                    viewModel.createKameti(
                        name = name,
                        memberCount = count,
                        contributionPaisa = amount,
                        cadence = cadence,
                        startDateEpochDay = startDay,
                        totalInstallments = total,
                        myPayoutInstallment = myInstallment,
                        expectedPayoutPaisa = payoutPaisa,
                        note = note
                    )
                    showAddSheet = false
                }
            )
        }
    }
}

@Composable
fun KametiCard(
    kameti: KametiEntity,
    viewModel: HisaabViewModel,
    accounts: List<AccountEntity>,
    privacyMode: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val contributionsFlow = remember(kameti.id) { viewModel.getContributionsForKameti(kameti.id) }
    val contributions by contributionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val payoutFlow = remember(kameti.id) { viewModel.getPayoutForKameti(kameti.id) }
    val payout by payoutFlow.collectAsStateWithLifecycle(initialValue = null)

    val paidCount = contributions.count { it.status == ContributionStatus.PAID }
    val totalCount = kameti.totalInstallments
    val progress = if (totalCount > 0) paidCount.toFloat() / totalCount else 0f

    val totalExpectedPaisa = kameti.contributionPaisa * totalCount
    val totalRecordedPaisa = contributions.sumOf { it.paidPaisa }

    val colors = HisaabTheme.colors
    var payingContribution by remember { mutableStateOf<KametiContributionEntity?>(null) }
    var showClaimPayoutDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .border(1.dp, colors.outline, RoundedCornerShape(Radius.l))
            .clickable { onToggleExpand() },
        color = colors.surfaceRaised,
        shape = RoundedCornerShape(Radius.l)
    ) {
        Column(modifier = Modifier.padding(Space.l)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kameti.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "${kameti.memberCount} members · ${kameti.cadence.name.lowercase().replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }

                Surface(
                    color = colors.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (privacyMode) "Rs. ••••••" else PkrFormatter.format(kameti.contributionPaisa),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colors.primary,
                trackColor = colors.surfaceSunken
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$paidCount of $totalCount recorded",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = if (privacyMode) "Recorded Rs. ••• of Rs. •••"
                    else "Recorded ${PkrFormatter.format(totalRecordedPaisa)} / ${PkrFormatter.format(totalExpectedPaisa)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.ink,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val payoutStatusText = if (payout?.status == PayoutStatus.RECEIVED) {
                "Payout received (${PkrFormatter.format(payout?.receivedPaisa ?: 0L)})"
            } else {
                "Your payout: turn ${kameti.myPayoutInstallment} · expected ${PkrFormatter.format(kameti.expectedPayoutPaisa ?: (kameti.contributionPaisa * kameti.memberCount))}"
            }

            Text(
                text = payoutStatusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (payout?.status == PayoutStatus.RECEIVED) colors.income else colors.inkSecondary
            )

            if (payout?.status != PayoutStatus.RECEIVED) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showClaimPayoutDialog = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(Radius.m),
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Claim Payout", color = colors.ink)
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Contribution Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(8.dp))

                contributions.forEach { c ->
                    ContributionRow(
                        contribution = c,
                        privacyMode = privacyMode,
                        onPayClick = { payingContribution = c }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }

    if (payingContribution != null) {
        val target = payingContribution!!
        RecordContributionDialog(
            contribution = target,
            accounts = accounts,
            onDismiss = { payingContribution = null },
            onConfirm = { accountId, amountPaisa, dateEpochDay, note ->
                viewModel.recordKametiContribution(
                    contributionId = target.id,
                    accountId = accountId,
                    amountPaisa = amountPaisa,
                    dateEpochDay = dateEpochDay,
                    note = note
                )
                payingContribution = null
            }
        )
    }

    if (showClaimPayoutDialog && payout != null) {
        ClaimPayoutDialog(
            kameti = kameti,
            accounts = accounts,
            onDismiss = { showClaimPayoutDialog = false },
            onConfirm = { accountId, receivedPaisa, dateEpochDay, note ->
                viewModel.claimKametiPayout(
                    payoutId = payout!!.id,
                    kametiId = kameti.id,
                    accountId = accountId,
                    receivedAmountPaisa = receivedPaisa,
                    dateEpochDay = dateEpochDay,
                    note = note
                )
                showClaimPayoutDialog = false
            }
        )
    }
}

@Composable
fun ContributionRow(
    contribution: KametiContributionEntity,
    privacyMode: Boolean,
    onPayClick: () -> Unit
) {
    val colors = HisaabTheme.colors
    val dateText = remember(contribution.dueDateEpochDay) {
        LocalDate.ofEpochDay(contribution.dueDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
    }
    val isPaid = contribution.status == ContributionStatus.PAID

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.m),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = if (isPaid) colors.income else colors.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Installment ${contribution.installmentIndex}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(contribution.expectedPaisa),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (!isPaid) {
                    Button(
                        onClick = onPayClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text("Pay", fontSize = 12.sp)
                    }
                } else {
                    Surface(
                        color = colors.income.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PAID",
                            color = colors.income,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddKametiSheet(
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        memberCount: Int,
        contributionPaisa: Long,
        cadence: KametiCadence,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        note: String
    ) -> Unit
) {
    val colors = HisaabTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var memberCountText by remember { mutableStateOf("10") }
    var contributionText by remember { mutableStateOf("") }
    val cadence by remember { mutableStateOf(KametiCadence.MONTHLY) }
    var startDateEpochDay by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    var myPayoutInstallmentText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }

    val members = memberCountText.toIntOrNull() ?: 0
    val contributionPaisa = Money.parsePaisa(contributionText) ?: 0L
    val myInstallment = myPayoutInstallmentText.toIntOrNull() ?: 1

    val nameError = if (name.isBlank()) "Enter a committee pool name." else null
    val membersError = if (members < 2) "Needs at least 2 members." else null
    val amountError = if (contributionText.isNotBlank() && contributionPaisa <= 0L) "Enter a valid installment amount." else null
    val turnError = if (members >= 2 && myInstallment !in 1..members) "Turn must be 1..$members." else null
    val isValid = nameError == null && membersError == null && contributionPaisa > 0L && turnError == null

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "New Committee",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )

            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Committee Name *") },
                    placeholder = { Text("e.g. Mohalla Committee, Office BC") },
                    singleLine = true,
                    isError = nameError != null,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.m)
                )
                InlineErrorText(nameError)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = memberCountText,
                        onValueChange = { memberCountText = it.filter { ch -> ch.isDigit() } },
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
                        value = contributionText,
                        onValueChange = { contributionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Installment (PKR) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = amountError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Radius.m)
                    )
                    InlineErrorText(amountError)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = myPayoutInstallmentText,
                        onValueChange = { myPayoutInstallmentText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("My Turn (No.) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = turnError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Radius.m)
                    )
                    InlineErrorText(turnError)
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.m))
                        .border(1.dp, colors.outline, RoundedCornerShape(Radius.m))
                        .clickable {
                            runCatching {
                                val cur = LocalDate.ofEpochDay(startDateEpochDay)
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        startDateEpochDay = LocalDate.of(y, m + 1, d).toEpochDay()
                                    },
                                    cur.year,
                                    cur.monthValue - 1,
                                    cur.dayOfMonth
                                ).show()
                            }
                        }
                        .padding(14.dp),
                    color = colors.surface
                ) {
                    Column {
                        Text("Start Date", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(
                            text = LocalDate.ofEpochDay(startDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy")),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (Optional)") },
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.m)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        members,
                        contributionPaisa,
                        cadence,
                        startDateEpochDay,
                        members,
                        myInstallment,
                        contributionPaisa * members,
                        note.trim()
                    )
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch),
                shape = RoundedCornerShape(Radius.m),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("Create Committee")
            }
        }
    }
}

@Composable
fun RecordContributionDialog(
    contribution: KametiContributionEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, amountPaisa: Long, dateEpochDay: Long, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(Radius.l),
        containerColor = colors.surfaceRaised,
        title = {
            Text(
                text = "Record Contribution",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pay installment ${contribution.installmentIndex} for ${PkrFormatter.format(contribution.expectedPaisa)} from your cash or bank account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink
                )
                if (accounts.isEmpty()) {
                    InlineErrorText("Create an account in Settings first to record payments.")
                } else {
                    Text("Select Account:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    accounts.forEach { acc ->
                        val isSelected = acc.id == selectedAccountId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colors.primaryContainer else colors.surface)
                                .border(1.dp, if (isSelected) colors.primary else colors.outline, RoundedCornerShape(10.dp))
                                .clickable { selectedAccountId = acc.id }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = acc.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) colors.onPrimaryContainer else colors.ink
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Payment Note (Optional)") },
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
                    onConfirm(selectedAccountId, contribution.expectedPaisa, LocalDate.now().toEpochDay(), note)
                },
                enabled = selectedAccountId > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Confirm Payment")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

@Composable
fun ClaimPayoutDialog(
    kameti: KametiEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, receivedPaisa: Long, dateEpochDay: Long, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    val defaultAmount = kameti.expectedPayoutPaisa ?: (kameti.contributionPaisa * kameti.memberCount)
    var amountText by remember { mutableStateOf((defaultAmount / 100.0).toString()) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }
    val note by remember { mutableStateOf("") }
    val parsedAmount = Money.parsePaisa(amountText)
    val amountError = if (parsedAmount == null || parsedAmount <= 0L) "Enter a valid payout amount." else null

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(Radius.l),
        containerColor = colors.surfaceRaised,
        title = {
            Text(
                text = "Claim Committee Payout",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Record committee payout into your account. Note: Committee payout is non-income capital return.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink
                )
                Column {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Received Amount (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = amountError != null,
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(amountError)
                }
                if (accounts.isEmpty()) {
                    InlineErrorText("Create an account in Settings first to receive payouts.")
                } else {
                    Text("Deposit Into Account:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    accounts.forEach { acc ->
                        val isSelected = acc.id == selectedAccountId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colors.primaryContainer else colors.surface)
                                .border(1.dp, if (isSelected) colors.primary else colors.outline, RoundedCornerShape(10.dp))
                                .clickable { selectedAccountId = acc.id }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = acc.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) colors.onPrimaryContainer else colors.ink
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = parsedAmount ?: 0L
                    if (parsed > 0L) {
                        onConfirm(selectedAccountId, parsed, LocalDate.now().toEpochDay(), note)
                    }
                },
                enabled = selectedAccountId > 0L && parsedAmount != null && parsedAmount > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Claim Payout")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}
