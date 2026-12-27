package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LedgerBookEntity
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes

@Composable
fun BookSwitcherChip(
    activeBookName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Surface(
        shape = RoundedCornerShape(9999.dp),
        color = glass.chromeFill,
        border = BorderStroke(1.dp, glass.borderEdge),
        modifier = modifier
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(9999.dp))
            .clickable(onClick = onClick)
            .testTag("book_switcher_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Default.Book, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
            Text(
                text = activeBookName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                maxLines = 1
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun BookSwitcherDialog(
    books: List<LedgerBookEntity>,
    activeLedgerId: Long,
    onSelectBook: (Long) -> Unit,
    onCreateBook: (name: String, iconKey: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit,
    onManageBooks: (() -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    var newBookName by remember { mutableStateOf("") }
    var showCreateInput by remember { mutableStateOf(false) }

    val quickPresets = listOf("Personal", "Household", "Shop")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.ledger_books_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.ledger_books_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                books.forEach { book ->
                    val isSelected = book.id == activeLedgerId
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = if (isSelected) colors.primaryContainer else glass.subtleFill,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) colors.primary else glass.borderEdge
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .clickable {
                                onSelectBook(book.id)
                                onDismiss()
                            }
                            .testTag("ledger_book_item_${book.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = book.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.onPrimaryContainer else colors.ink
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (!showCreateInput) {
                    TextButton(
                        onClick = { showCreateInput = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ledger_books_add_new))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newBookName,
                            onValueChange = { newBookName = it.take(28) },
                            label = { Text(stringResource(R.string.ledger_books_name_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickPresets.forEach { preset ->
                                Surface(
                                    shape = RoundedCornerShape(9999.dp),
                                    color = glass.subtleFill,
                                    border = BorderStroke(1.dp, glass.borderEdge),
                                    modifier = Modifier
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(9999.dp))
                                        .clickable { newBookName = preset }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(preset, style = MaterialTheme.typography.labelSmall, color = colors.ink)
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (newBookName.trim().isNotEmpty()) {
                                    onCreateBook(newBookName.trim(), "wallet", "#176B4B")
                                    newBookName = ""
                                    showCreateInput = false
                                }
                            },
                            enabled = newBookName.trim().isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
        },
        dismissButton = if (onManageBooks != null) {
            {
                TextButton(
                    onClick = {
                        onDismiss()
                        onManageBooks()
                    },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("book_switcher_manage_button")
                ) {
                    Text("Manage Books")
                }
            }
        } else null,
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text(stringResource(R.string.action_done))
            }
        }
    )
}
