package com.example.hotelapp.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

object MoneyFormat {
    fun parseRublesToCents(value: String): Long? {
        val normalized = value.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        return runCatching {
            BigDecimal(normalized)
                .setScale(2, RoundingMode.UNNECESSARY)
                .movePointRight(2)
                .longValueExact()
        }.getOrNull()
    }

    fun formatCents(amountCents: Long): String = NumberFormat
        .getCurrencyInstance(RUSSIAN_LOCALE)
        .format(BigDecimal.valueOf(amountCents, 2))

    fun toRublesInput(amountCents: Long): String = BigDecimal.valueOf(amountCents, 2).toPlainString()

    private val RUSSIAN_LOCALE = Locale("ru", "RU")
}
