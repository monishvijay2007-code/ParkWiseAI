package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.Constants
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportIssueScreen(
    parkingViewModel: ParkingViewModel,
    bookingViewModel: BookingViewModel,
    onBack: () -> Unit
) {
    val parkingState by parkingViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()

    var selectedLocationId by remember {
        mutableIntStateOf(parkingState.selectedLocation?.id ?: parkingState.locations.firstOrNull()?.id ?: 1)
    }
    var issueType by remember { mutableStateOf(Constants.ISSUE_TYPES.first()) }
    var expanded by remember { mutableStateOf(false) }
    var slotCode by remember { mutableStateOf(parkingState.selectedSlot?.slotCode ?: "A01") }
    var description by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Report an Issue",
            subtitle = "Notify site operations or gate security",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Issue Type", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                Spacer(modifier = Modifier.height(6.dp))
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = issueType,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        Constants.ISSUE_TYPES.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    issueType = item
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                CustomTextField(
                    value = slotCode,
                    onValueChange = { slotCode = it.uppercase() },
                    label = "Parking Slot Number",
                    placeholder = "e.g. A04"
                )

                Spacer(modifier = Modifier.height(12.dp))

                CustomTextField(
                    value = description,
                    onValueChange = { description = it; bookingViewModel.clearMessages() },
                    label = "Description",
                    placeholder = "Describe the parking or gate issue clearly...",
                    singleLine = false,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (bookingState.error != null) {
                    ErrorMessage(message = bookingState.error!!)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                bookingState.reportTicket?.let { ticket ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = LightPurple),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Report Submitted • Ticket ${ticket.ticketCode}",
                                fontWeight = FontWeight.Bold,
                                color = PrimaryNavy
                            )
                            Text(
                                text = "Status: ${ticket.status}. Operations has been notified.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    text = "Submit report",
                    isLoading = bookingState.isLoading,
                    onClick = {
                        bookingViewModel.submitIssueReport(
                            locationId = selectedLocationId,
                            issueType = issueType,
                            slotCode = slotCode,
                            description = description
                        )
                    }
                )
            }
        }
    }
}
