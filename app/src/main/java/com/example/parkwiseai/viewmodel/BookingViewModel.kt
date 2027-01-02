package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.repository.BookingRepository
import com.example.parkwiseai.utils.DateTimeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class BookingDraft(
    val bookingDate: String = DateTimeUtils.todayIso(),
    val startTime: String = "10:00",
    val endTime: String = "12:00",
    val durationHours: Int = 2,
    val paymentMethod: String = "UPI (Demo Checkout)"
)

data class BookingUiState(
    val isLoading: Boolean = false,
    val isProcessingPayment: Boolean = false,
    val cancellingBookingId: Int? = null,
    val draft: BookingDraft = BookingDraft(),
    val bookings: List<Booking> = emptyList(),
    val latestConfirmedBooking: Booking? = null,
    val activeSessionBooking: Booking? = null,
    val bookingToCancel: Booking? = null,
    val lastCancelledBooking: Booking? = null,
    val lastPaymentOutcome: PaymentOutcome? = null,
    val queueStatus: QueueStatus? = null,
    val notifications: List<AppNotification> = emptyList(),
    val reportTicket: IssueReportResponse? = null,
    val error: String? = null,
    val cancelError: String? = null,
    val successMessage: String? = null
)

class BookingViewModel(private val repository: BookingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(BookingUiState())
    val uiState: StateFlow<BookingUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(error = null, cancelError = null, successMessage = null, reportTicket = null) }
    }

    fun clearCancellationState() {
        _uiState.update {
            it.copy(
                cancellingBookingId = null,
                lastCancelledBooking = null,
                cancelError = null
            )
        }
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

    fun selectBookingForCancel(booking: Booking) {
        _uiState.update {
            it.copy(
                bookingToCancel = booking,
                lastCancelledBooking = null,
                cancelError = null,
                error = null
            )
        }
    }

    fun processCheckoutAndBook(
        vehicleId: Int,
        locationId: Int,
        slotId: Int,
        expectedAmount: Double,
        paymentMethod: String,
        simulateFailure: Boolean = false,
        onPaymentSuccess: (Booking) -> Unit,
        onPaymentFailed: () -> Unit
    ) {
        updateDraft(paymentMethod = paymentMethod)
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPayment = true, isLoading = true, error = null) }
            delay(850L) // Brief processing feedback
            if (simulateFailure) {
                _uiState.update {
                    it.copy(
                        isProcessingPayment = false,
                        isLoading = false,
                        lastPaymentOutcome = PaymentOutcome(
                            success = false,
                            transactionRef = "TXN-FAIL-${UUID.randomUUID().toString().take(6).uppercase()}",
                            amount = expectedAmount,
                            method = paymentMethod,
                            failureReason = "Simulated demo payment declined by issuer bank. No charge was made.",
                            isDemo = true
                        )
                    )
                }
                onPaymentFailed()
                return@launch
            }
            val draft = _uiState.value.draft
            repository.createBooking(
                CreateBookingRequest(
                    vehicleId = vehicleId,
                    locationId = locationId,
                    slotId = slotId,
                    bookingDate = draft.bookingDate,
                    startTime = draft.startTime,
                    endTime = draft.endTime,
                    durationHours = draft.durationHours,
                    paymentMethod = paymentMethod
                )
            )
                .onSuccess { booking ->
                    val txnRef = booking.transactionRef ?: "TXN-DEMO-${UUID.randomUUID().toString().take(8).uppercase()}"
                    _uiState.update {
                        it.copy(
                            isProcessingPayment = false,
                            isLoading = false,
                            latestConfirmedBooking = booking,
                            activeSessionBooking = booking,
                            lastPaymentOutcome = PaymentOutcome(
                                success = true,
                                transactionRef = txnRef,
                                amount = booking.totalAmount,
                                method = paymentMethod,
                                booking = booking,
                                isDemo = true
                            ),
                            successMessage = "Booking ${booking.bookingReference} confirmed!"
                        )
                    }
                    loadBookings()
                    onPaymentSuccess(booking)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isProcessingPayment = false,
                            isLoading = false,
                            error = err.message,
                            lastPaymentOutcome = PaymentOutcome(
                                success = false,
                                transactionRef = "TXN-ERR-${UUID.randomUUID().toString().take(6).uppercase()}",
                                amount = expectedAmount,
                                method = paymentMethod,
                                failureReason = err.message ?: "Booking conflict or server error",
                                isDemo = true
                            )
                        )
                    }
                    onPaymentFailed()
                }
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
                            activeSessionBooking = active ?: it.activeSessionBooking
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

    fun cancelBooking(
        bookingId: Int,
        reason: String = "Change of plans",
        onDone: (Booking) -> Unit = {}
    ) {
        // Guard against duplicate in-flight cancellation requests for the same booking
        if (_uiState.value.cancellingBookingId == bookingId) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    cancellingBookingId = bookingId,
                    cancelError = null,
                    error = null
                )
            }
            // Never mark cancelled locally before receiving confirmed backend success
            repository.cancelBooking(bookingId, reason)
                .onSuccess { cancelled ->
                    _uiState.update { state ->
                        val updatedList = state.bookings.map { b ->
                            if (b.id == cancelled.id) cancelled else b
                        }
                        val nextActive = if (state.activeSessionBooking?.id == cancelled.id) {
                            updatedList.firstOrNull { it.status == "ACTIVE" }
                                ?: updatedList.firstOrNull { it.status == "UPCOMING" }
                        } else {
                            state.activeSessionBooking
                        }
                        state.copy(
                            isLoading = false,
                            cancellingBookingId = null,
                            bookings = updatedList,
                            activeSessionBooking = nextActive,
                            bookingToCancel = cancelled,
                            lastCancelledBooking = cancelled,
                            cancelError = null,
                            successMessage = "Reservation ${cancelled.bookingReference} cancelled."
                        )
                    }
                    loadBookings()
                    onDone(cancelled)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            cancellingBookingId = null,
                            cancelError = err.message ?: "Cancellation failed. Please try again.",
                            error = err.message
                        )
                    }
                }
        }
    }

    fun extendParkingSession(
        bookingId: Int,
        additionalMinutes: Int,
        paymentMethod: String = "UPI (Demo Checkout)",
        onSuccess: (Booking) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.extendBooking(bookingId, additionalMinutes, paymentMethod)
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            activeSessionBooking = updated,
                            successMessage = "Session extended by $additionalMinutes minutes."
                        )
                    }
                    loadBookings()
                    onSuccess(updated)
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
                            activeSessionBooking = booking,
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

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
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
