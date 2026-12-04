package com.example.pantrypall.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Dates are handled as "epoch days" (days since 1970-01-01) so there is no time-zone
 * or clock-time confusion. In the database they are stored as ISO text (yyyy-MM-dd).
 */
object DateUtils {
    private const val MS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val c = Calendar.getInstance()
        return epochDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun epochDay(year: Int, month: Int, day: Int): Long {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        c.clear()
        c.set(year, month - 1, day)
        return Math.floorDiv(c.timeInMillis, MS_PER_DAY)
    }

    /** Returns [year, month, day] for an epoch day. */
    fun ymd(epochDay: Long): IntArray {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        c.timeInMillis = epochDay * MS_PER_DAY
        return intArrayOf(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun toIso(epochDay: Long): String {
        val (y, m, d) = ymd(epochDay).let { Triple(it[0], it[1], it[2]) }
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    /** Parses yyyy-MM-dd. Returns null if blank or not a real calendar date. */
    fun parseIso(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        val parts = text.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31 || y !in 1900..2200) return null
        val day = epochDay(y, m, d)
        val back = ymd(day)
        return if (back[0] == y && back[1] == m && back[2] == d) day else null
    }

    fun display(epochDay: Long): String {
        val f = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        f.timeZone = TimeZone.getTimeZone("UTC")
        return f.format(Date(epochDay * MS_PER_DAY))
    }
}
