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

import com.infomaniak.calendar.components.wear.WearParticipationStatus
import com.infomaniak.calendar.components.wear.WearProtocolJson
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.Calendar
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarColors
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Attendee
import com.infomaniak.multiplatform_calendar.core.domain.model.event.AttendeeRole
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Event
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ZonedWallClock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WearEventDetailMappingTest {

    private val timeZone = TimeZone.of("Europe/Paris")
    private val accountId = AccountId(1)

    @Test
    fun `event maps to full detail with calendar identity and attendee marked as me`() {
        val detail = testEvent(
            attendees = listOf(attendee(email = "me@example.com", status = ParticipationStatus.Accepted)),
        ).toWearEventDetail(
            calendar = testCalendar(displayName = "Pro"),
            emailsByUserId = mapOf(accountId to "me@example.com"),
            deviceTimeZone = timeZone,
        )

        assertEquals("Stand-up", detail.title)
        assertEquals("Pro", detail.calendarName)
        assertEquals(CALENDAR_COLOR, detail.calendarColor)
        assertEquals(
            LocalDateTime(2026, 12, 2, 9, 0).toInstant(timeZone).toEpochMilliseconds(),
            detail.startEpochMs,
        )
        assertTrue(detail.isOccupied)
        assertNull(detail.location)
        assertNull(detail.description)

        val attendee = detail.attendees.single()
        assertTrue(attendee.isMe)
        assertEquals(WearParticipationStatus.ACCEPTED, attendee.status)
    }

    @Test
    fun `attendee from another account is not marked as me`() {
        val detail = testEvent(
            attendees = listOf(attendee(email = "other@example.com", status = ParticipationStatus.Declined)),
        ).toWearEventDetail(
            calendar = testCalendar(displayName = "Pro"),
            emailsByUserId = mapOf(accountId to "me@example.com"),
            deviceTimeZone = timeZone,
        )

        val attendee = detail.attendees.single()
        assertFalse(attendee.isMe)
        assertEquals(WearParticipationStatus.DECLINED, attendee.status)
    }

    @Test
    fun `detail survives a JSON round-trip`() {
        val detail = testEvent(attendees = emptyList()).toWearEventDetail(
            calendar = testCalendar(displayName = "Pro"),
            emailsByUserId = mapOf(accountId to "me@example.com"),
            deviceTimeZone = timeZone,
        )

        val decoded = WearProtocolJson.decodeDetail(WearProtocolJson.encodeDetail(detail))

        assertEquals(detail, decoded)
    }

    private fun attendee(email: String, status: ParticipationStatus): Attendee = Attendee(
        email = email,
        displayName = "Display $email",
        status = status,
        role = AttendeeRole.Requested,
    )

    private fun testCalendar(displayName: String): Calendar = Calendar(
        id = CalendarId("https://example.com/calendar"),
        accountId = accountId,
        displayName = displayName,
        colors = CalendarColors.from(CALENDAR_COLOR),
        isVisible = true,
    )

    private fun testEvent(attendees: List<Attendee>): Event = Event(
        masterEventId = EventId(EVENT_URL),
        occurrenceId = OccurrenceId.Master(EventId(EVENT_URL)),
        calendarId = CalendarId("https://example.com/calendar"),
        accountId = accountId,
        title = "Stand-up",
        timing = EventTiming(
            bounds = EventBounds.Zoned(
                start = ZonedWallClock(LocalDateTime(2026, 12, 2, 9, 0), timeZone),
                end = ZonedWallClock(LocalDateTime(2026, 12, 2, 10, 0), timeZone),
            ),
        ),
        attendees = attendees,
        colors = EventColors.from(eventSourceColor = null, calendarSourceColor = CALENDAR_COLOR),
        canEdit = true,
    )

    private companion object {
        const val EVENT_URL = "https://example.com/event-1"
        const val CALENDAR_COLOR = 0xFF112233.toInt()
    }
}
