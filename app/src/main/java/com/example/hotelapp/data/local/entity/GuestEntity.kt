package com.example.hotelapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "guests",
    indices = [Index(value = ["phone"], unique = true)],
)
data class GuestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val email: String? = null,
    val documentNumber: String? = null,
)
