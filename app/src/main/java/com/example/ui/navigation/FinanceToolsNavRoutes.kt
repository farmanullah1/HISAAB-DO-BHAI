package com.example.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.ui.components.EmptyState
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass
import com.example.BuildConfig
import com.example.core.finance.SmartAlertTarget
import com.example.core.finance.TransactionTagCodec
import com.example.core.prayer.HijriFormatter
import com.example.data.model.DebtDirection
import com.example.data.model.TransactionType
import com.example.ui.prayer.PrayerSettingsScreen
import com.example.ui.prayer.PrayerScreen
import com.example.ui.prayer.PrayerViewModel
import com.example.ui.screens.AddKarzScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.BillSplitterScreen
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.DesignSystemCatalogueScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.DuesCalendarScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.KametiScreen
import com.example.ui.screens.KarzScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.NeedsScreen
import com.example.ui.screens.NetWorthScreen
import com.example.ui.screens.PlanRouteKeys
import com.example.ui.screens.PlansHubScreen
import com.example.ui.screens.QuickCalculatorScreen
import com.example.ui.screens.SavingsGoalsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpendingInsightsScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.WidgetsSettingsScreen
import com.example.ui.screens.ZakatScreen
import com.example.ui.screens.home.RedesignedHomeScreen
import com.example.ui.viewmodel.HisaabViewModel
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale


internal fun NavGraphBuilder.karzKametiZakatRoutes(
    navController: NavHostController,
    viewModel: HisaabViewModel
) {
    composable(NavScreen.Karz.route) {
        val karzSummary by viewModel.karzSummary.collectAsStateWithLifecycle()
        val debts by viewModel.debts.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        val windowClass = rememberWindowClass()
        var selectedDebtId by rememberSaveable { mutableStateOf<Long?>(null) }

        val listContent: @Composable () -> Unit = {
            KarzScreen(
                summary = karzSummary,
                debts = debts,
                privacyMode = privacyMode,
                onNavigateToAddGave = {
                    navController.navigate(NavScreen.createAddKarzRoute(DebtDirection.I_GAVE.name))
                },
                onNavigateToAddTook = {
                    navController.navigate(NavScreen.createAddKarzRoute(DebtDirection.I_TOOK.name))
                },
                onDebtSelected = { debtId ->
                    if (windowClass == WindowClass.Expanded) {
                        selectedDebtId = debtId
                    } else {
                        navController.navigate("debt_detail/$debtId")
                    }
                },
                onError = { viewModel.reportError(it) }
            )
        }

        if (windowClass == WindowClass.Expanded) {
            ListDetailPane(
                selectedId = selectedDebtId,
                onSelect = { selectedDebtId = it },
                list = listContent,
                detail = { debtId ->
                    DebtDetailRouteContent(
                        debtId = debtId,
                        viewModel = viewModel,
                        onClose = { selectedDebtId = null }
                    )
                },
                emptyDetail = {
                    EmptyState(
                        icon = Icons.Default.Handshake,
                        title = "Select a Karz record",
                        body = "Tap any entry on the left to inspect repayments, split installments, and view receipts."
                    )
                }
            )
        } else {
            listContent()
        }
    }

    composable(
        route = NavScreen.ADD_KARZ_PATTERN,
        arguments = listOf(
            navArgument("direction") { type = NavType.StringType; defaultValue = DebtDirection.I_GAVE.name },
            navArgument("amountPaisa") { type = NavType.LongType; defaultValue = -1L },
            navArgument("desc") { type = NavType.StringType; defaultValue = "" }
        )
    ) { backStackEntry ->
        val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val directionStr = backStackEntry.arguments?.getString("direction") ?: "I_GAVE"
        val dir = if (directionStr == "I_TOOK") DebtDirection.I_TOOK else DebtDirection.I_GAVE
        val initialAmount = backStackEntry.arguments?.getLong("amountPaisa")?.takeIf { it > 0L }
        val initialDesc = backStackEntry.arguments?.getString("desc").orEmpty()

        AddKarzScreen(
            initialDirection = dir,
            accounts = activeAccounts,
            initialAmountPaisa = initialAmount,
            initialDescription = initialDesc,
            onSaveDebt = { person, direction, amount, date, due, desc, phone, notes, accId, trackCash, kind, itemDesc, itemQty, itemUnit, estValue ->
                viewModel.createDebt(
                    personName = person,
                    direction = direction,
                    amountPaisa = amount,
                    dateEpochMs = date,
                    dueDateEpochMs = due,
                    description = desc,
                    phoneNumber = phone,
                    notes = notes,
                    accountId = accId,
                    recordCashMovement = trackCash,
                    kind = kind,
                    itemDescription = itemDesc,
                    itemQuantity = itemQty,
                    itemUnit = itemUnit,
                    estimatedValuePaisa = estValue
                ) {
                    navController.safePopBackStack()
                }
            },
            onSaveReceiptImage = { uri -> viewModel.saveReceiptImage(uri) },
            onSaveDebtWithReceipt = { person, direction, amount, date, due, desc, phone, notes, accId, trackCash, kind, itemDesc, itemQty, itemUnit, estValue, receiptPath ->
                viewModel.createDebt(
                    personName = person,
                    direction = direction,
                    amountPaisa = amount,
                    dateEpochMs = date,
                    dueDateEpochMs = due,
                    description = desc,
                    phoneNumber = phone,
                    notes = notes,
                    accountId = accId,
                    recordCashMovement = trackCash,
                    kind = kind,
                    itemDescription = itemDesc,
                    itemQuantity = itemQty,
                    itemUnit = itemUnit,
                    estimatedValuePaisa = estValue,
                    receiptPath = receiptPath
                ) {
                    navController.safePopBackStack()
                }
            },
            onNavigateBack = { navController.safePopBackStack() }
        )
    }

    composable("debt_detail/{debtId}") { backStackEntry ->
        val debtId = backStackEntry.arguments?.getString("debtId")?.toLongOrNull() ?: 0L
        DebtDetailRouteContent(
            debtId = debtId,
            viewModel = viewModel,
            onClose = { navController.safePopBackStack() }
        )
    }

    composable(NavScreen.Kameti.route) {
        val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        KametiScreen(
            viewModel = viewModel,
            accounts = activeAccounts,
            privacyMode = privacyMode,
            onNavigateBack = { navController.safePopBackStack() }
        )
    }

    composable(NavScreen.Zakat.route) {
        val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        ZakatScreen(
            viewModel = viewModel,
            accounts = activeAccounts,
            privacyMode = privacyMode,
            onNavigateBack = { navController.safePopBackStack() }
        )
    }
}

