package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.finance.KametiCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.PayoutStatus
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassProgress
import com.example.ui.components.GlassTopBar
import com.example.ui.components.ReceiptViewerDialog
import com.example.ui.screens.kameti.ClaimKametiPayoutDialog
import com.example.ui.screens.kameti.KametiContributionRow
import com.example.ui.screens.kameti.KametiMemberRosterSection
import com.example.ui.screens.kameti.KametiRescheduleDialog
import com.example.ui.screens.kameti.KametiScheduleSheet
import com.example.ui.screens.kameti.KametiTimelineSection
import com.example.ui.screens.kameti.RecordKametiContributionDialog
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.viewmodel.HisaabViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class KametiDetailTab(val label: String) {
    SCHEDULE("Schedule"),
    MEMBERS("Members"),
    TIMELINE("Timeline")
}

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
    var pendingReceiptContribId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()

    val attachReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = pendingReceiptContribId
        pendingReceiptContribId = null
        if (uri != null && targetId != null) {
            scope.launch {
                val path = viewModel.saveReceiptImage(uri)
                if (path != null) {
                    viewModel.attachReceiptToKametiContribution(targetId, path)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            GlassTopBar(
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
                    body = "Track monthly, weekly, or irregular committees, member turns, payout variance, and receipts.",
                    actionLabel = "Create Committee",
                    illustrationRes = R.drawable.img_empty_kameti_prayer_1797418231726,
                    actionTestTag = "empty_create_kameti_button",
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
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("kameti_list"),
                    contentPadding = PaddingValues(
                        start = if (isWideScreen) 24.dp else Space.l,
                        end = if (isWideScreen) 24.dp else Space.l,
                        top = Space.m,
                        bottom = Space.xxl
                    ),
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
                            },
                            onRequestAttachReceipt = { contribId ->
                                pendingReceiptContribId = contribId
                                runCatching {
                                    attachReceiptLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }.onFailure {
                                    pendingReceiptContribId = null
                                    viewModel.reportError("Photo picker is unavailable on this device")
                                }
                            }
                        )
                    }
                }
            }
        }

        if (showAddSheet) {
            KametiScheduleSheet(
                onDismiss = { showAddSheet = false },
                onSave = { name, count, amount, cadence, customDays, startDay, total, myInstallment, payoutPaisa, memberNames, note ->
                    viewModel.createKameti(
                        name = name,
                        memberCount = count,
                        contributionPaisa = amount,
                        cadence = cadence,
                        startDateEpochDay = startDay,
                        totalInstallments = total,
                        myPayoutInstallment = myInstallment,
                        expectedPayoutPaisa = payoutPaisa,
                        note = note,
                        customIntervalDays = customDays,
                        memberNames = memberNames
                    )
                    showAddSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KametiCard(
    kameti: KametiEntity,
    viewModel: HisaabViewModel,
    accounts: List<AccountEntity>,
    privacyMode: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRequestAttachReceipt: (Long) -> Unit = {}
) {
    val contributionsFlow = remember(kameti.id) { viewModel.getContributionsForKameti(kameti.id) }
    val contributions by contributionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val payoutFlow = remember(kameti.id) { viewModel.getPayoutForKameti(kameti.id) }
    val payout by payoutFlow.collectAsStateWithLifecycle(initialValue = null)

    val todayEpochDay = LocalDate.now().toEpochDay()
    val analytics = remember(kameti, contributions, payout, todayEpochDay) {
        KametiCalculator.computeAnalytics(kameti, contributions, payout, todayEpochDay)
    }

    val totalCount = kameti.totalInstallments.coerceAtLeast(1)
    val progress = (analytics.paidCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    var activeTab by remember(kameti.id) { mutableStateOf(KametiDetailTab.SCHEDULE) }
    var payingContribution by remember { mutableStateOf<KametiContributionEntity?>(null) }
    var reschedulingContribution by remember { mutableStateOf<KametiContributionEntity?>(null) }
    var showClaimPayoutDialog by remember { mutableStateOf(false) }
    var showEditScheduleSheet by remember { mutableStateOf(false) }
    var viewingReceiptPath by remember { mutableStateOf<String?>(null) }

    GlassCard(
        onClick = onToggleExpand,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kameti_card_${kameti.id}"),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.l),
        contentPadding = PaddingValues(Space.l)
    ) {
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
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val cadenceLabel = analytics.customIntervalDays?.let { "Every $it days" }
                    ?: kameti.cadence.name.lowercase().replaceFirstChar { it.uppercase() }
                Text(
                    text = "${kameti.memberCount} members · $totalCount rounds · $cadenceLabel" +
                        if (kameti.archived) " · Archived" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }

            Spacer(modifier = Modifier.width(Space.s))

            Surface(
                color = colors.primaryContainer,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
            ) {
                Text(
                    text = if (privacyMode) "Rs. ••••••" else PkrFormatter.format(kameti.contributionPaisa),
                    style = AmountStyle.row,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(Radius.s))
                .background(glass.subtleFill)
                .border(0.75.dp, glass.borderEdge, RoundedCornerShape(Radius.s))
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("kameti_wallet_impact_badge_${kameti.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = colors.inkSecondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Wallet-linked · Pay = Expense, Payout = Capital Return (no net-worth double count)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        GlassProgress(
            progress = progress,
            indicatorColor = colors.primary,
            height = 8.dp
        )

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${analytics.paidCount} of $totalCount paid",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
            Text(
                text = if (privacyMode) "Paid Rs. ••• / Rs. •••"
                else "Paid ${PkrFormatter.format(analytics.totalPaidPaisa)} / ${PkrFormatter.format(analytics.totalExpectedPaisa)}",
                style = AmountStyle.small,
                color = colors.ink,
                fontWeight = FontWeight.Medium
            )
        }

        if (analytics.delayedCount > 0 || analytics.missedCount > 0 || analytics.skippedCount > 0 || analytics.partialCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (analytics.partialCount > 0) KametiStatusChip("${analytics.partialCount} Partial", colors.primary)
                if (analytics.delayedCount > 0) KametiStatusChip("${analytics.delayedCount} Delayed", colors.warning)
                if (analytics.missedCount > 0) KametiStatusChip("${analytics.missedCount} Missed", colors.error)
                if (analytics.skippedCount > 0) KametiStatusChip("${analytics.skippedCount} Skipped", colors.inkSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val payoutText = if (payout?.status == PayoutStatus.RECEIVED) {
            val actual = analytics.actualPayoutPaisa ?: 0L
            val expected = analytics.expectedPayoutPaisa
            val variance = analytics.payoutVariancePaisa ?: 0L
            if (privacyMode) {
                "Payout received (••••••)"
            } else {
                buildString {
                    append("Received ${PkrFormatter.format(actual)} vs Expected ${PkrFormatter.format(expected)}")
                    if (variance != 0L) {
                        append(" (${if (variance > 0) "+" else ""}${PkrFormatter.format(variance)})")
                    }
                }
            }
        } else {
            "Your payout: Turn #${kameti.myPayoutInstallment} · Expected ${if (privacyMode) "••••••" else PkrFormatter.format(analytics.expectedPayoutPaisa)}"
        }

        Text(
            text = payoutText,
            style = MaterialTheme.typography.bodySmall,
            color = if (payout?.status == PayoutStatus.RECEIVED) colors.income else colors.inkSecondary,
            fontWeight = if (payout?.status == PayoutStatus.RECEIVED) FontWeight.SemiBold else FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackButtons = maxWidth < 280.dp && payout?.status != PayoutStatus.RECEIVED
            if (stackButtons) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassButton(
                        onClick = { showClaimPayoutDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        variant = GlassButtonVariant.Primary,
                        testTag = "claim_kameti_payout_${kameti.id}",
                        leadingIcon = {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    ) {
                        Text("Claim Payout", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    GlassButton(
                        onClick = { showEditScheduleSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                        variant = GlassButtonVariant.Quiet,
                        testTag = "edit_kameti_schedule_${kameti.id}",
                        leadingIcon = {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    ) {
                        Text("Edit Schedule", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (payout?.status != PayoutStatus.RECEIVED) {
                        GlassButton(
                            onClick = { showClaimPayoutDialog = true },
                            modifier = Modifier.weight(1f),
                            variant = GlassButtonVariant.Primary,
                            testTag = "claim_kameti_payout_${kameti.id}",
                            leadingIcon = {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        ) {
                            Text("Claim Payout", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    GlassButton(
                        onClick = { showEditScheduleSheet = true },
                        modifier = if (payout?.status != PayoutStatus.RECEIVED) Modifier.weight(1f) else Modifier.fillMaxWidth(),
                        variant = GlassButtonVariant.Quiet,
                        testTag = "edit_kameti_schedule_${kameti.id}",
                        leadingIcon = {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    ) {
                        Text("Edit Schedule", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        val reduceMotion = LocalReduceMotion.current
        AnimatedVisibility(
            visible = isExpanded,
            enter = if (reduceMotion) fadeIn(tween(0)) else fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.NORMAL)),
            exit = if (reduceMotion) fadeOut(tween(0)) else fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.NORMAL))
        ) {
            Column {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KametiDetailTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) colors.primaryContainer else Color.Transparent)
                                .clickable { activeTab = tab }
                                .padding(vertical = 8.dp)
                                .testTag("kameti_tab_${tab.name.lowercase()}_${kameti.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.onPrimaryContainer else colors.inkSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(Motion.FAST)) togetherWith fadeOut(tween(Motion.FAST))
                        }
                    },
                    label = "kametiTabContent"
                ) { tab ->
                    when (tab) {
                        KametiDetailTab.SCHEDULE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                analytics.members.forEach { entry ->
                                    KametiContributionRow(
                                        entry = entry,
                                        privacyMode = privacyMode,
                                        todayEpochDay = todayEpochDay,
                                        onPayClick = { payingContribution = it },
                                        onRescheduleClick = { reschedulingContribution = it },
                                        onStatusAction = { contrib, status, delayed ->
                                            viewModel.updateKametiContributionStatus(contrib.id, status, delayed)
                                        },
                                        onViewReceipt = { path -> viewingReceiptPath = path },
                                        onAttachReceipt = { contrib ->
                                            onRequestAttachReceipt(contrib.id)
                                        }
                                    )
                                }
                            }
                        }
                        KametiDetailTab.MEMBERS -> {
                            KametiMemberRosterSection(summary = analytics, privacyMode = privacyMode)
                        }
                        KametiDetailTab.TIMELINE -> {
                            KametiTimelineSection(
                                summary = analytics,
                                privacyMode = privacyMode,
                                onViewReceipt = { path -> viewingReceiptPath = path }
                            )
                        }
                    }
                }
            }
        }
    }

    payingContribution?.let { target ->
        RecordKametiContributionDialog(
            contribution = target,
            accounts = accounts,
            onSaveReceiptImage = { uri -> viewModel.saveReceiptImage(uri) },
            onDismiss = { payingContribution = null },
            onConfirm = { accountId, amountPaisa, dateEpochDay, note, receiptPath ->
                viewModel.recordKametiContribution(
                    contributionId = target.id,
                    accountId = accountId,
                    amountPaisa = amountPaisa,
                    dateEpochDay = dateEpochDay,
                    note = note,
                    receiptPath = receiptPath
                )
                payingContribution = null
            }
        )
    }

    reschedulingContribution?.let { target ->
        KametiRescheduleDialog(
            contribution = target,
            onDismiss = { reschedulingContribution = null },
            onConfirm = { newDay, shiftFollowing ->
                viewModel.updateKametiContributionDueDate(
                    contributionId = target.id,
                    newDueDateEpochDay = newDay,
                    shiftFollowingPending = shiftFollowing
                )
                reschedulingContribution = null
            }
        )
    }

    val claimTargetPayout = payout
    if (showClaimPayoutDialog) {
        ClaimKametiPayoutDialog(
            kameti = kameti,
            accounts = accounts,
            onDismiss = { showClaimPayoutDialog = false },
            onConfirm = { accountId, receivedPaisa, dateEpochDay, note ->
                viewModel.claimKametiPayout(
                    payoutId = claimTargetPayout?.id ?: 0L,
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

    if (showEditScheduleSheet) {
        KametiScheduleSheet(
            editingKameti = kameti,
            existingContributions = contributions,
            existingPayout = payout,
            onDismiss = { showEditScheduleSheet = false },
            onSave = { name, _, amount, cadence, customDays, startDay, total, myInstallment, payoutPaisa, memberNames, note ->
                viewModel.updateKametiSchedule(
                    kametiId = kameti.id,
                    name = name,
                    contributionPaisa = amount,
                    cadence = cadence,
                    customIntervalDays = customDays,
                    startDateEpochDay = startDay,
                    totalInstallments = total,
                    myPayoutInstallment = myInstallment,
                    expectedPayoutPaisa = payoutPaisa,
                    memberNames = memberNames,
                    note = note
                )
                showEditScheduleSheet = false
            }
        )
    }

    viewingReceiptPath?.let { path ->
        ReceiptViewerDialog(
            filePath = path,
            onDismiss = { viewingReceiptPath = null }
        )
    }
}

@Composable
private fun KametiStatusChip(text: String, tint: Color) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
