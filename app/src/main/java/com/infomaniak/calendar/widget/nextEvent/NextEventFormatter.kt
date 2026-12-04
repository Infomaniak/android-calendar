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
package com.infomaniak.calendar.widget.nextEvent

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortDateWithDayName
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortDateRange
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortDateTimeRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.infomaniak.calendar.components.resources.R as RComponents

// Fixed patterns, so the widget's header keeps the same layout in every language, like the day view's header.
private const val DAY_PATTERN = "EEEE d"
private const val SHORT_DAY_PATTERN = "EEE d"

/** `Monday 21`, the widget's header. */
internal fun LocalDate.formatWidgetDay(locale: Locale): String = format(DAY_PATTERN, locale)

/** `Wed 21`, the header of a narrow widget. */
internal fun LocalDate.formatWidgetShortDay(locale: Locale): String = format(SHORT_DAY_PATTERN, locale)

/** Nothing on [today], `Tomorrow` on the next day, `Wed, Dec 23` later on: the day the widget's event happens. */
internal fun LocalDate.formatWidgetEventDay(context: Context, locale: Locale, today: LocalDate): String? = when (this) {
    today -> null
    today.plus(1, DateTimeUnit.DAY) -> context.getString(R.string.nextEventWidgetTomorrow)
    else -> formatShortDateWithDayName(locale)
}

/**
 * `All day`, or `08:00 - 09:00`, its day being shown above it. In a wide widget, an event ending on another day than its
 * start gets its dates and times. Both wouldn't fit in a narrow one: there, an event lasting 24 hours or more, or ending
 * on another day at its start's time (shorter across a DST change), only gets its dates, up to [NextEventUi.lastDay], and
 * another one only its times, like `23:30 - 00:30`.
 */
internal fun NextEventUi.widgetTimingFormat(isNarrow: Boolean): NextEventTimingFormat = when {
    isAllDay -> NextEventTimingFormat.AllDay
    isNarrow -> {
        val endsOnAnotherDayAtItsStartTime = end.date != start.date && end.time == start.time
        if (lastsADayOrMore || endsOnAnotherDayAtItsStartTime) NextEventTimingFormat.Dates else NextEventTimingFormat.Times
    }
    start.date != end.date -> NextEventTimingFormat.DatesAndTimes
    else -> NextEventTimingFormat.Times
}

/** The event's timing, formatted as [widgetTimingFormat] picks. */
internal fun NextEventUi.formatWidgetTiming(context: Context, locale: Locale, isNarrow: Boolean): String {
    val is24Hour = DateFormat.is24HourFormat(context)
    return when (widgetTimingFormat(isNarrow)) {
        NextEventTimingFormat.AllDay -> context.getString(RComponents.string.notificationAllDay)
        NextEventTimingFormat.Times -> {
            formatShortDateTimeRange(start, end.withDate(start.date), locale, is24Hour, today = start.date)
        }
        NextEventTimingFormat.Dates -> formatShortDateRange(start.date, lastDay, locale, currentYear = start.year)
        NextEventTimingFormat.DatesAndTimes -> formatShortDateTimeRange(start, end, locale, is24Hour, today = start.date)
    }
}

/**
 * Whether [formatWidgetTiming] takes 2 lines in a card whose text is [textWidth] wide, NextEventCard's
 * `nextEventCardTextWidth`: from 66 dp (narrow and regular) to 148 dp (wide and compact). Estimated for 12 sp text, as
 * Glance can't measure it.
 */
internal fun NextEventUi.isWidgetTimingWrapping(isNarrow: Boolean, is24Hour: Boolean, textWidth: Dp): Boolean {
    val width = when (widgetTimingFormat(isNarrow)) {
        NextEventTimingFormat.AllDay -> return false
        // `08:00 - 09:00` takes about 69 dp, and `08:00 AM - 09:00 AM` about 112 dp.
        NextEventTimingFormat.Times -> if (is24Hour) 69.dp else 112.dp
        // `Nov 19` fits, but `Nov 19 - Nov 20` takes about 83 dp, longer in most languages.
        NextEventTimingFormat.Dates -> if (isOnSeveralDays) 83.dp else return false
        // `Nov 19, 10:30 - Nov 20, 11:30` takes about 160 dp.
        NextEventTimingFormat.DatesAndTimes -> 160.dp
    }
    return width > textWidth
}

// So an event ending after midnight is formatted like one ending on its own day: `23:30 - 00:30`.
private fun LocalDateTime.withDate(date: LocalDate) = LocalDateTime(date, time)

private fun LocalDate.format(pattern: String, locale: Locale): String {
    return toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, locale)).replaceFirstChar { it.titlecase(locale) }
}
