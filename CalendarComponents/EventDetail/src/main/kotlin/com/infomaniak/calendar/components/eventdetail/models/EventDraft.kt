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
package com.infomaniak.calendar.components.eventdetail.models

import android.os.Parcel
import android.os.Parcelable
import androidx.compose.ui.graphics.Color
import com.infomaniak.calendar.components.eventdetail.utils.ColorParceler
import com.infomaniak.calendar.components.foundation.models.AttendeeUi
import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.calendar.components.foundation.models.OrganizerUi
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.parcelize.Parceler
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.TypeParceler

@Parcelize
@TypeParceler<Color, ColorParceler>
@TypeParceler<TimeZone, TimeZoneParceler>
data class EventDraft(
    val title: String,
    val color: Color?,
    val calendarId: String,
    val isAllDay: Boolean,
    val start: LocalDateTime,
    val startTimeZone: TimeZone,
    val end: LocalDateTime,
    val endTimeZone: TimeZone,
    val recurrenceUi: EventRecurrenceUi?,
    /** Whether the user picked a recurrence, so saving rewrites the rule even when it reads as the stored one. */
    val isRecurrenceEdited: Boolean = false,
    val location: LocationUi?,
    val attendees: List<AttendeeUi>,
    val initialOrganizer: OrganizerUi?,
    val kMeetUrl: String?,
    val description: String?,
    val reminders: List<EventDetailUi.Reminder>,
    val availability: EventDetailUi.Availability,
    val classification: EventDetailUi.Classification,
) : Parcelable

private object TimeZoneParceler : Parceler<TimeZone> {
    override fun create(parcel: Parcel): TimeZone = TimeZone.of(checkNotNull(parcel.readString()))

    override fun TimeZone.write(parcel: Parcel, flags: Int) = parcel.writeString(id)
}
