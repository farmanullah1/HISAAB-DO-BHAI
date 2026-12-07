package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.core.prayer.EventKind
import com.example.core.prayer.HijriFormatter
import com.example.core.prayer.Prayer
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.KarzSummary
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.data.model.NeedEntity
import com.example.data.model.TransactionType
import com.example.ui.HisaabApp
import com.example.ui.charts.BarGroup
import com.example.ui.charts.ChartSlice
import com.example.ui.charts.ClayBarChart
import com.example.ui.charts.ClayDonutChart
import com.example.ui.charts.KarzLiabilityGauge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.prayer.MosqueEditorSheet
import com.example.ui.prayer.NextEventUi
import com.example.ui.prayer.NextPrayerCard
import com.example.ui.prayer.QiblaCard
import com.example.ui.prayer.TimeFormatMode
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.NeedsScreen
import com.example.ui.screens.QuickCalculatorScreen
import com.example.ui.screens.debt.DebtEventRow
import com.example.ui.screens.settings.SettingsBackupRestoreCard
import com.example.ui.security.SecurityManager
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.HisaabViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCrashSweepAndUiAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        SecurityManager.resetForTesting()
        app.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("onboarding_completed", true)
            .commit()
    }

    @After
    fun tearDown() {
        SecurityManager.resetForTesting()
        MainActivity.pendingDeepLink.value = null
        MainActivity.pendingSharedText.value = null
    }

    @Test
    fun hijriFormatter_handlesExtremeDatesSafely() {
        assertEquals("", HijriFormatter.format(LocalDate.MIN, 0))
        assertEquals("", HijriFormatter.format(LocalDate.MAX, 0))
        assertTrue(HijriFormatter.format(LocalDate.of(2026, 6, 15), 0).endsWith("AH"))
    }

    @Test
    fun canvasChartsAndGauge_handleZeroSizeAndZeroBalancesGracefully() {
        composeRule.setContent {
            HisaabTheme(mode = ThemeMode.DARK, amoled = true, reduceMotion = true) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Box(modifier = Modifier.size(0.dp)) {
                        QiblaCard(latitude = 24.8607, longitude = 67.0011)
                        ClayDonutChart(slices = emptyList(), totalExpensePaisa = 0L)
                        ClayBarChart(barGroups = emptyList())
                        KarzLiabilityGauge(karzSummary = KarzSummary(0L, 0L, 0, 0L, 0, 0L))
                    }
                    Box(modifier = Modifier.width(320.dp)) {
                        KarzLiabilityGauge(karzSummary = KarzSummary(0L, 0L, 0, 0L, 0, 0L))
                        ClayDonutChart(
                            slices = listOf(ChartSlice("Food", 50_000L, Color.Green)),
                            totalExpensePaisa = 50_000L
                        )
                        ClayBarChart(barGroups = listOf(BarGroup("Jan", 10_000L, 5_000L)))
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("No Active Debt")[1].assertIsDisplayed()
        composeRule.onAllNodesWithText("Net Balance")[1].assertIsDisplayed()
    }

    @Test
    fun mosqueEditorSheet_toleratesInvalidStoredJamaatMode() {
        val corruptMosque = MosqueEntity(id = 3L, name = "Masjid Al-Huda", area = "Model Town")
        val corruptRule = MosqueJamaatEntity(
            id = 9L,
            mosqueId = 3L,
            prayer = Prayer.FAJR.key,
            mode = "LEGACY_UNKNOWN_MODE",
            fixedMinute = 320,
            effectiveFromEpochDay = 19_000L
        )
        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                MosqueEditorSheet(
                    mosque = corruptMosque,
                    existingRules = listOf(corruptRule),
                    calculatedStartsToday = mapOf(Prayer.FAJR to 300),
                    existingMosqueNames = listOf("Masjid Al-Huda"),
                    timeFormatMode = TimeFormatMode.H12,
                    onSave = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Masjid Al-Huda").assertIsDisplayed()
    }

    @Test
    fun hisaabApp_vaultLockOverlayPreservesNavigationDestination() {
        val viewModel = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            .create(HisaabViewModel::class.java)
        runBlocking {
            viewModel.securityManager.setVaultPinAsync("2580")
            viewModel.securityManager.setLockConfigured(true)
            viewModel.securityManager.unlock()
        }

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                HisaabApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        // Navigate to Karz tab
        composeRule.onNodeWithTag("nav_item_karz").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Loans & Debts").assertIsDisplayed()

        // Lock vault while on Karz tab
        composeRule.runOnUiThread {
            viewModel.securityManager.lockNow()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("biometric_lock_screen").assertIsDisplayed()

        // Unlock vault and confirm Karz tab backstack/destination is preserved
        composeRule.runOnUiThread {
            viewModel.securityManager.unlock()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Loans & Debts").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w412dp-h892dp-xxhdpi")
    fun hisaabApp_bottomNavigationPillStaysCompactAndDoesNotOverlapFab() {
        val viewModel = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            .create(HisaabViewModel::class.java)
        runBlocking {
            viewModel.securityManager.setLockConfigured(false)
            viewModel.securityManager.unlock()
        }

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                HisaabApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        val navBarNode = composeRule.onNodeWithTag("glass_navigation_bar").assertIsDisplayed()
        val fabNode = composeRule.onNodeWithTag("home_fab").assertIsDisplayed()

        val navBounds = navBarNode.getUnclippedBoundsInRoot()
        val fabBounds = fabNode.getUnclippedBoundsInRoot()

        assertTrue(
            "Expected bottom nav pill height to be compact (~64-120dp), was ${navBounds.height}",
            navBounds.height in 60.dp..120.dp
        )
        assertTrue(
            "Expected bottom nav pill (${navBounds.top}) to sit completely below home FAB (${fabBounds.bottom})",
            fabBounds.bottom <= navBounds.top
        )
    }

    @Test
    fun mainActivity_handlesDeepLinksAndActionSendGracefully() {
        val links = listOf(
            "hisaab://kameti",
            "hisaab://add/expense",
            "hisaab://prayer"
        )
        links.forEach { link ->
            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))
            val controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
            controller.pause().stop().destroy()
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Meezan Bank: PKR 1,500.00 debited at Imtiaz on 01-12-2026.")
        }
        val shareController = Robolectric.buildActivity(MainActivity::class.java, shareIntent).setup()
        shareController.pause().stop().destroy()
    }

    @Test
    fun narrow320dpLargeFont_preservesTouchTargetsAndAvoidsCrashes() {
        val account = AccountEntity(
            id = 1L,
            name = "Meezan Bank Primary Checking",
            type = AccountType.BANK,
            openingBalancePaisa = 500_000L,
            colorHex = "#1B7A56"
        )
        val cat = CategoryEntity(
            id = 1L,
            name = "Groceries",
            type = CategoryType.EXPENSE,
            iconKey = "restaurant",
            colorHex = "#D97706"
        )
        val need = NeedEntity(
            id = 7L,
            name = "Solar Hybrid Inverter 5kW Backup System",
            expectedPricePaisa = 18_500_000L,
            whereToGet = "Hall Road Electronics Market",
            externalUrl = "https://example.com"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, fontScale = 1.3f)) {
                HisaabTheme(mode = ThemeMode.LIGHT, reduceMotion = true) {
                    Column(
                        modifier = Modifier
                            .width(320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        NextPrayerCard(
                            ui = NextEventUi(
                                prayer = Prayer.MAGHRIB,
                                kind = EventKind.START,
                                timeText = "5:42 PM",
                                mosqueName = null,
                                countdown = "in 18m",
                                primaryJamaatLine = null
                            ),
                            onSetup = {},
                            onOpen = {},
                            onAddMosqueTime = {}
                        )
                        Box(modifier = Modifier.width(320.dp).height(340.dp)) {
                            AddTransactionScreen(
                                accounts = listOf(account),
                                expenseCategories = listOf(cat),
                                incomeCategories = emptyList(),
                                initialType = TransactionType.EXPENSE,
                                onSaveExpense = { _, _, _, _, _, _, onDone, _ -> onDone() },
                                onSaveIncome = { _, _, _, _, _, _, onDone, _ -> onDone() },
                                onSaveTransfer = { _, _, _, _, _, onDone, _ -> onDone() },
                                onSaveReceiptImage = { null },
                                onTransactionSaved = {},
                                initialReceiptPaths = listOf("receipts/sample.jpg")
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_receipt_0")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("next_prayer_add_mosque_chip")
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun narrow320dpLargeFont_needsScreenBuyButton_meets48dpTouchTarget() {
        val account = AccountEntity(
            id = 1L,
            name = "Meezan Bank Primary Checking",
            type = AccountType.BANK,
            openingBalancePaisa = 500_000L,
            colorHex = "#1B7A56"
        )
        val need = NeedEntity(
            id = 7L,
            name = "Solar Hybrid Inverter 5kW Backup System",
            expectedPricePaisa = 18_500_000L,
            whereToGet = "Hall Road Electronics Market",
            externalUrl = "https://example.com"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, fontScale = 1.3f)) {
                HisaabTheme(mode = ThemeMode.LIGHT, reduceMotion = true) {
                    Box(modifier = Modifier.width(320.dp)) {
                        NeedsScreen(
                            activeNeeds = listOf(need),
                            doneNeeds = emptyList(),
                            accounts = listOf(account),
                            onAddNeed = { _, _, _, _, _ -> },
                            onUpdateNeed = {},
                            onToggleDone = {},
                            onDeleteNeed = {},
                            onUndoDeleteNeed = {},
                            onClearAllDone = {},
                            onBuyNeed = { _, _, _ -> }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("buy_need_button_7")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun narrow320dpPolish_backupCardsDebtReceiptsAndGlassDialog_passTouchAndLayoutAudit() {
        val debtEvent = DebtEventEntity(
            id = 11L,
            debtId = 1L,
            type = DebtEventType.REPAYMENT,
            amountPaisa = 250_000L,
            dateEpochMs = 1_700_000_000_000L,
            note = "Bank transfer settlement"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, fontScale = 1.3f)) {
                HisaabTheme(mode = ThemeMode.DARK, amoled = true, reduceMotion = true) {
                    Column(
                        modifier = Modifier
                            .width(320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        DebtEventRow(
                            event = debtEvent,
                            isGave = true,
                            privacyMode = false,
                            onAttachReceipt = {}
                        )
                        SettingsBackupRestoreCard(
                            lastBackupEpochMs = null,
                            isExportingEncrypted = false,
                            isExporting = false,
                            hasStatementGenerator = true,
                            onCreateEncryptedBackup = {},
                            onRestoreEncryptedBackup = {},
                            onExportPlainJson = {},
                            onRestorePlainJson = {},
                            onExportStatement = {}
                        )
                    }
                    GlassDialog(
                        onDismissRequest = {},
                        title = "Monthly Budget Cap",
                        subtitle = "Set a combined monthly expense limit",
                        actions = {
                            GlassButton(
                                onClick = {},
                                variant = GlassButtonVariant.Primary,
                                testTag = "audit_glass_dialog_save"
                            ) {
                                androidx.compose.material3.Text("Save Cap")
                            }
                        }
                    ) {
                        androidx.compose.material3.Text("Dialog body")
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("attach_event_receipt_11")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("create_hisaab_backup_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("restore_hisaab_backup_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("export_json_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("restore_json_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("audit_glass_dialog_save")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }
}
