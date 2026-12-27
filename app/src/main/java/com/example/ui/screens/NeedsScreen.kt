package com.example.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.core.money.PkrFormatter
import com.example.data.model.NeedEntity
import com.example.ui.components.AddNeedDialog
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.BuyNeedDialog
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.GlassCard
import com.example.ui.components.HisaabTopBar
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.launch

@Composable
fun NeedsScreen(
    activeNeeds: List<NeedEntity>,
    doneNeeds: List<NeedEntity>,
    onNavigateBack: () -> Unit = {},
    onAddNeed: (name: String, pricePaisa: Long?, where: String, externalUrl: String, note: String) -> Unit,
    onUpdateNeed: (NeedEntity) -> Unit,
    onToggleDone: (NeedEntity) -> Unit,
    onDeleteNeed: (Long) -> Unit,
    onUndoDeleteNeed: () -> Unit,
    onClearAllDone: () -> Unit,
    accounts: List<AccountEntity> = emptyList(),
    onBuyNeed: ((need: NeedEntity, accountId: Long, actualAmountPaisa: Long) -> Unit)? = null,
    onSaveAsGoal: ((NeedEntity) -> Unit)? = null,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingNeed by remember { mutableStateOf<NeedEntity?>(null) }
    var buyingNeed by remember { mutableStateOf<NeedEntity?>(null) }
    var doneSectionExpanded by remember { mutableStateOf(false) }

    val totalExpectedPaisa = activeNeeds.mapNotNull { it.expectedPricePaisa }.sum()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Wishlist & Needs",
                subtitle = "${activeNeeds.size} active items",
                onBack = onNavigateBack
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                com.example.ui.components.GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                shape = RoundedCornerShape(Radius.l),
                modifier = Modifier.testTag("add_need_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add wishlist item",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val horizontalGutter = if (isWideScreen) 24.dp else Space.l
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("needs_list"),
                contentPadding = PaddingValues(
                    start = horizontalGutter,
                    end = horizontalGutter,
                    top = Space.m,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                item {
                    GlassCard(
                        variant = GlassVariant.Hero,
                        shape = RoundedCornerShape(Radius.l),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SHOPPING PLANNER",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            letterSpacing = 0.8.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        AnimatedAmountText(
                            paisa = totalExpectedPaisa,
                            hidden = false,
                            style = AmountStyle.hero,
                            color = colors.ink
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Estimated total for ${activeNeeds.size} planned items (separate from wallet balances)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }

                item {
                    Text(
                        text = "ACTIVE ITEMS",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        letterSpacing = 0.8.sp
                    )
                }

                if (activeNeeds.isEmpty()) {
                    item {
                        GlassEmptyState(
                            icon = Icons.Default.Checklist,
                            title = "Nothing on your wishlist yet",
                            description = "Track planned purchases with estimated prices without affecting your real balances.",
                            actionTitle = "+ Add Item",
                            illustrationRes = R.drawable.img_empty_liquid_gold_1798366510551,
                            actionTestTag = "empty_add_need_button",
                            onAction = { showAddDialog = true }
                        )
                    }
                } else {
                    items(
                        items = activeNeeds,
                        key = { it.id }
                    ) { need ->
                        NeedItemRow(
                            need = need,
                            onToggle = { onToggleDone(need) },
                            onEdit = { editingNeed = need },
                            onBuy = { buyingNeed = need },
                            onSaveAsGoal = onSaveAsGoal?.let { cb ->
                                {
                                    cb(need)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Added \"${need.name}\" to Savings Jars")
                                    }
                                }
                            },
                            onOpenUrl = { url ->
                                runCatching {
                                    val trimmed = url.trim()
                                    val fixedUrl = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                                        "https://$trimmed"
                                    } else {
                                        trimmed
                                    }
                                    val uri = fixedUrl.toUri()
                                    require(!uri.host.isNullOrBlank()) { "Invalid link address." }
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    val ok = com.example.ui.util.startActivitySafelyCompat(context, intent)
                                    require(ok) { "Unable to open this link on your device." }
                                }.onFailure { err ->
                                    val msg = err.message ?: "Unable to open this link on your device."
                                    onError(msg)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                            },
                            onDelete = {
                                val needId = need.id
                                onDeleteNeed(needId)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Item removed",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        onUndoDeleteNeed()
                                    }
                                }
                            }
                        )
                    }
                }

                if (doneNeeds.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.m))
                                .border(1.dp, colors.outline, RoundedCornerShape(Radius.m)),
                            color = colors.surfaceRaised,
                            shape = RoundedCornerShape(Radius.m)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(Space.m)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Sizes.minTouch)
                                        .clickable { doneSectionExpanded = !doneSectionExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Purchased (${doneNeeds.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.inkSecondary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (doneSectionExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Toggle completed items",
                                            tint = colors.inkSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    TextButton(
                                        onClick = onClearAllDone,
                                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                                    ) {
                                        Text(
                                            text = "Clear all",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.error
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = doneSectionExpanded) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        doneNeeds.forEach { item ->
                                            NeedItemRow(
                                                need = item,
                                                onToggle = { onToggleDone(item) },
                                                onEdit = { editingNeed = item },
                                                onOpenUrl = null,
                                                onDelete = { onDeleteNeed(item.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    if (showAddDialog) {
        AddNeedDialog(
            initialNeed = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, price, where, url, note ->
                onAddNeed(name, price, where, url, note)
                showAddDialog = false
            }
        )
    }

    editingNeed?.let { need ->
        AddNeedDialog(
            initialNeed = need,
            onDismiss = { editingNeed = null },
            onSave = { name, price, where, url, note ->
                onUpdateNeed(
                    need.copy(
                        name = name,
                        expectedPricePaisa = price,
                        whereToGet = where,
                        externalUrl = url,
                        note = note
                    )
                )
                editingNeed = null
            }
        )
    }

    buyingNeed?.let { need ->
        BuyNeedDialog(
            need = need,
            accounts = accounts,
            onDismiss = { buyingNeed = null },
            onConfirm = { accId, actualAmountPaisa ->
                onBuyNeed?.invoke(need, accId, actualAmountPaisa)
                buyingNeed = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeedItemRow(
    need: NeedEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onBuy: (() -> Unit)? = null,
    onSaveAsGoal: (() -> Unit)? = null,
    onOpenUrl: ((String) -> Unit)? = null,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.m))
            .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m)),
        color = glass.cardFill,
        shape = RoundedCornerShape(Radius.m)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = need.isDone,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.primary,
                        checkmarkColor = colors.onPrimary,
                        uncheckedColor = colors.inkSecondary
                    ),
                    modifier = Modifier.testTag("need_checkbox_${need.id}")
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = need.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (need.isDone) colors.inkSecondary else colors.ink,
                        textDecoration = if (need.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (need.whereToGet.isNotBlank() || need.note.isNotBlank()) {
                        val sub = buildString {
                            if (need.whereToGet.isNotBlank()) append("At: ${need.whereToGet} ")
                            if (need.note.isNotBlank()) append("· ${need.note}")
                        }.trim()
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (need.expectedPricePaisa != null) {
                    Spacer(modifier = Modifier.width(Space.s))
                    Text(
                        text = PkrFormatter.formatPaisa(need.expectedPricePaisa),
                        style = AmountStyle.row,
                        fontWeight = FontWeight.SemiBold,
                        color = if (need.isDone) colors.inkSecondary else colors.ink
                    )
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!need.isDone && onBuy != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .widthIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.primary)
                            .clickable { onBuy() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("buy_need_button_${need.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Buy",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                if (!need.isDone && onSaveAsGoal != null && (need.expectedPricePaisa ?: 0L) > 0L) {
                    IconButton(
                        onClick = onSaveAsGoal,
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("need_to_goal_${need.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = "Save as savings jar",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (need.externalUrl.isNotBlank() && onOpenUrl != null) {
                    IconButton(
                        onClick = { onOpenUrl(need.externalUrl) },
                        modifier = Modifier.size(Sizes.minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open shop link",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(Sizes.minTouch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit wishlist item",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(Sizes.minTouch)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete wishlist item",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
