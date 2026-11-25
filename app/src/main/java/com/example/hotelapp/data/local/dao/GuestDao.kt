package com.example.hotelapp.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.hotelapp.data.local.entity.GuestEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GuestDao {
    @Query("SELECT * FROM guests ORDER BY fullName COLLATE NOCASE")
    fun observeAll(): Flow<List<GuestEntity>>

    @Query(
        """
        SELECT * FROM guests
        WHERE fullName LIKE '%' || :query || '%'
           OR phone LIKE '%' || :query || '%'
        ORDER BY fullName COLLATE NOCASE
        """,
    )
    fun search(query: String): Flow<List<GuestEntity>>

    @Query("SELECT * FROM guests WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): GuestEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(guest: GuestEntity): Long

    @Update
    suspend fun update(guest: GuestEntity): Int

    @Delete
    suspend fun delete(guest: GuestEntity): Int
}
