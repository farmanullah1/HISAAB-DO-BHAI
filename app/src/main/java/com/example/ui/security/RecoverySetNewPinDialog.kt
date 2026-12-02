package com.example.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme

@Composable
fun RecoverySetNewPinDialog(
    onSavePin: (String) -> Unit,
    onDisableLock: () -> Unit
) {
    val colors = HisaabTheme.colors
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {},
        modifier = Modifier
            .widthIn(max = 460.dp)
            .testTag("recovery_set_pin_dialog"),
        containerColor = colors.surfaceRaised,
        title = {
            Text(
                text = "Set New Vault PIN",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "You unlocked via biometrics recovery. Please set a new 4–6 digit Vault PIN before continuing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                            newPin = it
                            errorText = null
                        }
                    },
                    label = { Text("New PIN (4–6 digits)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword
                    ),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_new_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                            confirmPin = it
                            errorText = null
                        }
                    },
                    label = { Text("Confirm New PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword
                    ),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_confirm_pin_input")
                )
                InlineErrorText(error = errorText)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
                        errorText = "PIN must be 4 to 6 digits"
                        return@Button
                    }
                    if (newPin != confirmPin) {
                        errorText = "PINs do not match"
                        return@Button
                    }
                    onSavePin(newPin)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier.testTag("recovery_save_pin_button")
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDisableLock) {
                Text("Turn Off Lock", color = colors.inkSecondary)
            }
        }
    )
}
