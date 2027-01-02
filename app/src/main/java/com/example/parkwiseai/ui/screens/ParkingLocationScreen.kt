package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

/**
 * Screen 18: Parking Location Details — Carousel, address, distance/ETA, INR rates, hours, facilities,
 * occupancy bar, AI demand preview, reviews, directions & Select Time CTA.
 */
@Composable
fun ParkingLocationScreen(
    parkingViewModel: ParkingViewModel,
    settingsViewModel: AppSettingsViewModel,
    onSelectTime: () -> Unit,
    onViewForecast: () -> Unit,
    onOpenDirections: () -> Unit,
    onOpenReviews: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by parkingViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val loc = state.selectedLocation ?: state.locations.firstOrNull()

    if (loc == null) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            LoadingIndicator("Loading parking details...")
        }
        return
    }

    val isFav = loc.id in settingsState.savedLocationIds
    val occupied = (loc.totalCapacity - loc.availableSpaces).coerceAtLeast(0)
    val occupancyFraction = (occupied.toFloat() / loc.totalCapacity.coerceAtLeast(1)).coerceIn(0f, 1f)
    val travelMins = (loc.distanceKm * 3.8).toInt().coerceAtLeast(4)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = loc.name,
            subtitle = loc.city,
            onBackClick = onBack,
            trailing = {
                IconButton(onClick = {
                    settingsViewModel.toggleSavedLocation(loc.id)
                    parkingViewModel.syncFavorite(loc.id, !isFav)
                }) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Save location",
                        tint = if (isFav) colors.error else colors.primaryText
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Showcase Visual Carousel (3 distinct views: Entrance, Top-View Layout Preview, EV/Security)
        val pagerState = rememberPagerState(pageCount = { 3 })
        HorizontalPager(state = pagerState, pageSpacing = 10.dp) { page ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                when (page) {
                                    0 -> listOf(colors.primaryBlue.copy(alpha = 0.28f), colors.cardBackground)
                                    1 -> listOf(colors.accentLime.copy(alpha = 0.16f), colors.cardBackground)
                                    else -> listOf(colors.success.copy(alpha = 0.20f), colors.cardBackground)
                                }
                            )
                        )
                        .padding(16.dp)
                ) {
                    when (page) {
                        0 -> {
                            HeroVehicleIllustration(
                                vehicleType = "EV",
                                bodyColor = colors.primaryBlue,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .align(Alignment.Center)
                            )
                            StatusChip(
                                label = "MAIN ENTRANCE, ${loc.nearestEntrance}",
                                color = colors.accentLimeOnSurface,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                        }
                        1 -> {
                            OnboardingMapIllustration(modifier = Modifier.fillMaxSize())
                            StatusChip(
                                label = "${loc.floors.size} FLOORS, ${loc.floors.joinToString(", ")}",
                                color = colors.primaryBlue,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                        }
                        else -> {
                            OnboardingQrIllustration(modifier = Modifier.fillMaxSize())
                            StatusChip(
                                label = "CONTACTLESS QR + ANPR GATE",
                                color = colors.success,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        shape = RoundedCornerShape(50),
                        color = colors.background.copy(alpha = 0.85f)
                    ) {
                        Text("${page + 1} / 3", style = MaterialTheme.typography.labelSmall, color = colors.primaryText, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Core Location Info Card
        ParkWiseCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvailabilityBadge(available = loc.availableSpaces, total = loc.totalCapacity)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.secondaryBackground,
                    onClick = onOpenReviews
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${String.format("%.1f", loc.rating)} (${loc.reviewCount})", style = MaterialTheme.typography.labelSmall, color = colors.primaryText, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(loc.address, style = MaterialTheme.typography.bodyLarge, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("${loc.distanceKm} km (~$travelMins min drive)", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                Text(loc.operatingHours, style = MaterialTheme.typography.bodySmall, color = colors.accentLimeOnSurface)
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Occupancy progress bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Live Occupancy", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                Text("${(occupancyFraction * 100).toInt()}% Full", style = MaterialTheme.typography.labelSmall, color = colors.primaryText, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { occupancyFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = when {
                    occupancyFraction > 0.8f -> colors.error
                    occupancyFraction > 0.55f -> colors.warning
                    else -> colors.success
                },
                trackColor = colors.secondaryBackground
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PriceCard(title = "Car / EV", amountInr = loc.hourlyRate, subtitle = "per hour", highlight = true, modifier = Modifier.weight(1f))
                PriceCard(title = "Two-Wheeler", amountInr = loc.twoWheelerRate, subtitle = "per hour", modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Facilities
        ParkWiseCard {
            Text("Facilities & Security", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            loc.facilities.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { fac ->
                        StatusChip(label = fac, color = colors.secondaryText, icon = Icons.Rounded.CheckCircleOutline, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action Links: AI Forecast, Directions, Reviews
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SecondaryButton(text = "AI Forecast", leadingIcon = Icons.Rounded.Insights, onClick = onViewForecast, modifier = Modifier.weight(1f))
            SecondaryButton(text = "Directions", leadingIcon = Icons.Rounded.Directions, onClick = onOpenDirections, modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))

        ParkWiseButton(
            text = "Select Time & Reserve Bay",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.EventAvailable,
            onClick = onSelectTime
        )
    }
}
