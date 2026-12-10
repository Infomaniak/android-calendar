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
package com.infomaniak.calendar.widget.planning

import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.ui.screen.planning.toEventColorsUi
import com.infomaniak.calendar.widget.CalendarWidgetsState
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.time.Instant

internal object PlanningPreviewData {
    private val today = LocalDate(2026, 12, 21)
    private val timeZone = TimeZone.of("Europe/Zurich")
    private val colors = EventColors.from(eventSourceColor = 0xFF0098FF.toInt(), calendarSourceColor = 0xFF0098FF.toInt())
        .toEventColorsUi()

    fun state(): CalendarWidgetsState = of(
        listOf(
            PlanningWidgetDay(today, listOf(event("Product meeting", 9, 0), event("Lunch", 12, 30))),
            PlanningWidgetDay(today.plus(1, DateTimeUnit.DAY), listOf(event("Design review", 10, 0, day = 22))),
        ),
    )

    fun emptyState(): CalendarWidgetsState = of(emptyList())

    fun statusesState(): CalendarWidgetsState = of(
        listOf(
            PlanningWidgetDay(
                today,
                listOf(
                    event("Tentative", 8, 0, myStatus = ParticipationStatus.Tentative),
                    event("Pending", 9, 0, myStatus = ParticipationStatus.NeedsAction),
                    event("Declined", 10, 0, myStatus = ParticipationStatus.Declined),
                    event("All day", 0, 0, isAllDay = true, day = 21),
                ),
            ),
        ),
    )

    fun longListState(): CalendarWidgetsState = of(
        (0..2).map { offset ->
            val date = today.plus(offset, DateTimeUnit.DAY)
            PlanningWidgetDay(
                date,
                (0..3).map { index ->
                    event(
                        title = "Event ${offset * 4 + index + 1}",
                        startHour = 8 + index,
                        startMinute = 0,
                        day = date.dayOfMonth,
                    )
                },
            )
        },
    )

    /** One event per card look: accepted, tentative, unanswered, declined, all day. */
    fun cardEvents(): List<SimpleEventSummaryUi> = listOf(
        event("Product meeting", 9, 0),
        event("Tentative", 8, 0, myStatus = ParticipationStatus.Tentative),
        event("Pending", 10, 0, myStatus = ParticipationStatus.NeedsAction),
        event("Declined", 11, 0, myStatus = ParticipationStatus.Declined),
        event("All day", 0, 0, isAllDay = true),
    )

    private fun of(days: List<PlanningWidgetDay>) = CalendarWidgetsState(
        today = today,
        timeZone = timeZone,
        event = null,
        planning = days,
        nextRefresh = Instant.DISTANT_FUTURE,
    )

    private fun event(
        title: String,
        startHour: Int,
        startMinute: Int,
        day: Int = today.dayOfMonth,
        isAllDay: Boolean = false,
        myStatus: ParticipationStatus? = ParticipationStatus.Accepted,
    ): SimpleEventSummaryUi {
        val date = LocalDate(2026, 12, day)
        val start = LocalDateTime(2026, 12, day, startHour, startMinute)
        val end = if (isAllDay) {
            val nextDay = date.plus(1, DateTimeUnit.DAY)
            LocalDateTime(nextDay.year, nextDay.monthNumber, nextDay.dayOfMonth, 0, 0)
        } else {
            LocalDateTime(2026, 12, day, startHour + 1, startMinute)
        }
        return SimpleEventSummaryUi(
            id = "$title-$day-$startHour",
            title = title,
            location = if (startHour % 2 == 0) "Room Léman" else null,
            hasRoom = startHour % 2 == 0,
            status = EventStatus.Confirmed,
            start = start.toInstant(timeZone),
            end = end.toInstant(timeZone),
            isAllDay = isAllDay,
            colors = colors,
            hasAttendees = true,
            myStatus = myStatus,
        )
    }
}
