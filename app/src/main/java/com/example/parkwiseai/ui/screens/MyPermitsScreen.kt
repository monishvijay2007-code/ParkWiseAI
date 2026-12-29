package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.LightBackground
import com.example.parkwiseai.viewmodel.PermitViewModel

@Composable
fun MyPermitsScreen(
    permitViewModel: PermitViewModel,
    onShowQr: () -> Unit,
    onOpenDetails: () -> Unit,
    onApplyPermit: () -> Unit
) {
    val state by permitViewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf("ALL") }
    val tabs = listOf("ALL", "ACTIVE", "PENDING", "EXPIRED", "CANCELLED")

    LaunchedEffect(Unit) {
        permitViewModel.loadPermits()
    }

    val filtered = if (selectedTab == "ALL") state.permits else state.permits.filter {
        it.status.equals(selectedTab, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "My Permits",
            subtitle = "Digital QR passes for contactless gate entry"
        )

        if (state.isOfflineCache) {
            Spacer(modifier = Modifier.height(8.dp))
            ErrorMessage(message = "Offline mode: displaying locally cached signed permits. Sync when online.")
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryButton(text = "Apply for permit", onClick = onApplyPermit)

        Spacer(modifier = Modifier.height(14.dp))

        if (state.error != null) {
            ErrorMessage(message = state.error!!, onRetry = { permitViewModel.loadPermits() })
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (state.isLoading && state.permits.isEmpty()) {
            LoadingIndicator("Loading digital permits...")
        } else if (filtered.isEmpty()) {
            EmptyStateCard(
                title = "No permits in this category",
                description = "Apply for a single-visit, daily, or monthly digital permit.",
                actionLabel = "Apply now",
                onAction = onApplyPermit
            )
        } else {
            filtered.forEach { permit ->
                PermitCard(
                    permit = permit,
                    onShowQr = {
                        permitViewModel.selectPermit(permit)
                        onShowQr()
                    },
                    onViewDetails = {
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
