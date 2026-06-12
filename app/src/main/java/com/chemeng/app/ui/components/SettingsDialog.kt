package com.chemeng.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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

@Composable
fun SettingsDialog(
    useScientificNotation: Boolean,
    decimalPlaces: Int,
    onUseScientificNotationChange: (Boolean) -> Unit,
    onDecimalPlacesChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var tempSci by remember(useScientificNotation) { mutableStateOf(useScientificNotation) }
    var tempDec by remember(decimalPlaces) { mutableStateOf(decimalPlaces.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Scientific Notation",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = tempSci,
                        onCheckedChange = { tempSci = it }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Decimal Places: ${tempDec.toInt()}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Slider(
                    value = tempDec,
                    onValueChange = { tempDec = it },
                    valueRange = 0f..6f,
                    steps = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onUseScientificNotationChange(tempSci)
                onDecimalPlacesChange(tempDec.toInt())
                onDismiss()
            }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
