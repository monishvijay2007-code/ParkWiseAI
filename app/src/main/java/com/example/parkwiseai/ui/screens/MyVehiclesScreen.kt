package com.example.parkwiseai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.data.model.Booking
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.SmartScrollingHeader
import com.example.parkwiseai.ui.motion.SwipeActionContainer
import com.example.parkwiseai.ui.motion.rememberIsScrolled
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.vehicle.*
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/**
 * Screen 13: My Garage — Photorealistic Digital Vehicle Garage.
 *
 * Improvements:
 * - High-resolution transparent photorealistic studio renders filling ~80–85% of the featured card.
 * - Spring-snapping HorizontalPager carousel (1.0f selected / 0.94f adjacent) with haptic ticks.
 * - Swiping previews only — Default vehicle changes only via explicit user action.
 * - Responsive 2-column × 2-row Quick Actions grid (zero horizontal overflow or clipped labels).
 * - Multi-line active parking status (`maxLines = 2`) so location names are never truncated.
 * - Clean single-outline cards, unobstructed list thumbnails, and proper bottom navigation padding.
 */
@Composable
fun MyVehiclesScreen(
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel? = null,
    showOnboardingContinue: Boolean = false,
    onAddVehicle: () -> Unit,
    onContinueToHome: () -> Unit,
    onFindParking: () -> Unit = onContinueToHome,
    onFindEvCharging: () -> Unit = onFindParking,
    onFindFuelStations: () -> Unit = onFindParking,
    onOpenQrPermit: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenActiveSession: () -> Unit = {},
    onFindMyVehicle: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()

    val state by vehicleViewModel.uiState.collectAsStateWithLifecycle()
    val bookingState = bookingViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    var vehiclePendingDelete by remember { mutableStateOf<Vehicle?>(null) }
    var previewVehicle by remember { mutableStateOf<Vehicle?>(null) }
    val scrollState = rememberScrollState()
    val isHeaderCollapsed = rememberIsScrolled(scrollState)

    LaunchedEffect(Unit) {
        vehicleViewModel.loadVehicles()
        bookingViewModel?.loadBookings()
    }

    val activeBookingsByPlate = remember(bookingState?.bookings) {
        bookingState?.bookings
            ?.filter { it.status.equals("ACTIVE", true) || it.status.equals("UPCOMING", true) }
            ?.associateBy { it.vehicleRegistration.uppercase().trim() }
            .orEmpty()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SmartScrollingHeader(
                title = "My Garage",
                subtitle = if (state.vehicles.isEmpty()) {
                    "Add your vehicles for gate entry and EV matching"
                } else {
                    "${state.vehicles.size} registered vehicle${if (state.vehicles.size == 1) "" else "s"}"
                },
                isCollapsed = isHeaderCollapsed,
                onBackClick = onBack,
                trailing = {
                    FilledTonalButton(
                        onClick = {
                            vehicleViewModel.startEditing(null)
                            onAddVehicle()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.accentLime,
                            contentColor = Color(0xFF0B1120)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 10.dp)
                .padding(bottom = 24.dp)
        ) {

            if (state.error != null) {
                ErrorMessage(message = state.error!!, onRetry = { vehicleViewModel.loadVehicles() })
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Undo Removal Banner
            state.lastDeletedVehicle?.let { removed ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.elevatedCard,
                    border = BorderStroke(1.dp, colors.accentLime.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Removed ${removed.vehicleName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primaryText,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row {
                            TextButton(onClick = { vehicleViewModel.restoreDeletedVehicle() }) {
                                Text("UNDO", color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { vehicleViewModel.dismissUndoDelete() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = colors.secondaryText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            when {
                state.isLoading && state.vehicles.isEmpty() -> LoadingSkeleton(height = 240.dp, count = 2)

                state.vehicles.isEmpty() -> {
                    EmptyState(
                        title = "Your Digital Garage is Empty",
                        description = "Add your car, SUV, EV, motorcycle, or scooter for gate entry, digital permits, and nearby parking or charging options.",
                        icon = Icons.Rounded.DirectionsCar,
                        actionLabel = "Add Your First Vehicle",
                        onAction = {
                            vehicleViewModel.startEditing(null)
                            onAddVehicle()
                        }
                    )
                }

                else -> {
                    val defaultIndex = remember(state.vehicles) {
                        state.vehicles.indexOfFirst { it.isDefault }.coerceAtLeast(0)
                    }
                    val pagerState = rememberPagerState(
                        initialPage = defaultIndex.coerceIn(0, (state.vehicles.size - 1).coerceAtLeast(0)),
                        pageCount = { state.vehicles.size }
                    )

                    var lastSettledPage by remember { mutableIntStateOf(pagerState.currentPage) }
                    LaunchedEffect(pagerState.settledPage) {
                        if (pagerState.settledPage != lastSettledPage) {
                            lastSettledPage = pagerState.settledPage
                            MicroHaptics.slotSelect(haptic)
                        }
                    }

                    val focusedVehicle by remember(state.vehicles, pagerState) {
                        derivedStateOf {
                            state.vehicles.getOrElse(pagerState.currentPage) { state.vehicles.first() }
                        }
                    }
                    val focusedResolved = remember(focusedVehicle, context) {
                        VehicleAssetResolver.resolve(focusedVehicle, context)
                    }
                    val focusedBooking = activeBookingsByPlate[focusedVehicle.registrationNumber.uppercase().trim()]

                    // Interactive Vehicle Carousel (1.0f selected / 0.94f adjacent, spring snapping)
                    HorizontalPager(
                        state = pagerState,
                        key = { state.vehicles[it].id },
                        contentPadding = PaddingValues(horizontal = if (state.vehicles.size > 1) 10.dp else 0.dp),
                        pageSpacing = 12.dp,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapAnimationSpec = ParkWiseMotion.vehicleSnapSpring(reducedMotion)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val veh = state.vehicles[page]
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                        val cardScale = lerp(0.94f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                        val cardAlpha = lerp(0.78f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                        val parallaxShift = if (reducedMotion) 0f else ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction) * 20f
                        val activeBooking = activeBookingsByPlate[veh.registrationNumber.uppercase().trim()]

                        FeaturedStudioVehicleCard(
                            vehicle = veh,
                            activeBooking = activeBooking,
                            parallaxPx = parallaxShift,
                            modifier = Modifier.graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            },
                            onInspect = { previewVehicle = veh },
                            onEdit = {
                                vehicleViewModel.startEditing(veh)
                                onAddVehicle()
                            },
                            onSetDefault = {
                                MicroHaptics.confirm(haptic)
                                vehicleViewModel.setDefaultVehicle(veh)
                            },
                            onParkingHistory = onOpenHistory,
                            onRemove = { vehiclePendingDelete = veh }
                        )
                    }

                    // Gliding Pill Page Indicators
                    if (state.vehicles.size > 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(state.vehicles.size) { idx ->
                                val isCurrent = pagerState.currentPage == idx
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isCurrent) 24.dp else 7.dp,
                                    animationSpec = ParkWiseMotion.cardSelectTween(reducedMotion),
                                    label = "garage_dot_w"
                                )
                                val dotColor by animateColorAsState(
                                    targetValue = if (isCurrent) colors.accentLime else colors.border,
                                    animationSpec = ParkWiseMotion.cardSelectTween(reducedMotion),
                                    label = "garage_dot_c"
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(7.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Phase 6: Responsive 2-Column × 2-Row Quick Actions Grid (ZERO horizontal overflow!)
                    AnimatedContent(
                        targetState = focusedVehicle.id to (focusedBooking != null),
                        transitionSpec = {
                            fadeIn(ParkWiseMotion.cardSelectTween(reducedMotion)) togetherWith
                                fadeOut(ParkWiseMotion.microTween(reducedMotion))
                        },
                        label = "vehicle_context_actions"
                    ) { _ ->
                        val isTwoWheeler = focusedResolved.designId.categoryGroup == VehicleCategoryGroup.MOTORCYCLE ||
                            focusedResolved.designId.categoryGroup == VehicleCategoryGroup.SCOOTER ||
                            focusedVehicle.vehicleType.contains("Two", true)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("garage_quick_actions_grid")
                        ) {
                            Text(
                                text = "Quick Actions — ${focusedVehicle.vehicleName.ifBlank { "Selected Vehicle" }}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            // Row 1: Parking | EV Charging / Fuel Stations
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GarageActionButton(
                                    label = when {
                                        isTwoWheeler -> "2W Parking"
                                        focusedResolved.isElectric -> "EV Parking"
                                        else -> "Find Parking"
                                    },
                                    icon = if (isTwoWheeler) Icons.Rounded.TwoWheeler else Icons.Rounded.LocalParking,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        vehicleViewModel.selectVehicle(focusedVehicle)
                                        onFindParking()
                                    }
                                )
                                if (focusedResolved.isElectric) {
                                    GarageActionButton(
                                        label = "EV Charging",
                                        icon = Icons.Rounded.EvStation,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            vehicleViewModel.selectVehicle(focusedVehicle)
                                            onFindEvCharging()
                                        }
                                    )
                                } else {
                                    GarageActionButton(
                                        label = "Fuel Stations",
                                        icon = Icons.Rounded.LocalGasStation,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            vehicleViewModel.selectVehicle(focusedVehicle)
                                            onFindFuelStations()
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Row 2: Active Session (or QR Permit) | Parking History
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (focusedBooking != null) {
                                    GarageActionButton(
                                        label = "Active Session",
                                        icon = Icons.Rounded.Timer,
                                        modifier = Modifier.weight(1f),
                                        onClick = onOpenActiveSession
                                    )
                                } else {
                                    GarageActionButton(
                                        label = "QR Permit",
                                        icon = Icons.Rounded.QrCode2,
                                        modifier = Modifier.weight(1f),
                                        onClick = onOpenQrPermit
                                    )
                                }
                                GarageActionButton(
                                    label = "Parking History",
                                    icon = Icons.Rounded.History,
                                    modifier = Modifier.weight(1f),
                                    onClick = onOpenHistory
                                )
                            }
                        }
                    }

                    // Avoid repeating the same vehicle card when only 1 vehicle is registered
                    if (state.vehicles.size > 1) {
                        Spacer(modifier = Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Registered Vehicles (${state.vehicles.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Tap to inspect",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        state.vehicles.forEachIndexed { idx, vehicle ->
                            SwipeActionContainer(
                                actionLabel = "Remove",
                                resetAfterDismiss = true,
                                onDismiss = { vehiclePendingDelete = vehicle }
                            ) {
                                CompactRegisteredVehicleCard(
                                    vehicle = vehicle,
                                    isFocused = pagerState.currentPage == idx,
                                    onClick = {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                        previewVehicle = vehicle
                                    },
                                    onViewDetails = { previewVehicle = vehicle },
                                    onEdit = {
                                        vehicleViewModel.startEditing(vehicle)
                                        onAddVehicle()
                                    },
                                    onSetDefault = {
                                        MicroHaptics.confirm(haptic)
                                        vehicleViewModel.setDefaultVehicle(vehicle)
                                    },
                                    onParkingHistory = onOpenHistory,
                                    onRemove = { vehiclePendingDelete = vehicle }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (showOnboardingContinue) {
                SecondaryButton(
                    text = "Add Another Vehicle",
                    leadingIcon = Icons.Rounded.Add,
                    onClick = {
                        vehicleViewModel.startEditing(null)
                        onAddVehicle()
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ParkWiseButton(
                    text = "Continue to Dashboard",
                    useLimeAccent = true,
                    onClick = onContinueToHome
                )
            } else {
                ParkWiseButton(
                    text = "Add Vehicle",
                    useLimeAccent = true,
                    leadingIcon = Icons.Rounded.Add,
                    onClick = {
                        vehicleViewModel.startEditing(null)
                        onAddVehicle()
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }

    previewVehicle?.let { selected ->
        val latestVehicle = state.vehicles.firstOrNull { it.id == selected.id } ?: selected
        val activeB = activeBookingsByPlate[latestVehicle.registrationNumber.uppercase().trim()]
        InteractiveVehiclePreviewDialog(
            vehicle = latestVehicle,
            activeBookingStatus = activeB?.let { "${it.status}, ${it.slotCode}" },
            onDismiss = { previewVehicle = null },
            onEditVehicle = {
                vehicleViewModel.startEditing(latestVehicle)
                onAddVehicle()
            },
            onSaveColor = { colorName, hex ->
                vehicleViewModel.updateVehicleColor(latestVehicle, colorName, hex)
            },
            onSaveCustomPhoto = { path ->
                vehicleViewModel.updateVehiclePhoto(latestVehicle, path)
            },
            onSetAsDefault = {
                vehicleViewModel.setDefaultVehicle(latestVehicle)
            },
            onFindParking = {
                vehicleViewModel.selectVehicle(latestVehicle)
                onFindParking()
            },
            onFindEvCharging = {
                vehicleViewModel.selectVehicle(latestVehicle)
                onFindEvCharging()
            },
            onFindFuelStations = {
                vehicleViewModel.selectVehicle(latestVehicle)
                onFindFuelStations()
            },
            onOpenQrPermit = onOpenQrPermit,
            onOpenHistory = onOpenHistory
        )
    }

    vehiclePendingDelete?.let { veh ->
        ConfirmationDialog(
            title = "Remove Vehicle?",
            message = "Remove ${veh.vehicleName} (${IndianPlateFormatter.formatForDisplay(veh.registrationNumber)}) from your digital garage? Past booking records remain preserved.",
            confirmText = "Remove",
            isDestructive = true,
            onConfirm = {
                vehicleViewModel.deleteVehicle(veh.id)
                vehiclePendingDelete = null
            },
            onDismiss = { vehiclePendingDelete = null }
        )
    }
}

@Composable
private fun FeaturedStudioVehicleCard(
    vehicle: Vehicle,
    activeBooking: Booking?,
    parallaxPx: Float,
    modifier: Modifier = Modifier,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onSetDefault: () -> Unit,
    onParkingHistory: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val resolved = remember(vehicle, context) { VehicleAssetResolver.resolve(vehicle, context) }
    var menuExpanded by remember { mutableStateOf(false) }

    val title = vehicle.vehicleName.ifBlank {
        listOf(vehicle.brand, vehicle.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "My Vehicle" }
    }
    val fuelDisplay = vehicle.fuelType.ifBlank { if (resolved.isElectric) "ELECTRIC" else "PETROL" }
        .lowercase().replaceFirstChar { it.uppercase() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        onClick = onInspect
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Minimal top label row + single 3-dot overflow menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (vehicle.isDefault) "Default" else resolved.designId.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (vehicle.isDefault) colors.accentLimeOnSurface else colors.secondaryText,
                    fontWeight = if (vehicle.isDefault) FontWeight.SemiBold else FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!vehicle.isDefault) {
                        TextButton(
                            onClick = onSetDefault,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Set Default", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, fontWeight = FontWeight.Medium)
                        }
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Vehicle options", tint = colors.mutedText, modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = colors.elevatedCard
                        ) {
                            DropdownMenuItem(
                                text = { Text("View details", color = colors.primaryText) },
                                leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, tint = colors.mutedText) },
                                onClick = { menuExpanded = false; onInspect() }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit vehicle", color = colors.primaryText) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.mutedText) },
                                onClick = { menuExpanded = false; onEdit() }
                            )
                            if (!vehicle.isDefault) {
                                DropdownMenuItem(
                                    text = { Text("Set as default", color = colors.primaryText) },
                                    leadingIcon = { Icon(Icons.Rounded.StarOutline, contentDescription = null, tint = colors.mutedText) },
                                    onClick = { menuExpanded = false; onSetDefault() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Parking history", color = colors.primaryText) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, tint = colors.mutedText) },
                                onClick = { menuExpanded = false; onParkingHistory() }
                            )
                            HorizontalDivider(color = colors.border)
                            DropdownMenuItem(
                                text = { Text("Remove vehicle", color = colors.error, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error) },
                                onClick = { menuExpanded = false; onRemove() }
                            )
                        }
                    }
                }
            }

            // Large photorealistic studio render (~85% width, zero wheel/body cropping!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp),
                contentAlignment = Alignment.Center
            ) {
                VehicleStudioVisual(
                    vehicle = vehicle,
                    angle = VehicleAngle.FRONT_3Q,
                    useThumbnail = false,
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = parallaxPx
                        }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IndianRegistrationPlate(
                    registrationNumber = vehicle.registrationNumber,
                    isElectric = resolved.isElectric,
                    compact = true
                )
                Spacer(modifier = Modifier.width(10.dp))
                val detailLine = listOf(
                    vehicle.color.ifBlank { "Metallic Silver" },
                    fuelDisplay
                ).filter { it.isNotBlank() }.joinToString(", ")
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            // Active parking status allows up to 2 full lines so location names never truncate!
            activeBooking?.let { booking ->
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.border)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${if (booking.status.equals("ACTIVE", true)) "Currently parked" else "Upcoming"} — ${booking.locationName} (${booking.slotCode})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GarageActionButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    Surface(
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.mutedText, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.primaryText,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
