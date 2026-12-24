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
package com.infomaniak.calendar.ui.screen.eventDetail.locationSearch

import com.infomaniak.calendar.utils.eventBounds
import com.infomaniak.multiplatform_calendar.bookable_resources.domain.model.BookableResourceUuid
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.AlarmListEdit
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventEditData
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Location
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.Frequency
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.RecurrenceRule
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomAvailabilityRequestTest {

    private val zone = TimeZone.of("Europe/Paris")
    private val bookedRoom = BookableResourceUuid("booked")
    private val otherRoom = BookableResourceUuid("other")
    private val allBusy = mapOf(bookedRoom to false, otherRoom to false)

    @Test
    fun bookedRoom_atItsBookedTime_isAvailable() {
        assertEquals(mapOf(bookedRoom to true, otherRoom to false), allBusy.ignoringBookingOf(event(), hours(10, 12), zone))
    }

    @Test
    fun bookedRoom_overlappingItsBookedTime_isUnknown() {
        assertEquals(mapOf(otherRoom to false), allBusy.ignoringBookingOf(event(), hours(11, 13), zone))
    }

    @Test
    fun bookedRoom_rightAfterItsBookedTime_staysUnavailable() {
        assertEquals(allBusy, allBusy.ignoringBookingOf(event(), hours(12, 13), zone))
    }

    @Test
    fun bookedRoom_ofARecurringEventMovedAway_isUnknown() {
        val recurringEvent = event(recurrenceRule = RecurrenceRule(freq = Frequency.Daily))
        assertEquals(mapOf(otherRoom to false), allBusy.ignoringBookingOf(recurringEvent, hours(14, 15), zone))
    }

    @Test
    fun freeBookedRoom_staysAvailable() {
        val availability = mapOf(bookedRoom to true)
        assertEquals(availability, availability.ignoringBookingOf(event(), hours(11, 13), zone))
    }

    @Test
    fun eventWithoutRoom_keepsTheAvailability() {
        assertEquals(allBusy, allBusy.ignoringBookingOf(event(location = null), hours(10, 12), zone))
    }

    private fun hours(start: Int, end: Int): EventBounds = eventBounds(
        isAllDay = false,
        start = LocalDateTime(2026, 1, 5, start, 0),
        startTimeZone = zone,
        end = LocalDateTime(2026, 1, 5, end, 0),
        endTimeZone = zone,
    )

    private fun event(
        location: Location? = Location.BookableRoom(bookedRoom, resource = null),
        recurrenceRule: RecurrenceRule? = null,
    ) = EventEditData(
        title = "Meeting",
        timing = EventTiming(bounds = hours(10, 12), recurrenceRule = recurrenceRule),
        location = location,
        description = null,
        timeBlocking = null,
        calendarId = CalendarId("1"),
        eventColor = null,
        alarms = AlarmListEdit.Preserve,
        attendees = emptyList(),
        organizer = null,
        meetRoom = null,
    )
}
