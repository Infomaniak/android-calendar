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
package com.infomaniak.calendar.wear

import com.infomaniak.calendar.components.wear.WearEventStatus
import com.infomaniak.calendar.components.wear.WearParticipationStatus
import com.infomaniak.calendar.components.wear.WearProtocolJson
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventDaySlice
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.DaySpanPosition
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ZonedWallClock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WearPlanningMappingTest {

    private val timeZone = TimeZone.of("Europe/Paris")

    @Test
    fun `slices map to weeks and days with day-clamped bounds`() {
        val slices = mapOf(
            LocalDate(2026, 12, 2) to listOf(testSlice(occurrenceUrl = "https://example.com/event-1")),
        )

        val planning = slices.toWearPlanningData(generatedAtEpochMs = 1L, timeZone = timeZone)

        val week = planning.weeks.single()
        assertEquals("2026-11-30", week.firstDay) // Monday of ISO week 49
        assertEquals("2026-12-06", week.lastDay)
        assertEquals(49, week.weekNumber)
        assertEquals(7, week.days.size)
        assertEquals(6, week.days.count { it.events.isEmpty() }) // every day of the week is present

        val event = week.days.single { it.date == "2026-12-02" }.events.single()
        assertEquals("Stand-up", event.title)
        assertEquals(WearEventStatus.CONFIRMED, event.status)
        assertEquals("https://example.com/event-1@2026-12-02", event.dayOccurrenceId)
        assertEquals(LocalDateTime(2026, 12, 2, 9, 0).toInstant(timeZone).toEpochMilliseconds(), event.startEpochMs)
        assertEquals(LocalDateTime(2026, 12, 2, 10, 0).toInstant(timeZone).toEpochMilliseconds(), event.endEpochMs)
    }

    @Test
    fun `empty range produces no weeks`() {
        val planning = emptyMap<LocalDate, List<EventDaySlice>>().toWearPlanningData(generatedAtEpochMs = 1L, timeZone = timeZone)

        assertEquals(1L, planning.generatedAtEpochMs)
        assertTrue(planning.weeks.isEmpty())
    }

    @Test
    fun `occurrence id round-trips through the wire format`() {
        val wearEvent = testSlice(occurrenceUrl = "https://example.com/event-1").toWearEvent(timeZone)

        val decoded = WearProtocolJson.json.decodeFromString<OccurrenceId>(wearEvent.occurrenceId)

        assertEquals("https://example.com/event-1", decoded.value)
    }

    @Test
    fun `cancelled and tentative events keep their status`() {
        val cancelled = testSlice(occurrenceUrl = "https://example.com/event-2", status = EventStatus.CANCELLED)
        val tentative = testSlice(occurrenceUrl = "https://example.com/event-3", status = EventStatus.TENTATIVE)

        assertEquals(WearEventStatus.CANCELLED, cancelled.toWearEvent(timeZone).status)
        assertEquals(WearEventStatus.TENTATIVE, tentative.toWearEvent(timeZone).status)
    }

    @Test
    fun `attendee summary state travels to the wire`() {
        val declined = testSlice(
            occurrenceUrl = "https://example.com/event-4",
            myStatus = ParticipationStatus.Declined,
            hasAttendees = true,
        )

        val wireEvent = declined.toWearEvent(timeZone)
        assertEquals(WearParticipationStatus.DECLINED, wireEvent.myStatus)
        assertTrue(wireEvent.hasAttendees)
    }

    private fun testSlice(
        occurrenceUrl: String,
        status: EventStatus? = EventStatus.CONFIRMED,
        myStatus: ParticipationStatus? = null,
        hasAttendees: Boolean = false,
    ): EventDaySlice = EventDaySlice(
        event = testEvent(
            occurrenceUrl = occurrenceUrl,
            status = status,
            myStatus = myStatus,
            hasAttendees = hasAttendees,
        ),
        startDate = LocalDate(2026, 12, 2),
        endDate = LocalDate(2026, 12, 2),
        displayStart = LocalDateTime(2026, 12, 2, 9, 0),
        displayEnd = LocalDateTime(2026, 12, 2, 10, 0),
        startPosition = DaySpanPosition(index = 0, count = 1),
    )

    private fun testEvent(
        occurrenceUrl: String,
        status: EventStatus? = EventStatus.CONFIRMED,
        myStatus: ParticipationStatus? = null,
        hasAttendees: Boolean = false,
    ): EventSummary = EventSummary(
        occurrenceId = OccurrenceId.Master(EventId(occurrenceUrl)),
        calendarId = CalendarId("https://example.com/calendar"),
        title = "Stand-up",
        location = null,
        status = status,
        colors = EventColors.from(eventSourceColor = null, calendarSourceColor = 0xFF445566.toInt()),
        timing = EventTiming(
            bounds = EventBounds.Zoned(
                start = ZonedWallClock(LocalDateTime(2026, 12, 2, 9, 0), timeZone),
                end = ZonedWallClock(LocalDateTime(2026, 12, 2, 10, 0), timeZone),
            ),
        ),
        hasAttendees = hasAttendees,
        hasMeetRoom = false,
        hasPlace = false,
        isBookable = false,
        isRecurring = false,
        myStatus = myStatus,
        canEdit = true,
    )
}
