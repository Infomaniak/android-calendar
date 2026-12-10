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

import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextEventFinderTest {

    private val timeZone = TimeZone.of("Europe/Zurich")

    @Test
    fun `an ongoing event is kept until its end`() {
        val meeting = timedEvent("meeting", start = at(21, 9, 0), end = at(21, 10, 0))
        val later = timedEvent("later", start = at(21, 11, 0), end = at(21, 12, 0))

        assertEquals(meeting, NextEventFinder.find(listOf(later, meeting), now = instant(21, 9, 59), timeZone))
        assertEquals(later, NextEventFinder.find(listOf(later, meeting), now = instant(21, 10, 0), timeZone))
    }

    @Test
    fun `the next event is found on another day`() {
        val past = timedEvent("past", start = at(21, 8, 0), end = at(21, 9, 0))
        val nextWeek = timedEvent("nextWeek", start = at(28, 8, 0), end = at(28, 9, 0))

        assertEquals(nextWeek, NextEventFinder.find(listOf(past, nextWeek), now = instant(21, 12, 0), timeZone))
    }

    @Test
    fun `the ongoing event that started first is kept over an overlapping one`() {
        val meeting = timedEvent("meeting", start = at(21, 9, 0), end = at(21, 11, 0))
        val call = timedEvent("call", start = at(21, 10, 0), end = at(21, 10, 30))

        assertEquals(meeting, NextEventFinder.find(listOf(call, meeting), now = instant(21, 10, 5), timeZone))
    }

    @Test
    fun `a day's timed events come before its all-day one, shown once they are over`() {
        val allDay = allDayEvent("allDay", start = LocalDate(2026, 9, 21), end = LocalDate(2026, 9, 22))
        val meeting = timedEvent("meeting", start = at(21, 14, 0), end = at(21, 15, 0))
        val tomorrow = timedEvent("tomorrow", start = at(22, 9, 0), end = at(22, 10, 0))
        val events = listOf(allDay, meeting, tomorrow)

        assertEquals(meeting, NextEventFinder.find(events, now = instant(21, 10, 0), timeZone))
        assertEquals(instant(21, 14, 0), NextEventFinder.nextRefresh(events, now = instant(21, 10, 0), timeZone))
        assertEquals(meeting, NextEventFinder.find(events, now = instant(21, 14, 30), timeZone))
        assertEquals(instant(21, 15, 0), NextEventFinder.nextRefresh(events, now = instant(21, 14, 30), timeZone))
        assertEquals(allDay, NextEventFinder.find(events, now = instant(21, 15, 0), timeZone))
        assertEquals(instant(22, 0, 0), NextEventFinder.nextRefresh(events, now = instant(21, 15, 0), timeZone))
        assertEquals(tomorrow, NextEventFinder.find(events, now = instant(22, 0, 0), timeZone))
    }

    @Test
    fun `the next day's timed event comes before its all-day one`() {
        val allDay = allDayEvent("allDay", start = LocalDate(2026, 9, 22), end = LocalDate(2026, 9, 23))
        val meeting = timedEvent("meeting", start = at(22, 9, 0), end = at(22, 10, 0))
        val events = listOf(allDay, meeting)

        assertEquals(meeting, NextEventFinder.find(events, now = instant(21, 20, 0), timeZone))
        assertEquals(instant(22, 0, 0), NextEventFinder.nextRefresh(events, now = instant(21, 20, 0), timeZone))
        assertEquals(meeting, NextEventFinder.find(events, now = instant(22, 0, 0), timeZone))
        assertEquals(allDay, NextEventFinder.find(events, now = instant(22, 10, 0), timeZone))
    }

    @Test
    fun `an all-day event of today comes before a timed event of tomorrow`() {
        val allDay = allDayEvent("allDay", start = LocalDate(2026, 9, 21), end = LocalDate(2026, 9, 22))
        val tomorrow = timedEvent("tomorrow", start = at(22, 9, 0), end = at(22, 10, 0))

        assertEquals(allDay, NextEventFinder.find(listOf(tomorrow, allDay), now = instant(21, 12, 0), timeZone))
    }

    @Test
    fun `only confirmed events are shown`() {
        val cancelled = timedEvent("cancelled", start = at(21, 9, 0), end = at(21, 10, 0), status = EventStatus.CANCELLED)
        val tentative = timedEvent("tentative", start = at(21, 9, 0), end = at(21, 10, 0), status = EventStatus.TENTATIVE)
        val confirmed = timedEvent("confirmed", start = at(21, 11, 0), end = at(21, 12, 0), status = EventStatus.CONFIRMED)
        val events = listOf(cancelled, tentative, confirmed)

        assertEquals(confirmed, NextEventFinder.find(events, now = instant(21, 8, 0), timeZone))
    }

    @Test
    fun `declined, delegated and maybe invitations are skipped`() {
        val skipped = listOf(ParticipationStatus.Declined, ParticipationStatus.Delegated, ParticipationStatus.Tentative)
            .map { timedEvent(it.name, start = at(21, 9, 0), end = at(21, 10, 0), myStatus = it) }
        val own = timedEvent("own", start = at(21, 11, 0), end = at(21, 12, 0))

        assertEquals(own, NextEventFinder.find(skipped + own, now = instant(21, 8, 0), timeZone))
        assertEquals(instant(21, 11, 0), NextEventFinder.nextRefresh(skipped + own, now = instant(21, 8, 0), timeZone))
    }

    @Test
    fun `accepted and pending invitations are shown`() {
        listOf(ParticipationStatus.Accepted, ParticipationStatus.NeedsAction).forEach { myStatus ->
            val invitation = timedEvent("invitation", start = at(21, 9, 0), end = at(21, 10, 0), myStatus = myStatus)
            val later = timedEvent("later", start = at(21, 11, 0), end = at(21, 12, 0))

            assertEquals(invitation, NextEventFinder.find(listOf(invitation, later), now = instant(21, 8, 0), timeZone))
        }
    }

    @Test
    fun `nothing is found without upcoming events`() {
        val past = timedEvent("past", start = at(21, 8, 0), end = at(21, 9, 0))

        assertNull(NextEventFinder.find(emptyList(), now = instant(21, 12, 0), timeZone))
        assertNull(NextEventFinder.find(listOf(past), now = instant(21, 12, 0), timeZone))
        assertEquals(instant(22, 0, 0), NextEventFinder.nextRefresh(listOf(past), now = instant(21, 12, 0), timeZone))
    }

    @Test
    fun `the next refresh only follows the picked event`() {
        val meeting = timedEvent("meeting", start = at(21, 9, 0), end = at(21, 11, 0))
        val call = timedEvent("call", start = at(21, 10, 0), end = at(21, 10, 30))
        val events = listOf(meeting, call)

        assertEquals(instant(21, 9, 0), NextEventFinder.nextRefresh(events, now = instant(21, 8, 0), timeZone))
        assertEquals(instant(21, 11, 0), NextEventFinder.nextRefresh(events, now = instant(21, 9, 30), timeZone))
    }

    @Test
    fun `the next refresh happens at midnight at the latest`() {
        val nextWeek = timedEvent("nextWeek", start = at(28, 8, 0), end = at(28, 9, 0))
        val allDay = allDayEvent("allDay", start = LocalDate(2026, 9, 21), end = LocalDate(2026, 9, 24))

        assertEquals(instant(22, 0, 0), NextEventFinder.nextRefresh(listOf(nextWeek), now = instant(21, 12, 0), timeZone))
        assertEquals(instant(22, 0, 0), NextEventFinder.nextRefresh(listOf(allDay), now = instant(21, 12, 0), timeZone))
    }

    private fun at(day: Int, hour: Int, minute: Int) = LocalDateTime(2026, 9, day, hour, minute)

    private fun instant(day: Int, hour: Int, minute: Int) = at(day, hour, minute).toInstant(timeZone)

    private fun timedEvent(
        id: String,
        start: LocalDateTime,
        end: LocalDateTime,
        status: EventStatus? = null,
        myStatus: ParticipationStatus? = null,
    ) = event(id, EventBounds.Floating(start, end), status, myStatus)

    private fun allDayEvent(id: String, start: LocalDate, end: LocalDate) = event(id, EventBounds.AllDay(start, end))

    private fun event(
        id: String,
        bounds: EventBounds,
        status: EventStatus? = null,
        myStatus: ParticipationStatus? = null,
    ) = EventSummary(
        occurrenceId = OccurrenceId.Master(EventId("event://$id")),
        calendarId = CalendarId("calendar://main"),
        title = id,
        location = null,
        status = status,
        colors = EventColors.from(eventSourceColor = 0, calendarSourceColor = 0),
        timing = EventTiming(bounds = bounds),
        hasAttendees = false,
        hasMeetRoom = false,
        hasPlace = false,
        isBookable = false,
        isRecurring = false,
        myStatus = myStatus,
        canEdit = true,
    )
}
