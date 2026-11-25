package com.example.hotelapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.hotelapp.data.local.entity.RoomTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomTypeDao {
    @Query("SELECT * FROM room_types ORDER BY nightlyRateCents, name")
    fun observeAll(): Flow<List<RoomTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(roomType: RoomTypeEntity): Long

    @Update
    suspend fun update(roomType: RoomTypeEntity): Int
}
