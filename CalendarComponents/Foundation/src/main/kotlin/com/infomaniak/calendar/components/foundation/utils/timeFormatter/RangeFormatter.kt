/*
 * Infomaniak Calendar - Android
 * Copyright (C) 2026 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.infomaniak.calendar.components.foundation.utils.timeFormatter

import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import androidx.compose.runtime.Composable
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.foundation.state.rememberCurrentYear
import com.infomaniak.core.common.utils.today
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import java.text.FieldPosition
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Instant
import android.icu.util.TimeZone as IcuTimeZone

private const val RANGE_SEPARATOR = " - "

//region Exposed formatting methods
/** `08:00 - 09:00`. Only for single day time ranges */
@Composable
fun formatTimeRange(start: Instant, end: Instant, timeZone: TimeZone = LocalTimeZone.current): String {
    return formatTimeRange(start, end, currentLocale(), timeZone, isUsing24HourFormat())
}

/** `Wednesday, May 20, 08:00 - 09:00`, repeating the date on the end when the range spans several days. */
@Composable
fun formatDateTimeRange(
    start: LocalDateTime,
    end: LocalDateTime,
    timeZone: TimeZone = LocalTimeZone.current,
    currentYear: Int = Clock.today(timeZone).year,
): String = formatDateTimeRange(start, end, currentLocale(), isUsing24HourFormat(), currentYear)

/**
 * `Wednesday, May 20, 08:00 - 09:00 (GMT+2)`, dropping the date when the range is on a single day, and repeating the offset on
 * each bound when the two differ. Differs from [formatDateTimeRange] as it will drop the day of week and month/day if [start]
 * and [end] are on the same day.
 */
@Composable
fun formatDateTimeRangeWithZone(
    start: LocalDateTime,
    startUtcOffset: UtcOffset,
    end: LocalDateTime,
    endUtcOffset: UtcOffset,
    timeZone: TimeZone = LocalTimeZone.current,
    currentYear: Int = Clock.today(timeZone).year,
): String = formatDateTimeRangeWithZone(
    start = start,
    startUtcOffset = startUtcOffset,
    end = end,
    endUtcOffset = endUtcOffset,
    locale = currentLocale(),
    use24HourFormat = isUsing24HourFormat(),
    currentYear = currentYear,
)

/**
 * `December 21–27`, `November 30 – December 6`, or `December 28, 2026 – January 3, 2027` as soon as a bound leaves
 * [currentYear]. Both are inclusive.
 */
@Composable
fun formatDayAndFullMonthRange(
    startDate: LocalDate,
    endDate: LocalDate,
    currentYear: Int = rememberCurrentYear().value,
): String = formatDayAndFullMonthRange(startDate, endDate, currentLocale(), currentYear)

/**
 * `10:30 - 11:30` when on [today], `Nov 20, 10:30 - 11:30` on another day, or `Nov 19, 10:30 - Nov 20, 11:30` over several days.
 * Not Composable, for callers outside of a composition such as notifications.
 */
fun formatShortDateTimeRange(
    start: LocalDateTime,
    end: LocalDateTime,
    locale: Locale,
    use24HourFormat: Boolean,
    today: LocalDate,
): String {
    val startTime = start.time.formatTime(locale, use24HourFormat)
    val endTime = end.time.formatTime(locale, use24HourFormat)

    fun LocalDateTime.withShortDate(formattedTime: String): String {
        return joinDateAndTime(date.formatShortDate(locale, today.year), formattedTime, locale)
    }

    return when {
        start.date != end.date -> joinRange(start.withShortDate(startTime), end.withShortDate(endTime))
        start.date == today -> joinRange(startTime, endTime)
        else -> joinRange(start.withShortDate(startTime), endTime)
    }
}

/**
 * `Nov 20`, or `Nov 19 - Nov 20` when the inclusive [endDate] differs from [startDate].
 * Not Composable, for callers outside of a composition such as notifications.
 */
fun formatShortDateRange(startDate: LocalDate, endDate: LocalDate, locale: Locale, currentYear: Int): String {
    val formattedStart = startDate.formatShortDate(locale, currentYear)

    return if (startDate == endDate) formattedStart else joinRange(formattedStart, endDate.formatShortDate(locale, currentYear))
}

/**
 * An event's timing as notifications and the next event widget show it: [allDayText] for an all-day event lasting
 * only [today], `Nov 19 - Nov 20` for another all-day one, otherwise [formatShortDateTimeRange]'s `10:30 - 11:30`.
 * Not Composable, for callers outside of a composition such as notifications.
 */
fun formatTimingText(
    start: LocalDateTime,
    end: LocalDateTime,
    allDayDates: LocalDateRange?,
    allDayText: String,
    locale: Locale,
    use24HourFormat: Boolean,
    today: LocalDate,
): String {
    if (allDayDates == null) return formatShortDateTimeRange(start, end, locale, use24HourFormat, today)

    val firstDay = allDayDates.start
    if (firstDay == allDayDates.endInclusive && firstDay == today) return allDayText
    return formatShortDateRange(firstDay, allDayDates.endInclusive, locale, today.year)
}

/**
 * An event's timing under a line already giving its first day, as in an invitation notification: [allDayText] for a single
 * all-day day, `Dec 21 - Dec 23` for a longer all-day event, `09:45 - 10:45` for a timed one, or `Dec 21, 09:45 - Dec 22, 02:00`
 * over several days. Not Composable, for callers outside of a composition such as notifications.
 */
