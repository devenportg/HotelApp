package com.example.hotelapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "hotel_services",
    indices = [Index(value = ["name"], unique = true)],
)
data class HotelServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val priceCents: Long,
    val isActive: Boolean = true,
)
