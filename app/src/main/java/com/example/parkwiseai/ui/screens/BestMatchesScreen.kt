package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.theme.ParkWiseTypography
import com.example.parkwiseai.utils.ParkWiseFormatters
import com.example.parkwiseai.viewmodel.AIViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

/**
 * Screen 21: AI Smart Recommendations — Transparent ranking by price, walk distance, and availability
 * without fabricated confidence scores, plus editable preferences & side-by-side compare.
 */
@Composable
fun BestMatchesScreen(
    aiViewModel: AIViewModel,
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    onSelectRecommendation: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val aiState by aiViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val activeVehicleType = vehicleState.selectedVehicle?.vehicleType ?: "Car"
    var compareMode by remember { mutableStateOf(false) }

    val priorities = listOf(
        "BALANCED" to "Best Value",
        "SHORTER_WALK" to "Nearest",
        "LOWER_PRICE" to "Cheapest",
        "BEST_AVAILABILITY" to "Most Open"
    )

    LaunchedEffect(activeVehicleType, aiState.selectedPriority) {
        aiViewModel.loadRecommendations(vehicleType = activeVehicleType, priority = aiState.selectedPriority)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Recommended Parking",
            subtitle = "Ranked from live hourly INR tariff, walking distance & open bay count.",
            onBackClick = onBack,
            trailing = {
                IconButton(onClick = { compareMode = !compareMode }) {
                    Icon(
                        Icons.AutoMirrored.Rounded.CompareArrows,
                        contentDescription = "Compare options",
                        tint = if (compareMode) colors.accentLimeOnSurface else colors.primaryText
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text("Ranking Preference", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(priorities) { (key, label) ->
                FilterChip(
                    selected = aiState.selectedPriority == key,
                    onClick = { aiViewModel.loadRecommendations(activeVehicleType, key) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            aiState.isLoadingMatches -> LoadingSkeleton(height = 140.dp, count = 3)
            aiState.error != null -> ErrorMessage(message = aiState.error!!, onRetry = {
                aiViewModel.loadRecommendations(activeVehicleType, aiState.selectedPriority)
            })
            aiState.recommendedSlots.isEmpty() -> {
                EmptyState(
                    title = "No Recommendations Available",
                    description = "Try switching vehicle filter or loading locations first.",
                    icon = Icons.Rounded.LocalParking
                )
            }
            else -> {
                if (compareMode && aiState.recommendedSlots.size >= 2) {
                    val topTwo = aiState.recommendedSlots.take(2)
                    ParkWiseCard(elevated = true) {
                        Text("Side-by-Side Comparison", style = MaterialTheme.typography.titleMedium, color = colors.accentLimeOnSurface)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            topTwo.forEachIndexed { idx, slot ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${idx + 1} ${slot.locationName}", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, maxLines = 1)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Rate: ${ParkWiseFormatters.formatInrPerHour(slot.hourlyRate)}", style = ParkWiseTypography.tabularPrice.copy(fontSize = 14.sp), color = colors.primaryBlue)
                                    Text("Walk: ${slot.walkingDistanceMeters} m", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                    Text("Open: ${ParkWiseFormatters.formatCount(slot.availableSpaces, "bay")}", style = MaterialTheme.typography.bodySmall, color = colors.success)
                                    Text("Slot: ${slot.slotCode} (${slot.floorName})", style = ParkWiseTypography.technicalCode, color = colors.secondaryText)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                aiState.recommendedSlots.forEachIndexed { idx, rec ->
                    val badge = when (idx) {
                        0 -> when (aiState.selectedPriority) {
                            "LOWER_PRICE" -> "CHEAPEST PICK"
                            "SHORTER_WALK" -> "NEAREST PICK"
                            "BEST_AVAILABILITY" -> "HIGHEST AVAILABILITY"
                            else -> "BEST VALUE"
                        }
                        1 -> "RUNNER-UP"
                        else -> "OPTION #${idx + 1}"
                    }
                    AIRecommendationCard(
                        slot = rec,
                        badgeLabel = badge,
                        onSelect = {
                            parkingViewModel.loadLocationById(rec.locationId)
                            onSelectRecommendation(rec.locationId)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
