package com.example.hotelapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.hotelapp.data.local.entity.HotelServiceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HotelServiceDao {
    @Query("SELECT * FROM hotel_services WHERE isActive = 1 ORDER BY name COLLATE NOCASE")
    fun observeActive(): Flow<List<HotelServiceEntity>>

    @Query("SELECT * FROM hotel_services ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<HotelServiceEntity>>

    @Query("SELECT * FROM hotel_services WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): HotelServiceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(service: HotelServiceEntity): Long

    @Update
    suspend fun update(service: HotelServiceEntity): Int
}
