package com.example.hotelapp.ui

import com.example.hotelapp.R

enum class HotelUiMessage {
    REQUIRED_GUEST_FIELDS,
    GUEST_SAVED,
    GUEST_PHONE_ALREADY_EXISTS,
    GUEST_DELETED,
    GUEST_HAS_BOOKINGS,
    BOOKING_SAVED,
    BOOKING_CONFLICT,
    BOOKING_ROOM_UNAVAILABLE,
    INVALID_BOOKING_DATES,
    BOOKING_STATUS_UPDATED,
    INVALID_BOOKING_TRANSITION,
    BOOKING_CHECK_IN_TOO_EARLY,
    ROOM_SAVED,
    ROOM_ALREADY_EXISTS,
    ROOM_HAS_ACTIVE_BOOKINGS,
    ROOM_TYPE_SAVED,
    ROOM_TYPE_NAME_EXISTS,
    EMPLOYEE_SAVED,
    SERVICE_SAVED,
    SERVICE_NAME_EXISTS,
    PAYMENT_SAVED,
    PAYMENT_EXCEEDS_BALANCE,
    PAYMENT_REFUNDED,
    SERVICE_ORDER_SAVED,
    INVALID_FORM,
    GENERAL_DATABASE_ERROR,
}

internal fun hotelUiMessageResource(message: HotelUiMessage): Int = when (message) {
    HotelUiMessage.REQUIRED_GUEST_FIELDS -> R.string.guest_required_fields
    HotelUiMessage.GUEST_SAVED -> R.string.guest_saved
    HotelUiMessage.GUEST_PHONE_ALREADY_EXISTS -> R.string.guest_phone_exists
    HotelUiMessage.GUEST_DELETED -> R.string.guest_deleted
    HotelUiMessage.GUEST_HAS_BOOKINGS -> R.string.guest_has_bookings
    HotelUiMessage.BOOKING_SAVED -> R.string.booking_saved
    HotelUiMessage.BOOKING_CONFLICT -> R.string.booking_conflict
    HotelUiMessage.BOOKING_ROOM_UNAVAILABLE -> R.string.booking_room_unavailable
    HotelUiMessage.INVALID_BOOKING_DATES -> R.string.booking_invalid_dates
    HotelUiMessage.BOOKING_STATUS_UPDATED -> R.string.booking_status_updated
    HotelUiMessage.INVALID_BOOKING_TRANSITION -> R.string.booking_invalid_transition
    HotelUiMessage.BOOKING_CHECK_IN_TOO_EARLY -> R.string.booking_check_in_too_early
    HotelUiMessage.ROOM_SAVED -> R.string.room_saved
    HotelUiMessage.ROOM_ALREADY_EXISTS -> R.string.room_already_exists
    HotelUiMessage.ROOM_HAS_ACTIVE_BOOKINGS -> R.string.room_has_active_bookings
    HotelUiMessage.ROOM_TYPE_SAVED -> R.string.room_type_saved
    HotelUiMessage.ROOM_TYPE_NAME_EXISTS -> R.string.room_type_name_exists
    HotelUiMessage.EMPLOYEE_SAVED -> R.string.employee_saved
    HotelUiMessage.SERVICE_SAVED -> R.string.service_saved
    HotelUiMessage.SERVICE_NAME_EXISTS -> R.string.service_name_exists
    HotelUiMessage.PAYMENT_SAVED -> R.string.payment_saved
    HotelUiMessage.PAYMENT_EXCEEDS_BALANCE -> R.string.payment_exceeds_balance
    HotelUiMessage.PAYMENT_REFUNDED -> R.string.payment_refunded
    HotelUiMessage.SERVICE_ORDER_SAVED -> R.string.service_order_saved
    HotelUiMessage.INVALID_FORM -> R.string.invalid_form
    HotelUiMessage.GENERAL_DATABASE_ERROR -> R.string.database_error
}
