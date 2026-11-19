package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.NeedEntity
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun AddNeedDialog(
    initialNeed: NeedEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, pricePaisa: Long?, where: String, externalUrl: String, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var name by remember { mutableStateOf(initialNeed?.name ?: "") }
    var priceText by remember {
        mutableStateOf(
            initialNeed?.expectedPricePaisa?.let { Money.toDecimalString(it) } ?: ""
        )
    }
    var whereToGet by remember { mutableStateOf(initialNeed?.whereToGet ?: "") }
    var externalUrl by remember { mutableStateOf(initialNeed?.externalUrl ?: "") }
    var note by remember { mutableStateOf(initialNeed?.note ?: "") }
    var submitAttempted by remember { mutableStateOf(false) }

    val nameError = if (submitAttempted && name.isBlank()) "Item name is required" else null
    val urlTrimmed = externalUrl.trim()
    val urlValid = urlTrimmed.isEmpty() || urlTrimmed.startsWith("https://", ignoreCase = true) ||
        urlTrimmed.startsWith("http://", ignoreCase = true) || !urlTrimmed.contains(" ")
    val urlError = if (submitAttempted && !urlValid) "Enter a valid web link without spaces" else null

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = if (initialNeed == null) "Add to Wishlist" else "Edit Item",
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
                    label = { Text("Item Name *") },
                    isError = nameError != null,
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_name_input")
                )
                InlineErrorText(nameError)

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            priceText = input
                        }
                    },
                    label = { Text("Expected Price (PKR, optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_price_input")
                )

                OutlinedTextField(
                    value = whereToGet,
                    onValueChange = { whereToGet = it },
                    label = { Text("Shop / Seller (optional)") },
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_where_input")
                )

                OutlinedTextField(
                    value = externalUrl,
                    onValueChange = { externalUrl = it },
                    label = { Text("Online Link / URL (optional)") },
                    isError = urlError != null,
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_url_input")
                )
                InlineErrorText(urlError)

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitAttempted = true
                    if (name.isBlank() || !urlValid) {
                        return@Button
                    }
                    val parsedPrice = Money.parsePaisa(priceText)
                    onSave(name.trim(), parsedPrice, whereToGet.trim(), urlTrimmed, note.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .testTag("need_save_button")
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

