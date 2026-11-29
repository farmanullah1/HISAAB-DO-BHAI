package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.GoalEntryEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.repository.HisaabRepository
import com.example.domain.Money
import com.example.ui.components.ClayCard
import com.example.ui.components.EmptyState
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.viewmodel.HisaabViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(
    viewModel: HisaabViewModel,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val goals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val totalSavedPaisa by viewModel.totalGoalsSavedPaisa.collectAsStateWithLifecycle()
    val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var activeContributionGoal by remember { mutableStateOf<Pair<HisaabRepository.SavingsGoalProgress, Boolean>?>(null) }
    var historyGoal by remember { mutableStateOf<HisaabRepository.SavingsGoalProgress?>(null) }

    val totalTargetPaisa = remember(goals) { goals.sumOf { it.goal.targetPaisa } }
    val completedCount = remember(goals) { goals.count { it.isCompleted } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HisaabTopBar(
                title = "Savings Goals & Jars",
                subtitle = "Track targets and set money aside offline",
                onBack = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.testTag("add_savings_goal_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create savings jar")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Space.l),
            contentPadding = PaddingValues(top = Space.m, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            item {
                ClayCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "TOTAL SET ASIDE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(totalSavedPaisa),
                                    style = AmountStyle.large,
                                    color = colors.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(Radius.pill),
                                color = colors.primaryContainer
                            ) {
                                Text(
                                    text = "${goals.size} Active • $completedCount Done",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (totalTargetPaisa > 0L) {
                            Spacer(Modifier.height(Space.m))
                            val overallRatio = (totalSavedPaisa.toFloat() / totalTargetPaisa.toFloat()).coerceIn(0f, 1f)
                            val animRatio by animateFloatAsState(
                                targetValue = overallRatio,
                                label = "goals_total_progress"
                            )
                            LinearProgressIndicator(
                                progress = { if (reduceMotion) overallRatio else animRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(Radius.pill)),
                                color = colors.primary,
                                trackColor = colors.surfaceSunken
                            )
                            Spacer(Modifier.height(6.dp))
                            val targetStr = if (privacyMode) "Rs. •••••" else PkrFormatter.format(totalTargetPaisa)
                            Text(
                                text = "${(overallRatio * 100).toInt()}% of combined $targetStr target",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }
            }

            if (goals.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.Savings,
                        title = "No savings jars yet",
                        body = "Create your first money jar for an emergency fund, family event, or planned purchase.",
                        actionLabel = "Create savings jar",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(goals, key = { it.goal.id }) { item ->
                    GoalJarCard(
                        item = item,
                        privacyMode = privacyMode,
                        reduceMotion = reduceMotion,
                        onDeposit = { activeContributionGoal = item to true },
                        onWithdraw = { activeContributionGoal = item to false },
                        onViewHistory = { historyGoal = item },
                        onEdit = { editingGoal = item.goal },
                        onArchive = {
                            viewModel.archiveSavingsGoal(item.goal.id)
                            scope.launch {
                                snackbarHostState.showSnackbar("Archived \"${item.goal.name}\"")
                            }
                        }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateSavingsGoalDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, targetPaisa, initialPaisa, targetEpochDay ->
                viewModel.createSavingsGoal(
                    name = name,
                    targetPaisa = targetPaisa,
                    targetEpochDay = targetEpochDay,
                    initialSavedPaisa = initialPaisa
                ) {
                    showCreateDialog = false
                    scope.launch {
                        snackbarHostState.showSnackbar("Created jar \"$name\"")
                    }
                }
            }
        )
    }

    editingGoal?.let { goal ->
        EditSavingsGoalDialog(
            goal = goal,
            onDismiss = { editingGoal = null },
            onSave = { name, targetPaisa, targetEpochDay ->
                viewModel.updateSavingsGoal(
                    goalId = goal.id,
                    name = name,
                    targetPaisa = targetPaisa,
                    targetEpochDay = targetEpochDay
                ) {
                    editingGoal = null
                    scope.launch {
                        snackbarHostState.showSnackbar("Updated \"$name\"")
                    }
                }
            }
        )
    }

    activeContributionGoal?.let { (goalItem, isDeposit) ->
        GoalContributionDialog(
            goalName = goalItem.goal.name,
            isDeposit = isDeposit,
            maxWithdrawPaisa = goalItem.savedPaisa,
            accounts = accounts,
            onDismiss = { activeContributionGoal = null },
            onConfirm = { amountPaisa, note, deductAccountId ->
                val signed = if (isDeposit) amountPaisa else -amountPaisa
                viewModel.addGoalContribution(
                    goalId = goalItem.goal.id,
                    amountPaisa = signed,
                    note = note,
                    deductAccountId = deductAccountId
                ) {
                    activeContributionGoal = null
                    scope.launch {
                        val verb = if (isDeposit) "Added" else "Withdrew"
                        val suffix = if (isDeposit && deductAccountId != null) " (deducted from wallet)" else ""
                        snackbarHostState.showSnackbar("$verb ${PkrFormatter.format(amountPaisa)} for ${goalItem.goal.name}$suffix")
                    }
                }
            }
        )
    }

    historyGoal?.let { goalItem ->
        val entriesFlow = remember(goalItem.goal.id) { viewModel.getGoalEntries(goalItem.goal.id) }
        val entries by entriesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        GoalHistoryDialog(
            goalName = goalItem.goal.name,
            entries = entries,
            privacyMode = privacyMode,
            onDismiss = { historyGoal = null }
        )
    }
}

@Composable
private fun GoalJarCard(
    item: HisaabRepository.SavingsGoalProgress,
    privacyMode: Boolean,
    reduceMotion: Boolean,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onViewHistory: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit
) {
    val colors = HisaabTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        label = "goal_${item.goal.id}_progress"
    )
    val effectiveProgress = if (reduceMotion) item.progress else animatedProgress
    val pct = (item.progress * 100).toInt()

    val daysLeftText = remember(item.goal.targetEpochDay) {
        item.goal.targetEpochDay?.let { epochDay ->
            val diff = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.ofEpochDay(epochDay))
            when {
                diff < 0 -> "Target date passed"
                diff == 0L -> "Target date is today"
                else -> "$diff days remaining"
            }
        }
    }

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("savings_goal_card_${item.goal.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (item.isCompleted) colors.income.copy(alpha = 0.14f) else colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.Savings,
                            contentDescription = null,
                            tint = if (item.isCompleted) colors.income else colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = item.goal.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        if (daysLeftText != null) {
                            Text(
                                text = daysLeftText,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(Radius.pill),
                        color = if (item.isCompleted) colors.income.copy(alpha = 0.14f) else colors.accentContainer
                    ) {
                        Text(
                            text = if (item.isCompleted) "Completed" else "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isCompleted) colors.income else colors.ink,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("edit_goal_${item.goal.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit jar", tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onViewHistory, modifier = Modifier.size(Sizes.minTouch)) {
                        Icon(Icons.Default.History, contentDescription = "View jar history", tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onArchive, modifier = Modifier.size(Sizes.minTouch)) {
                        Icon(Icons.Default.Archive, contentDescription = "Archive jar", tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(Space.m))

            LinearProgressIndicator(
                progress = { effectiveProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(Radius.pill)),
                color = if (item.isCompleted) colors.income else colors.primary,
                trackColor = colors.surfaceSunken
            )

            Spacer(Modifier.height(Space.s))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val savedLabel = if (privacyMode) "Rs. ••••" else PkrFormatter.format(item.savedPaisa)
                val targetLabel = if (privacyMode) "Rs. ••••" else PkrFormatter.format(item.goal.targetPaisa)
                Text(
                    text = "$savedLabel saved of $targetLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink
                )

                val remLabel = if (privacyMode) "Rs. ••••" else PkrFormatter.format(item.remainingPaisa)
                Text(
                    text = if (item.isCompleted) "Target reached" else "$remLabel left",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }

            Spacer(Modifier.height(Space.m))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Button(
                    onClick = onDeposit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(Radius.m),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Deposit", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onWithdraw,
                    enabled = item.savedPaisa > 0L,
                    border = BorderStroke(1.dp, colors.outline),
                    shape = RoundedCornerShape(Radius.m),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.ink)
                    Spacer(Modifier.width(4.dp))
                    Text("Withdraw", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                }
            }
        }
    }
}

@Composable
private fun CreateSavingsGoalDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, targetPaisa: Long, initialPaisa: Long, targetEpochDay: Long?) -> Unit
) {
    val colors = HisaabTheme.colors
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var initialText by remember { mutableStateOf("") }
    var daysText by remember { mutableStateOf("") }

    var nameTouched by remember { mutableStateOf(false) }

    val targetPaisa = Money.keypadBufferToPaisa(targetText)
    val initialPaisa = Money.keypadBufferToPaisa(initialText)
    val nameError = if (nameTouched && name.isBlank()) "Enter a jar name." else null
    val targetError = if (targetText.isNotBlank() && targetPaisa <= 0L) "Target must be greater than Rs. 0." else null
    val isValid = name.isNotBlank() && targetPaisa > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text("Create Savings Jar", style = MaterialTheme.typography.titleLarge, color = colors.ink)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            nameTouched = true
                            if (it.length <= 40) name = it
                        },
                        label = { Text("Goal name (e.g. Emergency Fund)") },
                        singleLine = true,
                        isError = nameError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(nameError)
                }
                Column {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Target amount (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = targetError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(targetError)
                }
                OutlinedTextField(
                    value = initialText,
                    onValueChange = { initialText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Opening deposit (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Target timeline in days (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = daysText.toLongOrNull()?.takeIf { it > 0L }
                    val targetDay = days?.let { LocalDate.now().plusDays(it).toEpochDay() }
                    onCreate(name.trim(), targetPaisa, initialPaisa, targetDay)
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Create Jar")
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
private fun EditSavingsGoalDialog(
    goal: SavingsGoalEntity,
    onDismiss: () -> Unit,
    onSave: (name: String, targetPaisa: Long, targetEpochDay: Long?) -> Unit
) {
    val colors = HisaabTheme.colors
    val initialTargetText = remember(goal.id, goal.targetPaisa) {
        val whole = goal.targetPaisa / 100L
        val cents = (goal.targetPaisa % 100L).toInt()
        if (cents == 0) whole.toString() else "$whole.${cents.toString().padStart(2, '0')}"
    }
    val initialDaysText = remember(goal.id, goal.targetEpochDay) {
        goal.targetEpochDay?.let { epoch ->
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.ofEpochDay(epoch))
                .takeIf { it > 0L }
                ?.toString()
        } ?: ""
    }

    var name by remember(goal.id) { mutableStateOf(goal.name) }
    var nameTouched by remember(goal.id) { mutableStateOf(false) }
    var targetText by remember(goal.id) { mutableStateOf(initialTargetText) }
    var daysText by remember(goal.id) { mutableStateOf(initialDaysText) }

    val targetPaisa = Money.keypadBufferToPaisa(targetText)
    val nameError = if (nameTouched && name.isBlank()) "Enter a jar name." else null
    val targetError = if (targetText.isNotBlank() && targetPaisa <= 0L) "Target must be greater than Rs. 0." else null
    val isValid = name.isNotBlank() && targetPaisa > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text("Edit Savings Jar", style = MaterialTheme.typography.titleLarge, color = colors.ink)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            nameTouched = true
                            if (it.length <= 40) name = it
                        },
                        label = { Text("Goal name") },
                        singleLine = true,
                        isError = nameError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(nameError)
                }
                Column {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Target amount (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = targetError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(targetError)
                }
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Days from today (leave blank to clear)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = daysText.toLongOrNull()?.takeIf { it > 0L }
                    val targetDay = days?.let { LocalDate.now().plusDays(it).toEpochDay() }
                    onSave(name.trim(), targetPaisa, targetDay)
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Save Changes")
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
private fun GoalContributionDialog(
    goalName: String,
    isDeposit: Boolean,
    maxWithdrawPaisa: Long,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, note: String, deductAccountId: Long?) -> Unit
) {
    val colors = HisaabTheme.colors
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var deductFromWallet by remember { mutableStateOf(false) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }

    val amountPaisa = Money.keypadBufferToPaisa(amountText)
    val amountError = when {
        amountText.isNotBlank() && amountPaisa <= 0L -> "Enter an amount greater than Rs. 0."
        !isDeposit && amountPaisa > maxWithdrawPaisa -> "Exceeds available balance (${PkrFormatter.format(maxWithdrawPaisa)})."
        else -> null
    }
    val isValid = amountPaisa > 0L && (isDeposit || amountPaisa <= maxWithdrawPaisa)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text(
                text = if (isDeposit) "Deposit to $goalName" else "Withdraw from $goalName",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                if (!isDeposit) {
                    Text(
                        text = "Available to withdraw: ${PkrFormatter.format(maxWithdrawPaisa)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                Column {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = amountError != null,
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    InlineErrorText(amountError)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isDeposit && accounts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
                            verticalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch)
                                    .clickable { deductFromWallet = !deductFromWallet },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Deduct from Wallet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Also logs a #savings-jar ledger expense",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                Switch(
                                    checked = deductFromWallet,
                                    onCheckedChange = { deductFromWallet = it },
                                    modifier = Modifier.testTag("goal_deduct_wallet_switch")
                                )
                            }

                            if (deductFromWallet) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                                    items(accounts, key = { it.id }) { acc ->
                                        HisaabFilterChip(
                                            label = acc.name,
                                            selected = acc.id == selectedAccountId,
                                            onClick = { selectedAccountId = acc.id }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val walletId = if (isDeposit && deductFromWallet) selectedAccountId else null
                    onConfirm(amountPaisa, note, walletId)
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDeposit) colors.primary else colors.expense,
                    contentColor = if (isDeposit) colors.onPrimary else colors.onHero
                ),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text(if (isDeposit) "Record Deposit" else "Withdraw")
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
private fun GoalHistoryDialog(
    goalName: String,
    entries: List<GoalEntryEntity>,
    privacyMode: Boolean,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text("$goalName History", style = MaterialTheme.typography.titleMedium, color = colors.ink)
        },
        text = {
            if (entries.isEmpty()) {
                Text(
                    text = "No deposits or withdrawals recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    entries.take(12).forEach { entry ->
                        val isDeposit = entry.amountPaisa > 0L
                        val absPaisa = kotlin.math.abs(entry.amountPaisa)
                        val amtText = if (privacyMode) "Rs. ••••" else PkrFormatter.format(absPaisa)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.note.ifBlank { if (isDeposit) "Deposit" else "Withdrawal" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = LocalDate.ofEpochDay(entry.epochDay).format(dateFmt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = (if (isDeposit) "+" else "−") + amtText,
                                style = AmountStyle.small,
                                fontWeight = FontWeight.Bold,
                                color = if (isDeposit) colors.income else colors.expense
                            )
                        }
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.4f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.primary)
            }
        }
    )
}
