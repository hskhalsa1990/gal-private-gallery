package com.gal.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.gal.util.RenamePattern

/** Asks for a rename pattern for [count] selected items and validates it as the user types. */
@Composable
fun BatchRenameDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var pattern by rememberSaveable { mutableStateOf(RenamePattern.EXAMPLE) }
    val error = RenamePattern.validate(pattern)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename $count items") },
        text = {
            Column {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    singleLine = true,
                    label = { Text("Pattern") },
                    isError = error != null,
                    supportingText = {
                        Text(error ?: "Tokens: {date} {n} {album} {name} {ext}")
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pattern) }, enabled = error == null) {
                Text("Rename")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
