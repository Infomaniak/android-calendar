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

import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.utils.bounds
import com.infomaniak.multiplatform_calendar.bookable_resources.domain.model.BookableResourceUuid
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventEditData
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Location
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import kotlinx.datetime.TimeZone

/**
 * The rooms of [calendarId] must be free over [bounds], and on every occurrence when [editedOccurrenceId] belongs to a recurring
 * event.
 */
data class RoomAvailabilityRequest(val calendarId: CalendarId, val bounds: EventBounds, val editedOccurrenceId: OccurrenceId?)

fun EventFormState.toRoomAvailabilityRequest(editedOccurrenceId: OccurrenceId?): RoomAvailabilityRequest = RoomAvailabilityRequest(
    calendarId = CalendarId(calendar.id),
    bounds = bounds(),
    editedOccurrenceId = editedOccurrenceId,
)

/**
 * The API counts [editedEvent]'s own booking as making its room busy. Its room is available within the time it's already booked
 * for, and left out when the booking may be what makes it busy over [bounds].
 */
fun Map<BookableResourceUuid, Boolean>.ignoringBookingOf(
    editedEvent: EventEditData,
    bounds: EventBounds,
    timeZone: TimeZone,
): Map<BookableResourceUuid, Boolean> {
    val bookedRoom = (editedEvent.location as? Location.BookableRoom)?.uuid
    if (bookedRoom == null || this[bookedRoom] != false) return this

    val start = bounds.startInstant(timeZone)
    val end = bounds.endInstant(timeZone)
    val bookedStart = editedEvent.timing.startInstant(timeZone)
    val bookedEnd = editedEvent.timing.endInstant(timeZone)

    return when {
        start >= bookedStart && end <= bookedEnd -> this + (bookedRoom to true)
        editedEvent.timing.recurrenceRule != null || (start < bookedEnd && end > bookedStart) -> this - bookedRoom
        else -> this
    }
}
