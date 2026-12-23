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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.core.common.utils.SECONDS_IN_A_DAY
import com.infomaniak.core.common.utils.today
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toLocalDateTime
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

private const val SHORT_NUMERIC_DATE_SKELETON = "dM"
private const val SHORT_NUMERIC_DATE_WITH_YEAR_SKELETON = "yMd"

//region Exposed formatting methods
/** `Wednesday, May 20, All day`, showing the year as well if it's not the current year: `Thursday, May 20, 2027, All day`. */
@Composable
fun LocalDate.formatDateAllDay(
    timeZone: TimeZone = LocalTimeZone.current,
    currentYear: Int = Clock.today(timeZone).year,
): String = formatDateAllDay(currentLocale(), stringResource(R.string.notificationAllDay), currentYear)

/**
 * `Wednesday, May 20, 08:00` or `Wednesday, May 20, 08:00 (GMT+2)`, showing the year as well if it's not the current year:
 * `Thursday, May 20, 2027, 08:00`.
 */
@Composable
fun LocalDateTime.formatFullDateWithYearAndTime(
    utcOffset: UtcOffset? = null,
    timeZone: TimeZone = LocalTimeZone.current,
    currentYear: Int = Clock.today(timeZone).year,
): String = formatFullDateWithYearAndTime(currentLocale(), isUsing24HourFormat(), utcOffset, currentYear)

/** `9/17, 05:30PM`, showing the year as well if it's not the current year. */
@Composable
fun Instant.formatDateTime(
    timeZone: TimeZone,
    currentYear: Int,
): String {
    val locale = currentLocale()
    val use24HourFormat = isUsing24HourFormat()
    val dateTime = toLocalDateTime(timeZone)
    val formattedDate = dateTime.date.formatShortNumericDate(locale, currentYear)
    val formattedTime = dateTime.time.formatTime(locale, use24HourFormat)

    return joinDateAndTime(formattedDate, formattedTime, locale)
}

/**
 * The text of a reminder offset before or after the event's start.
 *
 * An all-day event, which starts at midnight, reads it as a day (or on the same day) and a time of day (`1 day before at 9:00 AM`,
 * see [formatAllDayOffset]); a timed event reads it as a duration from its start (`15 minutes before`,
 * see [formatDurationOffset]).
 */
@Composable
fun Duration.formatReminderOffset(isAllDay: Boolean): String {
    return if (isAllDay) formatAllDayOffset() else formatDurationOffset()
}

/** `1 hour, 30 minutes before`, `At the event time`, `2 days after`, weeks being the largest unit of duration we display. */
@Composable
@ReadOnlyComposable
fun Duration.formatDurationOffset(): String {
    if (absoluteValue.inWholeSeconds == 0L) {
        return stringResource(R.string.notificationTimeAtStart)
    }

    val durationText = formatDuration()
    return if (isNegative()) {
        stringResource(R.string.notificationTimeBefore, durationText)
    } else {
        stringResource(R.string.notificationTimeAfter, durationText)
    }
}

/** `1 hour, 30 minutes`, `30 minutes`, weeks being the largest unit of duration we display. */
@Composable
@ReadOnlyComposable
fun Duration.formatDuration(): String {
    absoluteValue.toComponents { totalDays, hours, minutes, _, _ ->
        val weeks = (totalDays / DateTimeUnit.WEEK.days).toInt()
        val days = (totalDays % DateTimeUnit.WEEK.days).toInt()
        return formatDurationParts(weeks, days, hours, minutes)
    }
}

//region Underlying testable logic
/** `Wednesday, May 20, All day`, or `Thursday, May 20, 2027, All day` outside [currentYear]. */
internal fun LocalDate.formatDateAllDay(locale: Locale, allDayText: String, currentYear: Int): String {
    // "All day" isn't a time, so it can't go through the locale's date and time pattern, which may word it `{1} 'at' {0}`
    return "${formatFullDate(locale, currentYear)}, $allDayText"
}

/** `Wednesday, May 20, 08:00`, `Wednesday, May 20, 08:00 (GMT+2)` or `Thursday, May 20, 2027, 08:00` outside [currentYear]. */
internal fun LocalDateTime.formatFullDateWithYearAndTime(
    locale: Locale,
    use24HourFormat: Boolean,
    utcOffset: UtcOffset?,
    currentYear: Int,
): String {
    val formattedTime = time.formatTime(locale, use24HourFormat)
    val timeWithOffset = if (utcOffset == null) formattedTime else formattedTime.withOffset(formatZoneOffset(utcOffset, locale))
    return date.formatFullDateAndTime(timeWithOffset, locale, currentYear)
}

/** `Wednesday, May 20, 08:00` for an already formatted [time], or `Thursday, May 20, 2027, 08:00` outside [currentYear]. */
internal fun LocalDate.formatFullDateAndTime(time: String, locale: Locale, currentYear: Int): String {
    return joinDateAndTime(formatFullDate(locale, currentYear), time, locale)
}

/**
 * An all-day event's reminder [this] long before/after its start, midnight. How many days/weeks before or after,
 * and at what time.
 *
 * `1 day before at 9:00 AM`, `1 week before at 9:00 AM`, `On the day at 9:00 AM`, `2 days after at 9:00 AM`.
 */
@Composable
internal fun Duration.formatAllDayOffset(): String {
    val time = LocalTime.fromSecondOfDay(inWholeSeconds.mod(SECONDS_IN_A_DAY).toInt()).formatExplicitTimeLabel()
    val dayOffset = inWholeSeconds.floorDiv(SECONDS_IN_A_DAY).toInt()
    if (dayOffset == 0) return stringResource(R.string.notificationOnTheDayAt, time)

    val days = dayOffset.absoluteValue
    val weeks = days / DateTimeUnit.WEEK.days
    val amount = if (days % DateTimeUnit.WEEK.days == 0) {
        pluralStringResource(R.plurals.weekAmount, weeks, weeks)
    } else {
        pluralStringResource(R.plurals.dayAmount, days, days)
    }
    val format = if (dayOffset < 0) R.string.notificationBeforeAt else R.string.notificationAfterAt
    return stringResource(format, amount, time)
}

internal fun LocalDate.formatShortNumericDate(locale: Locale, currentYear: Int): String {
    val skeleton = if (year == currentYear) {
        SHORT_NUMERIC_DATE_SKELETON
    } else {
        SHORT_NUMERIC_DATE_WITH_YEAR_SKELETON
    }

    return format(skeleton, locale)
}

@Composable
@ReadOnlyComposable
private fun formatDurationParts(weeks: Int, days: Int, hours: Int, minutes: Int): String {
    return buildList {
        if (weeks > 0) add(pluralStringResource(R.plurals.weekAmount, weeks, weeks))
        if (days > 0) add(pluralStringResource(R.plurals.dayAmount, days, days))
        if (hours > 0) add(pluralStringResource(R.plurals.hourAmount, hours, hours))
        if (minutes > 0) add(pluralStringResource(R.plurals.minuteAmount, minutes, minutes))
    }.joinToString(", ")
}
