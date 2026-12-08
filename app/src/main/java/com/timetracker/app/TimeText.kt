package com.timetracker.app

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeText {
    fun clock(min: Int): String {
        val h = min / 60
        val m = min % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        val ampm = if (h < 12) "AM" else "PM"
        return "%d:%02d %s".format(h12, m, ampm)
    }

    fun duration(min: Int): String {
        val h = min / 60
        val m = min % 60
        return when {
            m == 0 -> "${h}h"
            h == 0 -> "${m}m"
            else -> "${h}h ${m}m"
        }
    }

    fun decimalHours(min: Int): String = "%.2f".format(Locale.US, min / 60.0)

    fun money(amount: Double): String = "%,.2f".format(amount)

    private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
    fun day(date: LocalDate): String = date.format(dayFmt)
}

/** The 48 half-hour slots of a day, used by the wheel pickers. */
object Slots {
    const val STEP = 30
    val labels: Array<String> = Array(24 * 60 / STEP) { TimeText.clock(it * STEP) }
    fun index(min: Int): Int = ((min + STEP / 2) / STEP).coerceIn(0, labels.size - 1)
    fun minutes(index: Int): Int = index * STEP
}
