package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.money.PkrFormatter
import com.example.ui.components.ClayCard
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.StatementExportDialog
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass
import com.example.ui.viewmodel.HisaabViewModel

@Composable
fun PlansHubScreen(
    viewModel: HisaabViewModel,
    privacyMode: Boolean,
    onNavigateToGoals: () -> Unit = {},
    onNavigateToNetWorth: () -> Unit = {},
    onNavigateToBillSplitter: () -> Unit = {},
    onNavigateToInsights: () -> Unit = {},
    onNavigateToCalculators: () -> Unit = {},
    onNavigateToKameti: () -> Unit,
    onNavigateToZakat: () -> Unit,
    onNavigateToNeeds: () -> Unit,
    onNavigateToPrayer: () -> Unit = {},
    onNavigateToDues: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToDiagnostics: () -> Unit = {},
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val windowClass = rememberWindowClass()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val kametis by viewModel.allKametis.collectAsStateWithLifecycle()
    val activeNeeds by viewModel.activeNeeds.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val totalGoalsSaved by viewModel.totalGoalsSavedPaisa.collectAsStateWithLifecycle()
    val netWorthSnapshot by viewModel.netWorthSnapshot.collectAsStateWithLifecycle()
    val smartAlerts by viewModel.smartAlerts.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()

    var showExportDialog by remember { mutableStateOf(false) }

    val columns = when (windowClass) {
        WindowClass.Expanded -> 4
        WindowClass.Medium -> 3
        else -> 2
    }

    if (showExportDialog) {
        StatementExportDialog(
            allTransactions = transactions,
            accounts = activeAccounts,
            onGenerateFile = { period, filtered, fmt, scopedAccountId ->
                viewModel.exportStatement(period, filtered, fmt, scopedAccountId)
            },
            onDismiss = { showExportDialog = false },
            onSuccess = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onError = onError
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HisaabTopBar(
                title = "Plans & Tools",
                subtitle = "Goals, net worth, splits & schedules",
                actions = {
                    IconButton(onClick = onNavigateToSearch, modifier = Modifier.size(Sizes.minTouch)) {
                        Icon(Icons.Default.Search, contentDescription = "Global Search", tint = colors.ink)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Space.l),
            contentPadding = PaddingValues(top = Space.s, bottom = Space.xxl),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ClayCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                                Text(
                                    text = "FINANCIAL WORKSPACE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (smartAlerts.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = colors.warning.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${smartAlerts.size} Alert${if (smartAlerts.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.warning,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = "Goals, Net Worth & Shared Expenses",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = "Track savings jars, split bills with friends, inspect net worth, calculate Zakat, and export offline PDF/CSV statements.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            item {
                PlanTile(
                    title = "Net Worth",
                    subtitle = if (privacyMode) "Assets vs liabilities" else PkrFormatter.format(netWorthSnapshot.netWorthPaisa),
                    icon = Icons.Default.AccountBalance,
                    iconBg = colors.income.copy(alpha = 0.14f),
                    iconTint = colors.income,
                    badge = "Overview",
                    testTag = "plan_tile_net_worth",
                    onClick = onNavigateToNetWorth
                )
            }

            item {
                PlanTile(
                    title = "Spending Insights",
                    subtitle = "Trends, burn rate & tags",
                    icon = Icons.Default.Insights,
                    iconBg = colors.expense.copy(alpha = 0.14f),
                    iconTint = colors.expense,
                    badge = "Analytics",
                    testTag = "plan_tile_insights",
                    onClick = onNavigateToInsights
                )
            }

            item {
                PlanTile(
                    title = "Quick Calculators",
                    subtitle = "EMI, goal target & discount",
                    icon = Icons.Default.Calculate,
                    iconBg = colors.accent.copy(alpha = 0.14f),
                    iconTint = colors.accent,
                    badge = "3 Tools",
                    testTag = "plan_tile_calculators",
                    onClick = onNavigateToCalculators
                )
            }

            item {
                PlanTile(
                    title = "Bill Splitter",
                    subtitle = "Split & sync debts",
                    icon = Icons.Default.CallSplit,
                    iconBg = colors.transfer.copy(alpha = 0.14f),
                    iconTint = colors.transfer,
                    badge = "Split",
                    testTag = "plan_tile_bill_splitter",
                    onClick = onNavigateToBillSplitter
                )
            }

            item {
                PlanTile(
                    title = "Savings Goals",
                    subtitle = if (savingsGoals.isEmpty()) "Create target jars" else if (privacyMode) "${savingsGoals.size} Active Jars" else "${PkrFormatter.format(totalGoalsSaved)} saved",
                    icon = HisaabIcons.Kameti,
                    iconBg = colors.primaryContainer,
                    iconTint = colors.primary,
                    badge = if (savingsGoals.isNotEmpty()) "${savingsGoals.size} Jars" else null,
                    onClick = onNavigateToGoals
                )
            }

            item {
                PlanTile(
                    title = "Committee Pools",
                    subtitle = if (kametis.isEmpty()) "Start committee pool" else "${kametis.size} Active Circles",
                    icon = HisaabIcons.Kameti,
                    iconBg = colors.committee.copy(alpha = 0.14f),
                    iconTint = colors.committee,
                    badge = if (kametis.isNotEmpty()) "${kametis.size} Active" else null,
                    onClick = onNavigateToKameti
                )
            }

            item {
                PlanTile(
                    title = "Zakat & Nisab",
                    subtitle = "Silver & gold estimator",
                    icon = HisaabIcons.Zakat,
                    iconBg = colors.accent.copy(alpha = 0.16f),
                    iconTint = colors.primary,
                    badge = "2.5% Nisab",
                    onClick = onNavigateToZakat
                )
            }

            item {
                PlanTile(
                    title = "Dues Calendar",
                    subtitle = "Debts, bills & reminders",
                    icon = HisaabIcons.Calendar,
                    iconBg = colors.accent.copy(alpha = 0.12f),
                    iconTint = colors.accent,
                    onClick = onNavigateToDues
                )
            }

            item {
                PlanTile(
                    title = "Wishlist & Needs",
                    subtitle = if (activeNeeds.isEmpty()) "Planned purchases" else "${activeNeeds.size} Unbought items",
                    icon = HisaabIcons.Needs,
                    iconBg = colors.primary.copy(alpha = 0.12f),
                    iconTint = colors.primary,
                    badge = if (activeNeeds.isNotEmpty()) "${activeNeeds.size} Items" else null,
                    onClick = onNavigateToNeeds
                )
            }

            item {
                PlanTile(
                    title = "Export Statements",
                    subtitle = "PDF & CSV reports",
                    icon = Icons.Default.PictureAsPdf,
                    iconBg = colors.expense.copy(alpha = 0.12f),
                    iconTint = colors.expense,
                    badge = "PDF / CSV",
                    onClick = { showExportDialog = true }
                )
            }

            item {
                PlanTile(
                    title = "Prayer Times",
                    subtitle = "Daily prayers & jamaat",
                    icon = HisaabIcons.Home,
                    iconBg = colors.prayer.copy(alpha = 0.12f),
                    iconTint = colors.prayer,
                    onClick = onNavigateToPrayer
                )
            }

            item {
                PlanTile(
                    title = "Diagnostics",
                    subtitle = "Ledger health & checks",
                    icon = HisaabIcons.Settings,
                    iconBg = colors.surfaceSunken,
                    iconTint = colors.inkSecondary,
                    onClick = onNavigateToDiagnostics
                )
            }
        }
    }
}

@Composable
private fun PlanTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    badge: String? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val colors = HisaabTheme.colors

    ClayCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(Radius.m))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }

                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(colors.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(Space.m))

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
