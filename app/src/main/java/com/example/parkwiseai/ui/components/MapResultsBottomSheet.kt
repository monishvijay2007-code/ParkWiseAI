package com.example.parkwiseai.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.model.MapPlaceCategory
import com.example.parkwiseai.data.model.MapSortOption
import com.example.parkwiseai.data.model.MapStation
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.ui.theme.ParkWiseTheme

enum class ResultsPanelDetent {
    COLLAPSED,
    HALF,
    EXPANDED
}

/**
 * Section 13: Premium 3-detent Bottom Results Panel for the Explore Map.
 * - COLLAPSED: drag handle, category title, user-friendly result count, subtle DEMO badge if simulated, Map/List toggle.
 * - HALF: horizontally scrollable compact location cards synced with map markers.
 * - EXPANDED: full searchable & sortable vertical results list (Nearest, Lowest price, Best availability, AI Pick).
 */
@Composable
fun MapResultsBottomSheet(
    detent: ResultsPanelDetent,
    onDetentChange: (ResultsPanelDetent) -> Unit,
    activeCategory: MapPlaceCategory,
    fuelSubLabel: String?,
    parkingLocations: List<ParkingLocation>,
    stations: List<MapStation>,
    selectedParkingId: Int?,
    selectedStationId: String?,
    savedLocationIds: Set<Int>,
    savedStationIds: Set<String>,
    sortOption: MapSortOption,
    isLoading: Boolean,
    onSortChange: (MapSortOption) -> Unit,
    onSelectParking: (ParkingLocation) -> Unit,
    onToggleSaveParking: (ParkingLocation) -> Unit,
    onNavigateParking: (ParkingLocation) -> Unit,
    onSelectStation: (MapStation) -> Unit,
    onToggleSaveStation: (MapStation) -> Unit,
    onNavigateStation: (MapStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    var panelQuery by remember { mutableStateOf("") }

    val totalCount = parkingLocations.size + stations.size
    val headingTitle = when (activeCategory) {
        MapPlaceCategory.PARKING -> "Parking nearby"
        MapPlaceCategory.EV_CHARGING -> "EV charging nearby"
        MapPlaceCategory.PETROL, MapPlaceCategory.DIESEL, MapPlaceCategory.CNG ->
            if (!fuelSubLabel.isNullOrBlank()) "$fuelSubLabel nearby" else "Fuel stations nearby"
        MapPlaceCategory.SERVICE -> "Service centres nearby"
        MapPlaceCategory.SAVED -> "Saved places"
        MapPlaceCategory.ALL -> "Nearby mobility"
    }
    val countSubtitle = when {
        isLoading && totalCount == 0 -> "Searching nearby…"
        activeCategory == MapPlaceCategory.PARKING -> "$totalCount parking location${if (totalCount == 1) "" else "s"} found"
        activeCategory == MapPlaceCategory.EV_CHARGING -> "$totalCount charging station${if (totalCount == 1) "" else "s"} found"
        activeCategory.isFuelGroup -> "$totalCount fuel station${if (totalCount == 1) "" else "s"} found"
        activeCategory == MapPlaceCategory.SERVICE -> "$totalCount service centre${if (totalCount == 1) "" else "s"} found"
        else -> "$totalCount location${if (totalCount == 1) "" else "s"} found"
    }

    val filteredParking = remember(parkingLocations, panelQuery) {
        val q = panelQuery.trim().lowercase()
        if (q.isEmpty()) parkingLocations
        else parkingLocations.filter { it.name.lowercase().contains(q) || it.address.lowercase().contains(q) }
    }
    val filteredStations = remember(stations, panelQuery) {
        val q = panelQuery.trim().lowercase()
        if (q.isEmpty()) stations
        else stations.filter {
            it.displayTitle.lowercase().contains(q) || (it.address?.lowercase()?.contains(q) == true)
        }
    }

    val panelHeightModifier = when (detent) {
        ResultsPanelDetent.COLLAPSED -> Modifier.wrapContentHeight()
        ResultsPanelDetent.HALF -> Modifier.heightIn(max = 264.dp)
        ResultsPanelDetent.EXPANDED -> Modifier.fillMaxHeight(0.76f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(panelHeightModifier)
            .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 420f))
            .testTag("map_results_bottom_sheet"),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = colors.cardBackground.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Draggable Handle & Header Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(detent) {
                        var accumulated = 0f
                        detectVerticalDragGestures(
                            onDragStart = { accumulated = 0f },
                            onVerticalDrag = { _, dragAmount -> accumulated += dragAmount },
                            onDragEnd = {
                                when {
                                    accumulated < -60f -> onDetentChange(
                                        when (detent) {
                                            ResultsPanelDetent.COLLAPSED -> ResultsPanelDetent.HALF
                                            ResultsPanelDetent.HALF -> ResultsPanelDetent.EXPANDED
                                            ResultsPanelDetent.EXPANDED -> ResultsPanelDetent.EXPANDED
                                        }
                                    )
                                    accumulated > 60f -> onDetentChange(
                                        when (detent) {
                                            ResultsPanelDetent.EXPANDED -> ResultsPanelDetent.HALF
                                            ResultsPanelDetent.HALF -> ResultsPanelDetent.COLLAPSED
                                            ResultsPanelDetent.COLLAPSED -> ResultsPanelDetent.COLLAPSED
                                        }
                                    )
                                }
                            }
                        )
                    }
                    .clickable {
                        onDetentChange(
                            if (detent == ResultsPanelDetent.COLLAPSED) ResultsPanelDetent.HALF
                            else ResultsPanelDetent.COLLAPSED
                        )
                    }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.border)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = headingTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (DemoParkingDataSource.isEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFC1FF57).copy(alpha = 0.16f),
                                    border = BorderStroke(0.8.dp, Color(0xFFC1FF57).copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "DEMO",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFC1FF57),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(11.dp), strokeWidth = 1.6.dp, color = Color(0xFFC1FF57))
                            }
                            Text(
                                text = countSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                                maxLines = 1
                            )
                        }
                    }

                    // Unified Map / List Toggle Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.secondaryBackground,
                        border = BorderStroke(1.dp, colors.border),
                        onClick = {
                            onDetentChange(
                                if (detent == ResultsPanelDetent.EXPANDED) ResultsPanelDetent.COLLAPSED
                                else ResultsPanelDetent.EXPANDED
                            )
                        },
                        modifier = Modifier.heightIn(min = 38.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (detent == ResultsPanelDetent.EXPANDED) Icons.Rounded.Map else Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = null,
                                tint = Color(0xFFC1FF57),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (detent == ResultsPanelDetent.EXPANDED) "Map" else "List",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primaryText
                            )
                        }
                    }
                }
            }

            // HALF EXPANDED: Horizontally scrollable compact location cards
            if (detent == ResultsPanelDetent.HALF) {
                if (parkingLocations.isEmpty() && stations.isEmpty()) {
                    Text(
                        text = "No results in this radius. Try expanding the radius in Layers or moving the map.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(parkingLocations, key = { "hp_${it.id}" }) { loc ->
                            CompactParkingResultCard(
                                loc = loc,
                                isSelected = loc.id == selectedParkingId,
                                isSaved = loc.id in savedLocationIds,
                                onClick = { onSelectParking(loc) },
                                onDirections = { onNavigateParking(loc) },
                                onToggleSave = { onToggleSaveParking(loc) }
                            )
                        }
                        items(stations, key = { "hs_${it.id}" }) { st ->
                            CompactStationResultCard(
                                station = st,
                                isSelected = st.id == selectedStationId,
                                isSaved = st.id in savedStationIds,
                                onClick = { onSelectStation(st) },
                                onDirections = { onNavigateStation(st) },
                                onToggleSave = { onToggleSaveStation(st) }
                            )
                        }
                    }
                }
            }

            // EXPANDED: Searchable & Sortable Full Vertical List
            if (detent == ResultsPanelDetent.EXPANDED) {
                OutlinedTextField(
                    value = panelQuery,
                    onValueChange = { panelQuery = it },
                    placeholder = { Text("Filter results…", fontSize = 13.sp, color = colors.secondaryText) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.secondaryBackground,
                        unfocusedContainerColor = colors.secondaryBackground,
                        focusedBorderColor = Color(0xFFC1FF57),
                        unfocusedBorderColor = colors.border
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Sort options: Nearest, Lowest price, Best availability, AI recommended
                val sortChips = listOf(
                    MapSortOption.NEAREST to "Nearest",
                    MapSortOption.LOWEST_PRICE to "Lowest Price",
                    MapSortOption.HIGHEST_AVAILABILITY to "Best Availability",
                    MapSortOption.AI_RECOMMENDED to "AI Pick"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortChips) { (opt, label) ->
                        val active = sortOption == opt
                        FilterChip(
                            selected = active,
                            onClick = { onSortChange(opt) },
                            label = { Text(label, fontSize = 12.sp, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFC1FF57),
                                selectedLabelColor = Color(0xFF0B1120)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredParking, key = { "ep_${it.id}" }) { loc ->
                        CompactParkingResultCard(
                            loc = loc,
                            isSelected = loc.id == selectedParkingId,
                            isSaved = loc.id in savedLocationIds,
                            onClick = { onSelectParking(loc) },
                            onDirections = { onNavigateParking(loc) },
                            onToggleSave = { onToggleSaveParking(loc) },
                            fullWidth = true
                        )
                    }
                    items(filteredStations, key = { "es_${it.id}" }) { st ->
                        CompactStationResultCard(
                            station = st,
                            isSelected = st.id == selectedStationId,
                            isSaved = st.id in savedStationIds,
                            onClick = { onSelectStation(st) },
                            onDirections = { onNavigateStation(st) },
                            onToggleSave = { onToggleSaveStation(st) },
                            fullWidth = true
                        )
                    }
                    if (filteredParking.isEmpty() && filteredStations.isEmpty()) {
                        item {
                            Text(
                                text = "No matching locations found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactParkingResultCard(
    loc: ParkingLocation,
    isSelected: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onDirections: () -> Unit,
    onToggleSave: () -> Unit,
    fullWidth: Boolean = false
) {
    val colors = ParkWiseTheme.colors
    val isFull = loc.totalCapacity > 0 && loc.availableSpaces <= 0

    Surface(
        modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(268.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, if (isSelected) Color(0xFFC1FF57) else colors.border),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isFull) Color(0xFFEF4444) else Color(0xFFC1FF57)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalParking,
                        contentDescription = null,
                        tint = if (isFull) Color.White else Color(0xFF0B1120),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loc.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${loc.effectiveStraightLineKm} km, ${if (isFull) "FULL" else "${loc.availableSpaces} open"}, ₹${loc.hourlyRate.toInt()}/hr",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFull) colors.error else Color(0xFFC1FF57),
                        maxLines = 1
                    )
                }
                IconButton(onClick = onToggleSave, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Save parking",
                        tint = if (isSaved) colors.error else colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onDirections,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Directions", fontSize = 11.sp, color = colors.primaryText, maxLines = 1)
                }
                if (loc.isAiRecommended) {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFC1FF57).copy(alpha = 0.16f)) {
                        Text("Recommended", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFC1FF57), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStationResultCard(
    station: MapStation,
    isSelected: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onDirections: () -> Unit,
    onToggleSave: () -> Unit,
    fullWidth: Boolean = false
) {
    val colors = ParkWiseTheme.colors
    val (accent, icon, catTag) = when {
        station.category == "ev_charging" -> Triple(Color(0xFFA78BFA), Icons.Rounded.EvStation, station.powerKw ?: "EV")
        station.category == "service" -> Triple(Color(0xFF64748B), Icons.Rounded.Build, "Service")
        station.isCngOnlyOrPrimary -> Triple(Color(0xFF22D3EE), Icons.Rounded.PropaneTank, "CNG")
        else -> Triple(Color(0xFFFB923C), Icons.Rounded.LocalGasStation, "Fuel")
    }

    Surface(
        modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(268.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, if (isSelected) accent else colors.border),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = if (station.isCngOnlyOrPrimary) Color(0xFF0B1120) else Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = station.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${station.distanceKm} km, $catTag",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1
                    )
                }
                IconButton(onClick = onToggleSave, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Save station",
                        tint = if (isSaved) colors.error else colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onDirections,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Icon(Icons.Rounded.Directions, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Directions", fontSize = 11.sp, color = colors.primaryText, maxLines = 1)
            }
        }
    }
}
