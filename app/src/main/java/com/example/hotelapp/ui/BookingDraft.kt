package com.example.hotelapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hotelapp.data.local.entity.BookingEntity
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.data.local.entity.RoomTypeEntity
import com.example.hotelapp.domain.model.BookingStatus
import com.example.hotelapp.domain.model.HotelDateFormat
import kotlinx.coroutines.flow.flowOf

internal data class BookingFormState(
    val guestId: Long?,
    val roomId: Long?,
    val checkInDate: String,
    val checkOutDate: String,
    val isDateRangeValid: Boolean,
    val roomOptions: List<RoomEntity>,
    val nightlyRateCents: Long?,
)

internal data class BookingFormActions(
    val onGuestSelected: (Long) -> Unit,
    val onRoomSelected: (Long) -> Unit,
    val onCheckInChanged: (String) -> Unit,
    val onCheckOutChanged: (String) -> Unit,
)

@Composable
internal fun rememberBookingForm(
    booking: BookingEntity?,
    rooms: List<RoomEntity>,
    roomTypes: List<RoomTypeEntity>,
    viewModel: HotelViewModel,
): Pair<BookingFormState, BookingFormActions> {
    var guestId by rememberSaveable(booking?.id) { mutableStateOf(booking?.guestId) }
    var roomId by rememberSaveable(booking?.id) { mutableStateOf(booking?.roomId) }
    var checkInDate by rememberSaveable(booking?.id) {
        mutableStateOf(booking?.checkInDate ?: HotelDateFormat.today())
    }
    var checkOutDate by rememberSaveable(booking?.id) {
        mutableStateOf(booking?.checkOutDate ?: HotelDateFormat.tomorrow())
    }

    val datesValid = HotelDateFormat.isValidRange(checkInDate, checkOutDate)
    val availableRoomsFlow = remember(checkInDate, checkOutDate, booking?.id) {
        if (datesValid) {
            viewModel.availableRooms(
                checkInDate = checkInDate,
                checkOutDate = checkOutDate,
                excludedBookingId = booking?.id ?: NEW_BOOKING_ID,
            )
        } else {
            flowOf<List<RoomEntity>>(emptyList())
        }
    }
    val availableRooms by availableRoomsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentRoom = rooms.firstOrNull { it.id == booking?.roomId }
    val roomOptions = (availableRooms + listOfNotNull(currentRoom)).distinctBy(RoomEntity::id)
    val roomTypesById = remember(roomTypes) { roomTypes.associateBy(RoomTypeEntity::id) }
    val selectedRoom = roomOptions.firstOrNull { it.id == roomId }
    val nightlyRate = selectedRoom?.let { roomTypesById[it.roomTypeId]?.nightlyRateCents }

    val state = BookingFormState(
        guestId = guestId,
        roomId = roomId,
        checkInDate = checkInDate,
        checkOutDate = checkOutDate,
        isDateRangeValid = datesValid,
        roomOptions = roomOptions,
        nightlyRateCents = nightlyRate,
    )
    val actions = BookingFormActions(
        onGuestSelected = { guestId = it },
        onRoomSelected = { roomId = it },
        onCheckInChanged = { checkInDate = it },
        onCheckOutChanged = { checkOutDate = it },
    )
    return state to actions
}

internal fun createBookingFromForm(
    existingBooking: BookingEntity?,
    form: BookingFormState,
): BookingEntity? {
    val guestId = form.guestId ?: return null
    val roomId = form.roomId ?: return null
    val nightlyRate = form.nightlyRateCents ?: existingBooking?.nightlyRateCents ?: return null

    return BookingEntity(
        id = existingBooking?.id ?: NEW_BOOKING_ID,
        guestId = guestId,
        roomId = roomId,
        employeeId = existingBooking?.employeeId,
        checkInDate = form.checkInDate,
        checkOutDate = form.checkOutDate,
        status = existingBooking?.status ?: BookingStatus.CONFIRMED,
        nightlyRateCents = nightlyRate,
        createdAtMillis = existingBooking?.createdAtMillis ?: System.currentTimeMillis(),
        note = existingBooking?.note,
    )
}

private const val NEW_BOOKING_ID = 0L
