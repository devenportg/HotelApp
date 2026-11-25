package com.example.hotelapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.hotelapp.domain.model.RoomTechnicalStatus

@Entity(
    tableName = "rooms",
    foreignKeys = [
        ForeignKey(
            entity = RoomTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomTypeId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["roomNumber"], unique = true),
        Index(value = ["roomTypeId"]),
    ],
)
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomNumber: String,
    val floor: Int,
    val roomTypeId: Long,
    val technicalStatus: RoomTechnicalStatus = RoomTechnicalStatus.READY,
)
