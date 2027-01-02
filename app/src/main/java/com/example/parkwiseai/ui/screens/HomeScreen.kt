package com.example.parkwiseai.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.AnimatedCounterText
import com.example.parkwiseai.ui.motion.ElasticPullToRefresh
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.ParkingCardSkeleton
import com.example.parkwiseai.ui.motion.SkeletonHandoff
import com.example.parkwiseai.ui.motion.parkWiseSharedBounds
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.theme.ParkWiseTypography
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.viewmodel.*
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * Screen 14: Redesigned Home Dashboard — Time greeting, active session live countdown, quick QR,
 * interactive nearby map, 4 quick actions, AI picks, nearby carousel, recent & favourites.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    authViewModel: AuthViewModel,
    parkingViewModel: ParkingViewModel,
    mapViewModel: MapViewModel,
    bookingViewModel: BookingViewModel,
    settingsViewModel: AppSettingsViewModel,
    onFindParking: () -> Unit,
    onOpenLiveMap: () -> Unit,
    onMyVehicles: () -> Unit,
    onOpenQrPass: () -> Unit,
    onMyBookings: () -> Unit,
    onOpenForecast: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenBestMatches: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSavedParking: () -> Unit,
    onOpenLocationDetails: (Int) -> Unit,
    onOpenActiveSession: () -> Unit,
    onOpenProfile: () -> Unit,
    scrollToTopTrigger: Int = 0,
    bottomNavClearance: Dp = 120.dp
) {
    val colors = ParkWiseTheme.colors
    val strings = ParkWiseTheme.strings
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val parkingState by parkingViewModel.uiState.collectAsStateWithLifecycle()
    val mapState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val bookingState by bookingViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val previewMapController = rememberParkWiseMapController()
    val scrollState = rememberScrollState()

    // Section 10: Smooth scroll-to-top when tapping Home tab while already on Home (no reload / no extra API call)
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            scrollState.animateScrollTo(0)
        }
    }

    LaunchedEffect(settingsState.demoModeEnabled) {
        if (authState.user == null) authViewModel.loadProfile()
        if (parkingState.locations.isEmpty()) parkingViewModel.loadLocations()
        mapViewModel.fetchCurrentLocationOnce()
        if (mapState.nearbyLocations.isEmpty()) mapViewModel.refreshNearbyParking()
        if (bookingState.bookings.isEmpty()) bookingViewModel.loadBookings()
        if (bookingState.notifications.isEmpty()) bookingViewModel.loadNotifications()
    }

    val hour = remember { LocalTime.now().hour }
    val greeting = when {
        hour < 12 -> strings.greetingMorning
        hour < 17 -> strings.greetingAfternoon
        else -> strings.greetingEvening
    }
    val displayName = authState.user?.fullName?.ifBlank { "Driver" } ?: "Driver"
    val initials = displayName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "PW" }
    val unreadCount = bookingState.notifications.count { !it.isRead }
    val activeBooking = bookingState.bookings.firstOrNull { it.status == "ACTIVE" }
        ?: bookingState.bookings.firstOrNull { it.status == "UPCOMING" }

    var remainingSecs by remember(activeBooking) {
        mutableLongStateOf(DateTimeUtils.remainingSecondsUntil(activeBooking?.sessionEndTime))
    }
    LaunchedEffect(activeBooking) {
        while (activeBooking != null) {
            remainingSecs = DateTimeUtils.remainingSecondsUntil(activeBooking.sessionEndTime)
            delay(1000L)
        }
    }

    val favoriteLocations = remember(parkingState.locations, settingsState.savedLocationIds) {
        parkingState.locations.filter { it.id in settingsState.savedLocationIds }
    }
    val recentLocations = remember(parkingState.locations, settingsState.recentLocationIds) {
        settingsState.recentLocationIds.mapNotNull { id -> parkingState.locations.firstOrNull { it.id == id } }
    }

    ElasticPullToRefresh(
        isRefreshing = parkingState.isLoading,
        onRefresh = {
            authViewModel.loadProfile()
            parkingViewModel.loadLocations()
            bookingViewModel.loadBookings()
            bookingViewModel.loadNotifications()
        },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            .padding(top = 14.dp, bottom = bottomNavClearance)
    ) {
        // Top Header: Avatar + Time Greeting + Location + Notification Bell
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.elevatedCard)
                    .clickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center
            ) {
                Text(initials, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("$greeting, ${displayName.substringBefore(" ")}", style = MaterialTheme.typography.titleLarge, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { mapViewModel.fetchCurrentLocationOnce() }
                ) {
                    Icon(
                        imageVector = if (mapState.userLocation.isGpsLive) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = colors.mutedText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = mapState.userLocation.address.ifBlank { settingsState.selectedCity },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge(containerColor = colors.error, contentColor = Color.White) {
                            Text("$unreadCount")
                        }
                    }
                }
            ) {
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardBackground)
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = colors.primaryText)
                }
            }
        }

        if (DemoParkingDataSource.isEnabled) {
            Spacer(modifier = Modifier.height(14.dp))
            DemoModeBanner(compact = true)
        } else if (parkingState.isOfflineCache) {
            Spacer(modifier = Modifier.height(14.dp))
            OfflineBanner()
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Bar
        ParkWiseSearchBar(
            query = "",
            onQueryChange = {},
            placeholder = strings.searchPlaceholder,
            readOnlyClick = onFindParking
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Dynamic Hero: Active Parking Session OR Quick Reserve Banner
        if (activeBooking != null) {
            val haptic = LocalHapticFeedback.current
            val reducedMotion = rememberReducedMotion()
            val qrInteraction = remember { MutableInteractionSource() }
            val manageInteraction = remember { MutableInteractionSource() }
            val qrPressed by qrInteraction.collectIsPressedAsState()
            val managePressed by manageInteraction.collectIsPressedAsState()
            val qrScale by animateFloatAsState(
                targetValue = if (qrPressed) 0.94f else 1f,
                animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
                label = "home_qr_scale"
            )
            val manageScale by animateFloatAsState(
                targetValue = if (managePressed) 0.94f else 1f,
                animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
                label = "home_manage_scale"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ParkWiseDimens.CardShape)
                    .clickable {
                        bookingViewModel.setActiveSessionBooking(activeBooking)
                        onOpenActiveSession()
                    },
                shape = ParkWiseDimens.CardShape,
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeBooking.status == "ACTIVE") "Active session" else "Upcoming booking",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentLimeOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (remainingSecs > 0) DateTimeUtils.formatCountdown(remainingSecs) else "${activeBooking.startTime}–${activeBooking.endTime}",
                            style = ParkWiseTypography.tabularPrice.copy(fontSize = 18.sp),
                            color = colors.primaryText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(activeBooking.locationName, style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${activeBooking.vehicleRegistration}, Slot ${activeBooking.slotCode} (${activeBooking.floorName})",
                        style = ParkWiseTypography.technicalCode,
                        color = colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                MicroHaptics.slotSelect(haptic)
                                onOpenQrPass()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .graphicsLayer {
                                    scaleX = qrScale
                                    scaleY = qrScale
                                },
                            interactionSource = qrInteraction,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentLime,
                                contentColor = Color(0xFF0B1120)
                            )
                        ) {
                            Text(
                                text = "Show QR",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                MicroHaptics.slotSelect(haptic)
                                bookingViewModel.setActiveSessionBooking(activeBooking)
                                onOpenActiveSession()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .graphicsLayer {
                                    scaleX = manageScale
                                    scaleY = manageScale
                                },
                            interactionSource = manageInteraction,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text(
                                text = "Manage session",
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            ParkWiseCard(onClick = onFindParking) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("No active parking session", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Browse nearby parking locations and reserve a bay.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    HeroVehicleIllustration(
                        vehicleType = "Car",
                        bodyColor = colors.primaryBlue,
                        modifier = Modifier.size(width = 110.dp, height = 66.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4 Quick Actions Grid — equal width, equal height, clean monochrome icons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile("Find Parking", Icons.Rounded.Search, onFindParking, Modifier.weight(1f).fillMaxHeight())
            QuickActionTile("My Garage", Icons.Rounded.DirectionsCar, onMyVehicles, Modifier.weight(1f).fillMaxHeight())
            QuickActionTile("QR Pass", Icons.Rounded.QrCode2, onOpenQrPass, Modifier.weight(1f).fillMaxHeight())
            QuickActionTile("Bookings", Icons.Rounded.CalendarMonth, onMyBookings, Modifier.weight(1f).fillMaxHeight())
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive Real MapLibre Nearby Parking Preview
        val mapHubs = mapState.nearbyLocations.ifEmpty { parkingState.locations }
        val totalOpenNearby = mapHubs.sumOf { it.availableSpaces }
        SectionHeader(title = "Live Parking Map", actionText = "Expand Map", onAction = onOpenLiveMap)
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .shadow(6.dp, ParkWiseDimens.CardShape)
                .clip(ParkWiseDimens.CardShape)
        ) {
            ParkWiseMapLibreView(
                locations = mapHubs,
                selectedLocation = mapState.selectedLocation,
                userLocation = mapState.userLocation,
                onSelectLocation = { loc ->
                    parkingViewModel.selectLocation(loc)
                    mapViewModel.selectLocation(loc)
                    onOpenLiveMap()
                },
                controller = previewMapController,
                styleOption = com.example.parkwiseai.data.model.MapStyleOption.fromKey(settingsState.defaultMapStyleKey),
                activeBookingLocationId = activeBooking?.locationId,
                interactiveGestures = false,
                initialZoom = 12.2,
                onMapClickEmpty = onOpenLiveMap,
                modifier = Modifier.fillMaxSize()
            )

            // Top-left live availability count pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(50),
                color = colors.cardBackground.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    AnimatedCounterText(
                        count = totalOpenNearby,
                        suffix = " bays open",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Top-right Recenter + Expand Map buttons
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.cardBackground.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colors.border),
                    onClick = {
                        mapViewModel.fetchCurrentLocationOnce()
                        previewMapController.animateTo(mapState.userLocation.latitude, mapState.userLocation.longitude, 13.0)
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Recenter", tint = colors.primaryText, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.cardBackground.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colors.border),
                    onClick = onOpenLiveMap,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand map", tint = colors.primaryText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Parking Insights Strip
        SectionHeader(title = "Parking Insights", actionText = "Best Matches", onAction = onOpenBestMatches)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AIShortcutCard(
                title = "Demand Forecast",
                subtitle = "Hourly trends",
                icon = Icons.Rounded.Insights,
                onClick = onOpenForecast,
                modifier = Modifier.weight(1f)
            )
            AIShortcutCard(
                title = "Parking Assistant",
                subtitle = "Parking, EV and permits",
                icon = Icons.Rounded.ChatBubbleOutline,
                onClick = onOpenAssistant,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Nearby Parking Horizontal Cards with Skeleton Loading Handoff
        SectionHeader(title = "Nearby Parking", actionText = "See All", onAction = onFindParking)
        Spacer(modifier = Modifier.height(10.dp))
        SkeletonHandoff(
            isLoading = parkingState.isLoading && parkingState.locations.isEmpty(),
            skeleton = { ParkingCardSkeleton(count = 1) }
        ) {
            if (parkingState.locations.isEmpty()) {
                EmptyState(
                    title = "No Parking Loaded",
                    description = "Connect to your Flask server or enable Demo Mode in Settings to explore Chennai parking hubs.",
                    actionLabel = "Retry",
                    onAction = { parkingViewModel.loadLocations() }
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(parkingState.locations.take(6), key = { it.id }) { loc ->
                        ParkingLocationCard(
                            location = loc,
                            isFavorite = loc.id in settingsState.savedLocationIds,
                            onToggleFavorite = {
                                settingsViewModel.toggleSavedLocation(loc.id)
                                parkingViewModel.syncFavorite(loc.id, loc.id !in settingsState.savedLocationIds)
                            },
                            onClick = {
                                parkingViewModel.selectLocation(loc)
                                settingsViewModel.recordRecentLocation(loc.id)
                                onOpenLocationDetails(loc.id)
                            },
                            modifier = Modifier
                                .width(292.dp)
                                .parkWiseSharedBounds("location_${loc.id}")
                        )
                    }
                }
            }
        }

        if (favoriteLocations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(title = "Saved Favourites", actionText = "View All", onAction = onOpenSavedParking)
            Spacer(modifier = Modifier.height(10.dp))
            favoriteLocations.take(2).forEach { loc ->
                ParkingLocationCard(
                    location = loc,
                    isFavorite = true,
                    onToggleFavorite = { settingsViewModel.toggleSavedLocation(loc.id) },
                    onClick = {
                        parkingViewModel.selectLocation(loc)
                        onOpenLocationDetails(loc.id)
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        if (recentLocations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(title = "Recently Visited", actionText = null, onAction = {})
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(recentLocations, key = { it.id }) { loc ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.border),
                        onClick = {
                            parkingViewModel.selectLocation(loc)
                            onOpenLocationDetails(loc.id)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(loc.name, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Text("₹${loc.hourlyRate.toInt()}/hr, ${loc.availableSpaces} open", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "quick_action_scale"
    )

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 88.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        interactionSource = interactionSource,
        onClick = {
            MicroHaptics.slotSelect(haptic)
            onClick()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.mutedText,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AIShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "ai_card_scale"
    )
    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        interactionSource = interactionSource,
        onClick = {
            MicroHaptics.slotSelect(haptic)
            onClick()
        }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.mutedText,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String?, onAction: () -> Unit) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
        if (actionText != null) {
            TextButton(onClick = onAction) {
                Text(actionText, color = colors.primaryBlue, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
