package com.example.parkwiseai.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.data.model.Booking
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel

/**
 * Screen 35: My Bookings — Upcoming/Active/Completed/Cancelled tabs with liquid gliding indicator,
 * search, rebook, receipt, and spring-animated Cancellation Bottom Sheet with Hold-to-Cancel.
 */
@Composable
fun MyBookingsScreen(
    bookingViewModel: BookingViewModel,
    onViewSession: () -> Unit,
    onFindParking: () -> Unit,
    onReturnHome: () -> Unit = {},
    onBookingCancelled: () -> Unit = {},
    onWriteReview: (Booking) -> Unit = {},
    bottomNavClearance: Dp = 120.dp
) {
    val colors = ParkWiseTheme.colors
    val reducedMotion = rememberReducedMotion()
    val state by bookingViewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isHeaderCollapsed = rememberIsScrolled(listState)
    val tabs = listOf("ACTIVE", "UPCOMING", "COMPLETED", "CANCELLED")
    var selectedTab by rememberSaveable { mutableStateOf("ACTIVE") }
    var search by rememberSaveable { mutableStateOf("") }
    var receiptBooking by remember { mutableStateOf<Booking?>(null) }
    var cancelSheetBooking by remember { mutableStateOf<Booking?>(null) }

    LaunchedEffect(Unit) {
        if (state.bookings.isEmpty()) {
            bookingViewModel.loadBookings()
        }
    }

    val filtered = remember(state.bookings, selectedTab, search) {
        state.bookings.filter { b ->
            val tabMatch = b.status.equals(selectedTab, ignoreCase = true)
            val q = search.trim().lowercase()
            val queryMatch = q.isBlank() ||
                b.locationName.lowercase().contains(q) ||
                b.bookingReference.lowercase().contains(q) ||
                b.slotCode.lowercase().contains(q) ||
                b.vehicleRegistration.lowercase().contains(q)
            tabMatch && queryMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        val navigateHome = LocalNavigateHome.current
        SmartScrollingHeader(
            title = "My Bookings",
            isCollapsed = isHeaderCollapsed,
            showHomeShortcut = navigateHome != null,
            onHomeClick = navigateHome?.let {
                {
                    cancelSheetBooking = null
                    receiptBooking = null
                    it()
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
        ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Principle 2 (Title & Preview): compact live/upcoming booking preview strip
        val heroBooking = remember(state.bookings) {
            state.bookings.firstOrNull { it.status.equals("ACTIVE", true) }
                ?: state.bookings.firstOrNull { it.status.equals("UPCOMING", true) }
        }
        if (heroBooking != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(ParkWiseMotion.cardSelectTween(reducedMotion)),
                shape = com.example.parkwiseai.ui.theme.ParkWiseShapes.Button,
                color = colors.secondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                onClick = {
                    bookingViewModel.setActiveSessionBooking(heroBooking)
                    onViewSession()
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (heroBooking.status.equals("ACTIVE", true)) "Active session" else "Next upcoming booking",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentLimeOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${heroBooking.locationName}, Bay ${heroBooking.slotCode}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = heroBooking.startTime,
                        style = com.example.parkwiseai.ui.theme.ParkWiseTypography.technicalCode,
                        color = colors.primaryText
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        ParkWiseSearchBar(
            query = search,
            onQueryChange = { search = it },
            placeholder = "Search by hub, plate or reference..."
        )

        Spacer(modifier = Modifier.height(10.dp))

        GlidingSegmentedTabs(
            items = tabs.map { tab ->
                val count = state.bookings.count { it.status.equals(tab, ignoreCase = true) }
                GlidingChipItem(
                    id = tab,
                    label = "${tab.lowercase().replaceFirstChar { it.uppercase() }} ($count)"
                )
            },
            selectedId = selectedTab,
            onSelect = { selectedTab = it.id }
        )

        Spacer(modifier = Modifier.height(12.dp))

        ElasticPullToRefresh(
            isRefreshing = state.isLoading && state.cancellingBookingId == null,
            onRefresh = { bookingViewModel.loadBookings() },
            modifier = Modifier.weight(1f)
        ) {
            SkeletonHandoff(
                isLoading = state.isLoading && state.bookings.isEmpty(),
                skeleton = { BookingHistorySkeleton(count = 3) },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = bottomNavClearance)
                ) {
                    if (state.error != null && cancelSheetBooking == null) {
                        item { ErrorMessage(message = state.error!!, onRetry = { bookingViewModel.loadBookings() }) }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No ${selectedTab.lowercase().replaceFirstChar { it.uppercase() }} Bookings",
                                description = "Reserve a parking bay from Explore to see your live passes and receipts here.",
                                icon = Icons.Rounded.CalendarMonth,
                                actionLabel = "Find Parking",
                                onAction = onFindParking
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { booking ->
                            val canCancel = booking.isCancellable
                            val openCancelSheet = {
                                bookingViewModel.selectBookingForCancel(booking)
                                cancelSheetBooking = booking
                            }
                            val cardContent: @Composable () -> Unit = {
                                BookingCard(
                                    booking = booking,
                                    onOpenSession = {
                                        bookingViewModel.setActiveSessionBooking(booking)
                                        onViewSession()
                                    },
                                    onCancel = if (canCancel) openCancelSheet else null,
                                    onRebook = { onFindParking() },
                                    onViewReceipt = { receiptBooking = booking }
                                )
                            }
                            Box(modifier = Modifier.animateItem()) {
                                if (canCancel) {
                                    SwipeActionContainer(
                                        actionLabel = "Cancel",
                                        onDismiss = openCancelSheet,
                                        content = cardContent
                                    )
                                } else {
                                    cardContent()
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Feature 10 & 12: Spring-animated Cancellation Bottom Sheet with Hold-to-Cancel
    cancelSheetBooking?.let { booking ->
        val isCancellingThis = state.cancellingBookingId == booking.id
        val cancelledResult = state.lastCancelledBooking?.takeIf { it.id == booking.id }
        CancellationBottomSheet(
            booking = booking,
            isCancelling = isCancellingThis,
            cancelledBooking = cancelledResult,
            errorMessage = state.cancelError,
            onClearError = { bookingViewModel.clearMessages() },
            onDismiss = {
                val wasCancelled = cancelledResult != null
                cancelSheetBooking = null
                bookingViewModel.clearCancellationState()
                if (wasCancelled) {
                    selectedTab = "CANCELLED"
                }
            },
            onConfirmCancel = { reason ->
                bookingViewModel.cancelBooking(booking.id, reason) {
                    selectedTab = "CANCELLED"
                    onBookingCancelled()
                }
            },
            onFindAnotherParking = {
                cancelSheetBooking = null
                bookingViewModel.clearCancellationState()
                onFindParking()
            },
            onViewBookingHistory = {
                cancelSheetBooking = null
                bookingViewModel.clearCancellationState()
                selectedTab = "CANCELLED"
            },
            onReturnHome = {
                cancelSheetBooking = null
                bookingViewModel.clearCancellationState()
                onReturnHome()
            }
        )
    }

    receiptBooking?.let { b ->
        AlertDialog(
            onDismissRequest = { receiptBooking = null },
            containerColor = colors.cardBackground,
            shape = ParkWiseDimens.CardShape,
            title = { Text("Booking Receipt", color = colors.primaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Reference: ${b.bookingReference}", color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                    Text("Location: ${b.locationName}", color = colors.secondaryText)
                    Text("Bay: ${b.slotCode} (${b.floorName})", color = colors.secondaryText)
                    Text("Vehicle: ${b.vehicleRegistration}", color = colors.secondaryText)
                    Text("Window: ${b.bookingDate}, ${b.startTime}–${b.endTime}", color = colors.secondaryText)
                    Text("Paid: ₹${b.totalAmount.toInt()} via ${b.paymentMethod}", color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
                    if (b.status.equals("CANCELLED", ignoreCase = true)) {
                        Text(
                            text = "Cancelled, Refund: ₹${b.refundAmount.toInt()} (Fee ₹${b.policyCancellationFee().toInt()})",
                            color = colors.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Row {
                    if (b.status == "COMPLETED") {
                        TextButton(onClick = {
                            receiptBooking = null
                            onWriteReview(b)
                        }) {
                            Text("Rate Hub", color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = { receiptBooking = null }) {
                        Text("Close", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }
}
