package com.example.agriapp.core.extensions

import java.text.NumberFormat
import java.util.Locale

private val KES_FORMATTER: NumberFormat =
    NumberFormat.getCurrencyInstance(Locale("en", "KE")).apply {
        maximumFractionDigits = 0
    }

fun Double.toKes(): String = KES_FORMATTER.format(this)

fun Double.toKesWithCents(): String =
    NumberFormat.getCurrencyInstance(Locale("en", "KE")).format(this)

fun Double.toDecimalString(places: Int = 2): String =
    String.format(Locale.US, "%.${places}f", this)

fun Double.toPercentString(places: Int = 1): String =
    String.format(Locale.US, "%.${places}f%%", this)