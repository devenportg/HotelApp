package com.example.hotelapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.hotelapp.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE bookingId = :bookingId ORDER BY paidAtMillis DESC")
    fun observeForBooking(bookingId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE id = :paymentId LIMIT 1")
    suspend fun findById(paymentId: Long): PaymentEntity?

    @Query("SELECT COALESCE(SUM(amountCents), 0) FROM payments WHERE bookingId = :bookingId AND status = 'COMPLETED'")
    suspend fun totalCompletedCents(bookingId: Long): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentEntity): Long

    @Update
    suspend fun update(payment: PaymentEntity): Int

    @Query("UPDATE payments SET status = :status WHERE id = :paymentId")
    suspend fun updateStatus(paymentId: Long, status: com.example.hotelapp.domain.model.PaymentStatus): Int
}
