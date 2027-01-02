package com.example.parkwiseai.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.utils.Constants

@Composable
fun ServerConfigDialog(
    currentUrl: String,
    isTesting: Boolean,
    testMessage: String?,
    testSuccess: Boolean?,
    onSaveAndTest: (String) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = ParkWiseDimens.CardShape,
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = "ParkWise Server URL",
                fontWeight = FontWeight.Bold,
                color = colors.primaryText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Physical USB devices use 127.0.0.1:5000 (with adb reverse tcp:5000 tcp:5000). Emulators use 10.0.2.2:5000. On Wi-Fi, enter your PC's local IP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("API Base URL") },
                    placeholder = { Text("http://127.0.0.1:5000/") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = urlInput.trim().startsWith(Constants.LOCAL_USB_BASE_URL.removeSuffix("/")),
                        onClick = { urlInput = Constants.LOCAL_USB_BASE_URL },
                        label = { Text("USB (127.0.0.1)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = urlInput.trim().startsWith(Constants.EMULATOR_BASE_URL.removeSuffix("/")),
                        onClick = { urlInput = Constants.EMULATOR_BASE_URL },
                        label = { Text("Emulator (10.0.2.2)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isTesting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primaryBlue
                        )
                        Text(
                            text = "Checking /api/health...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primaryBlue
                        )
                    }
                } else if (testMessage != null) {
                    Text(
                        text = testMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (testSuccess == true) colors.success else colors.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSaveAndTest(urlInput) },
                enabled = !isTesting
            ) {
                Text("Test & Save", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onResetDefault()
                        urlInput = Constants.defaultBaseUrl()
                    },
                    enabled = !isTesting
                ) {
                    Text("Reset", color = colors.secondaryText)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = colors.primaryText)
                }
            }
        }
    )
}
