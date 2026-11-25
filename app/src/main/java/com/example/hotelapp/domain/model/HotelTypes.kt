package com.example.hotelapp.domain.model

enum class RoomTechnicalStatus {
    READY,
    MAINTENANCE,
    CLOSED,
}

enum class BookingStatus {
    REQUESTED,
    CONFIRMED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED,
}

fun BookingStatus.canTransitionTo(next: BookingStatus): Boolean = when (this) {
    BookingStatus.REQUESTED -> next == BookingStatus.CONFIRMED || next == BookingStatus.CANCELLED
    BookingStatus.CONFIRMED -> next == BookingStatus.CHECKED_IN || next == BookingStatus.CANCELLED
    BookingStatus.CHECKED_IN -> next == BookingStatus.CHECKED_OUT
    BookingStatus.CHECKED_OUT, BookingStatus.CANCELLED -> false
}

enum class PaymentMethod {
    CASH,
    CARD,
    BANK_TRANSFER,
}

enum class PaymentStatus {
    COMPLETED,
    REFUNDED,
}

enum class ServiceOrderStatus {
    ORDERED,
    COMPLETED,
    CANCELLED,
}
