package org.example.expense_tracker.domain.util

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Simple (start..end inclusive) date range. */
data class DateRange(val start: LocalDate, val end: LocalDate) {
    val days: Int get() = (end.toEpochDays() - start.toEpochDays()).toInt() + 1
}

object Dates {
    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    fun startOfMonth(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

    fun monthRange(anyDayInMonth: LocalDate): DateRange {
        val start = startOfMonth(anyDayInMonth)
        val end = start.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        return DateRange(start, end)
    }

    fun weekRange(anyDay: LocalDate): DateRange {
        val offset = anyDay.dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal
        val start = anyDay.minus(offset, DateTimeUnit.DAY)
        return DateRange(start, start.plus(6, DateTimeUnit.DAY))
    }

    fun yearRange(anyDay: LocalDate): DateRange =
        DateRange(LocalDate(anyDay.year, 1, 1), LocalDate(anyDay.year, 12, 31))

    fun monthName(month: Month, short: Boolean = false): String {
        val full = month.name.lowercase().replaceFirstChar { it.uppercase() }
        return if (short) full.take(3) else full
    }

    fun dayName(day: DayOfWeek, short: Boolean = true): String {
        val full = day.name.lowercase().replaceFirstChar { it.uppercase() }
        return if (short) full.take(3) else full
    }

    /** "28 Nov 2026" */
    fun format(date: LocalDate): String = "${date.day} ${monthName(date.month, true)} ${date.year}"

    /** "Today", "Yesterday" or "28 Nov 2026". */
    fun relative(date: LocalDate, today: LocalDate = today()): String = when (date) {
        today -> "Today"
        today.minus(1, DateTimeUnit.DAY) -> "Yesterday"
        else -> format(date)
    }

    fun monthNumber(date: LocalDate): Int = date.month.number
}
