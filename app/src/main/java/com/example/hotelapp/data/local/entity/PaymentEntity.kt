package com.example.hotelapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.hotelapp.domain.model.PaymentMethod
import com.example.hotelapp.domain.model.PaymentStatus

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = BookingEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookingId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["bookingId"]), Index(value = ["employeeId"])],
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val employeeId: Long? = null,
    val amountCents: Long,
    val paidAtMillis: Long = System.currentTimeMillis(),
    val method: PaymentMethod,
    val status: PaymentStatus = PaymentStatus.COMPLETED,
    val receiptNumber: String? = null,
)
