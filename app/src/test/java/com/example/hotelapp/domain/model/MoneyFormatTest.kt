package com.example.hotelapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun parsesRublesAndKopecksWithoutFloatingPoint() {
        assertEquals(12345L, MoneyFormat.parseRublesToCents("123.45"))
        assertEquals(12345L, MoneyFormat.parseRublesToCents("123,45"))
        assertEquals(10000L, MoneyFormat.parseRublesToCents("100"))
        assertEquals(0L, MoneyFormat.parseRublesToCents("0.00"))
    }

    @Test
    fun rejectsInvalidPrecisionAndText() {
        assertNull(MoneyFormat.parseRublesToCents("1.234"))
        assertNull(MoneyFormat.parseRublesToCents("one hundred"))
        assertNull(MoneyFormat.parseRublesToCents(""))
    }

    @Test
    fun convertsCentsBackToInputRepresentation() {
        assertEquals("123.45", MoneyFormat.toRublesInput(12345L))
    }
}
