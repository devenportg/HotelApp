package com.example.hotelapp.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun russianSearchIsCaseInsensitiveAndTrimsSpaces() {
        assertTrue("Смирнова Анна".containsSearchQuery("  смирнова "))
        assertTrue("Комфорт".containsSearchQuery("КОМФ"))
        assertFalse("Комфорт".containsSearchQuery("Люкс"))
    }

    @Test
    fun russianEAndYoAreTreatedAsEquivalent() {
        assertTrue("Семейный".containsSearchQuery("семейный"))
        assertTrue("Ёлка".containsSearchQuery("елка"))
    }

    @Test
    fun roomSearchAcceptsNaturalPrefixes() {
        assertEquals("102", normalizeRoomSearchQuery("Номер 102"))
        assertEquals("стандарт", normalizeRoomSearchQuery("Тип Стандарт"))
        assertEquals("", normalizeRoomSearchQuery("Номер"))
        assertTrue("102".containsSearchQuery(normalizeRoomSearchQuery("Номер 102")))
    }
}
