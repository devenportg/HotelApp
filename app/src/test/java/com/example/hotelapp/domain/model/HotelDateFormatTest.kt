package com.example.hotelapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HotelDateFormatTest {
    @Test
    fun acceptsLeapDayAndRejectsImpossibleDates() {
        assertTrue(HotelDateFormat.isValidDate("2024-02-29"))
        assertFalse(HotelDateFormat.isValidDate("2026-02-29"))
        assertFalse(HotelDateFormat.isValidDate("2026-02-30"))
        assertFalse(HotelDateFormat.isValidDate("26-02-03"))
    }

    @Test
    fun requiresCheckoutAfterCheckin() {
        assertTrue(HotelDateFormat.isValidRange("2026-04-01", "2026-04-02"))
        assertFalse(HotelDateFormat.isValidRange("2026-04-02", "2026-04-02"))
        assertFalse(HotelDateFormat.isValidRange("2026-04-03", "2026-04-02"))
    }

    @Test
    fun countsNightsAcrossMonthAndLeapDay() {
        assertEquals(2L, HotelDateFormat.nightsBetween("2024-02-28", "2024-03-01"))
    }
}
