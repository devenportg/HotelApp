package com.example.hotelapp.domain.model

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val ISO_DATE_PATTERN = "yyyy-MM-dd"
private val ISO_DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")

object HotelDateFormat {
    fun isValidDate(value: String): Boolean {
        if (!ISO_DATE_REGEX.matches(value)) return false

        val formatter = SimpleDateFormat(ISO_DATE_PATTERN, Locale.ROOT).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val position = ParsePosition(0)
        val parsedDate = formatter.parse(value, position) ?: return false

        return position.index == value.length && formatter.format(parsedDate) == value
    }

    fun isValidRange(checkInDate: String, checkOutDate: String): Boolean =
        isValidDate(checkInDate) &&
            isValidDate(checkOutDate) &&
            checkInDate < checkOutDate

    fun nightsBetween(checkInDate: String, checkOutDate: String): Long {
        require(isValidRange(checkInDate, checkOutDate))
        val formatter = SimpleDateFormat(ISO_DATE_PATTERN, Locale.ROOT).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val start = formatter.parse(checkInDate) ?: error("Некорректная дата заезда")
        val end = formatter.parse(checkOutDate) ?: error("Некорректная дата выезда")
        return TimeUnit.MILLISECONDS.toDays(end.time - start.time)
    }

    fun today(): String = formatter().format(Date())

    fun tomorrow(): String = formatter().format(
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, DAYS_IN_ONE_NIGHT)
        }.time,
    )

    private fun formatter(): SimpleDateFormat = SimpleDateFormat(ISO_DATE_PATTERN, Locale.ROOT)

    private const val DAYS_IN_ONE_NIGHT = 1
}
