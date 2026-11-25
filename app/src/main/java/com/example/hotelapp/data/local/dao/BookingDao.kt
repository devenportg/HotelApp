package com.example.hotelapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.hotelapp.data.local.entity.BookingEntity
import com.example.hotelapp.domain.model.BookingStatus
import com.example.hotelapp.domain.model.HotelDateFormat
import com.example.hotelapp.domain.model.canTransitionTo
import kotlinx.coroutines.flow.Flow

class BookingConflictException : IllegalStateException("Номер уже забронирован на эти даты")
class InvalidBookingTransitionException : IllegalStateException("Недопустимый переход статуса брони")
class BookingCheckInTooEarlyException : IllegalStateException("Дата заезда ещё не наступила")
class UnavailableRoomException : IllegalStateException("Номер не готов к заселению")

@Dao
abstract class BookingDao {
    @Query("SELECT * FROM bookings ORDER BY checkInDate DESC, id DESC")
    abstract fun observeAll(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    abstract suspend fun findById(id: Long): BookingEntity?

    @Query("SELECT technicalStatus FROM rooms WHERE id = :roomId LIMIT 1")
    protected abstract suspend fun findRoomStatus(roomId: Long): String?

    @Query(
        """
        SELECT COUNT(*) FROM bookings
        WHERE roomId = :roomId
          AND id != :excludedBookingId
          AND status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
          AND :checkInDate < checkOutDate
          AND :checkOutDate > checkInDate
        """,
    )
    protected abstract suspend fun countOverlaps(
        roomId: Long,
        checkInDate: String,
        checkOutDate: String,
        excludedBookingId: Long,
    ): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertInternal(booking: BookingEntity): Long

    @Update
    protected abstract suspend fun updateInternal(booking: BookingEntity): Int

    @Query("UPDATE bookings SET status = :status WHERE id = :bookingId")
    protected abstract suspend fun updateStatusInternal(bookingId: Long, status: BookingStatus): Int

    @Transaction
    open suspend fun transitionStatus(bookingId: Long, status: BookingStatus) {
        val booking = findById(bookingId) ?: error("Бронирование не найдено")
        if (!booking.status.canTransitionTo(status)) throw InvalidBookingTransitionException()
        if (status == BookingStatus.CHECKED_IN && HotelDateFormat.today() < booking.checkInDate) {
            throw BookingCheckInTooEarlyException()
        }
        check(updateStatusInternal(bookingId, status) == UPDATED_ROW_COUNT) {
            "Бронирование не найдено"
        }
    }

    @Transaction
    open suspend fun saveWithoutOverlap(booking: BookingEntity): Long {
        require(booking.checkInDate < booking.checkOutDate) {
            "Дата выезда должна быть позже даты заезда"
        }
        if (booking.status in ACTIVE_STATUSES && findRoomStatus(booking.roomId) != READY_ROOM_STATUS) {
            throw UnavailableRoomException()
        }

        val overlaps = countOverlaps(
            roomId = booking.roomId,
            checkInDate = booking.checkInDate,
            checkOutDate = booking.checkOutDate,
            excludedBookingId = booking.id,
        )
        if (overlaps > 0 && booking.status in ACTIVE_STATUSES) {
            throw BookingConflictException()
        }

        return if (booking.id == NEW_BOOKING_ID) {
            insertInternal(booking)
        } else {
            check(updateInternal(booking) == UPDATED_ROW_COUNT) {
                "Бронирование не найдено"
            }
            booking.id
        }
    }

    private companion object {
        const val NEW_BOOKING_ID = 0L
        const val UPDATED_ROW_COUNT = 1
        const val READY_ROOM_STATUS = "READY"
        val ACTIVE_STATUSES = setOf(
            BookingStatus.REQUESTED,
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN,
        )
    }
}
