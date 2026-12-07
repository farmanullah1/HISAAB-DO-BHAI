package com.example.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun RecoverySetNewPinDialog(
    onSavePin: (String) -> Unit,
    onDisableLock: () -> Unit
) {
    val colors = HisaabTheme.colors
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    GlassDialog(
        onDismissRequest = {},
        title = "Set New Vault PIN",
        subtitle = "You unlocked via biometrics recovery. Please set a new 4–6 digit Vault PIN before continuing.",
        modifier = Modifier.testTag("recovery_set_pin_dialog"),
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        ),
        actions = {
            TextButton(
                onClick = onDisableLock,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Turn Off Lock", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
                        errorText = "PIN must be 4 to 6 digits"
                        return@GlassButton
                    }
                    if (newPin != confirmPin) {
                        errorText = "PINs do not match"
                        return@GlassButton
                    }
                    onSavePin(newPin)
                },
                variant = GlassButtonVariant.Primary,
                testTag = "recovery_save_pin_button"
            ) {
                Text("Save PIN")
            }
        }
    ) {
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
}
