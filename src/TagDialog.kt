package com.gal.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Adds comma-separated tags to [count] items. A note can be set only when exactly one item is selected. */
@Composable
fun TagDialog(
    count: Int,
    initialNote: String,
    onDismiss: () -> Unit,
    onConfirm: (tags: String, note: String?) -> Unit,
) {
    var tags by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf(initialNote) }
    val single = count == 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (single) "Tags & note" else "Add tags to $count items") },
        text = {
            Column {
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    singleLine = true,
                    label = { Text("Tags, comma-separated") },
                    supportingText = { Text("For example: receipts, mum") },
                )
                if (single) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        maxLines = 3,
                        label = { Text("Note") },
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(tags, if (single) note else null) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