fun formatTimingUnderDate(
    start: LocalDateTime,
    end: LocalDateTime,
    allDayDates: LocalDateRange?,
    allDayText: String,
    locale: Locale,
    use24HourFormat: Boolean,
    currentYear: Int,
): String {
    if (allDayDates != null) {
        val firstDay = allDayDates.start
        val lastDay = allDayDates.endInclusive
        return if (firstDay == lastDay) allDayText else formatShortDateRange(firstDay, lastDay, locale, currentYear)
    }

    val startTime = start.time.formatTime(locale, use24HourFormat)
    val endTime = end.time.formatTime(locale, use24HourFormat)
    if (start.date == end.date) return joinRange(startTime, endTime)

    fun LocalDateTime.withShortDate(formattedTime: String): String {
        return joinDateAndTime(date.formatShortDate(locale, currentYear), formattedTime, locale)
    }

    return joinRange(start.withShortDate(startTime), end.withShortDate(endTime))
}
//endregion

//region Underlying testable logic
internal fun formatTimeRange(
    start: Instant,
    end: Instant,
    locale: Locale,
    timeZone: TimeZone,
    use24HourFormat: Boolean,
): String {
    val formattedStart = start.toLocalDateTime(timeZone).time.formatTime(locale, use24HourFormat)
    val formattedEnd = end.toLocalDateTime(timeZone).time.formatTime(locale, use24HourFormat)

    return joinRange(formattedStart, formattedEnd)
}

internal fun formatDateTimeRange(
    start: LocalDateTime,
    end: LocalDateTime,
    locale: Locale,
    use24HourFormat: Boolean,
    currentYear: Int,
): String = assembleDateTimeRange(
    start = start,
    end = end,
    formattedStartTime = start.time.formatTime(locale, use24HourFormat),
    formattedEndTime = end.time.formatTime(locale, use24HourFormat),
    locale = locale,
    currentYear = currentYear,
)

internal fun formatDateTimeRangeWithZone(
    start: LocalDateTime,
    startUtcOffset: UtcOffset,
    end: LocalDateTime,
    endUtcOffset: UtcOffset,
    locale: Locale,
    use24HourFormat: Boolean,
    currentYear: Int,
): String {
    val startTime = start.time.formatTime(locale, use24HourFormat)
    val endTime = end.time.formatTime(locale, use24HourFormat)
    val startOffset = start.formatZoneOffset(startUtcOffset, locale)
    val endOffset = end.formatZoneOffset(endUtcOffset, locale)

    val isSingleDay = start.date == end.date
    val showSingleUtcOffset = isSingleDay && startOffset == endOffset

    fun assembleDateTimeRangeWithZone(formattedStartTime: String, formattedEndTime: String): String = if (isSingleDay) {
        joinRange(formattedStartTime, formattedEndTime)
    } else {
        assembleDateTimeRange(start, end, formattedStartTime, formattedEndTime, locale, currentYear)
    }

    return if (showSingleUtcOffset) {
        assembleDateTimeRangeWithZone(formattedStartTime = startTime, formattedEndTime = endTime).withOffset(startOffset)
    } else {
        assembleDateTimeRangeWithZone(
            formattedStartTime = startTime.withOffset(startOffset),
            formattedEndTime = endTime.withOffset(endOffset),
        )
    }
}

/** Only add the whole "date" information to the end date if it's different from the start date */
private fun assembleDateTimeRange(
    start: LocalDateTime,
    end: LocalDateTime,
    formattedStartTime: String,
    formattedEndTime: String,
    locale: Locale,
    currentYear: Int,
): String {
    val formattedStart = joinDateAndTime(start.date.formatFullDate(locale, currentYear), formattedStartTime, locale)
    val formattedEnd = if (start.date == end.date) {
        formattedEndTime
    } else {
        joinDateAndTime(end.date.formatFullDate(locale, currentYear), formattedEndTime, locale)
    }

    return joinRange(formattedStart, formattedEnd)
}

internal fun formatDateRange(startDate: LocalDate, endDate: LocalDate, locale: Locale, currentYear: Int): String {
    val formattedStart = startDate.formatFullDate(locale, currentYear)

    return if (startDate == endDate) {
        formattedStart
    } else {
        joinRange(formattedStart, endDate.formatFullDate(locale, currentYear))
    }
}

internal fun formatDayAndFullMonthRange(startDate: LocalDate, endDate: LocalDate, locale: Locale, currentYear: Int): String {
    val isInCurrentYear = startDate.year == currentYear && endDate.year == currentYear
    val skeleton = if (isInCurrentYear) DAY_AND_FULL_MONTH_SKELETON else DAY_AND_FULL_MONTH_WITH_YEAR_SKELETON

    return DateIntervalFormat.getInstance(skeleton, locale)
        .apply { timeZone = IcuTimeZone.GMT_ZONE }
        .format(DateInterval(startDate.utcMillis(), endDate.utcMillis()), StringBuffer(), FieldPosition(0))
        .toString()
        .titlecaseFirstChar(locale)
}
//endregion

private fun joinRange(start: String, end: String) = start + RANGE_SEPARATOR + end

private fun LocalDate.utcMillis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

internal fun String.withOffset(offset: String) = "$this ($offset)"
