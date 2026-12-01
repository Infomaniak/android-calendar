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
package com.infomaniak.calendar.ui.screen.eventDetail.form

import androidx.compose.foundation.text.input.TextFieldState
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendarGroup
import com.infomaniak.calendar.components.eventdetail.models.EventDetailTiming
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.foundation.models.AttendeeUi
import com.infomaniak.calendar.components.foundation.models.AvatarStrategy
import com.infomaniak.calendar.components.foundation.models.OrganizerSource
import com.infomaniak.calendar.components.foundation.models.ParticipantUi
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.utils.addParticipant
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailUiState
import com.infomaniak.calendar.ui.screen.eventDetail.model.EventCreationCalendars
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Duration

object FromInitializer {
    fun emptyForm(
        date: LocalDate,
        timeZone: TimeZone,
        eventDuration: Duration,
        creationCalendars: EventCreationCalendars,
    ): EventFormState = EventFormState.default(
        calendar = creationCalendars.initialCalendar,
        date = date,
        timeZone = timeZone,
        eventDuration = eventDuration,
        calendars = creationCalendars.calendars,
    )

    /** @param defaultTimeZone The time zone of the event's start and end when they have none, e.g. all-day. */
    fun editForm(event: EventDetailUi, defaultTimeZone: TimeZone): EventFormState = event.toFormState(
        startDate = event.start.atTimeZone.date,
        defaultTimeZone = defaultTimeZone,
        calendar = event.calendar,
        calendars = event.calendars,
        participants = event.attendees.all.toSet(),
        organizerSource = OrganizerSource.Static(event.organizer),
    )

    /** A copy of the event of [occurrenceId] moved to [date], or an empty form when that event no longer exists. */
    fun duplicateForm(
        date: LocalDate,
        eventState: EventDetailUiState.Displayable.Success,
        creationCalendars: EventCreationCalendars,
        defaultTimeZone: TimeZone,
    ): EventFormState {
        val event = eventState.eventDetail

        val eventCalendar = creationCalendars
            .calendars
            .flatMap { it.calendars }
            .find { it.id == event.calendar.id }
            ?: creationCalendars.initialCalendar
        val organizerSource = eventCalendar.organizerAttendeeUi?.let(OrganizerSource::Dynamic)

        val participants = buildSet {
            // Invites the attendees anew, without their replies nor organizer role, the owner of calendar organizes the copy as Me
            event.invitees().forEach {
                addParticipant(it.copy(status = ParticipationStatus.NeedsAction, isOrganizer = false), organizerSource)
            }
        }

        return event.toFormState(
            startDate = date,
            defaultTimeZone = defaultTimeZone,
            calendar = eventCalendar,
            calendars = creationCalendars.calendars,
            participants = participants,
            organizerSource = organizerSource,
        )
    }

    /** The form of the event, moved to [startDate] with the same start time and duration. */
    private fun EventDetailUi.toFormState(
        startDate: LocalDate,
        defaultTimeZone: TimeZone,
        calendar: EventDetailCalendar,
        calendars: List<EventDetailCalendarGroup>,
        participants: Set<ParticipantUi>,
        organizerSource: OrganizerSource?,
    ): EventFormState {
        val startDateTime = start.atTimeZone
        val endDateTime = end.atTimeZone
        val dayShift = startDateTime.date.daysUntil(startDate)
        // KMP ends an all-day event on the day after it, the form shows its last day
        val endDate = if (isAllDay) endDateTime.date.minus(1, DateTimeUnit.DAY) else endDateTime.date

        return EventFormState(
            titleTextState = TextFieldState(title),
            calendar = calendar,
            eventColor = eventColorChoice,
            isAllDay = isAllDay,
            start = startDate.atTime(startDateTime.time),
            startTimeZone = start.timeZoneOr(defaultTimeZone),
            end = endDate.plus(dayShift, DateTimeUnit.DAY).atTime(endDateTime.time),
            endTimeZone = end.timeZoneOr(defaultTimeZone),
            hasEndEverBeenTouched = false,
            location = location,
            participants = participants,
            organizerSource = organizerSource,
            isKMeetUrlEnabled = kMeetUrl != null,
            descriptionTextState = TextFieldState(description.orEmpty()),
            reminders = reminders,
            isOccupied = isOccupied,
            isPublic = classification == EventDetailUi.Classification.Public,
            calendars = calendars,
        )
    }

    /** The attendees of the event, led by its organizer when the attendees leave the organizer out. */
    private fun EventDetailUi.invitees(): List<AttendeeUi> {
        val organizer = organizer ?: return attendees.all
        if (attendees.all.any { it.email.equals(organizer.email, ignoreCase = true) }) return attendees.all

        val organizerAttendee = AttendeeUi(
            email = organizer.email,
            displayName = organizer.displayName,
            status = ParticipationStatus.Accepted,
            avatar = AvatarStrategy.ToCompute,
            isOrganizer = true,
        )
        return listOf(organizerAttendee) + attendees.all
    }

    private fun EventDetailTiming.timeZoneOr(default: TimeZone): TimeZone = (this as? EventDetailTiming.Precise)?.timeZone ?: default
}
