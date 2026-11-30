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
package com.infomaniak.calendar.components.event

import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.components.foundation.preview.EventColorsUiFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class EventIconsTest {
    @Test
    fun roomTakesPrecedenceOverLocationAndKeepsAttendees() {
        assertEquals(
            setOf(EventIcons.Room, EventIcons.Attendees),
            event(location = "Meeting room", hasRoom = true, hasAttendees = true).toEventIcons(),
        )
    }

    @Test
    fun roomIsShownWithoutLocationText() {
        assertEquals(setOf(EventIcons.Room), event(location = null, hasRoom = true).toEventIcons())
    }

    @Test
    fun placeAndMissingLocationKeepTheirExistingIcons() {
        assertEquals(setOf(EventIcons.Location), event(location = "Office").toEventIcons())
        assertEquals(emptySet<EventIcons>(), event(location = null).toEventIcons())
    }

    private fun event(location: String?, hasRoom: Boolean = false, hasAttendees: Boolean = false) = SimpleEventSummaryUi(
        id = "event",
        title = "Event",
        location = location,
        status = EventStatus.Confirmed,
        start = Instant.fromEpochSeconds(0),
        end = Instant.fromEpochSeconds(3600),
        isAllDay = false,
        colors = EventColorsUiFactory.dummyEventColorsUiFactory.create(0),
        hasAttendees = hasAttendees,
        myStatus = null,
        hasRoom = hasRoom,
    )
}
