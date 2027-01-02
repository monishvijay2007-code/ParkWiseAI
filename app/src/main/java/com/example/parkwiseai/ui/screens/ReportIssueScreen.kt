package com.example.parkwiseai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

/**
 * Screen 42: Report an Issue — Category selector, slot context, photo picker, ticket submission & status tracker.
 */
@Composable
fun ReportIssueScreen(
    parkingViewModel: ParkingViewModel,
    bookingViewModel: BookingViewModel,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val parkingState by parkingViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()

    val categories = listOf(
        "Parking space occupied",
        "Incorrect parking information",
        "Payment issue",
        "QR scanning issue",
        "Barrier or gate malfunction"
    )
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var slotCode by remember {
        mutableStateOf(bookingState.activeSessionBooking?.slotCode ?: parkingState.selectedSlot?.slotCode ?: "")
    }
    var description by remember { mutableStateOf("") }
    var attachedPhotoName by remember { mutableStateOf<String?>(null) }
    var showDiscardReportDialog by remember { mutableStateOf(false) }
    val navigateHome = LocalNavigateHome.current
    val hasUnsavedReport = (description.isNotBlank() || attachedPhotoName != null) && bookingState.reportTicket == null

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            attachedPhotoName = uri.lastPathSegment ?: "attached_issue_photo.jpg"
        }
    }

    val locationId = bookingState.activeSessionBooking?.locationId
        ?: parkingState.selectedLocation?.id
        ?: 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Report an Issue",
            subtitle = "Log a bay, payment, or gate issue directly with operations.",
            onBackClick = onBack,
            onHomeClick = navigateHome?.let { goHome ->
                {
                    if (hasUnsavedReport) showDiscardReportDialog = true else goHome()
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        bookingState.reportTicket?.let { ticket ->
            ParkWiseCard(elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Ticket Logged: ${ticket.ticketCode}", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                        Text("Site operations & gate officer notified.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                    StatusBadge(status = ticket.status)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        ParkWiseCard {
            Text("Issue Category", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            categories.forEach { cat ->
                val active = cat == selectedCategory
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) colors.primaryBlue.copy(alpha = 0.16f) else colors.secondaryBackground,
                    border = BorderStroke(1.dp, if (active) colors.primaryBlue else colors.border),
                    onClick = { selectedCategory = cat }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = active, onClick = { selectedCategory = cat })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(cat, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ParkWiseTextField(
                value = slotCode,
                onValueChange = { slotCode = it.uppercase() },
                label = "Bay / Slot Code (Optional)",
                placeholder = "e.g. B1-05"
            )
            Spacer(modifier = Modifier.height(12.dp))
            ParkWiseTextField(
                value = description,
                onValueChange = { description = it; bookingViewModel.clearMessages() },
                label = "Describe the Issue",
                placeholder = "Share details so gate staff can resolve this quickly...",
                singleLine = false,
                maxLines = 4
            )

            Spacer(modifier = Modifier.height(12.dp))
            SecondaryButton(
                text = if (attachedPhotoName != null) "Attached: $attachedPhotoName" else "Upload Evidence Photo",
                leadingIcon = Icons.Rounded.AddPhotoAlternate,
                onClick = { imagePicker.launch("image/*") }
            )

            if (bookingState.error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorMessage(message = bookingState.error!!)
            }

            Spacer(modifier = Modifier.height(16.dp))
            ParkWiseButton(
                text = "Submit Support Ticket",
                isLoading = bookingState.isLoading,
                useLimeAccent = true,
                leadingIcon = Icons.AutoMirrored.Rounded.Send,
                onClick = {
                    bookingViewModel.submitIssueReport(
                        locationId = locationId,
                        issueType = selectedCategory,
                        slotCode = slotCode,
                        description = description,
                        imageBase64 = attachedPhotoName
                    )
                }
            )
        }
    }

    if (showDiscardReportDialog) {
        ConfirmationDialog(
            title = "Discard Unsaved Report?",
            message = "Your issue description has not been submitted yet. Returning Home will discard this draft.",
            confirmText = "Return Home",
            dismissText = "Keep Editing",
            onConfirm = {
                showDiscardReportDialog = false
                navigateHome?.invoke()
            },
            onDismiss = { showDiscardReportDialog = false }
        )
    }
}
