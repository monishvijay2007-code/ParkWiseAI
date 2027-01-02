package com.example.parkwiseai.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.maps.MapServices
import com.example.parkwiseai.data.model.AssistantPlaceCard
import com.example.parkwiseai.data.model.MapPlaceCategory
import com.example.parkwiseai.ui.components.HangingQuoteText
import com.example.parkwiseai.ui.components.ParkWiseTopBar
import com.example.parkwiseai.ui.theme.ParkWiseAITheme
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.theme.ThemeMode
import com.example.parkwiseai.viewmodel.AIViewModel
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.MapViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

/**
 * Screen 22 (Upgraded for ParkWise AI 3.0 — Module 18):
 * AI Parking & Mobility Assistant with 6 horizontally scrollable quick actions (zero vertical wrapping),
 * interactive live OSM/Parking result cards with View on Map & Directions, voice input,
 * single-line suggested questions, and keyboard-safe composer.
 */
@Composable
fun ParkingAssistantScreen(
    aiViewModel: AIViewModel,
    mapViewModel: MapViewModel? = null,
    parkingViewModel: ParkingViewModel? = null,
    bookingViewModel: BookingViewModel? = null,
    onOpenFindParking: () -> Unit = {},
    onOpenQrPass: () -> Unit = {},
    onOpenBookings: () -> Unit = {},
    onOpenEvCharging: () -> Unit = {},
    onOpenFuelStations: () -> Unit = {},
    onOpenFindVehicle: () -> Unit = {},
    onOpenLiveMap: () -> Unit = onOpenFindParking,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val state by aiViewModel.uiState.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                aiViewModel.sendChatMessage(spoken, mapViewModel, bookingViewModel)
            }
        }
    }

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    fun sendCurrentInput() {
        val trimmed = input.trim()
        if (trimmed.isNotEmpty()) {
            aiViewModel.sendChatMessage(trimmed, mapViewModel, bookingViewModel)
            input = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(top = 10.dp, bottom = 10.dp)
    ) {
        // 1. Header
        ParkWiseTopBar(
            title = "Parking Assistant",
            subtitle = if (DemoParkingDataSource.isEnabled) "Demo Mode — Parking, charging and permits" else "Parking, charging, fuel and permits",
            onBackClick = onBack,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Responsive Horizontally Scrollable 6 Quick Actions (zero vertical wrapping)
        AssistantQuickActions(
            onFindParking = onOpenFindParking,
            onQrPass = onOpenQrPass,
            onBookings = onOpenBookings,
            onEvCharging = onOpenEvCharging,
            onFuelStations = onOpenFuelStations,
            onFindVehicle = onOpenFindVehicle
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Scrollable Chat Messages + Interactive Location Result Cards
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        ) {
            items(state.chatMessages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 315.dp),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.isUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 18.dp
                        ),
                        color = if (msg.isUser) colors.primaryBlue else colors.cardBackground,
                        border = if (msg.isUser) null else BorderStroke(1.dp, colors.border)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (!msg.isUser && (msg.text.contains("“") || msg.text.contains("\""))) {
                                HangingQuoteText(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.primaryText
                                )
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (msg.isUser) Color.White else colors.primaryText
                                )
                            }
                            if (msg.timestamp.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.timestamp,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) Color.White.copy(alpha = 0.72f) else colors.secondaryText
                                )
                            }
                        }
                    }

                    // Module 18: Interactive Location Result Cards
                    if (msg.placeCards.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(0.95f)
                        ) {
                            msg.placeCards.forEach { card ->
                                AssistantResultPlaceCard(
                                    card = card,
                                    onViewOnMap = {
                                        if (card.station != null && mapViewModel != null) {
                                            val targetCat = when (card.category) {
                                                "EV" -> MapPlaceCategory.EV_CHARGING
                                                "DIESEL" -> MapPlaceCategory.DIESEL
                                                "CNG" -> MapPlaceCategory.CNG
                                                "PETROL" -> MapPlaceCategory.PETROL
                                                "SERVICE" -> MapPlaceCategory.SERVICE
                                                else -> MapPlaceCategory.ALL
                                            }
                                            mapViewModel.selectCategory(targetCat)
                                            mapViewModel.selectStation(card.station)
                                        } else if (card.parkingId != null && mapViewModel != null) {
                                            val found = mapViewModel.uiState.value.nearbyLocations.firstOrNull { it.id == card.parkingId }
                                            if (found != null) {
                                                mapViewModel.selectCategory(MapPlaceCategory.PARKING)
                                                mapViewModel.selectLocation(found)
                                                parkingViewModel?.selectLocation(found)
                                            }
                                        }
                                        onOpenLiveMap()
                                    },
                                    onDirections = {
                                        MapServices.launchExternalNavigation(context, card.latitude, card.longitude)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (state.isChatLoading) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomEnd = 18.dp,
                                bottomStart = 4.dp
                            ),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primaryBlue
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Checking nearby data...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 4. Horizontally Scrollable Suggested Questions (single-line)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(state.suggestedQuestions) { suggestion ->
                SuggestionChip(
                    onClick = { aiViewModel.sendChatMessage(suggestion, mapViewModel, bookingViewModel) },
                    modifier = Modifier.wrapContentWidth(),
                    label = {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 5. Message Composer with Aligned Voice & Send Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask ParkWise AI...")
                    }
                    try {
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        aiViewModel.sendChatMessage("Find EV charging stations near me", mapViewModel, bookingViewModel)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.cardBackground)
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = colors.mutedText)
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = {
                    Text(
                        text = "Ask for EV chargers, fuel, parking, QR...",
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendCurrentInput() }),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardBackground,
                    unfocusedContainerColor = colors.cardBackground,
                    focusedBorderColor = colors.primaryBlue,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText
                )
            )

            IconButton(
                onClick = { sendCurrentInput() },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.primaryBlue)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
            }
        }
    }
}

