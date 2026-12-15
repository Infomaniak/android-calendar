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
package com.infomaniak.calendar.utils

import com.infomaniak.calendar.components.days.model.DayEvents
import com.infomaniak.calendar.components.days.model.TimedEvent
import com.infomaniak.calendar.components.days.model.toTimedEvent
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventDaySlice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

typealias DayEventsByDate = Map<LocalDate, DayEvents>

/**
 * Splits already day-sliced events into what the day view draws in each of its two areas.
 *
 * A slice goes to the all-day band if it is marked as isAllDay. Everything else becomes a [TimedEvent] positioned in minutes
 * within its own day.
 */
suspend fun Map<LocalDate, List<EventDaySlice>>.toDayEventsByDate(
    timeZone: TimeZone,
): DayEventsByDate = withContext(Dispatchers.Default) {
    mapValues { (date, slices) ->
        coroutineContext.ensureActive()
        slices.toDayEvents(date, timeZone)
    }
}

private fun List<EventDaySlice>.toDayEvents(
    date: LocalDate,
    timeZone: TimeZone,
): DayEvents {
    val allDay = mutableListOf<EventSummaryUi.Normal>()
    val timed = mutableListOf<TimedEvent>()

    forEach { slice ->
        val event = slice.toEventUi(timeZone)
        if (slice.isAllDay) allDay.add(event) else timed.add(event.toTimedEvent(date, timeZone))
    }

    return DayEvents(allDay = allDay, timed = timed)
}

/**
 * Like [toDayEventsByDate] for slices whose all-day events over several days are one slice, listed under their first day.
 * That event is in the all-day events of every day of [days] it covers, as the same event, so a view can draw it once
 * over all of them.
 */
suspend fun Map<LocalDate, List<EventDaySlice>>.toDayEventsByDateWithGroupedAllDay(
    days: ClosedRange<LocalDate>,
    timeZone: TimeZone,
): DayEventsByDate = withContext(Dispatchers.Default) {
    val allDayByDate = mutableMapOf<LocalDate, MutableList<EventSummaryUi.Normal>>()
    val timedByDate = mutableMapOf<LocalDate, MutableList<TimedEvent>>()

    forEach { (date, slices) ->
        coroutineContext.ensureActive()
        slices.forEach { slice ->
            val event = slice.toEventUi(timeZone)
            if (slice.isAllDay) {
                var day = maxOf(slice.startDate, days.start)
                while (day <= minOf(slice.endDate, days.endInclusive)) {
                    allDayByDate.getOrPut(day) { mutableListOf() }.add(event)
                    day = day.plus(1, DateTimeUnit.DAY)
                }
            } else {
                timedByDate.getOrPut(date) { mutableListOf() }.add(event.toTimedEvent(date, timeZone))
            }
        }
    }

    (allDayByDate.keys + timedByDate.keys + keys).associateWith { date ->
        DayEvents(allDay = allDayByDate[date].orEmpty(), timed = timedByDate[date].orEmpty())
    }
}
