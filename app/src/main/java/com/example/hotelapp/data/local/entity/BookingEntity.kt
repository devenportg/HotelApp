package com.example.hotelapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.hotelapp.domain.model.BookingStatus

@Entity(
    tableName = "bookings",
    foreignKeys = [
        ForeignKey(
            entity = GuestEntity::class,
            parentColumns = ["id"],
            childColumns = ["guestId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["guestId"]),
        Index(value = ["roomId", "checkInDate", "checkOutDate"]),
        Index(value = ["employeeId"]),
    ],
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val guestId: Long,
    val roomId: Long,
    val employeeId: Long? = null,
    val checkInDate: String,
    val checkOutDate: String,
    val status: BookingStatus = BookingStatus.CONFIRMED,
    val nightlyRateCents: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val note: String? = null,
)
