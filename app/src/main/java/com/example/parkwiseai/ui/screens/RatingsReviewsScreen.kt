package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.ParkingViewModel

/**
 * Screen 43: Ratings & Reviews — 5-star overall + Cleanliness, Safety, Accessibility, Value ratings + community feed.
 */
@Composable
fun RatingsReviewsScreen(
    parkingViewModel: ParkingViewModel,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by parkingViewModel.uiState.collectAsState()
    val loc = state.selectedLocation ?: state.locations.firstOrNull()

    var overall by remember { mutableIntStateOf(5) }
    var cleanliness by remember { mutableIntStateOf(5) }
    var safety by remember { mutableIntStateOf(5) }
    var accessibility by remember { mutableIntStateOf(4) }
    var valueForMoney by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    LaunchedEffect(loc?.id) {
        parkingViewModel.loadReviews(loc?.id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Ratings & Reviews",
            subtitle = loc?.name ?: "Share your parking experience",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseCard(elevated = true) {
            Text("Overall Rating", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            RatingComponent(rating = overall, onRatingChange = { overall = it }, starSize = 38.dp)

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(12.dp))

            SubRatingRow("Cleanliness", cleanliness) { cleanliness = it }
            SubRatingRow("Safety & Lighting", safety) { safety = it }
            SubRatingRow("Accessibility", accessibility) { accessibility = it }
            SubRatingRow("Value for Money", valueForMoney) { valueForMoney = it }

            Spacer(modifier = Modifier.height(12.dp))
            ParkWiseTextField(
                value = comment,
                onValueChange = { comment = it },
                label = "Written Feedback",
                placeholder = "How was gate entry, bay spacing, and signage?",
                singleLine = false,
                maxLines = 4
            )

            state.reviewSubmittedMessage?.let { msg ->
                Spacer(modifier = Modifier.height(10.dp))
                StatusChip(label = msg, color = colors.success, icon = Icons.Rounded.CheckCircle)
            }

            Spacer(modifier = Modifier.height(14.dp))
            ParkWiseButton(
                text = "Submit Review",
                isLoading = state.isLoading,
                useLimeAccent = true,
                onClick = {
                    parkingViewModel.submitReview(
                        locationId = loc?.id ?: 101,
                        overallRating = overall,
                        cleanliness = cleanliness,
                        safety = safety,
                        accessibility = accessibility,
                        valueForMoney = valueForMoney,
                        comment = comment.ifBlank { "Smooth smart parking experience." }
                    ) { comment = "" }
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Driver Reviews (${state.reviews.size})", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
        Spacer(modifier = Modifier.height(10.dp))

        state.reviews.forEach { review ->
            ParkWiseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(review.userName, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                        Text(review.createdAt.ifBlank { "Verified Driver" }, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                    RatingComponent(rating = review.overallRating, starSize = 18.dp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                HangingQuoteText(
                    text = review.comment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Clean ${review.cleanliness}/5, Safety ${review.safety}/5, Access ${review.accessibility}/5, Value ${review.valueForMoney}/5",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SubRatingRow(label: String, value: Int, onChange: (Int) -> Unit) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
        RatingComponent(rating = value, onRatingChange = onChange, starSize = 24.dp)
    }
}
