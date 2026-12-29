package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.AIViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

@Composable
fun BestMatchesScreen(
    aiViewModel: AIViewModel,
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    onSelectRecommendation: (Int) -> Unit,
    onBack: () -> Unit
) {
    val aiState by aiViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val vehicleType = vehicleState.selectedVehicle?.vehicleType ?: "Car"
    val priorities = listOf(
        "BALANCED" to "Balanced",
        "LOWER_PRICE" to "Lower Price",
        "SHORTER_WALK" to "Shorter Walk"
    )

    LaunchedEffect(Unit) {
        aiViewModel.loadRecommendations(vehicleType = vehicleType, priority = aiState.selectedPriority)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Best Matches",
            subtitle = "AI-weighted recommendations for your $vehicleType",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            priorities.forEach { (key, label) ->
                FilterChip(
                    selected = aiState.selectedPriority == key,
                    onClick = { aiViewModel.loadRecommendations(vehicleType = vehicleType, priority = key) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (aiState.error != null) {
            ErrorMessage(
                message = aiState.error!!,
                onRetry = { aiViewModel.loadRecommendations(vehicleType, aiState.selectedPriority) }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (aiState.isLoadingMatches) {
            LoadingIndicator("Scoring compatible parking slots...")
        } else if (aiState.recommendedSlots.isEmpty()) {
            EmptyStateCard(
                title = "No recommendations available",
                description = "Try changing your priority preference or check nearby locations."
            )
        } else {
            aiState.recommendedSlots.forEachIndexed { idx, slot ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "#${idx + 1} • Slot ${slot.slotCode} (${slot.floorName})",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryNavy,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(status = "SCORE ${(slot.score * 100).toInt()}%")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = slot.locationName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Walk: ${slot.walkingDistanceMeters}m  •  ₹${slot.hourlyRate.toInt()}/hr  •  ${slot.availableSpaces} open",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = LightPurple,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = slot.reason,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryNavy
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        PrimaryButton(
                            text = "Book this location",
                            onClick = {
                                parkingViewModel.loadLocationById(slot.locationId)
                                onSelectRecommendation(slot.locationId)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
