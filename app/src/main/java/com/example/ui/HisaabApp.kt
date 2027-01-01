package com.example.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.MainActivity
import com.example.R
import com.example.core.export.StatementExporter
import com.example.core.finance.android.FinanceReminderScheduler
import com.example.core.prayer.PrayerSettings
import com.example.data.model.TransactionType
import com.example.ui.components.GlobalErrorBanner
import com.example.ui.components.HisaabBannerHost
import com.example.ui.components.LocalHisaabBanner
import com.example.ui.navigation.AdaptiveScaffold
import com.example.ui.navigation.HisaabNavGraph
import com.example.ui.navigation.NavItem
import com.example.ui.navigation.NavScreen
import com.example.ui.prayer.PrayerViewModel
import com.example.ui.screens.OnboardingScreen
import com.example.ui.security.BiometricLockScreen
import com.example.ui.security.RecoverySetNewPinDialog
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.ProvideContainerWindowDimensions
import com.example.ui.viewmodel.HisaabViewModel
import com.example.ui.viewmodel.UiState
import com.example.widget.HisaabWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HisaabApp(
    viewModel: HisaabViewModel = viewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val isLocked by viewModel.securityManager.isLocked.collectAsStateWithLifecycle()
    val mustResetPinAfterRecovery by viewModel.securityManager.mustResetPinAfterRecovery.collectAsStateWithLifecycle()
    val vaultResetEpoch by viewModel.securityManager.vaultResetEpoch.collectAsStateWithLifecycle()
    val pendingDeepLink by MainActivity.pendingDeepLink.collectAsStateWithLifecycle()

    val prayerViewModel: PrayerViewModel = viewModel()
    val appScope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE) }
    var isOnboardingDone by remember { mutableStateOf(prefs.getBoolean("onboarding_completed", false)) }
    var homeSelectedAccountId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(vaultResetEpoch) {
        if (vaultResetEpoch > 0) {
            isOnboardingDone = prefs.getBoolean("onboarding_completed", false)
            homeSelectedAccountId = null
            viewModel.onVaultResetCompleted()
        }
    }

    LaunchedEffect(Unit) {
        runCatching { HisaabWidgets.ensurePeriodic(context) }
        runCatching { FinanceReminderScheduler.ensureChannel(context) }
        withContext(Dispatchers.IO) {
            runCatching { StatementExporter.pruneOldStatements(context) }
        }
    }

    LaunchedEffect(isLocked, isOnboardingDone, mustResetPinAfterRecovery, pendingDeepLink, navBackStackEntry) {
        if (!isLocked && isOnboardingDone && !mustResetPinAfterRecovery) {
            val link = pendingDeepLink ?: return@LaunchedEffect
            val graphReady = navBackStackEntry != null || runCatching { navController.graph }.isSuccess
            if (!graphReady) return@LaunchedEffect
            MainActivity.pendingDeepLink.value = null
            runCatching { dispatchDeepLink(navController, link) }
                .onFailure { viewModel.reportError("Unable to open requested screen") }
        }
    }

    val navChrome = com.example.ui.theme.LocalNavChromeConfig.current
    val navItems = remember(navChrome.tabs) {
        navChrome.visibleTabs().map { tab ->
            when (tab.key) {
                com.example.core.preferences.NavTabKey.HOME -> NavItem(NavScreen.Home.route, R.string.nav_home, HisaabIcons.Home, HisaabIcons.Home, tab.customLabel)
                com.example.core.preferences.NavTabKey.LEDGER -> NavItem(NavScreen.Ledger.createRoute(), R.string.nav_ledger, HisaabIcons.Ledger, HisaabIcons.Ledger, tab.customLabel)
                com.example.core.preferences.NavTabKey.KARZ -> NavItem(NavScreen.Karz.route, R.string.nav_karz, HisaabIcons.Karz, HisaabIcons.Karz, tab.customLabel)
                com.example.core.preferences.NavTabKey.PLANS -> NavItem(NavScreen.Plans.route, R.string.nav_plans, HisaabIcons.Plans, HisaabIcons.Plans, tab.customLabel)
                com.example.core.preferences.NavTabKey.ZAKAT -> NavItem(NavScreen.Zakat.route, R.string.nav_zakat, HisaabIcons.Zakat, HisaabIcons.Zakat, tab.customLabel)
                com.example.core.preferences.NavTabKey.SETTINGS -> NavItem(NavScreen.Settings.route, R.string.nav_settings, HisaabIcons.Settings, HisaabIcons.Settings, tab.customLabel)
            }
        }
    }
    var showQuickFabMenu by remember { mutableStateOf(false) }
    var pendingStudioTab by remember { mutableStateOf<String?>(null) }

    val studioNavActions = remember(pendingStudioTab) {
        com.example.ui.theme.StudioNavActions(
            onOpenSettings = {
                runCatching {
                    navController.navigate(NavScreen.Settings.route) {
                        launchSingleTop = true
                    }
                }
            },
            onOpenStudioTab = { tab ->
                pendingStudioTab = tab
                runCatching {
                    navController.navigate(NavScreen.Settings.route) {
                        launchSingleTop = true
                    }
                }
            },
            pendingStudioTab = pendingStudioTab,
            onConsumeStudioTab = { pendingStudioTab = null }
        )
    }

    val bannerHost = remember(bannerMessage) {
        HisaabBannerHost(
            banner = bannerMessage,
            onRetry = { viewModel.retryBannerAction() },
            onDismiss = { viewModel.dismissBanner() }
        )
    }

    ProvideContainerWindowDimensions {
        CompositionLocalProvider(
            LocalHisaabBanner provides bannerHost,
            com.example.ui.theme.LocalStudioNav provides studioNavActions
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!isOnboardingDone) {
                    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
                    val amoledMode by viewModel.amoledMode.collectAsStateWithLifecycle()
                    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
                    val prayerState by prayerViewModel.state.collectAsStateWithLifecycle()
                    val prayerContent = (prayerState as? UiState.Content)?.data

                    OnboardingScreen(
                        onFinished = { isOnboardingDone = true },
                        onCreateAccount = { name, type, opening ->
                            viewModel.upsertOnboardingAccount(name, type, opening, "#7C9A6B")
                        },
                        selectedThemeMode = themeMode,
                        amoledMode = amoledMode,
                        onSelectAppearance = { mode, amoled ->
                            viewModel.setThemeMode(mode)
                            viewModel.setAmoledMode(amoled)
                        },
                        selectedLanguage = appLanguage,
                        onSelectLanguage = { viewModel.setAppLanguage(it) },
                        selectedCityKey = prayerContent?.settings?.cityKey,
                        onSelectCity = { city ->
                            val current = prayerContent?.settings ?: PrayerSettings()
                            prayerViewModel.updateSettings(
                                current.copy(
                                    cityKey = city.key,
                                    cityName = city.en,
                                    latitude = city.lat,
                                    longitude = city.lng
                                )
                            )
                        }
                    )
                } else {
                    val showNavigationChrome = !isLocked && (
                        currentRoute == NavScreen.Home.route ||
                            currentRoute == NavScreen.Karz.route ||
                            currentRoute == NavScreen.Plans.route ||
                            currentRoute == NavScreen.Settings.route ||
                            currentRoute?.startsWith("settings?") == true ||
                            (currentRoute == NavScreen.Zakat.route && navChrome.visibleTabs().any { it.key == com.example.core.preferences.NavTabKey.ZAKAT }) ||
                            (currentRoute?.startsWith("ledger") == true && navChrome.visibleTabs().any { it.key == com.example.core.preferences.NavTabKey.LEDGER })
                        )
                    val appColors = HisaabTheme.colors
                    AdaptiveScaffold(
                        items = navItems,
                        currentRoute = currentRoute,
                        showNavigationChrome = showNavigationChrome,
                        onNavigate = { route ->
                            if (currentRoute != route) {
                                val tabKey = when {
                                    route == NavScreen.Karz.route -> "KARZ"
                                    route == NavScreen.Plans.route -> "PLANS"
                                    route == NavScreen.Settings.route -> "SETTINGS"
                                    route == NavScreen.Zakat.route -> "ZAKAT"
                                    route.startsWith("ledger") -> "LEDGER"
                                    else -> "HOME"
                                }
                                if (tabKey != "SETTINGS") {
                                    viewModel.recordVisitedTab(tabKey)
                                }
                                runCatching {
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        },
                        fab = {
                            val showFab = !isLocked && when (navChrome.fabVisibility) {
                                com.example.core.preferences.FabVisibility.HIDDEN -> false
                                com.example.core.preferences.FabVisibility.HOME_ONLY -> currentRoute == NavScreen.Home.route
                                com.example.core.preferences.FabVisibility.ALL_TABS -> NavScreen.isTopLevelRoute(currentRoute)
                            }
                            if (showFab) {
                                val onFabClick: () -> Unit = {
                                    when (navChrome.fabAction) {
                                        com.example.core.preferences.FabAction.ADD_EXPENSE ->
                                            runCatching { navController.navigate(NavScreen.Add.createRoute(type = TransactionType.EXPENSE, accountId = homeSelectedAccountId)) }
                                        com.example.core.preferences.FabAction.ADD_INCOME ->
                                            runCatching { navController.navigate(NavScreen.Add.createRoute(type = TransactionType.INCOME, accountId = homeSelectedAccountId)) }
                                        com.example.core.preferences.FabAction.TRANSFER ->
                                            runCatching { navController.navigate(NavScreen.Add.createRoute(type = TransactionType.TRANSFER, accountId = homeSelectedAccountId)) }
                                        com.example.core.preferences.FabAction.QUICK_CALC ->
                                            runCatching { navController.navigate(NavScreen.Calculators.route) }
                                        com.example.core.preferences.FabAction.QUICK_MENU ->
                                            showQuickFabMenu = true
                                    }
                                }
                                val fabLabel = when (navChrome.fabAction) {
                                    com.example.core.preferences.FabAction.ADD_EXPENSE -> "Expense"
                                    com.example.core.preferences.FabAction.ADD_INCOME -> "Income"
                                    com.example.core.preferences.FabAction.TRANSFER -> "Transfer"
                                    com.example.core.preferences.FabAction.QUICK_CALC -> "Calc"
                                    com.example.core.preferences.FabAction.QUICK_MENU -> "Quick"
                                }
                                Box {
                                    when (navChrome.fabStyle) {
                                        com.example.core.preferences.FabStyle.COMPACT -> {
                                            androidx.compose.material3.SmallFloatingActionButton(
                                                onClick = onFabClick,
                                                containerColor = appColors.primary,
                                                contentColor = appColors.onPrimary,
                                                modifier = Modifier.testTag("home_fab")
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = fabLabel)
                                            }
                                        }
                                        com.example.core.preferences.FabStyle.EXTENDED -> {
                                            androidx.compose.material3.ExtendedFloatingActionButton(
                                                onClick = onFabClick,
                                                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                                text = { androidx.compose.material3.Text(fabLabel) },
                                                containerColor = appColors.primary,
                                                contentColor = appColors.onPrimary,
                                                modifier = Modifier.testTag("home_fab")
                                            )
                                        }
                                        com.example.core.preferences.FabStyle.STANDARD -> {
                                            FloatingActionButton(
                                                onClick = onFabClick,
                                                containerColor = appColors.primary,
                                                contentColor = appColors.onPrimary,
                                                modifier = Modifier.testTag("home_fab")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = fabLabel
                                                )
                                            }
                                        }
                                    }
                                    androidx.compose.material3.DropdownMenu(
                                        expanded = showQuickFabMenu,
                                        onDismissRequest = { showQuickFabMenu = false }
                                    ) {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { androidx.compose.material3.Text("Add Expense") },
                                            onClick = {
                                                showQuickFabMenu = false
                                                runCatching { navController.navigate(NavScreen.Add.createRoute(type = TransactionType.EXPENSE, accountId = homeSelectedAccountId)) }
                                            }
                                        )
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { androidx.compose.material3.Text("Add Income") },
                                            onClick = {
                                                showQuickFabMenu = false
                                                runCatching { navController.navigate(NavScreen.Add.createRoute(type = TransactionType.INCOME, accountId = homeSelectedAccountId)) }
                                            }
                                        )
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { androidx.compose.material3.Text("Transfer") },
                                            onClick = {
                                                showQuickFabMenu = false
                                                runCatching { navController.navigate(NavScreen.Add.createRoute(type = TransactionType.TRANSFER, accountId = homeSelectedAccountId)) }
                                            }
                                        )
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { androidx.compose.material3.Text("Quick Calculator") },
                                            onClick = {
                                                showQuickFabMenu = false
                                                runCatching { navController.navigate(NavScreen.Calculators.route) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 1040.dp)
                                    .fillMaxWidth()
                            ) {
                                HisaabNavGraph(
                                    navController = navController,
                                    viewModel = viewModel,
                                    prayerViewModel = prayerViewModel,
                                    homeSelectedAccountId = homeSelectedAccountId,
                                    onHomeAccountSelected = { homeSelectedAccountId = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    if (isLocked) {
                        BiometricLockScreen(
                            securityManager = viewModel.securityManager,
                            onUnlocked = { viewModel.securityManager.unlock() }
                        )
                    }
                }

                if (!isOnboardingDone || isLocked) {
                    GlobalErrorBanner(
                        banner = bannerMessage,
                        onRetry = { viewModel.retryBannerAction() },
                        onDismiss = { viewModel.dismissBanner() },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }

                if (!isLocked && isOnboardingDone && mustResetPinAfterRecovery) {
                    RecoverySetNewPinDialog(
                        onSavePin = { newPin ->
                            appScope.launch {
                                viewModel.securityManager.setVaultPinAsync(newPin)
                                viewModel.securityManager.setLockConfigured(true)
                                viewModel.reportSuccess("New Vault PIN saved")
                            }
                        },
                        onDisableLock = {
                            viewModel.securityManager.setLockConfigured(false)
                            viewModel.securityManager.clearRecoveryPinResetPrompt()
                        }
                    )
                }
            }
        }
    }
}

private fun dispatchDeepLink(navController: NavHostController, link: String) {
    when {
        link.startsWith("hisaab://home") -> navController.navigate(NavScreen.Home.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        link.startsWith("hisaab://add/income") -> navController.navigate(NavScreen.Add.createRoute(TransactionType.INCOME))
        link.startsWith("hisaab://add/transfer") -> navController.navigate(NavScreen.Add.createRoute(TransactionType.TRANSFER))
        link.startsWith("hisaab://add/karz") -> navController.navigate(NavScreen.createAddKarzRoute())
        link.startsWith("hisaab://add/expense") -> navController.navigate(NavScreen.Add.createRoute(TransactionType.EXPENSE))
        link.startsWith("hisaab://add") -> navController.navigate(NavScreen.Add.createRoute())
        link.startsWith("hisaab://karz") -> navController.navigate(NavScreen.Karz.route)
        link.startsWith("hisaab://kameti") -> navController.navigate(NavScreen.Kameti.route)
        link.startsWith("hisaab://zakat") -> navController.navigate(NavScreen.Zakat.route)
        link.startsWith("hisaab://prayer/settings") -> navController.navigate(NavScreen.PrayerSettings.route)
        link.startsWith("hisaab://prayer") -> navController.navigate(NavScreen.Prayer.route)
        link.startsWith("hisaab://plans") -> navController.navigate(NavScreen.Plans.route)
        link.startsWith("hisaab://goals") -> navController.navigate(NavScreen.Goals.route)
        link.startsWith("hisaab://search") -> navController.navigate(NavScreen.Search.route)
        link.startsWith("hisaab://needs") -> navController.navigate(NavScreen.Needs.route)
        link.startsWith("hisaab://dues") -> navController.navigate(NavScreen.Dues.route)
        link.startsWith("hisaab://ledger") -> navController.navigate(NavScreen.Ledger.createRoute())
        link.startsWith("hisaab://widgets") -> navController.navigate(NavScreen.Widgets.route)
        link.startsWith("hisaab://diagnostics") -> navController.navigate(NavScreen.Diagnostics.route)
        link.startsWith("hisaab://networth") -> navController.navigate(NavScreen.NetWorth.route)
        link.startsWith("hisaab://splitter") -> navController.navigate(NavScreen.BillSplitter.createRoute())
        link.startsWith("hisaab://insights") -> navController.navigate(NavScreen.Insights.route)
        link.startsWith("hisaab://calculators") -> navController.navigate(NavScreen.Calculators.route)
        link.startsWith("hisaab://forecast") -> navController.navigate(NavScreen.Forecast.route)
        link.startsWith("hisaab://receipts") -> navController.navigate(NavScreen.ReceiptVault.route)
        link.startsWith("hisaab://ramadan") -> navController.navigate(NavScreen.Ramadan.route)
        link.startsWith("hisaab://settings") -> {
            val openBackup = link.contains("openBackup=true", ignoreCase = true)
            navController.navigate(NavScreen.Settings.createRoute(openBackup = openBackup))
        }
    }
}
