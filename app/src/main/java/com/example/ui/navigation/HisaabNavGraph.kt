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


internal fun NavHostController.safePopBackStack() {
    val canPop = previousBackStackEntry != null &&
        currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
    if (canPop) {
        popBackStack()
    }
}

@Composable
fun HisaabNavGraph(
    navController: NavHostController,
    viewModel: HisaabViewModel,
    prayerViewModel: PrayerViewModel,
    homeSelectedAccountId: Long?,
    onHomeAccountSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    NavHost(
        navController = navController,
        startDestination = NavScreen.Home.route,
        modifier = modifier,
        enterTransition = {
            if (reduceMotion) EnterTransition.None
            else fadeIn(tween(Motion.FAST)) + slideInHorizontally(tween(Motion.NORMAL)) { it / 12 }
        },
        exitTransition = {
            if (reduceMotion) ExitTransition.None
            else fadeOut(tween(Motion.FAST))
        },
        popEnterTransition = {
            if (reduceMotion) EnterTransition.None
            else fadeIn(tween(Motion.FAST))
        },
        popExitTransition = {
            if (reduceMotion) ExitTransition.None
            else fadeOut(tween(Motion.FAST)) + slideOutHorizontally(tween(Motion.NORMAL)) { it / 12 }
        }
    ) {
        homeAndOverviewRoutes(
            navController = navController,
            viewModel = viewModel,
            prayerViewModel = prayerViewModel,
            homeSelectedAccountId = homeSelectedAccountId,
            onHomeAccountSelected = onHomeAccountSelected
        )
        ledgerAndTransactionRoutes(
            navController = navController,
            viewModel = viewModel,
            homeSelectedAccountId = homeSelectedAccountId
        )
        karzKametiZakatRoutes(
            navController = navController,
            viewModel = viewModel
        )
        planningAndUtilityRoutes(
            navController = navController,
            viewModel = viewModel,
            prayerViewModel = prayerViewModel
        )
    }
}

