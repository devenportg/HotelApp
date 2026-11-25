package com.example.hotelapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.hotelapp.domain.model.ServiceOrderStatus

@Entity(
    tableName = "service_orders",
    foreignKeys = [
        ForeignKey(
            entity = BookingEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookingId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = HotelServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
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
        Index(value = ["bookingId"]),
        Index(value = ["serviceId"]),
        Index(value = ["employeeId"]),
    ],
)
data class ServiceOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val serviceId: Long,
    val employeeId: Long? = null,
    val quantity: Int,
    val unitPriceCents: Long,
    val orderedAtMillis: Long = System.currentTimeMillis(),
    val status: ServiceOrderStatus = ServiceOrderStatus.ORDERED,
)
