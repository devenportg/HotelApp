package com.example.hotelapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "room_types",
    indices = [Index(value = ["name"], unique = true)],
)
data class RoomTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val capacity: Int,
    val nightlyRateCents: Long,
    val description: String,
)
