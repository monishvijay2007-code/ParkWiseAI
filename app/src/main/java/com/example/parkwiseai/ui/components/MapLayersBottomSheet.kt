package com.example.parkwiseai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.EvStationFilters
import com.example.parkwiseai.data.model.HeatmapDataMode
import com.example.parkwiseai.data.model.MapStyleOption
import com.example.parkwiseai.data.model.ParkingFilters
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

data class MapLayersConfig(
    val styleOption: MapStyleOption,
    val radiusKm: Double,
    val showParking: Boolean,
    val showEv: Boolean,
    val showFuel: Boolean,
    val showService: Boolean,
    val showHeatmap: Boolean,
    val heatmapMode: HeatmapDataMode,
    val showSavedVehicle: Boolean,
    val showSavedPlaces: Boolean,
    val showAccessibilityZoom: Boolean,
    val parkingFilters: ParkingFilters,
    val evFilters: EvStationFilters
)

/**
 * Section 11: Animated Map Layers & Filters Bottom Sheet.
 * Consolidates style previews (Dark / Light / Minimal), layer toggles with SquashToggleSwitch,
 * radius selector, demand heatmap, EV connector chips, parking availability filters, and Reset/Apply.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLayersBottomSheet(
    current: MapLayersConfig,
    onApply: (MapLayersConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(current) { mutableStateOf(current) }

    val radiusOptions = listOf(0.5 to "500m", 1.0 to "1 km", 2.0 to "2 km", 5.0 to "5 km", 10.0 to "10 km")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.border) },
        modifier = Modifier.testTag("map_layers_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Map Layers & Filters", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                    Text("Appearance, visibility, radius & quick filters", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.secondaryText)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Map Appearance Preview Cards (Dark / Light / Minimal)
            Text("Map Appearance", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MapStyleOption.selectableEntries.forEach { opt ->
                    val selected = draft.styleOption == opt
                    MapStylePreviewCard(
                        option = opt,
                        selected = selected,
                        onClick = { draft = draft.copy(styleOption = opt) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search Radius Selector
            Text("Search Radius", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(radiusOptions) { (km, label) ->
                    val active = draft.radiusKm == km
                    FilterChip(
                        selected = active,
                        onClick = { draft = draft.copy(radiusKm = km) },
                        label = { Text(label, maxLines = 1, softWrap = false, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFC1FF57),
                            selectedLabelColor = Color(0xFF0B1120)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Layer Visibility Toggles with SquashToggleSwitch
            Text("Map Layers", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))

            LayerSwitchRow("Parking Hubs", "Bookable ParkWise bays & prices", Icons.Rounded.LocalParking, Color(0xFFC1FF57), draft.showParking) {
                draft = draft.copy(showParking = it)
            }
            LayerSwitchRow("EV Charging", "OpenStreetMap charging points", Icons.Rounded.EvStation, Color(0xFFA78BFA), draft.showEv) {
                draft = draft.copy(showEv = it)
            }
            LayerSwitchRow("Fuel Stations", "Petrol, Diesel & CNG pumps", Icons.Rounded.LocalGasStation, Color(0xFFFB923C), draft.showFuel) {
                draft = draft.copy(showFuel = it)
            }
            LayerSwitchRow("Service Centres", "Car repair & maintenance shops", Icons.Rounded.Build, Color(0xFF64748B), draft.showService) {
                draft = draft.copy(showService = it)
            }
            LayerSwitchRow("Parking Demand Heatmap", "Occupancy density overlay", Icons.Rounded.Whatshot, Color(0xFFF59E0B), draft.showHeatmap) {
                draft = draft.copy(showHeatmap = it)
            }
            if (draft.showHeatmap) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeatmapDataMode.entries.forEach { mode ->
                        val active = draft.heatmapMode == mode
                        FilterChip(
                            selected = active,
                            onClick = { draft = draft.copy(heatmapMode = mode) },
                            label = { Text(mode.label, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
            LayerSwitchRow("Saved Vehicle Location", "Show parked car pin on map", Icons.Rounded.DirectionsCar, Color(0xFF3B82F6), draft.showSavedVehicle) {
                draft = draft.copy(showSavedVehicle = it)
            }
            LayerSwitchRow("Saved Places", "Highlight favourited locations", Icons.Rounded.Favorite, Color(0xFFEF4444), draft.showSavedPlaces) {
                draft = draft.copy(showSavedPlaces = it)
            }
            LayerSwitchRow("Accessibility Zoom Buttons", "Show +/- zoom controls on map", Icons.Rounded.ZoomIn, Color(0xFF94A3B8), draft.showAccessibilityZoom) {
                draft = draft.copy(showAccessibilityZoom = it)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Parking & EV Connector Filters
            Text("Quick Filters", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = draft.parkingFilters.availableOnly,
                        onClick = { draft = draft.copy(parkingFilters = draft.parkingFilters.copy(availableOnly = !draft.parkingFilters.availableOnly)) },
                        label = { Text("Open Now / Available", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = draft.parkingFilters.coveredOnly,
                        onClick = { draft = draft.copy(parkingFilters = draft.parkingFilters.copy(coveredOnly = !draft.parkingFilters.coveredOnly)) },
                        label = { Text("Covered", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = draft.parkingFilters.evChargingOnly,
                        onClick = { draft = draft.copy(parkingFilters = draft.parkingFilters.copy(evChargingOnly = !draft.parkingFilters.evChargingOnly)) },
                        label = { Text("EV Ready", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = draft.parkingFilters.open24HoursOnly,
                        onClick = { draft = draft.copy(parkingFilters = draft.parkingFilters.copy(open24HoursOnly = !draft.parkingFilters.open24HoursOnly)) },
                        label = { Text("24 Hours", maxLines = 1, softWrap = false) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = draft.evFilters.type2Only,
                        onClick = { draft = draft.copy(evFilters = draft.evFilters.copy(type2Only = !draft.evFilters.type2Only)) },
                        label = { Text("Type 2", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = draft.evFilters.ccs2Only,
                        onClick = { draft = draft.copy(evFilters = draft.evFilters.copy(ccs2Only = !draft.evFilters.ccs2Only)) },
                        label = { Text("CCS2", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = draft.evFilters.chademoOnly,
                        onClick = { draft = draft.copy(evFilters = draft.evFilters.copy(chademoOnly = !draft.evFilters.chademoOnly)) },
                        label = { Text("CHAdeMO", maxLines = 1, softWrap = false) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            } // end scrollable content

            HorizontalDivider(color = colors.border, modifier = Modifier.padding(top = 8.dp))

            // Pinned Reset & Apply action bar (always visible without scrolling)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = ParkWiseDimens.ButtonShape,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text("Reset", color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        onApply(draft)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp),
                    shape = ParkWiseDimens.ButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC1FF57),
                        contentColor = Color(0xFF0B1120)
                    )
                ) {
                    Text("Apply Layers", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MapStylePreviewCard(
    option: MapStyleOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val (land, water, road, highway) = when (option) {
        MapStyleOption.DARK -> listOf(Color(0xFF0D1522), Color(0xFF102D49), Color(0xFF29384D), Color(0xFF536983))
        MapStyleOption.LIGHT -> listOf(Color(0xFFF4F6FA), Color(0xFFB8D8F8), Color(0xFFFFFFFF), Color(0xFFE9D8A6))
        else -> listOf(Color(0xFF0E1624), Color(0xFF11283F), Color(0xFF1C293B), Color(0xFF465B75))
    }

    Surface(
        modifier = modifier
            .height(82.dp)
            .testTag("map_style_option_${option.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color(0xFFC1FF57) else colors.border),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(land)
            ) {
                // Miniature water patch
                drawCircle(color = water, radius = size.minDimension * 0.55f, center = Offset(size.width * 0.85f, size.height * 0.85f))
                // Miniature roads
                drawLine(color = road, start = Offset(0f, size.height * 0.35f), end = Offset(size.width, size.height * 0.65f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(color = highway, start = Offset(size.width * 0.25f, 0f), end = Offset(size.width * 0.6f, size.height), strokeWidth = 5f, cap = StrokeCap.Round)
                if (option != MapStyleOption.MINIMAL) {
                    drawLine(color = road, start = Offset(size.width * 0.1f, size.height * 0.78f), end = Offset(size.width * 0.7f, size.height * 0.18f), strokeWidth = 2.5f)
                }
                // Tiny park dot
                drawCircle(color = if (option == MapStyleOption.LIGHT) Color(0xFFD6EAD9) else Color(0xFF163B32), radius = 8f, center = Offset(size.width * 0.18f, size.height * 0.22f))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = option.label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFFC1FF57) else colors.primaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LayerSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
        }
        Spacer(modifier = Modifier.width(8.dp))
        SquashToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
