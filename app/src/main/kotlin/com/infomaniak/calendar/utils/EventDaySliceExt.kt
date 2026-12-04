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

import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.ui.model.OccurrenceEventSummaryUi
import com.infomaniak.calendar.ui.screen.planning.toEventColorsUi
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventDaySlice
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventStatus as KmpEventStatus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * Translation of the KMP event model into the UI model consumed by CalendarComponents, shared by
 * every calendar view so they all render the same event identically.
 *
 * The resulting [OccurrenceEventSummaryUi] carries the slice's own day-clamped bounds, converted to an
 * absolute instant in [timeZone], and the whole event's, read on [timeZone]'s clock.
 */
fun EventDaySlice.toEventUi(timeZone: TimeZone): OccurrenceEventSummaryUi = OccurrenceEventSummaryUi(
    id = "${event.occurrenceId.value}@$startDate",
    occurrenceId = event.occurrenceId,
    title = event.title,
    location = event.location,
    hasRoom = event.isBookable,
    status = event.status.toEventStatus(),
    start = displayStart.toInstant(timeZone),
    end = displayEnd.toInstant(timeZone),
    isAllDay = isAllDay,
    colors = event.colors.toEventColorsUi(),
    hasAttendees = event.hasAttendees,
    myStatus = event.myStatus?.toParticipationStatus(),
    eventStart = event.timing.startInstant(timeZone).toLocalDateTime(timeZone),
    eventEnd = event.timing.endInstant(timeZone).toLocalDateTime(timeZone),
    canEdit = event.canEdit,
    isRecurring = event.isRecurring,
)

private fun KmpEventStatus?.toEventStatus(): EventStatus {
    return when (this) {
        KmpEventStatus.TENTATIVE -> EventStatus.Tentative
        KmpEventStatus.CANCELLED -> EventStatus.Cancelled
        else -> EventStatus.Confirmed
    }
}
