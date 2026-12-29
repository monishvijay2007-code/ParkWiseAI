package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.ChatMessage
import com.example.parkwiseai.data.model.DemandForecastResponse
import com.example.parkwiseai.data.model.RecommendedSlot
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
            text = "Hello! I'm your ParkWise AI Assistant. Ask me about your parking slot, permit status, charges, session expiry, or waiting queue position.",
            isUser = false,
            timestamp = "Now"
        )
    ),
    val suggestedQuestions: List<String> = listOf(
        "Where is my parking space?",
        "How many parking slots are available?",
        "What is my permit status?",
        "What are the parking charges?",
        "When does my parking session expire?",
        "How do I renew my permit?",
        "What is my waiting queue position?"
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

    fun loadRecommendations(vehicleType: String = "Car", priority: String = _uiState.value.selectedPriority, locationId: Int? = null) {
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

    fun sendChatMessage(message: String) {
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
                        text = "I couldn't reach the ParkWise AI server right now (${err.message}). Please verify the Flask backend is running.",
                        isUser = false,
                        timestamp = "Just now"
                    )
                    _uiState.update {
                        it.copy(
                            isChatLoading = false,
                            chatMessages = it.chatMessages + errMsg
                        )
                    }
                }
        }
    }
}
