package com.example.hotelapp.data.local.database

import androidx.room.TypeConverter
import com.example.hotelapp.domain.model.BookingStatus
import com.example.hotelapp.domain.model.PaymentMethod
import com.example.hotelapp.domain.model.PaymentStatus
import com.example.hotelapp.domain.model.RoomTechnicalStatus
import com.example.hotelapp.domain.model.ServiceOrderStatus

class HotelConverters {
    @TypeConverter
    fun roomTechnicalStatusFromString(value: String): RoomTechnicalStatus =
        RoomTechnicalStatus.valueOf(value)

    @TypeConverter
    fun roomTechnicalStatusToString(value: RoomTechnicalStatus): String = value.name

    @TypeConverter
    fun bookingStatusFromString(value: String): BookingStatus = BookingStatus.valueOf(value)

    @TypeConverter
    fun bookingStatusToString(value: BookingStatus): String = value.name

    @TypeConverter
    fun paymentMethodFromString(value: String): PaymentMethod = PaymentMethod.valueOf(value)

    @TypeConverter
    fun paymentMethodToString(value: PaymentMethod): String = value.name

    @TypeConverter
    fun paymentStatusFromString(value: String): PaymentStatus = PaymentStatus.valueOf(value)

    @TypeConverter
    fun paymentStatusToString(value: PaymentStatus): String = value.name

    @TypeConverter
    fun serviceOrderStatusFromString(value: String): ServiceOrderStatus =
        ServiceOrderStatus.valueOf(value)

    @TypeConverter
    fun serviceOrderStatusToString(value: ServiceOrderStatus): String = value.name
}
