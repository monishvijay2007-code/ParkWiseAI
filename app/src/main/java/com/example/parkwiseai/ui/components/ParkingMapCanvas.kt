package com.example.parkwiseai.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.data.model.UserLocationState

/**
 * Legacy entry point retained solely for source compatibility; delegates directly to the
 * real MapLibre Native Android SDK + OpenFreeMap map component ([ParkWiseMapLibreView]).
 */
@Composable
fun InteractiveParkingMap(
    locations: List<ParkingLocation>,
    selectedLocation: ParkingLocation?,
    onSelectLocation: (ParkingLocation) -> Unit,
    modifier: Modifier = Modifier,
    showHeatmap: Boolean = false,
    @Suppress("UNUSED_PARAMETER") useMapLibreTiles: Boolean = true,
    @Suppress("UNUSED_PARAMETER") showRouteToSelected: Boolean = false,
    interactive: Boolean = true
) {
    ParkWiseMapLibreView(
        locations = locations,
        selectedLocation = selectedLocation,
        userLocation = UserLocationState(),
        onSelectLocation = onSelectLocation,
        showHeatmap = showHeatmap,
        interactiveGestures = interactive,
        modifier = modifier
    )
}
