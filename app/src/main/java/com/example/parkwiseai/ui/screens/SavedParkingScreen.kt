package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.AnimatedParkingCard
import com.example.parkwiseai.ui.motion.SwipeActionContainer
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import kotlinx.coroutines.launch

/**
 * Screen 19: Saved Parking — Favourite parking hubs with live availability,
 * swipe-to-remove with Undo, quick booking & empty state.
 */
@Composable
fun SavedParkingScreen(
    parkingViewModel: ParkingViewModel,
    settingsViewModel: AppSettingsViewModel,
    onSelectLocation: (Int) -> Unit,
    onExploreParking: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val parkingState by parkingViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (parkingState.locations.isEmpty()) parkingViewModel.loadLocations()
    }

    val saved = remember(parkingState.locations, settingsState.savedLocationIds) {
        parkingState.locations.filter { it.id in settingsState.savedLocationIds }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.background)
                .statusBarsPadding()
                .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
        ) {
            ParkWiseTopBar(
                title = "Saved Parking",
                subtitle = "Swipe left to remove, Quick-book with live availability.",
                onBackClick = onBack
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (saved.isEmpty()) {
                EmptyState(
                    title = "No Saved Locations Yet",
                    description = "Tap the heart icon on any parking hub to keep it pinned here for one-tap booking.",
                    icon = Icons.Rounded.FavoriteBorder,
                    actionLabel = "Explore Parking Nearby",
                    onAction = onExploreParking
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(saved, key = { _, loc -> loc.id }) { idx, loc ->
                        SwipeActionContainer(
                            actionLabel = "Remove",
                            onDismiss = {
                                settingsViewModel.toggleSavedLocation(loc.id)
                                parkingViewModel.syncFavorite(loc.id, false)
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar(
                                        message = "Removed ${loc.name}",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        settingsViewModel.toggleSavedLocation(loc.id)
                                        parkingViewModel.syncFavorite(loc.id, true)
                                    }
                                }
                            }
                        ) {
                            AnimatedParkingCard(
                                location = loc,
                                index = idx,
                                isFavorite = true,
                                onToggleFavorite = {
                                    settingsViewModel.toggleSavedLocation(loc.id)
                                    parkingViewModel.syncFavorite(loc.id, false)
                                },
                                onClick = {
                                    parkingViewModel.selectLocation(loc)
                                    onSelectLocation(loc.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
