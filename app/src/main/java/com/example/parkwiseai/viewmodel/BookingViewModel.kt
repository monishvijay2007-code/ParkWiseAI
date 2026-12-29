package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.repository.BookingRepository
import com.example.parkwiseai.utils.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookingDraft(
    val bookingDate: String = DateTimeUtils.todayIso(),
    val startTime: String = "10:00",
    val endTime: String = "12:00",
    val durationHours: Int = 2,
    val paymentMethod: String = "UPI (Simulated)"
)

data class BookingUiState(
    val isLoading: Boolean = false,
    val draft: BookingDraft = BookingDraft(),
    val bookings: List<Booking> = emptyList(),
    val latestConfirmedBooking: Booking? = null,
    val activeSessionBooking: Booking? = null,
    val queueStatus: QueueStatus? = null,
    val notifications: List<AppNotification> = emptyList(),
    val reportTicket: IssueReportResponse? = null,
    val error: String? = null,
    val successMessage: String? = null
)

class BookingViewModel(private val repository: BookingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(BookingUiState())
    val uiState: StateFlow<BookingUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null, reportTicket = null) }
    }

    fun updateDraft(
        bookingDate: String = _uiState.value.draft.bookingDate,
        startTime: String = _uiState.value.draft.startTime,
        endTime: String = _uiState.value.draft.endTime,
        durationHours: Int = _uiState.value.draft.durationHours,
        paymentMethod: String = _uiState.value.draft.paymentMethod
    ) {
        _uiState.update {
            it.copy(
                draft = BookingDraft(bookingDate, startTime, endTime, durationHours, paymentMethod)
            )
        }
    }

    fun createBooking(
        vehicleId: Int,
        locationId: Int,
        slotId: Int,
        onConfirmed: (Booking) -> Unit
    ) {
        val draft = _uiState.value.draft
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.createBooking(
                CreateBookingRequest(
                    vehicleId = vehicleId,
                    locationId = locationId,
                    slotId = slotId,
                    bookingDate = draft.bookingDate,
                    startTime = draft.startTime,
                    endTime = draft.endTime,
                    durationHours = draft.durationHours,
                    paymentMethod = draft.paymentMethod
                )
            )
                .onSuccess { booking ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            latestConfirmedBooking = booking,
                            activeSessionBooking = booking,
                            successMessage = "Booking ${booking.bookingReference} confirmed!"
                        )
                    }
                    loadBookings()
                    onConfirmed(booking)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun loadBookings(status: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getBookings(status)
                .onSuccess { list ->
                    val active = list.firstOrNull { it.status == "ACTIVE" }
                        ?: list.firstOrNull { it.status == "UPCOMING" }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bookings = list,
                            activeSessionBooking = it.activeSessionBooking ?: active
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun setActiveSessionBooking(booking: Booking) {
        _uiState.update { it.copy(activeSessionBooking = booking) }
    }

    fun cancelBooking(bookingId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.cancelBooking(bookingId)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Reservation cancelled.") }
                    loadBookings()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun joinQueue(locationId: Int, vehicleId: Int, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.joinQueue(locationId, vehicleId)
                .onSuccess { status ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            queueStatus = status,
                            successMessage = "Joined waiting queue at position #${status.position}."
                        )
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun loadQueueStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getQueueStatus()
                .onSuccess { status -> _uiState.update { it.copy(isLoading = false, queueStatus = status) } }
                .onFailure { err -> _uiState.update { it.copy(isLoading = false, error = err.message) } }
        }
    }

    fun leaveQueue() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.leaveQueue()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            queueStatus = QueueStatus(inQueue = false),
                            successMessage = "Removed from waiting queue."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun acceptQueueOffer(offerId: Int, onAccepted: (Booking) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.acceptQueueOffer(offerId)
                .onSuccess { booking ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            latestConfirmedBooking = booking,
                            queueStatus = QueueStatus(inQueue = false),
                            successMessage = "Parking offer accepted!"
                        )
                    }
                    loadBookings()
                    onAccepted(booking)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            repository.getNotifications()
                .onSuccess { list -> _uiState.update { it.copy(notifications = list) } }
        }
    }

    fun markNotificationRead(id: Int) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            notifications = state.notifications.map { n ->
                                if (n.id == id) n.copy(isRead = true) else n
                            }
                        )
                    }
                }
        }
    }

    fun submitIssueReport(
        locationId: Int,
        issueType: String,
        slotCode: String,
        description: String,
        imageBase64: String? = null
    ) {
        if (description.isBlank()) {
            _uiState.update { it.copy(error = "Please describe the issue.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.reportIssue(IssueReportRequest(locationId, issueType, slotCode, description, imageBase64))
                .onSuccess { ticket ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            reportTicket = ticket,
                            successMessage = "Report ${ticket.ticketCode} submitted."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }
}
