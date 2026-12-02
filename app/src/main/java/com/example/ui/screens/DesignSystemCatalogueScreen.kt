package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ui.charts.BarGroup
import com.example.ui.charts.ClayBarChart
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChartContainer
import com.example.ui.components.GlassCircularProgress
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInput
import com.example.ui.components.GlassProgress
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.GlobalErrorBanner
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassAtmosphereBackdrop
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.UiBannerMessage

/**
 * Debug-only interactive catalogue showcasing the Frosted Emerald / Hisaab Glass design system
 * across Light, Dark, AMOLED, and opaque Reduce Transparency states.
 */
@Composable
fun DesignSystemCatalogueScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previewDark by remember { mutableStateOf(false) }
    var previewAmoled by remember { mutableStateOf(false) }
    var previewReduceTransparency by remember { mutableStateOf(false) }
    var previewReduceMotion by remember { mutableStateOf(false) }
    var previewAccent by remember { mutableStateOf(AccentPreset.EMERALD_NOOR) }

    HisaabTheme(
        mode = if (previewDark) ThemeMode.DARK else ThemeMode.LIGHT,
        amoled = previewAmoled,
        accent = previewAccent,
        reduceMotion = previewReduceMotion,
        reduceTransparency = previewReduceTransparency
    ) {
        CatalogueBody(
            previewDark = previewDark,
            previewAmoled = previewAmoled,
            previewReduceTransparency = previewReduceTransparency,
            previewReduceMotion = previewReduceMotion,
            previewAccent = previewAccent,
            onDarkChange = { previewDark = it },
            onAmoledChange = { previewAmoled = it },
            onReduceTransparencyChange = { previewReduceTransparency = it },
            onReduceMotionChange = { previewReduceMotion = it },
            onAccentChange = { previewAccent = it },
            onNavigateBack = onNavigateBack,
            modifier = modifier
        )
    }
}

