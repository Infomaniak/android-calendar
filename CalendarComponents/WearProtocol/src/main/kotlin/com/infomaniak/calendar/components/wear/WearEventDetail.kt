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
package com.infomaniak.calendar.components.wear

import kotlinx.serialization.Serializable

/**
 * Full detail of one event occurrence, fetched on demand by the watch (message channel) since the
 * compact planning DataItem deliberately omits heavy fields. Times are epoch milliseconds of the
 * occurrence's display bounds for the day it was opened from.
 */
@Serializable
data class WearEventDetail(
    /** Opaque JSON serialization of the phone's `OccurrenceId`. */
    val occurrenceId: String,
    val title: String,
    /** One of [WearEventStatus] values. */
    val status: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val isAllDay: Boolean,
    val sourceColor: Int,
    val calendarColor: Int,
    val calendarName: String,
    val location: String? = null,
    val description: String? = null,
    val attendees: List<WearAttendee> = emptyList(),
    /** Whether the event blocks time (busy). */
    val isOccupied: Boolean = true,
)

/** One attendee of an event, with [isMe] singling out the current user's own attendance. */
@Serializable
data class WearAttendee(
    val email: String,
    val displayName: String? = null,
    /** One of [WearParticipationStatus] values. */
    val status: String,
    val isMe: Boolean = false,
)

/** Participation status, mirroring the UI model used on the phone. */
object WearParticipationStatus {
    const val ACCEPTED = "Accepted"
    const val DECLINED = "Declined"
    const val TENTATIVE = "Tentative"
    const val NEEDS_ACTION = "NeedsAction"
}
