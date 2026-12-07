package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.karz.KarzSlipPreviewDialog
import com.example.ui.screens.AddKarzScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlansHubScreen
import com.example.ui.screens.home.BalanceHeroCard
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.HisaabViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase5UiFlowsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testAccounts = listOf(
        AccountEntity(
            id = 1L,
            name = "Cash Wallet",
            type = AccountType.CASH_WALLET,
            openingBalancePaisa = 500_000L,
            colorHex = "#1B7A56"
        )
    )

    private val testExpenseCategories = listOf(
        CategoryEntity(
            id = 10L,
            name = "Groceries",
            type = CategoryType.EXPENSE,
            iconKey = "groceries",
            colorHex = "#D97706"
        )
    )

    private val testIncomeCategories = listOf(
        CategoryEntity(
            id = 20L,
            name = "Salary",
            type = CategoryType.INCOME,
            iconKey = "salary",
            colorHex = "#16A34A"
        )
    )

    @Test
    fun balanceHeroCard_showsReservedBadgeOnlyWhenUnscopedAndClearedWhenScoped() {
        var scopeTitle by mutableStateOf<String?>(null)
        var cleared = false

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                BalanceHeroCard(
                    totalBalancePaisa = 500_000L,
                    remainingBalancePaisa = 350_000L,
                    incomeMonthPaisa = 100_000L,
                    spentMonthPaisa = 25_000L,
                    privacyMode = false,
                    scopeTitle = scopeTitle,
                    onClearScope = { cleared = true }
                )
            }
        }

        composeRule.onNodeWithTag("hero_reserved_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_clear_wallet_filter").assertDoesNotExist()

        scopeTitle = "Cash Wallet"
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hero_reserved_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("hero_clear_wallet_filter").assertIsDisplayed().performClick()
        assertTrue(cleared)
    }

    @Test
    fun plansHubScreen_searchPinToggleAndExcludesDiagnostics() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = ViewModelProvider.AndroidViewModelFactory.getInstance(application)
            .create(HisaabViewModel::class.java)

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                PlansHubScreen(
                    viewModel = viewModel,
                    privacyMode = false,
                    onNavigateToKameti = {},
                    onNavigateToZakat = {},
                    onNavigateToNeeds = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Diagnostics & Health").assertDoesNotExist()
        composeRule.onNodeWithTag("pin_plan_net_worth").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("plans_filter_pinned").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plan_tile_net_worth").assertIsDisplayed()
        composeRule.onNodeWithTag("plan_tile_zakat").assertDoesNotExist()

        composeRule.onNodeWithTag("plans_filter_all").performClick()
        composeRule.onNodeWithTag("plans_search_input").performTextInput("zakat")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plan_tile_zakat").assertIsDisplayed()
    }

    @Test
    fun addTransactionScreen_awaitsCompletionAndGuardsDuplicateSave() {
        var saveCalls = 0
        var savedNotified = false
        var pendingComplete: (() -> Unit)? = null
        var pendingError: (() -> Unit)? = null

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                AddTransactionScreen(
                    accounts = testAccounts,
                    expenseCategories = testExpenseCategories,
                    incomeCategories = testIncomeCategories,
                    initialType = TransactionType.EXPENSE,
                    initialAmountPaisa = 25_000L,
                    onSaveExpense = { _, _, _, _, _, _, onComplete, onError ->
                        saveCalls++
                        pendingComplete = onComplete
                        pendingError = onError
                    },
                    onSaveIncome = { _, _, _, _, _, _, onComplete, _ -> onComplete() },
                    onSaveTransfer = { _, _, _, _, _, onComplete, _ -> onComplete() },
                    onSaveReceiptImage = { null },
                    onTransactionSaved = { savedNotified = true }
                )
            }
        }

        composeRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(1, saveCalls)
        assertFalse(savedNotified)

        // While in-flight, tapping Save again cannot trigger a duplicate submission
        composeRule.onNodeWithTag("save_transaction_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, saveCalls)

        pendingError?.invoke()
        composeRule.waitForIdle()
        assertFalse(savedNotified)

        composeRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, saveCalls)

        pendingComplete?.invoke()
        composeRule.waitForIdle()
        assertTrue(savedNotified)
    }

    @Test
    fun ledgerScreen_moreFiltersSheetFiltersByCategory() {
        val now = System.currentTimeMillis()
        val items = listOf(
            TransactionItem(
                transaction = TransactionEntity(
                    id = 1L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 15_000L,
                    fromAccountId = 1L,
                    categoryId = 10L,
                    note = "Fresh milk",
                    dateEpochMs = now
                ),
                categoryName = "Groceries",
                categoryIconKey = "groceries",
                categoryColorHex = "#D97706",
                fromAccountName = "Cash Wallet",
                toAccountName = null
            ),
            TransactionItem(
                transaction = TransactionEntity(
                    id = 2L,
                    type = TransactionType.INCOME,
                    amountPaisa = 900_000L,
                    toAccountId = 1L,
                    categoryId = 20L,
                    note = "Monthly pay",
                    dateEpochMs = now - 60_000L
                ),
                categoryName = "Salary",
                categoryIconKey = "salary",
                categoryColorHex = "#16A34A",
                fromAccountName = null,
                toAccountName = "Cash Wallet"
            )
        )

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                LedgerScreen(
                    transactions = items,
                    privacyMode = false,
                    onNavigateBack = {},
                    onNavigateToAdd = {},
                    onDeleteTransaction = {},
                    onUndoDelete = {},
                    accounts = testAccounts
                )
            }
        }

        composeRule.onNodeWithTag("ledger_more_filters_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Filter Ledger").assertIsDisplayed()
        val groceryNodes = composeRule.onAllNodesWithText("Groceries")
        groceryNodes[groceryNodes.fetchSemanticsNodes().lastIndex].performClick()
        composeRule.onNodeWithText("Apply (", substring = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ledger_clear_category_filter").assertIsDisplayed()
        composeRule.onNodeWithText("Fresh milk").assertIsDisplayed()
        composeRule.onNodeWithText("Monthly pay").assertDoesNotExist()
    }

    @Test
    fun addKarzScreen_itemOnCreditPassesDebtKindItemServiceAndMetadata() {
        var savedKind: DebtKind? = null
        var savedItemDesc = ""
        var savedQty: Double? = null
        var savedUnit = ""
        var savedEstValue: Long? = null
        var savedRecordCash = true

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                AddKarzScreen(
                    initialDirection = DebtDirection.I_GAVE,
                    accounts = testAccounts,
                    onSaveDebt = { _, _, _, _, _, _, _, _, _, recordCash, kind, itemDesc, itemQty, itemUnit, estValue ->
                        savedRecordCash = recordCash
                        savedKind = kind
                        savedItemDesc = itemDesc
                        savedQty = itemQty
                        savedUnit = itemUnit
                        savedEstValue = estValue
                    },
                    onNavigateBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("consideration_item_on_credit").performScrollTo().performClick()
        composeRule.onNodeWithTag("debt_person_name_input").performScrollTo().performTextInput("Ali")
        composeRule.onNodeWithTag("debt_item_description_input").performScrollTo().performTextInput("Wheat Flour")
        composeRule.onNodeWithTag("debt_item_quantity_input").performScrollTo().performTextInput("5")
        composeRule.onNodeWithTag("debt_item_unit_input").performScrollTo().performTextInput("kg")
        composeRule.onNodeWithTag("debt_amount_input").performScrollTo().performTextInput("1200")
        composeRule.onNodeWithTag("debt_review_and_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("confirm_save_debt_button").performClick()
        composeRule.waitForIdle()

        assertEquals(DebtKind.ITEM_SERVICE, savedKind)
        assertEquals("Wheat Flour", savedItemDesc)
        assertEquals(5.0, savedQty ?: 0.0, 0.001)
        assertEquals("kg", savedUnit)
        assertEquals(120_000L, savedEstValue)
        assertFalse(savedRecordCash)
    }

    @Test
    fun debtDetailAndSlipPreview_showWalletBadgeAndSwitchSlipModes() {
        val itemDebt = DebtEntity(
            id = 5L,
            personName = "Bilal",
            direction = DebtDirection.I_GAVE,
            originalPrincipalPaisa = 250_000L,
            kind = DebtKind.ITEM_SERVICE,
            itemDescription = "Cooking Oil Cans",
            itemQuantity = 2.0,
            itemUnit = "cans",
            estimatedValuePaisa = 250_000L,
            status = DebtStatus.PARTIALLY_PAID
        )
        val details = DebtWithDetails(
            debt = itemDebt,
            events = listOf(
                DebtEventEntity(
                    id = 1L,
                    debtId = 5L,
                    type = DebtEventType.REPAYMENT,
                    amountPaisa = 100_000L
                )
            )
        )
        var showSlip by mutableStateOf(false)

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                DebtDetailScreen(
                    debtDetails = details,
                    accounts = testAccounts,
                    privacyMode = false,
                    onRecordRepayment = { _, _, _, _, _, _ -> },
                    onRecordAdvance = { _, _, _, _, _, _ -> },
                    onSettleWithAdjustment = { _, _ -> },
                    onChangeDueDate = { _, _ -> },
                    onDeleteDebt = {},
                    onNavigateBack = {}
                )
                if (showSlip) {
                    KarzSlipPreviewDialog(
                        debtDetails = details,
                        onDismiss = { showSlip = false }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("debt_wallet_impact_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Ledger-only · Does not alter wallet balance").assertIsDisplayed()

        showSlip = true
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("karz_slip_preview_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("mode_receipt").assertIsSelected()
        composeRule.onNodeWithTag("mode_settlement").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mode_settlement").assertIsSelected()
        composeRule.onNodeWithText("Final Settlement for Bilal").assertIsDisplayed()
    }

    @Test
    fun onboardingScreen_rendersOfflineBackupAndCityCopyAcrossModesAndOpaqueFallback() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var reduceTransparency by mutableStateOf(false)
        var createdAccountName = ""
        var createdOpeningPaisa = -1L
        var finished = false

        composeRule.setContent {
            HisaabTheme(
                mode = mode,
                amoled = false,
                reduceTransparency = reduceTransparency,
                reduceMotion = true
            ) {
                OnboardingScreen(
                    onFinished = { finished = true },
                    onCreateAccount = { name, _, opening ->
                        createdAccountName = name
                        createdOpeningPaisa = opening
                    },
                    selectedThemeMode = mode
                )
            }
        }

        composeRule.onNodeWithText("Assalam-o-Alaikum").assertIsDisplayed()
        mode = ThemeMode.DARK
        reduceTransparency = true
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Manual Prayer City (Zero GPS Permission)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_city_lahore").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("100% Offline Backup Responsibility").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_finish_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Cash Wallet", createdAccountName)
        assertEquals(0L, createdOpeningPaisa)
        assertTrue(finished)
    }
}
