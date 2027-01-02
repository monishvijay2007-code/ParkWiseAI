package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AIViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import java.time.LocalDate

/**
 * Screen 20: AI Demand Forecast — Interactive hourly chart, live vs. predicted distinction,
 * date selector, peak hours, best arrival time, and period comparison.
 */
@Composable
fun DemandForecastScreen(
    aiViewModel: AIViewModel,
    parkingViewModel: ParkingViewModel,
    onCompareSpaces: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val aiState by aiViewModel.uiState.collectAsState()
    val parkingState by parkingViewModel.uiState.collectAsState()
    val location = parkingState.selectedLocation ?: parkingState.locations.firstOrNull()

    val dateOptions = remember {
        val today = LocalDate.now()
        listOf(
            "Today" to today.toString(),
            "Tomorrow" to today.plusDays(1).toString(),
            "In 2 Days" to today.plusDays(2).toString()
        )
    }
    var selectedDateIndex by remember { mutableIntStateOf(0) }
    val selectedDate = dateOptions[selectedDateIndex].second

    LaunchedEffect(location?.id, selectedDate) {
        aiViewModel.loadDemandForecast(location?.id ?: 1, date = selectedDate)
    }

    val forecast = aiState.forecast

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "AI Demand Forecast",
            subtitle = location?.name ?: "Smart Parking Hub",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Date selector chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dateOptions.forEachIndexed { idx, (label, _) ->
                FilterChip(
                    selected = selectedDateIndex == idx,
                    onClick = { selectedDateIndex = idx },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Clear distinction between Live Data vs Predicted Forecast
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ParkWiseCard(modifier = Modifier.weight(1f)) {
                StatusChip(label = "LIVE NOW", color = colors.success)
                Spacer(modifier = Modifier.height(8.dp))
                Text("${location?.availableSpaces ?: 0} bays", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                Text("Real-time sensor count", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
            }
            ParkWiseCard(modifier = Modifier.weight(1f), elevated = true) {
                StatusChip(label = "PREDICTED", color = colors.primaryBlue)
                Spacer(modifier = Modifier.height(8.dp))
                Text("${forecast?.expectedAvailableSpaces ?: "--"} bays", style = MaterialTheme.typography.headlineMedium, color = colors.accentLimeOnSurface)
                Text("Forecast for ${dateOptions[selectedDateIndex].first}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (aiState.isLoadingForecast && forecast == null) {
            LoadingSkeleton(height = 200.dp, count = 2)
        } else if (aiState.error != null) {
            ErrorMessage(message = aiState.error!!, onRetry = {
                aiViewModel.loadDemandForecast(location?.id ?: 1, date = selectedDate)
            })
        } else if (forecast != null) {
            var selectedPoint by remember(forecast) { mutableStateOf(forecast.hourlyForecast.firstOrNull()) }

            AIChart(
                points = forecast.hourlyForecast,
                selectedHour = selectedPoint?.hour,
                onSelectPoint = { selectedPoint = it }
            )

            selectedPoint?.let { pt ->
                Spacer(modifier = Modifier.height(10.dp))
                val demandLevel = when {
                    pt.predictedOccupancyPct >= 80 -> "HIGH DEMAND" to colors.error
                    pt.predictedOccupancyPct >= 60 -> "MODERATE" to colors.warning
                    else -> "LOW DEMAND" to colors.success
                }
                ParkWiseCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Selected Hour: ${pt.label}", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                            Text("Est. ${pt.expectedAvailableSpaces} open bays, ${pt.predictedOccupancyPct}% occupied", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        StatusChip(label = demandLevel.first, color = demandLevel.second)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ParkWiseCard {
                Text("Peak & Arrival Insights", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Spacer(modifier = Modifier.height(12.dp))
                ForecastDetailRow(Icons.Rounded.WarningAmber, "Peak Rush Window", forecast.peakHours, colors.error)
                Spacer(modifier = Modifier.height(8.dp))
                ForecastDetailRow(Icons.Rounded.Schedule, "Best Arrival Window", forecast.recommendedArrival, colors.success)
                Spacer(modifier = Modifier.height(8.dp))
                ForecastDetailRow(Icons.Rounded.ModelTraining, "Estimation Source", forecast.modelLabel, colors.primaryBlue)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Time-Period Comparison (no fabricated fallback percentages when period has no data)
            val morningAvg = forecast.hourlyForecast.filter { it.hour in 8..11 }.map { it.predictedOccupancyPct }.average().takeIf { !it.isNaN() }?.toInt()
            val afternoonAvg = forecast.hourlyForecast.filter { it.hour in 12..16 }.map { it.predictedOccupancyPct }.average().takeIf { !it.isNaN() }?.toInt()
            val eveningAvg = forecast.hourlyForecast.filter { it.hour in 17..21 }.map { it.predictedOccupancyPct }.average().takeIf { !it.isNaN() }?.toInt()

            ParkWiseCard {
                Text("Period Comparison", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PeriodStat(
                        "Morning",
                        morningAvg?.let { "$it%" } ?: "N/A",
                        when { morningAvg == null -> colors.secondaryText; morningAvg < 60 -> colors.success; else -> colors.warning },
                        Modifier.weight(1f)
                    )
                    VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp))
                    PeriodStat(
                        "Afternoon",
                        afternoonAvg?.let { "$it%" } ?: "N/A",
                        when { afternoonAvg == null -> colors.secondaryText; afternoonAvg < 60 -> colors.success; else -> colors.warning },
                        Modifier.weight(1f)
                    )
                    VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp))
                    PeriodStat(
                        "Evening",
                        eveningAvg?.let { "$it%" } ?: "N/A",
                        when { eveningAvg == null -> colors.secondaryText; eveningAvg >= 75 -> colors.error; else -> colors.warning },
                        Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        ParkWiseButton(
            text = "Compare Recommendations",
            useLimeAccent = true,
            leadingIcon = Icons.AutoMirrored.Rounded.CompareArrows,
            onClick = onCompareSpaces
        )
    }
}

@Composable
private fun ForecastDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: androidx.compose.ui.graphics.Color
) {
    val colors = ParkWiseTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
            Text(value, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PeriodStat(label: String, occ: String, tint: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    val colors = ParkWiseTheme.colors
    Column(modifier = modifier.padding(vertical = 6.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
        Spacer(modifier = Modifier.height(4.dp))
        Text(occ, style = MaterialTheme.typography.titleLarge, color = tint, fontWeight = FontWeight.Bold)
        Text("est. load", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
    }
}
