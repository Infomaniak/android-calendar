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
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.ui.screen.planning.toEventColorsUi
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

class PlanningWidgetDaysTest {

    private val timeZone = TimeZone.of("Europe/Zurich")
    private val today = LocalDate(2026, 9, 21)
    private val colors = EventColors.from(eventSourceColor = 0, calendarSourceColor = 0).toEventColorsUi()

    @Test
    fun `today's timed events ended by now are left out`() {
        val ended = event("ended", at(21, 8, 0), at(21, 9, 0))
        val upcoming = event("upcoming", at(21, 12, 0), at(21, 13, 0))

        assertEquals(listOf(upcoming), planningWidgetDays(mapOf(today to listOf(ended, upcoming)), today, now()).single().events)
    }

    @Test
    fun `an event ending right now is left out`() {
        val ended = event("ended", at(21, 9, 0), now())

        assertEquals(emptyList<PlanningWidgetDay>(), planningWidgetDays(mapOf(today to listOf(ended)), today, now()))
    }

    @Test
    fun `today's all-day events stay all day`() {
        val allDay = event("allDay", at(21, 0, 0), at(22, 0, 0), isAllDay = true)

        assertEquals(listOf(allDay), planningWidgetDays(mapOf(today to listOf(allDay)), today, now()).single().events)
    }

    @Test
    fun `later days keep their events, even past ones`() {
        val tomorrow = today.plusDays(1)
        val event = event("early", at(22, 8, 0), at(22, 9, 0))

        assertEquals(listOf(tomorrow), planningWidgetDays(mapOf(tomorrow to listOf(event)), today, now()).map { it.date })
    }

    @Test
    fun `placeholders and empty days are dropped, days are ordered`() {
        val later = today.plusDays(2)
        val event = event("later", at(23, 9, 0), at(23, 10, 0))
        val days = mapOf(
            later to listOf(EventSummaryUi.EmptyState(later), event),
            today to listOf(EventSummaryUi.TodayEmptyState),
            today.plusDays(1) to emptyList(),
        )

        assertEquals(listOf(PlanningWidgetDay(later, listOf(event))), planningWidgetDays(days, today, now()))
    }

    @Test
    fun `the next refresh is when today's first shown timed event ends`() {
        val first = event("first", at(21, 10, 0), at(21, 11, 0))
        val second = event("second", at(21, 12, 0), at(21, 13, 0))
        val days = listOf(PlanningWidgetDay(today, listOf(first, second)))

        assertEquals(first.end, planningNextRefresh(days, today))
    }

    @Test
    fun `no next refresh without timed events today`() {
        val allDay = event("allDay", at(21, 0, 0), at(22, 0, 0), isAllDay = true)

        assertEquals(null, planningNextRefresh(listOf(PlanningWidgetDay(today, listOf(allDay))), today))
    }

    @Test
    fun `today is unlabelled, later days are labelled`() {
        val todayEvent = event("today", at(21, 12, 0), at(21, 13, 0))
        val tomorrow = today.plusDays(1)
        val tomorrowEvent = event("tomorrow", at(22, 12, 0), at(22, 13, 0))
        val days = listOf(
            PlanningWidgetDay(today, listOf(todayEvent)),
            PlanningWidgetDay(tomorrow, listOf(tomorrowEvent)),
        )

        assertEquals(
            listOf(
                PlanningWidgetRow.Event(todayEvent),
                PlanningWidgetRow.DayLabel(tomorrow),
                PlanningWidgetRow.Event(tomorrowEvent),
            ),
            days.toRows(today),
        )
    }

    @Test
    fun `rows keep their ids when an earlier event leaves`() {
        val first = event("first", at(21, 11, 0), at(21, 12, 0))
        val second = event("second", at(21, 12, 0), at(21, 13, 0))
        val tomorrow = today.plusDays(1)
        val later = event("later", at(22, 12, 0), at(22, 13, 0))
        val before = listOf(PlanningWidgetDay(today, listOf(first, second)), PlanningWidgetDay(tomorrow, listOf(later)))
        val after = listOf(PlanningWidgetDay(today, listOf(second)), PlanningWidgetDay(tomorrow, listOf(later)))

        assertEquals(before.toRows(today).drop(1).map { it.itemId }, after.toRows(today).map { it.itemId })
    }

    @Test
    fun `day labels and events have distinct ids`() {
        val tomorrow = today.plusDays(1)
        val days = listOf(
            PlanningWidgetDay(today, listOf(event("a", at(21, 12, 0), at(21, 13, 0)))),
            PlanningWidgetDay(tomorrow, listOf(event("b", at(22, 12, 0), at(22, 13, 0)))),
            PlanningWidgetDay(today.plusDays(2), listOf(event("c", at(23, 12, 0), at(23, 13, 0)))),
        )
        val ids = days.toRows(today).map { it.itemId }

        assertEquals(ids.size, ids.toSet().size)
    }

    private fun at(day: Int, hour: Int, minute: Int) = LocalDateTime(2026, 9, day, hour, minute)

    private fun now() = at(21, 10, 0).toInstant(timeZone)

    private fun LocalDate.plusDays(days: Int): LocalDate = LocalDate(year, monthNumber, dayOfMonth + days)

    private fun event(
        id: String,
        start: LocalDateTime,
        end: LocalDateTime,
        isAllDay: Boolean = false,
    ) = SimpleEventSummaryUi(
        id = id,
        title = id,
        location = null,
        hasRoom = false,
        status = EventStatus.Confirmed,
        start = start.toInstant(timeZone),
        end = end.toInstant(timeZone),
        isAllDay = isAllDay,
        colors = colors,
        hasAttendees = false,
        myStatus = null,
    )

    private fun event(id: String, start: LocalDateTime, end: kotlin.time.Instant, isAllDay: Boolean = false) =
        SimpleEventSummaryUi(
            id = id,
            title = id,
            location = null,
            hasRoom = false,
            status = EventStatus.Confirmed,
            start = start.toInstant(timeZone),
            end = end,
            isAllDay = isAllDay,
            colors = colors,
            hasAttendees = false,
            myStatus = null,
        )
}
