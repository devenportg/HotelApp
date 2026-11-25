package com.example.hotelapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.hotelapp.data.local.entity.RoomEntity
import com.example.hotelapp.domain.model.HotelDateFormat
import com.example.hotelapp.domain.model.RoomTechnicalStatus
import kotlinx.coroutines.flow.Flow

class RoomHasActiveBookingsException : IllegalStateException("Сначала перенесите или отмените активные бронирования номера")

@Dao
abstract class RoomDao {
    @Query("SELECT * FROM rooms ORDER BY roomNumber")
    abstract fun observeAll(): Flow<List<RoomEntity>>

    @Query(
        """
        SELECT * FROM rooms AS room
        WHERE room.technicalStatus = 'READY'
          AND NOT EXISTS (
              SELECT 1 FROM bookings AS booking
              WHERE booking.roomId = room.id
                AND booking.status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN')
                AND booking.id != :excludedBookingId
                AND :checkInDate < booking.checkOutDate
                AND :checkOutDate > booking.checkInDate
          )
        ORDER BY room.roomNumber
        """,
    )
    abstract fun observeAvailable(
        checkInDate: String,
        checkOutDate: String,
        excludedBookingId: Long = 0,
    ): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms WHERE id = :id LIMIT 1")
    abstract suspend fun findById(id: Long): RoomEntity?

    @Query("SELECT COUNT(*) FROM bookings WHERE roomId = :roomId AND status IN ('REQUESTED', 'CONFIRMED', 'CHECKED_IN') AND (status = 'CHECKED_IN' OR checkOutDate >= :today)")
    protected abstract suspend fun countCurrentOrFutureBookings(roomId: Long, today: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertInternal(room: RoomEntity): Long

    @Update
    protected abstract suspend fun updateInternal(room: RoomEntity): Int

    @Transaction
    open suspend fun saveRoom(room: RoomEntity): Long {
        if (room.id != NEW_ROOM_ID && room.technicalStatus != RoomTechnicalStatus.READY) {
            if (countCurrentOrFutureBookings(room.id, HotelDateFormat.today()) > 0) {
                throw RoomHasActiveBookingsException()
            }
        }
        return if (room.id == NEW_ROOM_ID) {
            insertInternal(room)
        } else {
            check(updateInternal(room) == ONE_UPDATED_ROW) { ROOM_NOT_FOUND }
            room.id
        }
    }

    private companion object {
        const val NEW_ROOM_ID = 0L
        const val ONE_UPDATED_ROW = 1
        const val ROOM_NOT_FOUND = "Номер не найден"
    }
}
