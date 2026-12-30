package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.PhysicalAssetCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.PhysicalAssetEntity
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.util.Locale

@Composable
fun PhysicalAssetsSectionCard(
    assets: List<PhysicalAssetEntity>,
    privacyMode: Boolean,
    onSaveAsset: (PhysicalAssetEntity) -> Unit,
    onDeleteAsset: (PhysicalAssetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val activeAssets = remember(assets) { assets.filterNot { it.archived } }
    val summary = remember(activeAssets) { PhysicalAssetCalculator.summarize(activeAssets) }
    var showEditor by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<PhysicalAssetEntity?>(null) }
    var deletingAsset by remember { mutableStateOf<PhysicalAssetEntity?>(null) }

    GlassCard(
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.xl),
        modifier = modifier
            .fillMaxWidth()
            .testTag("physical_assets_section_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Diamond,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Physical Assets & Metals",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = if (summary.activeCount == 0) {
                            "Track Gold, Silver, Property & Vehicles"
                        } else if (privacyMode) {
                            "${summary.activeCount} holdings · Rs. •••••"
                        } else {
                            "${summary.activeCount} holdings · ${PkrFormatter.format(summary.totalValuePaisa)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }

            GlassButton(
                onClick = {
                    editingAsset = null
                    showEditor = true
                },
                variant = GlassButtonVariant.Tonal,
                testTag = "add_physical_asset_button",
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text("Add")
            }
        }

        if (activeAssets.isEmpty()) {
            Spacer(Modifier.height(Space.s))
            Text(
                text = "Gold and silver holdings tracked here are shown separately from cash balances and can auto-sync into the Zakat calculator.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        } else {
            if (summary.zakatableGoldPureMg > 0L || summary.zakatableSilverPureMg > 0L) {
                Spacer(Modifier.height(Space.s))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    if (summary.zakatableGoldPureMg > 0L) {
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = colors.accentContainer
                        ) {
                            Text(
                                text = String.format(Locale.US, "Pure Gold: %.2fg", summary.zakatableGoldPureGrams),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (summary.zakatableSilverPureMg > 0L) {
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = HisaabTheme.glass.subtleFill,
                            border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge)
                        ) {
                            Text(
                                text = String.format(Locale.US, "Pure Silver: %.2fg", summary.zakatableSilverPureGrams),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(Space.m))
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                activeAssets.forEach { asset ->
                    val valPaisa = PhysicalAssetCalculator.assetValuePaisa(asset)
                    val isMetal = asset.category == PhysicalAssetEntity.CATEGORY_GOLD ||
                        asset.category == PhysicalAssetEntity.CATEGORY_SILVER
                    val meta = buildString {
                        append(PhysicalAssetCalculator.categoryLabel(asset.category))
                        if (isMetal && asset.quantityMg > 0L) {
                            append(" · ")
                            append(PhysicalAssetCalculator.formatWeight(asset))
                            if (asset.category == PhysicalAssetEntity.CATEGORY_GOLD) {
                                append(" · ${asset.purityKarat}K")
                            }
                        }
                        if (asset.isZakatable) append(" · Zakat")
                    }
                    GlassSurface(
                        variant = GlassVariant.Subtle,
                        shape = RoundedCornerShape(Radius.m),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("physical_asset_row_${asset.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Space.m, vertical = Space.s),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isMetal) Icons.Default.Diamond else Icons.Default.HomeWork,
                                contentDescription = null,
                                tint = if (isMetal) colors.accent else colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(Space.s))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(valPaisa),
                                style = AmountStyle.small,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            IconButton(
                                onClick = {
                                    editingAsset = asset
                                    showEditor = true
                                },
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit ${asset.name}",
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { deletingAsset = asset },
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete ${asset.name}",
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        PhysicalAssetEditorDialog(
            initial = editingAsset,
            onDismiss = {
                showEditor = false
                editingAsset = null
            },
            onSave = { entity ->
                onSaveAsset(entity)
                showEditor = false
                editingAsset = null
            }
        )
    }

    deletingAsset?.let { asset ->
        GlassDialog(
            onDismissRequest = { deletingAsset = null },
            title = "Remove Asset?",
            actions = {
                GlassButton(onClick = { deletingAsset = null }, variant = GlassButtonVariant.Quiet) {
                    Text("Cancel")
                }
                GlassButton(
                    onClick = {
                        onDeleteAsset(asset)
                        deletingAsset = null
                    },
                    variant = GlassButtonVariant.Danger,
                    testTag = "confirm_delete_asset_button"
                ) {
                    Text("Delete")
                }
            }
        ) {
            Text(
                text = "Remove \"${asset.name}\" from your tracked physical assets? This will not affect cash wallet balances.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        }
    }
}

@Composable
private fun PhysicalAssetEditorDialog(
    initial: PhysicalAssetEntity?,
    onDismiss: () -> Unit,
    onSave: (PhysicalAssetEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val haptics = LocalHaptics.current

    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: PhysicalAssetEntity.CATEGORY_GOLD) }
    var unit by remember(initial?.id) { mutableStateOf(initial?.unit ?: PhysicalAssetEntity.UNIT_TOLA) }
    var karat by remember(initial?.id) { mutableStateOf(initial?.purityKarat ?: 22) }
    var quantityText by remember(initial?.id) {
        val qty = initial?.quantityMg ?: 0L
        val str = if (qty <= 0L) "" else {
            val divisor = if (initial?.unit == PhysicalAssetEntity.UNIT_TOLA) {
                PhysicalAssetEntity.MG_PER_TOLA.toDouble()
            } else {
                PhysicalAssetEntity.MG_PER_GRAM.toDouble()
            }
            String.format(Locale.US, "%.2f", qty / divisor).trimEnd('0').trimEnd('.')
        }
        mutableStateOf(str)
    }
    var rateText by remember(initial?.id) {
        val r = initial?.ratePerGramPaisa ?: 0L
        mutableStateOf(if (r > 0L) PkrFormatter.toDecimalString(r) else "")
    }
    var directValueText by remember(initial?.id) {
        val v = initial?.estimatedTotalPaisa ?: 0L
        mutableStateOf(if (v > 0L) PkrFormatter.toDecimalString(v) else "")
    }
    var isZakatable by remember(initial?.id) { mutableStateOf(initial?.isZakatable ?: true) }
    var note by remember(initial?.id) { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val isMetal = category == PhysicalAssetEntity.CATEGORY_GOLD || category == PhysicalAssetEntity.CATEGORY_SILVER

    GlassDialog(
        onDismissRequest = onDismiss,
        title = if (initial == null) "Add Physical Asset" else "Edit Physical Asset",
        actions = {
            GlassButton(onClick = onDismiss, variant = GlassButtonVariant.Quiet) {
                Text("Cancel")
            }
            GlassButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        errorText = "Enter an asset name"
                        return@GlassButton
                    }
                    val qtyDouble = quantityText.toDoubleOrNull() ?: 0.0
                    val qtyMg = if (isMetal) PhysicalAssetCalculator.toMilligrams(qtyDouble, unit) else 0L
                    val ratePaisa = if (isMetal) (PkrFormatter.parsePaisa(rateText) ?: 0L) else 0L
                    val directPaisa = PkrFormatter.parsePaisa(directValueText) ?: 0L
                    if (isMetal && qtyMg <= 0L && directPaisa <= 0L) {
                        errorText = "Enter a weight or direct estimated value"
                        return@GlassButton
                    }
                    if (!isMetal && directPaisa <= 0L) {
                        errorText = "Enter an estimated PKR value"
                        return@GlassButton
                    }
                    val saved = (initial ?: PhysicalAssetEntity(name = trimmed)).copy(
                        name = trimmed,
                        category = category,
                        quantityMg = qtyMg,
                        unit = if (isMetal) unit else PhysicalAssetEntity.UNIT_UNIT,
                        purityKarat = when (category) {
                            PhysicalAssetEntity.CATEGORY_GOLD -> karat.coerceIn(1, 24)
                            PhysicalAssetEntity.CATEGORY_SILVER -> 100
                            else -> 100
                        },
                        ratePerGramPaisa = ratePaisa,
                        estimatedTotalPaisa = directPaisa,
                        isZakatable = isZakatable,
                        note = note.trim(),
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                    haptics?.confirm()
                    onSave(saved)
                },
                variant = GlassButtonVariant.Primary,
                testTag = "save_physical_asset_button"
            ) {
                Text("Save")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                PhysicalAssetEntity.ALL_CATEGORIES.forEach { cat ->
                    val selected = category == cat
                    Surface(
                        shape = RoundedCornerShape(Radius.pill),
                        color = if (selected) colors.primaryContainer else glass.subtleFill,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) colors.primary else glass.borderEdge
                        ),
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.pill))
                            .clickable {
                                haptics?.tick()
                                category = cat
                                if (cat == PhysicalAssetEntity.CATEGORY_PROPERTY || cat == PhysicalAssetEntity.CATEGORY_VEHICLE) {
                                    isZakatable = false
                                } else {
                                    isZakatable = true
                                }
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = PhysicalAssetCalculator.categoryLabel(cat),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onPrimaryContainer else colors.ink
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Asset name (e.g., 22K Bangles, Plot)") },
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_name_input")
            )

            if (isMetal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    listOf(
                        PhysicalAssetEntity.UNIT_TOLA to "Tola (11.664g)",
                        PhysicalAssetEntity.UNIT_GRAM to "Grams"
                    ).forEach { (u, lbl) ->
                        val selected = unit == u
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = if (selected) colors.primaryContainer else glass.subtleFill,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) colors.primary else glass.borderEdge
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .clickable {
                                    haptics?.tick()
                                    unit = u
                                }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimaryContainer else colors.ink
                                )
                            }
                        }
                    }
                }

                if (category == PhysicalAssetEntity.CATEGORY_GOLD) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.xs)
                    ) {
                        PhysicalAssetEntity.GOLD_KARATS.forEach { k ->
                            val selected = karat == k
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) colors.primary else glass.borderEdge
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .clickable {
                                        haptics?.tick()
                                        karat = k
                                    }
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${k}K",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = {
                            quantityText = it.filter { ch -> ch.isDigit() || ch == '.' }
                            errorText = null
                        },
                        label = { Text(if (unit == PhysicalAssetEntity.UNIT_TOLA) "Weight (tola)" else "Weight (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("asset_weight_input")
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Rate / g (Rs)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("asset_rate_input")
                    )
                }

                val previewQtyMg = PhysicalAssetCalculator.toMilligrams(quantityText.toDoubleOrNull() ?: 0.0, unit)
                val previewRatePaisa = PkrFormatter.parsePaisa(rateText) ?: 0L
                if (previewQtyMg > 0L && previewRatePaisa > 0L) {
                    val previewEntity = PhysicalAssetEntity(
                        name = "",
                        category = category,
                        quantityMg = previewQtyMg,
                        unit = unit,
                        purityKarat = if (category == PhysicalAssetEntity.CATEGORY_GOLD) karat else 100,
                        ratePerGramPaisa = previewRatePaisa
                    )
                    val pureGrams = PhysicalAssetCalculator.pureMetalMg(previewEntity) / 1_000.0
                    val previewValue = PhysicalAssetCalculator.assetValuePaisa(previewEntity)
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = glass.subtleFill,
                        border = BorderStroke(1.dp, glass.borderEdge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("asset_live_preview_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Space.m, vertical = Space.s),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "Pure weight: %.2fg", pureGrams),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkSecondary
                            )
                            Text(
                                text = PkrFormatter.format(previewValue),
                                style = AmountStyle.small,
                                fontWeight = FontWeight.Bold,
                                color = colors.accent
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = directValueText,
                onValueChange = {
                    directValueText = it.filter { ch -> ch.isDigit() || ch == '.' }
                    errorText = null
                },
                label = {
                    Text(if (isMetal) "Direct value override (Rs, optional)" else "Estimated value (Rs)")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_value_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include in Zakat holdings",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink
                    )
                    Text(
                        text = "Pre-fill pure weight inside Zakat calculator",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
                Switch(
                    checked = isZakatable,
                    onCheckedChange = { isZakatable = it },
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("asset_zakatable_switch")
                )
            }

            InlineErrorText(errorText)
        }
    }
}
