package com.example.hotelapp.ui

import java.text.Normalizer
import java.util.Locale

/** Normalizes text typed from different keyboard layouts without losing Cyrillic matching. */
internal fun normalizeSearchText(value: String): String = value
    .trim()
    .let { Normalizer.normalize(it, Normalizer.Form.NFC) }
    .lowercase(Locale.ROOT)
    .replace('ё', 'е')

internal fun String.containsSearchQuery(query: String): Boolean {
    val normalizedQuery = normalizeSearchText(query)
    return normalizedQuery.isEmpty() || normalizeSearchText(this).contains(normalizedQuery)
}

/** Accepts natural prefixes such as "номер 102" and "тип Стандарт" in the room search. */
internal fun normalizeRoomSearchQuery(query: String): String = normalizeSearchText(query)
    .replace(ROOM_QUERY_PREFIX, "")
    .trim()

private val ROOM_QUERY_PREFIX = Regex("^(?:номер|комната|комнату|тип)\\s*")
