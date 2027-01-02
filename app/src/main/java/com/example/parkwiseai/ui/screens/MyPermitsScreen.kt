package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.ElasticPullToRefresh
import com.example.parkwiseai.ui.motion.GlidingChipItem
import com.example.parkwiseai.ui.motion.GlidingSegmentedTabs
import com.example.parkwiseai.ui.motion.PermitWalletSkeleton
import com.example.parkwiseai.ui.motion.SkeletonHandoff
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.PermitViewModel

/**
 * Screen 32: Digital Permit Wallet — Swipeable permit cards, Active/Pending/Expired filter tabs,
 * quick QR pass & one-tap renewal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPermitsScreen(
    permitViewModel: PermitViewModel,
    onShowQr: () -> Unit,
    onOpenDetails: () -> Unit,
    onApplyPermit: () -> Unit,
    bottomNavClearance: Dp = 120.dp
) {
    val colors = ParkWiseTheme.colors
    val state by permitViewModel.uiState.collectAsState()
    val tabs = listOf("ACTIVE", "PENDING", "EXPIRED")
    var selectedTab by rememberSaveable { mutableStateOf("ACTIVE") }

    LaunchedEffect(Unit) {
        if (state.permits.isEmpty()) {
            permitViewModel.loadPermits()
        }
    }

    val filtered = remember(state.permits, selectedTab) {
        state.permits.filter { it.status.equals(selectedTab, ignoreCase = true) }
    }

    ElasticPullToRefresh(
        isRefreshing = state.isLoading,
        onRefresh = { permitViewModel.loadPermits() },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            .padding(top = 14.dp, bottom = bottomNavClearance)
    ) {
        ParkWiseTopBar(
            title = "Permit Wallet",
            subtitle = "Contactless digital passes synced for offline gate display.",
            trailing = {
                FilledTonalIconButton(onClick = onApplyPermit) {
                    Icon(Icons.Rounded.Add, contentDescription = "Apply permit")
                }
            }
        )

        if (state.isOfflineCache) {
            Spacer(modifier = Modifier.height(10.dp))
            OfflineBanner("Showing locally cached permits — verify online when reconnected")
        }

        Spacer(modifier = Modifier.height(14.dp))

        GlidingSegmentedTabs(
            items = tabs.map { tab ->
                val count = state.permits.count { it.status.equals(tab, ignoreCase = true) }
                GlidingChipItem(
                    id = tab,
                    label = "${tab.lowercase().replaceFirstChar { it.uppercase() }} ($count)"
                )
            },
            selectedId = selectedTab,
            onSelect = { selectedTab = it.id }
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (state.error != null) {
            ErrorMessage(message = state.error!!, onRetry = { permitViewModel.loadPermits() })
            Spacer(modifier = Modifier.height(12.dp))
        }

        SkeletonHandoff(
            isLoading = state.isLoading && state.permits.isEmpty(),
            skeleton = { PermitWalletSkeleton(count = 2) }
        ) {
            if (filtered.isEmpty()) {
                EmptyState(
                    title = "No ${selectedTab.lowercase().replaceFirstChar { it.uppercase() }} Permits",
                    description = "Apply for a Visitor, Daily, or Monthly digital parking permit to get an instant signed QR pass.",
                    icon = Icons.Rounded.QrCode2,
                    actionLabel = "Apply for Permit",
                    onAction = onApplyPermit
                )
            } else {
                val pagerState = rememberPagerState(pageCount = { filtered.size })
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(end = if (filtered.size > 1) 20.dp else 0.dp),
                    pageSpacing = 12.dp
                ) { page ->
                    val permit = filtered[page]
                    DigitalPermitCard(
                        permit = permit,
                        onShowQr = {
                            permitViewModel.selectPermit(permit)
                            onShowQr()
                        },
                        onOpenDetails = {
                            permitViewModel.selectPermit(permit)
                            onOpenDetails()
                        },
                        onRenew = { permitViewModel.renewPermit(permit.id) }
                    )
                }

                if (filtered.size > 1) {
                    Spacer(modifier = Modifier.height(16.dp))
                    filtered.forEach { permit ->
                        DigitalPermitCard(
                            permit = permit,
                            onShowQr = {
                                permitViewModel.selectPermit(permit)
                                onShowQr()
                            },
                            onOpenDetails = {
                                permitViewModel.selectPermit(permit)
                                onOpenDetails()
                            },
                            onRenew = { permitViewModel.renewPermit(permit.id) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
    }
}
