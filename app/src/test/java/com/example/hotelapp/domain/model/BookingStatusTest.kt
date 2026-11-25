package com.example.hotelapp.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingStatusTest {
    @Test
    fun allowsOnlyBusinessTransitions() {
        assertTrue(BookingStatus.REQUESTED.canTransitionTo(BookingStatus.CONFIRMED))
        assertTrue(BookingStatus.REQUESTED.canTransitionTo(BookingStatus.CANCELLED))
        assertTrue(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.CHECKED_IN))
        assertTrue(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.CANCELLED))
        assertTrue(BookingStatus.CHECKED_IN.canTransitionTo(BookingStatus.CHECKED_OUT))
        assertFalse(BookingStatus.CANCELLED.canTransitionTo(BookingStatus.CHECKED_IN))
        assertFalse(BookingStatus.CHECKED_OUT.canTransitionTo(BookingStatus.CANCELLED))
        assertFalse(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.REQUESTED))
    }
}
