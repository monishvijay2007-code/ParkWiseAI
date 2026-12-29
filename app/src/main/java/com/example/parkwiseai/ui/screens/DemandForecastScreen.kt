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
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.viewmodel.AIViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

@Composable
fun DemandForecastScreen(
    aiViewModel: AIViewModel,
    parkingViewModel: ParkingViewModel,
    onCompareSpaces: () -> Unit,
    onBack: () -> Unit
) {
    val aiState by aiViewModel.uiState.collectAsState()
    val parkingState by parkingViewModel.uiState.collectAsState()
    val location = parkingState.selectedLocation ?: parkingState.locations.firstOrNull()
    var selectedDate by remember { mutableStateOf(DateTimeUtils.todayIso()) }
    var selectedHour by remember { mutableIntStateOf(10) }

    LaunchedEffect(location?.id, selectedDate, selectedHour) {
        aiViewModel.loadDemandForecast(location?.id ?: 1, selectedDate, selectedHour)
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
            title = "AI Demand Forecast",
            subtitle = location?.name ?: "Predictive Occupancy Analytics",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                CustomTextField(
                    value = selectedDate,
                    onValueChange = { selectedDate = it },
                    label = "Target Date (YYYY-MM-DD)",
                    placeholder = DateTimeUtils.todayIso()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Arrival Hour: ${String.format("%02d:00", selectedHour)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryNavy
                )
                Slider(
                    value = selectedHour.toFloat(),
                    onValueChange = { selectedHour = it.toInt() },
                    valueRange = 6f..22f,
                    steps = 15
                )
                PrimaryButton(
                    text = "Refresh AI Prediction",
                    onClick = { aiViewModel.loadDemandForecast(location?.id ?: 1, selectedDate, selectedHour) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (aiState.error != null) {
            ErrorMessage(
                message = aiState.error!!,
                onRetry = { aiViewModel.loadDemandForecast(location?.id ?: 1, selectedDate, selectedHour) }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (aiState.isLoadingForecast) {
            LoadingIndicator("Running Random Forest demand prediction...")
        } else {
            val forecast = aiState.forecast
            if (forecast != null) {
                AIChart(points = forecast.hourlyForecast)
                Spacer(modifier = Modifier.height(14.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = forecast.modelLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Note: Forecast values are ML estimates based on historical occupancy.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                        HorizontalDivider(color = SubtleBorder)
                        ForecastMetric("Expected Available Spaces", "${forecast.expectedAvailableSpaces} slots")
                        ForecastMetric("Peak Parking Hours", forecast.peakHours)
                        ForecastMetric("Recommended Arrival Time", forecast.recommendedArrival)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryButton(text = "Compare parking spaces", onClick = onCompareSpaces)
    }
}

@Composable
private fun ForecastMetric(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy, fontWeight = FontWeight.Bold)
    }
}
