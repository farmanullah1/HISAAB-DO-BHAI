package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.ui.charts.BarGroup
import com.example.ui.charts.ClayBarChart
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChartContainer
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInput
import com.example.ui.components.GlassProgress
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.GlobalErrorBanner
import com.example.ui.screens.DesignSystemCatalogueScreen
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.UiBannerMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlassDesignSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun glassComponents_renderAcrossLightDarkAmoledAndOpaqueFallback() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var amoled by mutableStateOf(false)
        var reduceTransparency by mutableStateOf(false)
        var selectedChip by mutableStateOf(true)
        var buttonClicks = 0
        var iconClicks = 0

        composeRule.setContent {
            HisaabTheme(
                mode = mode,
                amoled = amoled,
                reduceTransparency = reduceTransparency,
                reduceMotion = true
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    GlassTopBar(
                        title = "Glass Header",
                        subtitle = "Frosted Emerald",
                        onBack = {},
                        backTestTag = "test_back_btn"
                    )
                    GlassCard(
                        variant = GlassVariant.Card,
                        modifier = Modifier.testTag("test_glass_card")
                    ) {
                        Text("Card Body")
                    }
                    GlassButton(
                        onClick = { buttonClicks++ },
                        variant = GlassButtonVariant.Primary,
                        testTag = "test_primary_btn"
                    ) {
                        Text("Save")
                    }
                    GlassIconButton(
                        onClick = { iconClicks++ },
                        testTag = "test_icon_btn"
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                    }
                    GlassFilterChip(
                        label = "Wallet",
                        selected = selectedChip,
                        onClick = { selectedChip = !selectedChip },
                        modifier = Modifier.testTag("test_filter_chip")
                    )
                    GlassInput(
                        value = "Groceries",
                        onValueChange = {},
                        label = "Description",
                        errorText = "Required field",
                        modifier = Modifier.testTag("test_glass_input")
                    )
                    GlassProgress(
                        progress = 0.65f,
                        label = "Budget",
                        trailingText = "65%"
                    )
                    GlassSnackbar(
                        message = "Saved offline",
                        actionLabel = "Undo",
                        onAction = {}
                    )
                    GlobalErrorBanner(
                        banner = UiBannerMessage(id = 1L, message = "Warning notice", isError = true),
                        onRetry = {},
                        onDismiss = {},
                        inline = true
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Glass Header").assertIsDisplayed()
        composeRule.onNodeWithTag("test_glass_card").assertIsDisplayed()
        composeRule.onNodeWithTag("test_primary_btn")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("test_icon_btn")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("test_filter_chip").performScrollTo().assertIsSelected().performClick()
        composeRule.onNodeWithText("Required field").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Saved offline").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Warning notice").performScrollTo().assertIsDisplayed()
        assertEquals(1, buttonClicks)
        assertEquals(1, iconClicks)

        // Switch to Dark Glass
        composeRule.runOnUiThread { mode = ThemeMode.DARK }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_glass_card").assertIsDisplayed()

        // Switch to AMOLED Glass
        composeRule.runOnUiThread { amoled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_glass_card").assertIsDisplayed()

        // Switch to Opaque fallback (Reduce Transparency)
        composeRule.runOnUiThread {
            amoled = false
            reduceTransparency = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_glass_card").assertIsDisplayed()
    }

    @Test
    fun glassContainersAndDialogs_renderCleanly() {
        var dismissed = false
        composeRule.setContent {
            HisaabTheme(mode = ThemeMode.LIGHT, reduceMotion = true) {
                Column {
                    GlassChartContainer(
                        title = "Monthly Flow",
                        subtitle = "Crisp unblurred chart frame"
                    ) {
                        ClayBarChart(
                            barGroups = listOf(
                                BarGroup("Jan", 10_000L, 6_000L),
                                BarGroup("Feb", 12_000L, 8_000L)
                            )
                        )
                    }
                    GlassEmptyState(
                        icon = Icons.Default.Savings,
                        title = "No goals yet",
                        description = "Create a target to start saving.",
                        actionTitle = "Add Goal",
                        onAction = {}
                    )
                    GlassDialog(
                        onDismissRequest = { dismissed = true },
                        title = "Confirm Action",
                        actions = {
                            GlassButton(
                                onClick = { dismissed = true },
                                variant = GlassButtonVariant.Quiet,
                                testTag = "dialog_close_btn"
                            ) {
                                Text("Close")
                            }
                        }
                    ) {
                        Text("Dialog Body")
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Confirm Action").assertIsDisplayed()
        composeRule.onNodeWithText("Dialog Body").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_close_btn").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun designSystemCatalogueScreen_togglesOpaqueFallbackAndBackNavigation() {
        var backedOut = false
        composeRule.setContent {
            DesignSystemCatalogueScreen(
                onNavigateBack = { backedOut = true }
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Hisaab Glass Catalogue").assertIsDisplayed()
        composeRule.onNodeWithTag("catalogue_back_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("cat_dark_switch").performClick()
        composeRule.onNodeWithTag("cat_opaque_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Semantic Palette & Tabular Numerals").assertIsDisplayed()

        composeRule.onNodeWithTag("catalogue_back_button").performClick()
        assertTrue(backedOut)
    }
}
