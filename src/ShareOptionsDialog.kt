package com.gal.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gal.util.ExportQuality
import com.gal.util.ExportSize

/** Picks a size and quality before sharing. Quality applies to photos only. */
@Composable
fun ShareOptionsDialog(
    onDismiss: () -> Unit,
    onConfirm: (ExportSize, ExportQuality) -> Unit,
) {
    var size by remember { mutableStateOf(ExportSize.ORIGINAL) }
    var quality by remember { mutableStateOf(ExportQuality.HIGH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share") },
        text = {
            Column {
                Text("Size", style = MaterialTheme.typography.titleSmall)
                ExportSize.entries.forEach { option ->
                    OptionRow(option.label, option == size) { size = option }
                }
                Text(
                    "Quality (photos only)",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
                ExportQuality.entries.forEach { option ->
                    OptionRow(option.label, option == quality) { quality = option }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(size, quality) }) { Text("Share") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label, modifier = Modifier.padding(start = 8.dp))
    }
}
