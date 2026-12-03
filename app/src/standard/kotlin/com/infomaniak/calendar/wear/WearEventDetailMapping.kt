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

import com.infomaniak.calendar.components.wear.WearAttendee
import com.infomaniak.calendar.components.wear.WearEventDetail
import com.infomaniak.calendar.components.wear.WearEventStatus
import com.infomaniak.calendar.components.wear.WearParticipationStatus
import com.infomaniak.calendar.components.wear.WearProtocolJson
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.Calendar
import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Attendee
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Event
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Location
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.TimeBlocking
import kotlinx.datetime.TimeZone
import kotlinx.serialization.encodeToString

/**
 * Translation of the KMP event into the full wire detail sent to the watch on request. Mirrors the
 * phone's `Event.toEventDetailUi` mapping (same fields, serialized instead of composed): times are
 * the event's own instants, floating walls resolved in [deviceTimeZone] per RFC 5545 FORM #1.
 */
fun Event.toWearEventDetail(
    calendar: Calendar,
    emailsByUserId: Map<AccountId, String>,
    deviceTimeZone: TimeZone,
): WearEventDetail = WearEventDetail(
    occurrenceId = WearProtocolJson.json.encodeToString<OccurrenceId>(occurrenceId),
    title = title,
    status = status.toWearEventStatus(),
    startEpochMs = timing.startInstant(deviceTimeZone).toEpochMilliseconds(),
    endEpochMs = timing.endInstant(deviceTimeZone).toEpochMilliseconds(),
    isAllDay = timing.isAllDay,
    sourceColor = colors.sourceColor,
    calendarColor = colors.calendarSourceColor.argb,
    calendarName = calendar.displayName,
    // A booked room shows its resource name when known locally, like the phone's `Location.toLocationUi`
    location = when (val eventLocation = location) {
        is Location.Place -> eventLocation.text
        is Location.BookableRoom -> eventLocation.resource?.name
        null -> null
    },
    description = description,
    attendees = attendees.map { it.toWearAttendee(isMe = it.email == emailsByUserId[accountId]) },
    isOccupied = timeBlocking != TimeBlocking.DoesNotBlock, // null is considered as occupied
)

private fun EventStatus?.toWearEventStatus(): String = when (this) {
    EventStatus.TENTATIVE -> WearEventStatus.TENTATIVE
    EventStatus.CANCELLED -> WearEventStatus.CANCELLED
    else -> WearEventStatus.CONFIRMED
}

private fun Attendee.toWearAttendee(isMe: Boolean): WearAttendee = WearAttendee(
    email = email,
    displayName = displayName,
    status = when (status) {
        ParticipationStatus.Accepted -> WearParticipationStatus.ACCEPTED
        ParticipationStatus.Declined -> WearParticipationStatus.DECLINED
        ParticipationStatus.Tentative -> WearParticipationStatus.TENTATIVE
        // A delegated invitation is still unanswered for this attendee: keep the pending semantics
        ParticipationStatus.NeedsAction, ParticipationStatus.Delegated -> WearParticipationStatus.NEEDS_ACTION
    },
    isMe = isMe,
)
