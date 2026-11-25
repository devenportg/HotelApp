package com.example.hotelapp.ui

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hotelapp.data.local.dao.BookingCheckInTooEarlyException
import com.example.hotelapp.data.local.dao.BookingConflictException
import com.example.hotelapp.data.local.dao.InvalidBookingTransitionException
import com.example.hotelapp.data.local.dao.RoomHasActiveBookingsException
import com.example.hotelapp.data.local.dao.UnavailableRoomException
import com.example.hotelapp.data.local.database.HotelDatabaseProvider
import com.example.hotelapp.data.local.entity.BookingEntity
import com.example.hotelapp.data.local.entity.EmployeeEntity
import com.example.hotelapp.data.local.entity.GuestEntity
import com.example.hotelapp.data.local.entity.HotelServiceEntity
import com.example.hotelapp.data.local.entity.PaymentEntity
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.data.local.entity.RoomTypeEntity
import com.example.hotelapp.data.local.entity.ServiceOrderEntity
import com.example.hotelapp.data.repository.HotelRepository
import com.example.hotelapp.data.repository.PaymentExceedsBalanceException
import com.example.hotelapp.domain.model.BookingStatus
import com.example.hotelapp.domain.model.HotelDateFormat
import com.example.hotelapp.domain.model.PaymentMethod
import com.example.hotelapp.domain.model.PaymentStatus
import com.example.hotelapp.domain.model.ServiceOrderStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HotelViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HotelRepository(HotelDatabaseProvider.get(application))

    val rooms: StateFlow<List<RoomEntity>> = repository.rooms.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )
    val roomTypes: StateFlow<List<RoomTypeEntity>> = repository.roomTypes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )
    val guests: StateFlow<List<GuestEntity>> = repository.guests.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )
    val employees: StateFlow<List<EmployeeEntity>> = repository.employees.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )
    val services: StateFlow<List<HotelServiceEntity>> = repository.services.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )
    val bookings: StateFlow<List<BookingEntity>> = repository.bookings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    private val _message = MutableStateFlow<HotelUiMessage?>(null)
    val message: StateFlow<HotelUiMessage?> = _message.asStateFlow()

    fun saveGuest(fullName: String, phone: String, email: String, existingGuest: GuestEntity?) {
        val normalizedName = fullName.trim()
        val normalizedPhone = phone.trim()
        val normalizedEmail = email.trim().ifEmpty { null }
        if (normalizedName.isBlank() || normalizedPhone.isBlank()) {
            _message.value = HotelUiMessage.REQUIRED_GUEST_FIELDS
            return
        }
        runOperation(HotelUiMessage.GUEST_SAVED, onFailure = { error ->
            if (error is SQLiteException) HotelUiMessage.GUEST_PHONE_ALREADY_EXISTS
            else HotelUiMessage.GENERAL_DATABASE_ERROR
        }) {
            repository.saveGuest(
                GuestEntity(
                    id = existingGuest?.id ?: NEW_ENTITY_ID,
                    fullName = normalizedName,
                    phone = normalizedPhone,
                    email = normalizedEmail,
                    documentNumber = existingGuest?.documentNumber,
                ),
            )
        }
    }

    fun deleteGuest(guest: GuestEntity) {
        runOperation(HotelUiMessage.GUEST_DELETED, onFailure = { error ->
            if (error is SQLiteException) HotelUiMessage.GUEST_HAS_BOOKINGS
            else HotelUiMessage.GENERAL_DATABASE_ERROR
        }) { repository.deleteGuest(guest) }
    }

    fun saveRoom(room: RoomEntity) {
        if (room.roomNumber.isBlank() || room.floor < 0) {
            _message.value = HotelUiMessage.INVALID_FORM
            return
        }
        runOperation(HotelUiMessage.ROOM_SAVED, onFailure = { error ->
            when (error) {
                is RoomHasActiveBookingsException -> HotelUiMessage.ROOM_HAS_ACTIVE_BOOKINGS
                is SQLiteException -> HotelUiMessage.ROOM_ALREADY_EXISTS
                else -> HotelUiMessage.GENERAL_DATABASE_ERROR
            }
        }) { repository.saveRoom(room) }
    }

    fun saveRoomType(roomType: RoomTypeEntity) {
        if (roomType.name.isBlank() || roomType.capacity <= 0 || roomType.nightlyRateCents < 0) {
            _message.value = HotelUiMessage.INVALID_FORM
            return
        }
        runOperation(HotelUiMessage.ROOM_TYPE_SAVED, onFailure = { error ->
            if (error is SQLiteException) HotelUiMessage.ROOM_TYPE_NAME_EXISTS
            else HotelUiMessage.GENERAL_DATABASE_ERROR
        }) { repository.saveRoomType(roomType) }
    }

    fun saveEmployee(employee: EmployeeEntity) {
        if (employee.fullName.isBlank() || employee.jobTitle.isBlank()) {
            _message.value = HotelUiMessage.INVALID_FORM
            return
        }
        runOperation(HotelUiMessage.EMPLOYEE_SAVED) { repository.saveEmployee(employee) }
    }

    fun saveService(service: HotelServiceEntity) {
        if (service.name.isBlank() || service.priceCents < 0) {
            _message.value = HotelUiMessage.INVALID_FORM
            return
        }
        runOperation(HotelUiMessage.SERVICE_SAVED, onFailure = { error ->
            if (error is SQLiteException) HotelUiMessage.SERVICE_NAME_EXISTS
            else HotelUiMessage.GENERAL_DATABASE_ERROR
        }) { repository.saveService(service) }
    }

    fun availableRooms(
        checkInDate: String,
        checkOutDate: String,
        excludedBookingId: Long = NEW_ENTITY_ID,
    ): Flow<List<RoomEntity>> = repository.findAvailableRooms(
        checkInDate = checkInDate,
        checkOutDate = checkOutDate,
        excludedBookingId = excludedBookingId,
    )

    fun saveBooking(booking: BookingEntity) {
        if (!HotelDateFormat.isValidRange(booking.checkInDate, booking.checkOutDate)) {
            _message.value = HotelUiMessage.INVALID_BOOKING_DATES
            return
        }
        runOperation(HotelUiMessage.BOOKING_SAVED, onFailure = { error ->
            when (error) {
                is BookingConflictException, is SQLiteException -> HotelUiMessage.BOOKING_CONFLICT
                is UnavailableRoomException -> HotelUiMessage.BOOKING_ROOM_UNAVAILABLE
                else -> HotelUiMessage.GENERAL_DATABASE_ERROR
            }
        }) { repository.saveBooking(booking) }
    }

    fun changeBookingStatus(bookingId: Long, status: BookingStatus) {
        runOperation(HotelUiMessage.BOOKING_STATUS_UPDATED, onFailure = { error ->
            when (error) {
                is BookingCheckInTooEarlyException -> HotelUiMessage.BOOKING_CHECK_IN_TOO_EARLY
                is InvalidBookingTransitionException -> HotelUiMessage.INVALID_BOOKING_TRANSITION
                is SQLiteException -> HotelUiMessage.BOOKING_CONFLICT
                else -> HotelUiMessage.GENERAL_DATABASE_ERROR
            }
        }) { repository.changeBookingStatus(bookingId, status) }
    }

    fun addPayment(bookingId: Long, amountCents: Long, method: PaymentMethod) {
        if (amountCents <= 0) {
            _message.value = HotelUiMessage.INVALID_FORM
            return
        }
        runOperation(HotelUiMessage.PAYMENT_SAVED, onFailure = { error ->
            when (error) {
                is PaymentExceedsBalanceException -> HotelUiMessage.PAYMENT_EXCEEDS_BALANCE
                else -> HotelUiMessage.GENERAL_DATABASE_ERROR
            }
        }) {
            repository.addPayment(PaymentEntity(bookingId = bookingId, amountCents = amountCents, method = method))
        }
    }

    fun refundPayment(paymentId: Long) {
        runOperation(HotelUiMessage.PAYMENT_REFUNDED) { repository.refundPayment(paymentId) }
    }

    fun addServiceOrder(bookingId: Long, serviceId: Long, quantity: Int) {
        if (quantity <= 0) {
            _message.value = HotelUiMessage.INVALID_FORM
            return
        }
        runOperation(HotelUiMessage.SERVICE_ORDER_SAVED) {
            repository.addServiceOrder(
                ServiceOrderEntity(
                    bookingId = bookingId,
                    serviceId = serviceId,
                    quantity = quantity,
                    unitPriceCents = 0,
                ),
            )
        }
    }

    fun changeServiceOrderStatus(orderId: Long, status: ServiceOrderStatus) {
        runOperation(HotelUiMessage.SERVICE_ORDER_SAVED) {
            repository.changeServiceOrderStatus(orderId, status)
        }
    }

    fun paymentsForBooking(bookingId: Long): Flow<List<PaymentEntity>> =
        repository.paymentsForBooking(bookingId)

    fun serviceOrdersForBooking(bookingId: Long): Flow<List<ServiceOrderEntity>> =
        repository.serviceOrdersForBooking(bookingId)

    fun clearMessage() {
        _message.value = null
    }

    private fun runOperation(
        success: HotelUiMessage,
        onFailure: (Throwable) -> HotelUiMessage = { HotelUiMessage.GENERAL_DATABASE_ERROR },
        operation: suspend () -> Any?,
    ) {
        viewModelScope.launch {
            try {
                operation()
                _message.value = success
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _message.value = onFailure(error)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val NEW_ENTITY_ID = 0L
    }
}
