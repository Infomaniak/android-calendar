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
package com.infomaniak.calendar.notification.invitation

import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus

/** A change of an invitation worth a notification, the event itself being read again when notifying. */
sealed interface InvitationChange {
    val occurrenceId: OccurrenceId

    /** Tags its notification, so a later change of the same kind replaces it rather than piling up. */
    val notificationTag: String

    /** The user was invited to the event of [occurrenceId]. */
    data class NewInvitation(override val occurrenceId: OccurrenceId) : InvitationChange {
        override val notificationTag: String get() = "invitation#${occurrenceId.value}"
    }

    /** [attendeeEmail] replied [status] to the event of [occurrenceId], which the user organizes. */
    data class AttendeeReplied(
        override val occurrenceId: OccurrenceId,
        val attendeeEmail: String,
        val status: ParticipationStatus,
    ) : InvitationChange {
        override val notificationTag: String get() = "invitation-reply#${occurrenceId.value}#${attendeeEmail.lowercase()}"
    }
}
