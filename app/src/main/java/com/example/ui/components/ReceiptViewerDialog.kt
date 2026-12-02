package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.receipt.ReceiptPathMigrator
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface DialogReceiptState {
    data object Loading : DialogReceiptState
    data class Ready(val bitmap: Bitmap) : DialogReceiptState
    data object Missing : DialogReceiptState
}

private fun decodeDownsampledReceipt(context: Context, path: String, maxDimensionPx: Int = 1024): DialogReceiptState {
    return try {
        val file = ReceiptPathMigrator.resolveReceiptFile(context, path) ?: return DialogReceiptState.Missing
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return DialogReceiptState.Missing

        var sampleSize = 1
        while ((rawW / sampleSize) > maxDimensionPx || (rawH / sampleSize) > maxDimensionPx) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        if (bmp != null) DialogReceiptState.Ready(bmp) else DialogReceiptState.Missing
    } catch (_: Exception) {
        DialogReceiptState.Missing
    }
}

@Composable
fun ReceiptViewerDialog(
    filePath: String,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val receiptState by produceState<DialogReceiptState>(
        initialValue = DialogReceiptState.Loading,
        key1 = filePath
    ) {
        value = withContext(Dispatchers.IO) {
            decodeDownsampledReceipt(context, filePath)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = {
            Text(
                text = "Receipt Attachment",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (val state = receiptState) {
                    DialogReceiptState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, colors.outline, RoundedCornerShape(14.dp))
                                .background(colors.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Loading receipt...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary
                            )
                        }
                    }
                    is DialogReceiptState.Ready -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, colors.outline, RoundedCornerShape(14.dp))
                                .background(colors.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = state.bitmap.asImageBitmap(),
                                contentDescription = "Receipt photo",
                                modifier = Modifier.fillMaxWidth(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    DialogReceiptState.Missing -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, colors.outline, RoundedCornerShape(14.dp))
                                .background(colors.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Receipt image not found on local storage",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Close")
            }
        }
    )
}

