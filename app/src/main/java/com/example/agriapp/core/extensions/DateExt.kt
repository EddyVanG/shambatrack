package com.example.agriapp.core.extensions

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DISPLAY_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy")

private val MONTH_YEAR_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy")

fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun LocalDate.toEpochMillis(): Long =
    this.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.toDisplayDate(): String = toLocalDate().format(DISPLAY_FORMATTER)

fun Long.toMonthYear(): String = toLocalDate().format(MONTH_YEAR_FORMATTER)

fun LocalDate.toDisplayDate(): String = format(DISPLAY_FORMATTER)

fun daysBetween(from: Long, to: Long = System.currentTimeMillis()): Long {
    val d1 = from.toLocalDate()
    val d2 = to.toLocalDate()
    return java.time.temporal.ChronoUnit.DAYS.between(d1, d2)
}

fun LocalDate.isToday(): Boolean = this == LocalDate.now()

fun LocalDate.isPast(): Boolean = this.isBefore(LocalDate.now())