@Composable
private fun AssistantResultPlaceCard(
    card: AssistantPlaceCard,
    onViewOnMap: () -> Unit,
    onDirections: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val icon = when (card.category) {
        "EV" -> Icons.Rounded.EvStation
        "PETROL", "DIESEL" -> Icons.Rounded.LocalGasStation
        "CNG" -> Icons.Rounded.PropaneTank
        "SERVICE" -> Icons.Rounded.Build
        else -> Icons.Rounded.LocalParking
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = card.category, tint = colors.mutedText, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = card.infoLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${card.distanceKm} km",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onViewOnMap,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("View on Map", fontSize = 12.sp, color = colors.primaryText, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onDirections,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("Directions", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
fun AssistantQuickActions(
    onFindParking: () -> Unit,
    onQrPass: () -> Unit,
    onBookings: () -> Unit,
    onEvCharging: () -> Unit = {},
    onFuelStations: () -> Unit = {},
    onFindVehicle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        item {
            AssistantActionChip(
                title = "Find Parking",
                icon = Icons.Rounded.Search,
                onClick = onFindParking
            )
        }
        item {
            AssistantActionChip(
                title = "My QR Pass",
                icon = Icons.Rounded.QrCode2,
                onClick = onQrPass
            )
        }
        item {
            AssistantActionChip(
                title = "Bookings",
                icon = Icons.Rounded.DateRange,
                onClick = onBookings
            )
        }
        item {
            AssistantActionChip(
                title = "EV Charging",
                icon = Icons.Rounded.EvStation,
                onClick = onEvCharging
            )
        }
        item {
            AssistantActionChip(
                title = "Fuel Stations",
                icon = Icons.Rounded.LocalGasStation,
                onClick = onFuelStations
            )
        }
        item {
            AssistantActionChip(
                title = "Find Vehicle",
                icon = Icons.Rounded.DirectionsCar,
                onClick = onFindVehicle
            )
        }
    }
}

@Composable
fun AssistantActionChip(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    iconTintOverride: Color? = null
) {
    val colors = ParkWiseTheme.colors
    val borderColor = colors.border
    val iconTint = iconTintOverride ?: colors.mutedText

    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .wrapContentWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.cardBackground,
            contentColor = colors.primaryText
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(name = "Quick Actions 320dp", widthDp = 320, showBackground = true, backgroundColor = 0xFF0B1120)
@Preview(name = "Quick Actions 360dp", widthDp = 360, showBackground = true, backgroundColor = 0xFF0B1120)
@Preview(name = "Quick Actions 393dp", widthDp = 393, showBackground = true, backgroundColor = 0xFF0B1120)
@Preview(name = "Quick Actions 411dp", widthDp = 411, showBackground = true, backgroundColor = 0xFF0B1120)
@Preview(name = "Quick Actions 480dp", widthDp = 480, showBackground = true, backgroundColor = 0xFF0B1120)
@Preview(name = "Quick Actions Large Font 360dp", widthDp = 360, fontScale = 1.35f, showBackground = true, backgroundColor = 0xFF0B1120)
@Composable
private fun AssistantQuickActionsResponsivePreview() {
    ParkWiseAITheme(themeMode = ThemeMode.DARK) {
        AssistantQuickActions(
            onFindParking = {},
            onQrPass = {},
            onBookings = {},
            onEvCharging = {},
            onFuelStations = {},
            onFindVehicle = {}
        )
    }
}
