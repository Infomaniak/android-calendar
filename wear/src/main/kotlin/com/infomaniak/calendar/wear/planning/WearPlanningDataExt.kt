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
package com.infomaniak.calendar.wear.planning

import com.infomaniak.calendar.components.foundation.models.EventColorsUi
import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.components.foundation.models.ThemedColorUi
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.models.YearWeek
import com.infomaniak.calendar.components.wear.WearEvent
import com.infomaniak.calendar.components.wear.WearEventColors
import com.infomaniak.calendar.components.wear.WearEventDetail
import com.infomaniak.calendar.components.wear.WearPlanningData
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Translation of the wire planning data pushed by the phone into the exact input contract of the
 * phone `Planning` component — `Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>` — so
 * `:CalendarComponents:PlanningWear` renders identically on both platforms. Weeks and days come in
 * chronological order from the wire; empty days receive the same placeholder entries the phone
 * pipeline inserts (`TodayEmptyState` / `EmptyState`).
 */
fun WearPlanningData.toEventsByWeekAndDay(timeZone: TimeZone = TimeZone.currentSystemDefault()): Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>> {
    val today = Clock.System.now().toLocalDateTime(timeZone).date

    return buildMap {
        weeks.forEach { week ->
            val yearWeek = WeekNumbering.ISO_8601.weekOf(LocalDate.parse(week.firstDay))
            put(
                key = yearWeek,
                value = buildMap {
                    week.days.forEach { day ->
                        val date = LocalDate.parse(day.date)
                        put(
                            key = date,
                            value = if (day.events.isEmpty()) {
                                listOf(if (date == today) EventSummaryUi.TodayEmptyState else EventSummaryUi.EmptyState(date))
                            } else {
                                day.events.map(WearEvent::toEventSummaryUi)
                            },
                        )
                    }
                },
            )
        }
    }
}

/** One planning row; `dayOccurrenceId` is the stable UI id (clicks are resolved back through it). */
fun WearEvent.toEventSummaryUi(): SimpleEventSummaryUi = SimpleEventSummaryUi(
    id = dayOccurrenceId,
    title = title,
    location = null,
    status = EventStatus.valueOf(status),
    start = Instant.fromEpochMilliseconds(startEpochMs),
    end = Instant.fromEpochMilliseconds(endEpochMs),
    isAllDay = isAllDay,
    colors = colors.toEventColorsUi(),
    hasAttendees = hasAttendees,
    myStatus = myStatus?.let(ParticipationStatus::valueOf),
    hasRoom = false,
)

/**
 * Optimistic detail built from the tapped planning row, shown while the phone answers the real
 * detail request. Heavy fields (location, description, attendees, calendar name) stay unknown.
 */
fun WearEvent.toPartialDetail(): WearEventDetail = WearEventDetail(
    occurrenceId = occurrenceId,
    title = title,
    status = status,
    startEpochMs = startEpochMs,
    endEpochMs = endEpochMs,
    isAllDay = isAllDay,
    sourceColor = colors.sourceColor,
    calendarColor = colors.calendarSourceColor,
    calendarName = "",
)

private fun WearEventColors.toEventColorsUi(): EventColorsUi = EventColorsUi(
    _calendarSourceColor = calendarSourceColor,
    _sourceColor = sourceColor,
    _containerColor = containerColor,
    _onContainerColor = ThemedColorUi(light = onContainerLightColor, dark = onContainerDarkColor),
    _containerVariantColor = containerVariantColor,
    _onContainerVariantColor = ThemedColorUi(light = onContainerVariantLightColor, dark = onContainerVariantDarkColor),
)
