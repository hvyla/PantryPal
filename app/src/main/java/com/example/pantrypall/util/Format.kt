package com.example.pantrypall.util

import java.util.Locale

object Format {
    /** 2.0 -> "2", 1.5 -> "1.5", 0.333 -> "0.33" */
    fun qty(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

    /** Accepts "2", "2.5" and "2,5". Returns null for blank, negative-looking or non-numeric text. */
    fun parseNumber(text: String?): Double? {
        val v = text?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: return null
        return if (v.isNaN() || v.isInfinite()) null else v
    }
}
