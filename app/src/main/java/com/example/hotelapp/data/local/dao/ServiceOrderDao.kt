package com.example.hotelapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.hotelapp.data.local.entity.ServiceOrderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceOrderDao {
    @Query("SELECT * FROM service_orders WHERE bookingId = :bookingId ORDER BY orderedAtMillis DESC")
    fun observeForBooking(bookingId: Long): Flow<List<ServiceOrderEntity>>

    @Query("SELECT COALESCE(SUM(quantity * unitPriceCents), 0) FROM service_orders WHERE bookingId = :bookingId AND status != 'CANCELLED'")
    suspend fun totalActiveChargesCents(bookingId: Long): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(order: ServiceOrderEntity): Long

    @Update
    suspend fun update(order: ServiceOrderEntity): Int

    @Query("UPDATE service_orders SET status = :status WHERE id = :orderId")
    suspend fun updateStatus(orderId: Long, status: com.example.hotelapp.domain.model.ServiceOrderStatus): Int
}
