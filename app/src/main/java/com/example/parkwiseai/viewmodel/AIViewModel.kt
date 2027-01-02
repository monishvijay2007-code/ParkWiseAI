package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.maps.GeoMath
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.repository.AIRepository
import com.example.parkwiseai.utils.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AIUiState(
    val isLoadingForecast: Boolean = false,
    val forecast: DemandForecastResponse? = null,
    val isLoadingMatches: Boolean = false,
    val recommendedSlots: List<RecommendedSlot> = emptyList(),
    val selectedPriority: String = "BALANCED",
    val isChatLoading: Boolean = false,
    val chatMessages: List<ChatMessage> = listOf(
        ChatMessage(
            text = "Ask for nearby parking, EV chargers, fuel stations, your QR pass, or bookings.",
            isUser = false,
            timestamp = "Now"
        )
    ),
    val suggestedQuestions: List<String> = listOf(
        "Find EV charging stations near me",
        "Find the nearest petrol bunk",
        "Find parking with EV charging",
        "Where is the nearest diesel station?",
        "Show nearby CNG stations",
        "Find a vehicle service centre near me",
        "Find the nearest available parking",
        "What is my permit status?"
    ),
    val error: String? = null
)

class AIViewModel(private val repository: AIRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AIUiState())
    val uiState: StateFlow<AIUiState> = _uiState.asStateFlow()

    fun loadDemandForecast(locationId: Int, date: String = DateTimeUtils.todayIso(), hour: Int = 10) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingForecast = true, error = null) }
            repository.predictDemand(locationId, date, hour)
                .onSuccess { resp ->
                    _uiState.update { it.copy(isLoadingForecast = false, forecast = resp) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingForecast = false, error = err.message) }
                }
        }
    }

    fun loadRecommendations(
        vehicleType: String = "Car",
        priority: String = _uiState.value.selectedPriority,
        locationId: Int? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMatches = true, selectedPriority = priority, error = null) }
            repository.recommendParking(vehicleType, priority, locationId)
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoadingMatches = false, recommendedSlots = list) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingMatches = false, error = err.message) }
                }
        }
    }

    fun sendChatMessage(
        message: String,
        mapViewModel: MapViewModel? = null,
        bookingViewModel: BookingViewModel? = null
    ) {
        val trimmed = message.trim()
        if (trimmed.isBlank()) return
        val userMsg = ChatMessage(text = trimmed, isUser = true, timestamp = "Just now")
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                isChatLoading = true,
                error = null
            )
        }
        viewModelScope.launch {
            val mapHandled = if (mapViewModel != null) {
                tryHandleLiveMobilityQuery(trimmed, mapViewModel, bookingViewModel)
            } else null

            if (mapHandled != null) {
                _uiState.update {
                    it.copy(
                        isChatLoading = false,
                        chatMessages = it.chatMessages + mapHandled
                    )
                }
                return@launch
            }

            repository.askChatbot(trimmed)
                .onSuccess { resp ->
                    val botMsg = ChatMessage(
                        text = resp.reply,
                        isUser = false,
                        timestamp = "Just now",
                        intent = resp.intent
                    )
                    _uiState.update {
                        it.copy(
                            isChatLoading = false,
                            chatMessages = it.chatMessages + botMsg,
                            suggestedQuestions = if (resp.suggestions.isNotEmpty()) resp.suggestions else it.suggestedQuestions
                        )
                    }
                }
                .onFailure { err ->
                    val errMsg = ChatMessage(
                        text = "Unable to connect to the assistant right now (${err.message}).",
                        isUser = false,
                        timestamp = "Just now"
                    )
                    _uiState.update {
                        it.copy(isChatLoading = false, chatMessages = it.chatMessages + errMsg)
                    }
                }
        }
    }

    /**
     * Module 18: Connects the rule-based assistant directly to the real MapViewModel & Overpass
     * repository for EV charging, Petrol, Diesel, CNG, Vehicle Service, and Available Parking queries.
     * Never fabricates locations.
     */
    private suspend fun tryHandleLiveMobilityQuery(
        query: String,
        mapViewModel: MapViewModel,
        bookingViewModel: BookingViewModel?
    ): ChatMessage? {
        val q = query.lowercase()
        val mapState = mapViewModel.uiState.value

        val asksParkingWithEv = q.contains("parking") && (q.contains("ev") || q.contains("charg"))
        val asksNearestAvailableParking = q.contains("nearest") && q.contains("parking") && !asksParkingWithEv
        val asksEvNearBooking = (q.contains("charg") || q.contains("ev")) && q.contains("book")
        val asksEv = (q.contains("ev") || q.contains("charg")) && !asksParkingWithEv
        val asksDiesel = q.contains("diesel")
        val asksCng = q.contains("cng")
        val asksPetrolOrFuel = q.contains("petrol") || q.contains("fuel") || q.contains("bunk") || q.contains("gas station")
        val asksService = q.contains("service") || q.contains("repair") || q.contains("mechanic") || q.contains("workshop")

        if (!asksParkingWithEv && !asksNearestAvailableParking && !asksEvNearBooking && !asksEv && !asksDiesel && !asksCng && !asksPetrolOrFuel && !asksService) {
            return null
        }

        // 1. Parking hubs with EV charging OR nearest available parking
        if (asksParkingWithEv || asksNearestAvailableParking) {
            val hubs = mapState.nearbyLocations
                .filter { it.availableSpaces > 0 && (!asksParkingWithEv || it.supportsEv) }
                .sortedBy { it.effectiveStraightLineKm }
                .take(4)

            if (hubs.isEmpty()) {
                return ChatMessage(
                    text = if (asksParkingWithEv) "No open parking hubs with EV charging were found in the current search radius."
                    else "No open parking hubs are currently loaded in this area. Tap Find Parking to widen your radius.",
                    isUser = false,
                    timestamp = "Just now",
                    intent = "PARKING_SEARCH"
                )
            }

            val cards = hubs.map { loc ->
                AssistantPlaceCard(
                    id = "pk_${loc.id}",
                    title = loc.name,
                    category = "PARKING",
                    distanceKm = loc.effectiveStraightLineKm,
                    infoLine = "₹${loc.hourlyRate.toInt()}/hr, ${loc.availableSpaces}/${loc.totalCapacity} open" +
                        if (loc.supportsEv) ", EV bay" else "",
                    latitude = loc.effectiveEntranceLat,
                    longitude = loc.effectiveEntranceLng,
                    parkingId = loc.id
                )
            }
            val headline = if (asksParkingWithEv) {
                "Found ${cards.size} open parking hub(s) with EV charging nearby:"
            } else {
                "Here are the ${cards.size} nearest available parking hubs:"
            }
            return ChatMessage(
                text = headline,
                isUser = false,
                timestamp = "Just now",
                intent = "PARKING_RESULTS",
                placeCards = cards
            )
        }

        // 2. Determine search origin (booked parking coordinates when asked about booked parking!)
        var originLat = mapState.searchCenter.latitude
        var originLng = mapState.searchCenter.longitude
        var originLabel = "your current area"

        if (asksEvNearBooking) {
            val activeBooking = bookingViewModel?.uiState?.value?.bookings
                ?.firstOrNull { it.status in listOf("ACTIVE", "UPCOMING") }
            val bookedLoc = activeBooking?.let { bk ->
                mapState.nearbyLocations.firstOrNull { it.id == bk.locationId }
            }
            if (bookedLoc != null) {
                originLat = bookedLoc.latitude
                originLng = bookedLoc.longitude
                originLabel = bookedLoc.name
            }
        }

        val radiusMetres = if (q.contains("5 km") || q.contains("5km")) 5000 else 8000
        val stations = mapViewModel.fetchStationsSyncForAssistant(originLat, originLng, radiusMetres)
            .map { st -> st.copy(distanceKm = GeoMath.haversineKm(originLat, originLng, st.latitude, st.longitude)) }
            .sortedBy { it.distanceKm }

        val (matched, categoryTag, labelPlural) = when {
            asksEv || asksEvNearBooking -> Triple(
                stations.filter { it.category == "ev_charging" && it.distanceKm <= radiusMetres / 1000.0 },
                "EV",
                "EV charging stations"
            )
            asksDiesel -> Triple(
                stations.filter { it.category == "fuel" && it.fuelDiesel == true },
                "DIESEL",
                "confirmed diesel stations"
            )
            asksCng -> Triple(
                stations.filter { it.category == "fuel" && it.fuelCng == true },
                "CNG",
                "confirmed CNG stations"
            )
            asksPetrolOrFuel -> Triple(
                stations.filter { it.category == "fuel" && it.fuelPetrol != false },
                "PETROL",
                "fuel stations"
            )
            else -> Triple(
                stations.filter { it.category == "service" },
                "SERVICE",
                "vehicle service centres"
            )
        }

        if (matched.isEmpty()) {
            return ChatMessage(
                text = "No $labelPlural were returned from OpenStreetMap within ${radiusMetres / 1000} km of $originLabel right now. You can open the Smart Map and tap Search this area to widen the search.",
                isUser = false,
                timestamp = "Just now",
                intent = "STATION_EMPTY"
            )
        }

        val top = matched.take(4)
        val cards = top.map { st ->
            val info = buildList {
                st.brand?.takeIf { it.isNotBlank() }?.let { add(it) }
                if (st.category == "ev_charging") {
                    if (st.connectors.isNotEmpty()) add(st.connectors.joinToString("/"))
                    st.powerKw?.let { add(it) }
                    add("Live status N/A")
                } else if (st.category == "fuel") {
                    val fuels = buildList {
                        if (st.fuelPetrol == true) add("Petrol")
                        if (st.fuelDiesel == true) add("Diesel")
                        if (st.fuelCng == true) add("CNG")
                    }
                    if (fuels.isNotEmpty()) add(fuels.joinToString(", "))
                }
                st.openingHours?.let { add(it) }
            }.joinToString(", ").ifBlank { st.address ?: "Source: OpenStreetMap" }

            AssistantPlaceCard(
                id = st.id,
                title = st.displayTitle,
                category = categoryTag,
                distanceKm = st.distanceKm,
                infoLine = info,
                latitude = st.latitude,
                longitude = st.longitude,
                station = st
            )
        }

        val replyText = if (q.contains("navigate")) {
            "Nearest match near $originLabel — tap Directions on any card below to launch turn-by-turn navigation:"
        } else {
            "Found ${matched.size} $labelPlural near $originLabel (from OpenStreetMap). Showing the closest ${cards.size}:"
        }

        return ChatMessage(
            text = replyText,
            isUser = false,
            timestamp = "Just now",
            intent = "STATION_RESULTS",
            placeCards = cards
        )
    }
}
