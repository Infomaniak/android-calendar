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

import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.DaySpanPosition
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventColors
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventDaySlice
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ZonedWallClock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventDaySliceExtTest {
    @Test
    fun bookableRoomIsCarriedToTheUiEvenWithoutLocationText() {
        assertTrue(slice(isBookable = true, location = null).toEventUi(TimeZone.UTC).hasRoom)
    }

    @Test
    fun placeIsNotMappedAsARoom() {
        assertFalse(slice(isBookable = false, location = "Office").toEventUi(TimeZone.UTC).hasRoom)
    }

    private fun slice(isBookable: Boolean, location: String?): EventDaySlice {
        val start = LocalDateTime(2026, 11, 25, 9, 0)
        val end = LocalDateTime(2026, 11, 25, 10, 0)
        val event = EventSummary(
            occurrenceId = OccurrenceId.Master(EventId("event://test")),
            calendarId = CalendarId("calendar://test"),
            title = "Event",
            location = location,
            status = null,
            colors = EventColors.from(eventSourceColor = 0, calendarSourceColor = 0),
            timing = EventTiming(bounds = EventBounds.Zoned(ZonedWallClock(start, TimeZone.UTC), ZonedWallClock(end, TimeZone.UTC))),
            hasAttendees = false,
            hasMeetRoom = false,
            hasPlace = location != null && !isBookable,
            isBookable = isBookable,
            isRecurring = false,
            myStatus = null,
            canEdit = true,
        )
        return EventDaySlice(
            event = event,
            startDate = start.date,
            endDate = end.date,
            displayStart = start,
            displayEnd = end,
            startPosition = DaySpanPosition(index = 0, count = 1),
        )
    }
}
