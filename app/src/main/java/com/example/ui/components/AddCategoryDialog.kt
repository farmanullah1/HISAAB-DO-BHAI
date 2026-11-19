package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun AddCategoryDialog(
    initialCategory: CategoryEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, type: CategoryType, iconKey: String, colorHex: String, limitPaisa: Long?) -> Unit
) {
    val colors = HisaabTheme.colors
    var name by remember { mutableStateOf(initialCategory?.name ?: "") }
    var selectedType by remember { mutableStateOf(initialCategory?.type ?: CategoryType.EXPENSE) }
    var limitText by remember {
        mutableStateOf(
            initialCategory?.monthlyLimitPaisa?.let { Money.toDecimalString(it) } ?: ""
        )
    }

    val iconKeys = listOf(
        "restaurant", "shopping_cart", "directions_car", "receipt_long",
        "home", "medical_services", "shopping_bag", "school",
        "payments", "laptop", "redeem", "replay", "more_horiz"
    )
    var selectedIcon by remember {
        mutableStateOf(initialCategory?.iconKey ?: iconKeys.first())
    }

    val colorPalette = listOf(
        "#E07A5F", "#81B29A", "#F2CC8F", "#3D5A80", "#9B5DE5", "#E76F51", "#6BA88A", "#457B9D"
    )
    var selectedColor by remember {
        mutableStateOf(initialCategory?.colorHex ?: colorPalette.first())
    }
    var submitAttempted by remember { mutableStateOf(false) }

    val parsedLimit = if (limitText.isBlank()) null else Money.parsePaisa(limitText)
    val nameError = if (submitAttempted && name.isBlank()) "Category name cannot be blank" else null
    val limitError = if (submitAttempted && limitText.isNotBlank() && (parsedLimit == null || parsedLimit <= 0L)) {
        "Enter a valid limit greater than 0 or leave blank"
    } else null

    val typeOptions = remember {
        CategoryType.values().map { type ->
            FilterPillOption(type, type.name.lowercase().replaceFirstChar { it.uppercase() })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = if (initialCategory == null) "New Category" else "Edit Category",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name *") },
                    isError = nameError != null,
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )
                InlineErrorText(nameError)

                HisaabFilterRow(
                    options = typeOptions,
                    selectedValue = selectedType,
                    onSelect = { selectedType = it },
                    contentPadding = PaddingValues(0.dp)
                )

                if (selectedType == CategoryType.EXPENSE) {
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                limitText = input
                            }
                        },
                        label = { Text("Monthly Budget Limit (PKR, optional)") },
                        isError = limitError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_limit_input")
                    )
                    InlineErrorText(limitError)
                }

                Text(
                    text = "Select Icon",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    iconKeys.forEach { key ->
                        val isSelected = selectedIcon == key
                        Box(
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) colors.primaryContainer
                                    else colors.surfaceRaised
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) colors.primary else colors.outline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedIcon = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconHelper.getIcon(key),
                                contentDescription = key,
                                tint = if (isSelected) colors.primary else colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Select Color",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colorPalette.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        val isSelected = selectedColor == hex

                        Box(
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .clip(CircleShape)
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) colors.ink else colors.outline,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitAttempted = true
                    val hasLimitError = selectedType == CategoryType.EXPENSE &&
                        limitText.isNotBlank() &&
                        (parsedLimit == null || parsedLimit <= 0L)
                    if (name.isBlank() || hasLimitError) {
                        return@Button
                    }
                    onSave(
                        name.trim(),
                        selectedType,
                        selectedIcon,
                        selectedColor,
                        if (selectedType == CategoryType.EXPENSE) parsedLimit else null
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .testTag("category_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

