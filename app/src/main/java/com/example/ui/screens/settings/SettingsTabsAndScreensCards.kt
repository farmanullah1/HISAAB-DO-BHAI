package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.preferences.FabAction
import com.example.core.preferences.FabPosition
import com.example.core.preferences.FabStyle
import com.example.core.preferences.FabVisibility
import com.example.core.preferences.HeaderStyle
import com.example.core.preferences.KarzViewPreset
import com.example.core.preferences.LedgerSortPreset
import com.example.core.preferences.NavChromeConfig
import com.example.core.preferences.NavIndicatorStyle
import com.example.core.preferences.NavTabKey
import com.example.core.preferences.PlansLayoutPreset
import com.example.core.preferences.RowDensityPreset
import com.example.core.preferences.ScreenCustomizationConfig
import com.example.core.preferences.SwipeActionPreset
import com.example.core.preferences.TransitionStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlin.math.roundToInt

@Composable
fun SettingsTabAndFabStudioCard(
    config: NavChromeConfig,
    onConfigChange: (NavChromeConfig) -> Unit,
    onFeedback: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    val normalized = remember(config) { config.normalized() }
    val visibleCount = normalized.tabs.count { it.visible }

    GlassSectionCard(
        title = "Bottom Tabs & Floating Button"
    ) {
        Text(
            text = "Reorder, show/hide (2–5 tabs), and rename bottom navigation items.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        if (normalized.isSettingsHiddenFromBar) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.s))
                    .background(colors.warning.copy(alpha = 0.14f))
                    .padding(10.dp)
            ) {
                Text(
                    text = "Settings is hidden from the bottom bar. You can always reopen it from the Settings gear in any screen header.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning
                )
            }
        }

        val swapThresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
        var draggingKey by remember { mutableStateOf<NavTabKey?>(null) }
        var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }
        val latestConfig by rememberUpdatedState(normalized)
        val latestOnChange by rememberUpdatedState(onConfigChange)

        normalized.tabs.forEachIndexed { index, tab ->
            val isDragging = draggingKey == tab.key
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer {
                        if (isDragging) {
                            translationY = dragAccumulatedPx
                            scaleX = 1.02f
                            scaleY = 1.02f
                        }
                    }
                    .clip(RoundedCornerShape(Radius.s))
                    .background(if (isDragging) colors.surfaceRaised else colors.surface)
                    .border(
                        width = if (isDragging) 1.5.dp else 1.dp,
                        color = if (isDragging) colors.primary else colors.outline.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(Radius.s)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .semantics { contentDescription = "Drag to reorder ${tab.key.defaultLabel}" }
                            .pointerInput(tab.key) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        draggingKey = tab.key
                                        dragAccumulatedPx = 0f
                                    },
                                    onDragEnd = {
                                        draggingKey = null
                                        dragAccumulatedPx = 0f
                                    },
                                    onDragCancel = {
                                        draggingKey = null
                                        dragAccumulatedPx = 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumulatedPx += dragAmount
                                        val list = latestConfig.tabs.toMutableList()
                                        val currentIdx = list.indexOfFirst { it.key == tab.key }
                                        if (currentIdx >= 0) {
                                            if (dragAccumulatedPx >= swapThresholdPx && currentIdx < list.lastIndex) {
                                                val item = list.removeAt(currentIdx)
                                                list.add(currentIdx + 1, item)
                                                dragAccumulatedPx -= swapThresholdPx
                                                latestOnChange(latestConfig.copy(tabs = list))
                                            } else if (dragAccumulatedPx <= -swapThresholdPx && currentIdx > 0) {
                                                val item = list.removeAt(currentIdx)
                                                list.add(currentIdx - 1, item)
                                                dragAccumulatedPx += swapThresholdPx
                                                latestOnChange(latestConfig.copy(tabs = list))
                                            }
                                        }
                                    }
                                )
                            }
                            .testTag("tab_drag_${tab.key.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragIndicator,
                            contentDescription = null,
                            tint = if (isDragging) colors.primary else colors.inkSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                val mutable = normalized.tabs.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index - 1, item)
                                onConfigChange(normalized.copy(tabs = mutable))
                            }
                        },
                        enabled = index > 0,
                        modifier = Modifier.size(Sizes.minTouch)
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move ${tab.key.defaultLabel} up")
                    }
                    IconButton(
                        onClick = {
                            if (index < normalized.tabs.lastIndex) {
                                val mutable = normalized.tabs.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index + 1, item)
                                onConfigChange(normalized.copy(tabs = mutable))
                            }
                        },
                        enabled = index < normalized.tabs.lastIndex,
                        modifier = Modifier.size(Sizes.minTouch)
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move ${tab.key.defaultLabel} down")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tab.displayLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        if (tab.customLabel.isNotBlank()) {
                            Text(
                                text = "Default: ${tab.key.defaultLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                    Switch(
                        checked = tab.visible,
                        onCheckedChange = { checked ->
                            if (!checked && visibleCount <= 2) {
                                onFeedback("Keep at least 2 visible tabs")
                                return@Switch
                            }
                            if (checked && visibleCount >= 5) {
                                onFeedback("Maximum 5 visible tabs in the bottom bar")
                                return@Switch
                            }
                            val mutable = normalized.tabs.toMutableList()
                            mutable[index] = tab.copy(visible = checked)
                            onConfigChange(normalized.copy(tabs = mutable))
                        },
                        modifier = Modifier.testTag("tab_visible_${tab.key.name.lowercase()}")
                    )
                }
                OutlinedTextField(
                    value = tab.customLabel,
                    onValueChange = { raw ->
                        val mutable = normalized.tabs.toMutableList()
                        mutable[index] = tab.copy(customLabel = raw.take(12))
                        onConfigChange(normalized.copy(tabs = mutable))
                    },
                    placeholder = { Text("Custom label (${tab.key.defaultLabel})") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tab_label_${tab.key.name.lowercase()}")
                )
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))

        StudioChipGroup(
            title = "Active indicator style",
            options = NavIndicatorStyle.entries,
            selected = normalized.indicatorStyle,
            labelOf = { it.label },
            onSelect = { onConfigChange(normalized.copy(indicatorStyle = it)) },
            tagPrefix = "nav_indicator"
        )

        StudioChipGroup(
            title = "Floating button visibility",
            options = FabVisibility.entries,
            selected = normalized.fabVisibility,
            labelOf = { it.label },
            onSelect = { onConfigChange(normalized.copy(fabVisibility = it)) },
            tagPrefix = "fab_visibility"
        )

        StudioChipGroup(
            title = "Floating button position",
            options = FabPosition.entries,
            selected = normalized.fabPosition,
            labelOf = { it.label },
            onSelect = { onConfigChange(normalized.copy(fabPosition = it)) },
            tagPrefix = "fab_position"
        )

        StudioChipGroup(
            title = "Floating button style",
            options = FabStyle.entries,
            selected = normalized.fabStyle,
            labelOf = { it.label },
            onSelect = { onConfigChange(normalized.copy(fabStyle = it)) },
            tagPrefix = "fab_style"
        )

        StudioChipGroup(
            title = "Floating button tap action",
            options = FabAction.entries,
            selected = normalized.fabAction,
            labelOf = { it.label },
            onSelect = { onConfigChange(normalized.copy(fabAction = it)) },
            tagPrefix = "fab_action"
        )

        OutlinedButton(
            onClick = {
                onConfigChange(NavChromeConfig())
                onFeedback("Tabs and floating button reset to default")
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .testTag("reset_nav_chrome_button")
        ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reset Tabs & FAB")
        }
    }
}