@Composable
private fun CatalogueBody(
    previewDark: Boolean,
    previewAmoled: Boolean,
    previewReduceTransparency: Boolean,
    previewReduceMotion: Boolean,
    previewAccent: AccentPreset,
    onDarkChange: (Boolean) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onAccentChange: (AccentPreset) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    var selectedChip by remember { mutableStateOf("all") }
    var inputText by remember { mutableStateOf("Groceries at Imtiaz") }
    var showErrorInput by remember { mutableStateOf(false) }
    var showSampleDialog by remember { mutableStateOf(false) }
    var showSampleSheet by remember { mutableStateOf(false) }

    if (showSampleDialog) {
        GlassDialog(
            onDismissRequest = { showSampleDialog = false },
            title = "Glass Modal Dialog",
            subtitle = "High-contrast sheet fill with hairline rim",
            actions = {
                GlassButton(
                    onClick = { showSampleDialog = false },
                    variant = GlassButtonVariant.Quiet,
                    testTag = "catalogue_dialog_close"
                ) {
                    Text("Close")
                }
                GlassButton(
                    onClick = { showSampleDialog = false },
                    variant = GlassButtonVariant.Primary
                ) {
                    Text("Confirm")
                }
            }
        ) {
            Text(
                text = "Financial summaries remain crisp inside modal glass layers with automatic opaque fallback.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        }
    }

    if (showSampleSheet) {
        GlassBottomSheet(
            title = "Glass Bottom Sheet",
            subtitle = "Swipe down or tap outside to close",
            onDismiss = { showSampleSheet = false }
        ) {
            Text(
                text = "Respects navigation bar & IME insets cleanly.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
            GlassButton(
                onClick = { showSampleSheet = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Done")
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GlassAtmosphereBackdrop()
        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            containerColor = Color.Transparent,
            topBar = {
                GlassTopBar(
                    title = "Hisaab Glass Catalogue",
                    subtitle = "Debug design system showcase",
                    onBack = onNavigateBack,
                    backTestTag = "catalogue_back_button"
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = Space.l)
                    .testTag("design_catalogue_list"),
                contentPadding = PaddingValues(vertical = Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.l)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Theme & Fallback Controls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.s))
                        CatalogueSwitch("Dark Mode", previewDark, onDarkChange, "cat_dark_switch")
                        CatalogueSwitch("AMOLED True Black", previewAmoled, onAmoledChange, "cat_amoled_switch")
                        CatalogueSwitch(
                            "Reduce Transparency (Opaque)",
                            previewReduceTransparency,
                            onReduceTransparencyChange,
                            "cat_opaque_switch"
                        )
                        CatalogueSwitch("Reduce Motion", previewReduceMotion, onReduceMotionChange, "cat_motion_switch")
                        Spacer(Modifier.height(Space.s))
                        GlassFilterRow(
                            options = AccentPreset.entries.map {
                                FilterPillOption(it, it.displayName.substringBefore(' '))
                            },
                            selectedValue = previewAccent,
                            onSelect = onAccentChange,
                            contentPadding = PaddingValues(0.dp)
                        )
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Semantic Palette & Tabular Numerals",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.s))
                        Text(
                            text = "₨ 12,48,500",
                            style = AmountStyle.hero,
                            color = colors.ink
                        )
                        Text(
                            text = "Available balance after reserved funds",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Spacer(Modifier.height(Space.m))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            SwatchPill("Primary", colors.primary, Modifier.weight(1f))
                            SwatchPill("Gold", colors.accent, Modifier.weight(1f))
                            SwatchPill("Income", colors.income, Modifier.weight(1f))
                            SwatchPill("Expense", colors.expense, Modifier.weight(1f))
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Buttons, Icon Buttons & Chips",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.m))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            GlassButton(
                                onClick = { showSampleDialog = true },
                                variant = GlassButtonVariant.Primary,
                                modifier = Modifier.weight(1f),
                                testTag = "cat_open_dialog_btn"
                            ) {
                                Text("Dialog")
                            }
                            GlassButton(
                                onClick = { showSampleSheet = true },
                                variant = GlassButtonVariant.Tonal,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Sheet")
                            }
                        }
                        Spacer(Modifier.height(Space.s))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.s),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassButton(
                                onClick = {},
                                variant = GlassButtonVariant.Accent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Accent")
                            }
                            GlassIconButton(onClick = {}, variant = GlassButtonVariant.Primary) {
                                Icon(Icons.Default.Add, contentDescription = "Add item")
                            }
                            GlassIconButton(onClick = {}, variant = GlassButtonVariant.Tonal) {
                                Icon(Icons.Default.Visibility, contentDescription = "Toggle visibility")
                            }
                            GlassIconButton(onClick = {}, variant = GlassButtonVariant.Danger) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete item")
                            }
                        }
                        Spacer(Modifier.height(Space.m))
                        GlassFilterRow(
                            options = listOf(
                                FilterPillOption("all", "All", 18),
                                FilterPillOption("income", "Income", 6),
                                FilterPillOption("expense", "Expense", 12)
                            ),
                            selectedValue = selectedChip,
                            onSelect = { selectedChip = it },
                            contentPadding = PaddingValues(0.dp)
                        )
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Inputs & Progress Indicators",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.s))
                        GlassInput(
                            value = inputText,
                            onValueChange = { inputText = it },
                            label = "Transaction Note",
                            placeholder = "Add description or #tag",
                            errorText = if (showErrorInput) "Please enter a valid note" else null
                        )
                        Spacer(Modifier.height(Space.xs))
                        CatalogueSwitch("Show Validation Error", showErrorInput, { showErrorInput = it }, "cat_err_switch")
                        Spacer(Modifier.height(Space.s))
                        GlassProgress(
                            progress = 0.68f,
                            label = "Monthly Grocery Budget",
                            trailingText = "68%"
                        )
                        Spacer(Modifier.height(Space.m))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.m)
                        ) {
                            GlassCircularProgress()
                            Text(
                                text = "Syncing local ledger totals",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }

                item {
                    GlassChartContainer(
                        title = "Monthly Cash Flow",
                        subtitle = "Unblurred crisp vector canvas inside frosted card"
                    ) {
                        ClayBarChart(
                            barGroups = listOf(
                                BarGroup("Jan", 85_00_000L, 48_00_000L),
                                BarGroup("Feb", 92_00_000L, 53_00_000L),
                                BarGroup("Mar", 88_00_000L, 41_00_000L)
                            )
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        GlobalErrorBanner(
                            banner = UiBannerMessage(
                                id = 1L,
                                message = "Saved transfer between Cash Wallet & Meezan Bank",
                                isError = false
                            ),
                            onRetry = {},
                            onDismiss = {},
                            inline = true
                        )
                        GlassSnackbar(
                            message = "2 receipts queued for cleanup",
                            actionLabel = "Undo",
                            onAction = {}
                        )
                    }
                }

                item {
                    GlassEmptyState(
                        icon = Icons.Default.Savings,
                        title = "No Savings Jars Yet",
                        description = "Create a frosted jar to protect emergency or Eid savings.",
                        actionTitle = "Create Jar",
                        onAction = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogueSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = HisaabTheme.colors.ink)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = hisaabSwitchColors(),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SwatchPill(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Radius.m),
        color = HisaabTheme.glass.subtleFill,
        border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Space.s, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(0.75.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HisaabTheme.colors.ink
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DesignSystemCatalogueLightPreview() {
    HisaabTheme(mode = ThemeMode.LIGHT, reduceMotion = true) {
        GlassCard(modifier = Modifier.padding(16.dp), variant = GlassVariant.Card) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = HisaabTheme.colors.primary)
                Spacer(Modifier.width(8.dp))
                Text("Frosted Emerald Card", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.Check, contentDescription = null, tint = HisaabTheme.colors.income)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DesignSystemCatalogueDarkPreview() {
    HisaabTheme(mode = ThemeMode.DARK, amoled = false, reduceMotion = true) {
        Box(modifier = Modifier.background(HisaabTheme.colors.canvas).padding(16.dp)) {
            GlassCard(variant = GlassVariant.Card) {
                Text("Dark Frosted Emerald", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
