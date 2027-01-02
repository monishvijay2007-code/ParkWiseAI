package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel
import kotlinx.coroutines.launch

/**
 * Screen 41: Notifications — Categorized booking, permit, payment, expiry, queue & AI alerts
 * with GlidingSegmentedTabs, ElasticPullToRefresh, Swipe-to-dismiss with Undo, and Mark All Read.
 */
@Composable
fun NotificationsScreen(
    bookingViewModel: BookingViewModel,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by bookingViewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isHeaderCollapsed = rememberIsScrolled(listState)
    val categories = listOf("ALL", "BOOKING", "PERMIT", "PAYMENT", "SESSION", "QUEUE", "AI")
    var selectedCategory by remember { mutableStateOf("ALL") }
    var dismissedIds by remember { mutableStateOf(setOf<Int>()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        bookingViewModel.loadNotifications()
    }

    val filtered = remember(state.notifications, selectedCategory, dismissedIds) {
        state.notifications.filter { n ->
            n.id !in dismissedIds &&
                (selectedCategory == "ALL" || n.category.equals(selectedCategory, ignoreCase = true))
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        ElasticPullToRefresh(
            isRefreshing = state.isLoading,
            onRefresh = {
                dismissedIds = emptySet()
                bookingViewModel.loadNotifications()
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                SmartScrollingHeader(
                    title = "Notifications",
                    subtitle = "${state.notifications.count { !it.isRead && it.id !in dismissedIds }} unread updates",
                    isCollapsed = isHeaderCollapsed,
                    onBackClick = onBack,
                    trailing = {
                        if (state.notifications.any { !it.isRead }) {
                            TextButton(onClick = { bookingViewModel.markAllNotificationsRead() }) {
                                Text("Mark all read", color = colors.primaryBlue)
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                GlidingSegmentedTabs(
                    items = categories.map { cat ->
                        GlidingChipItem(cat, cat.lowercase().replaceFirstChar { it.uppercase() })
                    },
                    selectedId = selectedCategory,
                    onSelect = { selectedCategory = it.id },
                    horizontalContentPadding = ParkWiseDimens.ScreenHorizontalPadding
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                        EmptyState(
                            title = "You're All Caught Up",
                            description = "Booking updates, permit approvals, expiry reminders, and AI recommendations appear here.",
                            icon = Icons.Rounded.NotificationsNone
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 4.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, n -> n.id }) { idx, notif ->
                            StaggeredRevealItem(index = idx) {
                                SwipeActionContainer(
                                    actionLabel = "Dismiss",
                                    onDismiss = {
                                        dismissedIds = dismissedIds + notif.id
                                        if (!notif.isRead) bookingViewModel.markNotificationRead(notif.id)
                                        scope.launch {
                                            val res = snackbarHostState.showSnackbar(
                                                message = "Notification dismissed",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                dismissedIds = dismissedIds - notif.id
                                            }
                                        }
                                    }
                                ) {
                                    NotificationCard(
                                        notification = notif,
                                        onClick = {
                                            if (!notif.isRead) bookingViewModel.markNotificationRead(notif.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