@Composable
fun SettingsPerScreenStudioCard(
    config: ScreenCustomizationConfig,
    onConfigChange: (ScreenCustomizationConfig) -> Unit,
    onOpenHomeLayoutEditor: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    var expandedSection by remember { mutableStateOf("global") }
    var fontMul by remember(config.fontScaleMultiplier) { mutableFloatStateOf(config.fontScaleMultiplier) }
    var amountMul by remember(config.amountScaleMultiplier) { mutableFloatStateOf(config.amountScaleMultiplier) }
    var alertPct by remember(config.budgetAlertThresholdPct) { mutableFloatStateOf(config.budgetAlertThresholdPct.toFloat()) }

    GlassSectionCard(
        title = "Per-Screen & Branding Studio"
    ) {
        ExpandableStudioSection(
            title = "Headers, Motion & Book Branding",
            isExpanded = expandedSection == "global",
            onToggle = { expandedSection = if (expandedSection == "global") "" else "global" }
        ) {
            StudioChipGroup(
                title = "Top bar alignment",
                options = HeaderStyle.entries,
                selected = config.headerStyle,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(headerStyle = it)) },
                tagPrefix = "header_style"
            )
            StudioSwitchRow(
                title = "Show header subtitles",
                subtitle = "Display helper descriptions under screen titles",
                checked = config.showHeaderSubtitle,
                onCheckedChange = { onConfigChange(config.copy(showHeaderSubtitle = it)) },
                testTag = "header_subtitle_switch"
            )
            StudioChipGroup(
                title = "Screen transition style",
                options = TransitionStyle.entries,
                selected = config.transitionStyle,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(transitionStyle = it)) },
                tagPrefix = "transition_style"
            )
            OutlinedTextField(
                value = config.bookName,
                onValueChange = { onConfigChange(config.copy(bookName = it.take(28))) },
                label = { Text("Custom book / profile name") },
                placeholder = { Text("Hisaab Do Bhai") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_book_name_input")
            )
            OutlinedTextField(
                value = config.bookSubtitle,
                onValueChange = { onConfigChange(config.copy(bookSubtitle = it.take(48))) },
                label = { Text("Custom book subtitle") },
                placeholder = { Text("Personal offline ledger") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_book_subtitle_input")
            )
            Text("Fine text scale: ${(fontMul * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            Slider(
                value = fontMul,
                onValueChange = { fontMul = it },
                valueRange = 0.85f..1.30f,
                onValueChangeFinished = { onConfigChange(config.copy(fontScaleMultiplier = fontMul)) }
            )
            Text("Amount emphasis scale: ${(amountMul * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            Slider(
                value = amountMul,
                onValueChange = { amountMul = it },
                valueRange = 0.85f..1.35f,
                onValueChangeFinished = { onConfigChange(config.copy(amountScaleMultiplier = amountMul)) }
            )
        }

        ExpandableStudioSection(
            title = "Home Screen Controls",
            isExpanded = expandedSection == "home",
            onToggle = { expandedSection = if (expandedSection == "home") "" else "home" }
        ) {
            StudioSwitchRow(
                title = "Show quick actions strip",
                subtitle = "One-tap buttons under the Home balance card",
                checked = config.homeShowQuickActions,
                onCheckedChange = { onConfigChange(config.copy(homeShowQuickActions = it)) },
                testTag = "home_show_quick_actions"
            )
            StudioSwitchRow(
                title = "Show Safe-to-Spend badge",
                subtitle = "Display daily spending allowance on Home",
                checked = config.homeShowSafeToSpend,
                onCheckedChange = { onConfigChange(config.copy(homeShowSafeToSpend = it)) },
                testTag = "home_show_safe_to_spend"
            )
            StudioSwitchRow(
                title = "Show hero trend sparkline",
                subtitle = "Display 30-day trend curve inside balance card",
                checked = config.homeShowHeroSparkline,
                onCheckedChange = { onConfigChange(config.copy(homeShowHeroSparkline = it)) },
                testTag = "home_show_sparkline"
            )
            OutlinedButton(
                onClick = onOpenHomeLayoutEditor,
                modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.minTouch)
            ) {
                Text("Reorder & Toggle Home Cards")
            }
        }

        ExpandableStudioSection(
            title = "Ledger Screen & Swipe Actions",
            isExpanded = expandedSection == "ledger",
            onToggle = { expandedSection = if (expandedSection == "ledger") "" else "ledger" }
        ) {
            StudioChipGroup(
                title = "Default sort order",
                options = LedgerSortPreset.entries,
                selected = config.ledgerDefaultSort,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(ledgerDefaultSort = it)) },
                tagPrefix = "ledger_sort"
            )
            StudioChipGroup(
                title = "Default type filter",
                options = listOf("ALL", "EXPENSE", "INCOME", "TRANSFER"),
                selected = config.ledgerDefaultFilter,
                labelOf = { it.lowercase().replaceFirstChar { c -> c.uppercase() } },
                onSelect = { onConfigChange(config.copy(ledgerDefaultFilter = it)) },
                tagPrefix = "ledger_filter"
            )
            StudioChipGroup(
                title = "Row padding density",
                options = RowDensityPreset.entries,
                selected = config.ledgerRowDensity,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(ledgerRowDensity = it)) },
                tagPrefix = "ledger_density"
            )
            StudioSwitchRow(
                title = "Show summary totals bar",
                subtitle = "Display net/in/out strip at top of Ledger",
                checked = config.ledgerShowSummaryBar,
                onCheckedChange = { onConfigChange(config.copy(ledgerShowSummaryBar = it)) },
                testTag = "ledger_summary_bar_switch"
            )
            StudioChipGroup(
                title = "Swipe left action",
                options = SwipeActionPreset.entries,
                selected = config.ledgerSwipeLeft,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(ledgerSwipeLeft = it)) },
                tagPrefix = "ledger_swipe_left"
            )
            StudioChipGroup(
                title = "Swipe right action",
                options = SwipeActionPreset.entries,
                selected = config.ledgerSwipeRight,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(ledgerSwipeRight = it)) },
                tagPrefix = "ledger_swipe_right"
            )
        }

        ExpandableStudioSection(
            title = "Karz / Debts Screen",
            isExpanded = expandedSection == "karz",
            onToggle = { expandedSection = if (expandedSection == "karz") "" else "karz" }
        ) {
            StudioChipGroup(
                title = "Default view mode",
                options = KarzViewPreset.entries,
                selected = config.karzDefaultView,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(karzDefaultView = it)) },
                tagPrefix = "karz_view"
            )
            StudioChipGroup(
                title = "Default direction filter",
                options = listOf("ALL", "LENT", "BORROWED"),
                selected = config.karzDefaultDirection,
                labelOf = { it.lowercase().replaceFirstChar { c -> c.uppercase() } },
                onSelect = { onConfigChange(config.copy(karzDefaultDirection = it)) },
                tagPrefix = "karz_dir"
            )
            StudioSwitchRow(
                title = "Show settled debts section",
                subtitle = "Keep completed Karz entries visible in archive",
                checked = config.karzShowSettledSection,
                onCheckedChange = { onConfigChange(config.copy(karzShowSettledSection = it)) },
                testTag = "karz_settled_switch"
            )
            OutlinedTextField(
                value = config.karzReminderPrefix,
                onValueChange = { onConfigChange(config.copy(karzReminderPrefix = it.take(80))) },
                label = { Text("Reminder message prefix") },
                placeholder = { Text("Assalam-o-Alaikum, gentle reminder...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("karz_reminder_prefix_input")
            )
        }

        ExpandableStudioSection(
            title = "Plans, Tools & Budgets",
            isExpanded = expandedSection == "plans",
            onToggle = { expandedSection = if (expandedSection == "plans") "" else "plans" }
        ) {
            StudioChipGroup(
                title = "Tools hub layout",
                options = PlansLayoutPreset.entries,
                selected = config.plansGridLayout,
                labelOf = { it.label },
                onSelect = { onConfigChange(config.copy(plansGridLayout = it)) },
                tagPrefix = "plans_layout"
            )
            StudioSwitchRow(
                title = "Show pinned tools strip",
                subtitle = "Display favorite tools at top of Plans",
                checked = config.plansShowPinnedStrip,
                onCheckedChange = { onConfigChange(config.copy(plansShowPinnedStrip = it)) },
                testTag = "plans_pinned_switch"
            )
            StudioSwitchRow(
                title = "Show recent tools strip",
                subtitle = "Display recently opened tools",
                checked = config.plansShowRecentStrip,
                onCheckedChange = { onConfigChange(config.copy(plansShowRecentStrip = it)) },
                testTag = "plans_recent_switch"
            )
            Text("Budget warning threshold: ${alertPct.roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            Slider(
                value = alertPct,
                onValueChange = { alertPct = it },
                valueRange = 50f..95f,
                onValueChangeFinished = { onConfigChange(config.copy(budgetAlertThresholdPct = alertPct.roundToInt())) }
            )
        }

        ExpandableStudioSection(
            title = "Zakat Nisab Overrides",
            isExpanded = expandedSection == "zakat",
            onToggle = { expandedSection = if (expandedSection == "zakat") "" else "zakat" }
        ) {
            var goldText by remember(config.customGoldNisabGrams) { mutableStateOf(config.customGoldNisabGrams?.toString() ?: "") }
            var silverText by remember(config.customSilverNisabGrams) { mutableStateOf(config.customSilverNisabGrams?.toString() ?: "") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = goldText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }.take(6)
                        goldText = cleaned
                        onConfigChange(config.copy(customGoldNisabGrams = cleaned.toFloatOrNull()?.takeIf { it in 1f..1000f }))
                    },
                    label = { Text("Gold (g)") },
                    placeholder = { Text("87.48") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("zakat_gold_grams_input")
                )
                OutlinedTextField(
                    value = silverText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }.take(7)
                        silverText = cleaned
                        onConfigChange(config.copy(customSilverNisabGrams = cleaned.toFloatOrNull()?.takeIf { it in 1f..5000f }))
                    },
                    label = { Text("Silver (g)") },
                    placeholder = { Text("612.36") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("zakat_silver_grams_input")
                )
            }
            TextButton(
                onClick = {
                    goldText = ""
                    silverText = ""
                    onConfigChange(config.copy(customGoldNisabGrams = null, customSilverNisabGrams = null))
                    onFeedback("Restored standard Nisab weights (87.48g / 612.36g)")
                },
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Use Standard Weights")
            }
        }

        ExpandableStudioSection(
            title = "Add Transaction & Keypad Chips",
            isExpanded = expandedSection == "add",
            onToggle = { expandedSection = if (expandedSection == "add") "" else "add" }
        ) {
            Text(
                text = "Custom quick-add keypad chips (PKR):",
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink
            )
            val chips = config.customKeypadChips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                (0 until 4).forEach { idx ->
                    var chipInput by remember(chips.getOrNull(idx)) { mutableStateOf((chips.getOrNull(idx) ?: 100L).toString()) }
                    OutlinedTextField(
                        value = chipInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(6)
                            chipInput = digits
                            val parsed = digits.toLongOrNull()
                            if (parsed != null && parsed in 1L..1_000_000L) {
                                val next = chips.toMutableList()
                                while (next.size < 4) next.add(100L)
                                next[idx] = parsed
                                onConfigChange(config.copy(customKeypadChips = next))
                            }
                        },
                        label = { Text("+${idx + 1}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("keypad_chip_input_$idx")
                    )
                }
            }
            StudioSwitchRow(
                title = "Show templates strip",
                subtitle = "Show saved one-tap transaction templates",
                checked = config.addShowTemplatesStrip,
                onCheckedChange = { onConfigChange(config.copy(addShowTemplatesStrip = it)) },
                testTag = "add_show_templates_switch"
            )
            StudioSwitchRow(
                title = "Show tags section",
                subtitle = "Display #tag pills on new entry form",
                checked = config.addShowTagsSection,
                onCheckedChange = { onConfigChange(config.copy(addShowTagsSection = it)) },
                testTag = "add_show_tags_switch"
            )
            StudioSwitchRow(
                title = "Show receipts section",
                subtitle = "Allow attaching receipt photos on entry form",
                checked = config.addShowReceiptsSection,
                onCheckedChange = { onConfigChange(config.copy(addShowReceiptsSection = it)) },
                testTag = "add_show_receipts_switch"
            )
            StudioSwitchRow(
                title = "Stay on screen after save",
                subtitle = "Rapid batch entry: clear amount instead of closing",
                checked = config.addStayAfterSave,
                onCheckedChange = { onConfigChange(config.copy(addStayAfterSave = it)) },
                testTag = "add_stay_after_save_switch"
            )
        }

        OutlinedButton(
            onClick = {
                onConfigChange(ScreenCustomizationConfig())
                onFeedback("Per-screen customizations reset to default")
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .testTag("reset_screen_customization_button")
        ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reset Per-Screen Settings")
        }
    }
}

@Composable
private fun ExpandableStudioSection(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = HisaabTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.m))
            .background(colors.surface)
            .border(1.dp, colors.outline.copy(alpha = 0.7f), RoundedCornerShape(Radius.m))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink
            )
            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                tint = colors.inkSecondary
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun <T> StudioChipGroup(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    val colors = HisaabTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.ink)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { opt ->
                val label = labelOf(opt)
                FilterChip(
                    selected = opt == selected,
                    onClick = { onSelect(opt) },
                    label = { Text(label) },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("${tagPrefix}_${label.lowercase().replace(' ', '_')}")
                )
            }
        }
    }
}
