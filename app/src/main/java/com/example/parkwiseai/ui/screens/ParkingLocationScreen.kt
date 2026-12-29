package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.R
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.ParkingViewModel

@Composable
fun ParkingLocationScreen(
    parkingViewModel: ParkingViewModel,
    onSelectTime: () -> Unit,
    onViewForecast: () -> Unit,
    onBack: () -> Unit
) {
    val state by parkingViewModel.uiState.collectAsState()
    val location = state.selectedLocation

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = location?.name ?: "Parking Details",
            subtitle = location?.address ?: "Select a parking site",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (location == null) {
            EmptyStateCard(
                title = "No location selected",
                description = "Go back to Find Parking and choose a location.",
                actionLabel = "Go back",
                onAction = onBack
            )
            return
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(PureWhite, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.parkwise_car),
                contentDescription = location.name,
                modifier = Modifier.height(125.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailRow("Operating Hours", location.operatingHours)
                DetailRow("Car Rate", "₹${location.hourlyRate.toInt()} / hour")
                DetailRow("Two-Wheeler Rate", "₹${location.twoWheelerRate.toInt()} / hour")
                DetailRow("Total Capacity", "${location.totalCapacity} spaces")
                DetailRow("Available Now", "${location.availableSpaces} spaces")
                DetailRow("Nearest Entrance", location.nearestEntrance)
                DetailRow("Best Matching Slot", "Slot ${location.bestSlotCode}")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        PrimaryButton(text = "Select time", onClick = onSelectTime)
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "View AI demand forecast", onClick = onViewForecast)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = PrimaryNavy, fontWeight = FontWeight.SemiBold)
    }
}