@Composable
internal fun DebtDetailRouteContent(
    debtId: Long,
    viewModel: HisaabViewModel,
    onClose: () -> Unit
) {
    val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
    val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
    val debtDetailsFlow = remember(debtId) { viewModel.getDebtDetails(debtId) }
    val debtDetails by debtDetailsFlow.collectAsStateWithLifecycle(initialValue = null)
    val installmentsFlow = remember(debtId) { viewModel.getInstallmentsForDebt(debtId) }
    val installments by installmentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    DebtDetailScreen(
        debtDetails = debtDetails,
        accounts = activeAccounts,
        privacyMode = privacyMode,
        installments = installments,
        onSplitInstallments = { id, count, isWeekly, firstDue ->
            viewModel.splitDebtIntoInstallments(id, count, isWeekly, firstDue)
        },
        onPayInstallment = { inst, amount, accId, trackCash, note ->
            viewModel.recordKarzInstallmentPayment(inst, amount, accId, trackCash, System.currentTimeMillis(), note)
        },
        onPayInstallmentWithReceipt = { inst, amount, accId, trackCash, note, receiptPath ->
            viewModel.recordKarzInstallmentPayment(inst, amount, accId, trackCash, System.currentTimeMillis(), note, receiptPath = receiptPath)
        },
        onRescheduleInstallment = { inst, newDueEpochDay ->
            viewModel.rescheduleInstallment(inst, newDueEpochDay)
        },
        onRecordRepayment = { id, amount, date, accId, trackCash, note ->
            viewModel.recordDebtRepayment(id, amount, date, accId, trackCash, note)
        },
        onRecordRepaymentWithMeta = { id, amount, date, accId, trackCash, note, returnedQty, receiptPath ->
            viewModel.recordDebtRepayment(
                debtId = id,
                amountPaisa = amount,
                dateEpochMs = date,
                accountId = accId,
                recordCashMovement = trackCash,
                note = note,
                returnedItemQuantity = returnedQty,
                receiptPath = receiptPath
            )
        },
        onRecordAdvance = { id, amount, date, accId, trackCash, note ->
            viewModel.recordAdditionalAdvance(id, amount, date, accId, trackCash, note)
        },
        onRecordAdvanceWithMeta = { id, amount, date, accId, trackCash, note, addedQty, receiptPath ->
            viewModel.recordAdditionalAdvance(
                debtId = id,
                amountPaisa = amount,
                dateEpochMs = date,
                accountId = accId,
                recordCashMovement = trackCash,
                note = note,
                additionalItemQuantity = addedQty,
                receiptPath = receiptPath
            )
        },
        onSettleWithAdjustment = { id, reason ->
            viewModel.settleDebtWithAdjustment(id, reason)
        },
        onChangeDueDate = { id, newDue ->
            viewModel.updateDebtDueDate(id, newDue)
        },
        onDeleteDebt = { id ->
            viewModel.deleteDebt(id) { onClose() }
        },
        onSaveReceiptImage = { uri -> viewModel.saveReceiptImage(uri) },
        onAttachEventReceipt = { eventId, receiptPath ->
            viewModel.attachReceiptToDebtEvent(eventId, receiptPath)
        },
        onScheduleReminder = { id, title, dateEpochDay ->
            viewModel.scheduleKarzReminder(id, title, dateEpochDay)
        },
        onError = { viewModel.reportError(it) },
        onNavigateBack = onClose
    )
}

