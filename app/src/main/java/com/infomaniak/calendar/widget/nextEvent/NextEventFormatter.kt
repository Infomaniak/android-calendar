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
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortDateRange
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortDateTimeRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.infomaniak.calendar.components.resources.R as RComponents

// Fixed patterns, so the widget's labels keep the same layout in every language, like the day view's header.
private const val DAY_PATTERN = "EEEE d"
private const val SHORT_DAY_PATTERN = "EEE d"

/** `Monday 21`, the widget's header. */
internal fun LocalDate.formatWidgetDay(locale: Locale): String = format(DAY_PATTERN, locale)

/** Nothing on [today], `Tomorrow` on the next day, `Wed 23` later on: the day the widget's event happens. */
internal fun LocalDate.formatWidgetEventDay(context: Context, locale: Locale, today: LocalDate): String? = when (this) {
    today -> null
    today.plus(1, DateTimeUnit.DAY) -> context.getString(R.string.nextEventWidgetTomorrow)
    else -> format(SHORT_DAY_PATTERN, locale)
}

/** `08:00 - 09:00`, `All day`, or the dates of an event lasting several days, its day being shown above it. */
internal fun NextEventUi.formatWidgetTiming(context: Context, locale: Locale, today: LocalDate): String {
    if (isAllDay) {
        // An all-day event ends at the start of the day after its last one.
        val lastDay = maxOf(end.date.minus(1, DateTimeUnit.DAY), start.date)
        if (lastDay == start.date) return context.getString(RComponents.string.notificationAllDay)
        return formatShortDateRange(start.date, lastDay, locale, today.year)
    }

    return formatShortDateTimeRange(start, end, locale, DateFormat.is24HourFormat(context), today = start.date)
}

private fun LocalDate.format(pattern: String, locale: Locale): String {
    return toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, locale)).replaceFirstChar { it.titlecase(locale) }
}
