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
import androidx.compose.runtime.produceState
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.form.KMeetUrlState
import com.infomaniak.calendar.components.eventdetail.form.RecurrenceFormatter
import com.infomaniak.calendar.components.eventdetail.models.EventDetailRecurrence
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendarGroup
import com.infomaniak.calendar.components.eventdetail.models.EventDetailTiming
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.eventdetail.state.atEightInTheMorning
import com.infomaniak.calendar.components.eventdetail.state.computeDefaultValues
import com.infomaniak.calendar.components.foundation.models.AttendeeUi
import com.infomaniak.calendar.components.foundation.models.AvatarStrategy
import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.calendar.components.foundation.models.OrganizerSource
import com.infomaniak.calendar.components.foundation.models.ParticipantUi
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.utils.addParticipant
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailUiState
import com.infomaniak.calendar.ui.screen.eventDetail.model.EventCreationCalendars
import com.infomaniak.calendar.utils.bounds
import com.infomaniak.calendar.utils.toLocalizedString
import com.infomaniak.multiplatform_calendar.bookable_resources.domain.model.BookableResource
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration

object FormInitializer {
    val recurrenceFormatter = RecurrenceFormatter { formState, recurrence ->
        val timing = EventTiming(bounds = formState.bounds())
        produceState("", recurrence, timing) {
            value = recurrence.toLocalizedString(timing)
        }.value
    }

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
        recurrenceFormatter = recurrenceFormatter,
    )

    fun timeRangeForm(
        start: LocalDateTime,
        end: LocalDateTime,
        timeZone: TimeZone,
        creationCalendars: EventCreationCalendars,
    ): EventFormState {
        val bounds = TimeBounds(
            start = start,
            endDate = end.date,
            endTime = end.time,
            startTimeZone = timeZone,
            endTimeZone = timeZone,
            duration = end.toInstant(TimeZone.UTC) - start.toInstant(TimeZone.UTC),
            isAllDay = false,
        )
        val safeBounds = if (bounds.overlapDueToDst()) bounds.preserveDuration() else bounds

        return EventFormState.default(
            calendar = creationCalendars.initialCalendar,
            start = safeBounds.start,
            end = safeBounds.endDate.atTime(safeBounds.endTime),
            timeZone = timeZone,
            calendars = creationCalendars.calendars,
            recurrenceFormatter = recurrenceFormatter,
        )
    }

    /** @param defaultTimeZone The time zone of the event's start and end when they have none, e.g. all-day. */
    fun editForm(event: EventDetailUi, defaultTimeZone: TimeZone, defaultEventDuration: Duration): EventFormState {
        val bounds = adaptTimeBounds(event, defaultTimeZone)

        return event.toFormState(
            start = bounds.start,
            end = bounds.endDate.atTime(bounds.endTime),
            defaultTimeZone = defaultTimeZone,
            defaultEventDuration = defaultEventDuration,
            calendar = event.calendar,
            calendars = event.calendars,
            location = event.location,
            participants = event.attendees.all.toSet(),
            organizerSource = OrganizerSource.Static(event.organizer),
            reminders = event.reminders,
            recurrence = (event.recurrence as? EventDetailRecurrence.Recurrence)?.recurrenceUi,
        )
    }

    /** A copy of the event of [occurrenceId] moved to [date], or an empty form when that event no longer exists. */
    suspend fun duplicateForm(
        date: LocalDate,
        eventState: EventDetailUiState.Displayable.Success,
        creationCalendars: EventCreationCalendars,
        defaultTimeZone: TimeZone,
        defaultEventDuration: Duration,
        getBookableResources: suspend (calendarId: String) -> List<BookableResource>?,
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

        val bounds = adaptTimeBounds(event, defaultTimeZone).shiftedTo(date)
        val safeBounds = if (bounds.overlapDueToDst()) bounds.preserveDuration() else bounds

        val location = event.location.dropIfRoomIsNotAccessible(getBookableResources, eventCalendar.id)

        return event.toFormState(
            start = safeBounds.start,
            end = safeBounds.endDate.atTime(safeBounds.endTime),
            defaultTimeZone = defaultTimeZone,
            defaultEventDuration = defaultEventDuration,
            calendar = eventCalendar,
            calendars = creationCalendars.calendars,
            location = location,
            participants = participants,
            organizerSource = organizerSource,
            reminders = event.reminders.filter { it.time is ReminderTime.Offset }, // Drop absolute reminder times
        )
    }

    /** The form of the event, moved to [startDate] with the same start/end local times and calendar-day span. */
    private fun EventDetailUi.toFormState(
        start: LocalDateTime,
        end: LocalDateTime,
        defaultTimeZone: TimeZone,
        defaultEventDuration: Duration,
        calendar: EventDetailCalendar,
        calendars: List<EventDetailCalendarGroup>,
        location: LocationUi?,
        participants: Set<ParticipantUi>,
        organizerSource: OrganizerSource?,
        reminders: List<EventDetailUi.Reminder>,
        recurrence: EventRecurrenceUi? = null,
    ): EventFormState {
        val (start, end) = if (isAllDay) {
            val (startTime, endTime) = getDefaultTimesForAllDay(start.date, defaultTimeZone, defaultEventDuration)
            start.date.atTime(startTime) to end.date.atTime(endTime)
        } else {
            start to end
        }

        return EventFormState(
            titleTextState = TextFieldState(title),
            calendar = calendar,
            eventColor = eventColorChoice,
            isAllDay = isAllDay,
            start = start,
            startTimeZone = this.start.timeZoneOr(defaultTimeZone),
            end = end,
            endTimeZone = this.end.timeZoneOr(defaultTimeZone),
            hasEndEverBeenTouched = false,
            recurrence = recurrence,
            recurrenceFormatter = recurrenceFormatter,
            location = location,
            participants = participants,
            organizerSource = organizerSource,
            isKMeetUrlEnabled = kMeetUrl != null,
            kMeetUrlState = kMeetUrl?.takeIf(String::isNotEmpty)
                ?.let { KMeetUrlState.Filled(TextFieldState(it)) }
                ?: KMeetUrlState.Empty,
            descriptionTextState = TextFieldState(description.orEmpty()),
            reminders = reminders,
            isOccupied = isOccupied,
            isPublic = classification == EventDetailUi.Classification.Public,
            calendars = calendars,
        )
    }

    /**
     * The start and end times of a timed event replacing an all-day one: the default ones of a new event on [startDate],
     * or 8:00 and [eventDuration] later when they pass midnight.
     */
    private fun getDefaultTimesForAllDay(
        startDate: LocalDate,
        timeZone: TimeZone,
        eventDuration: Duration,
    ): Pair<LocalTime, LocalTime> {
        val (defaultStart, defaultEnd) = computeDefaultValues(startDate, timeZone, eventDuration)
        val passesMidnight = defaultStart.date != startDate || defaultEnd.date != defaultStart.date

        val (start, end) = if (passesMidnight) startDate.atEightInTheMorning(
            timeZone,
            eventDuration,
        ) else defaultStart to defaultEnd
        return start.time to end.time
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
    // Drop room if the new calendar doesn't have access to it
    private suspend fun LocationUi?.dropIfRoomIsNotAccessible(
        getBookableResources: suspend (String) -> List<BookableResource>?,
        calendarId: String,
    ): LocationUi? = takeUnless { room ->
        if (room !is LocationUi.Room) return@takeUnless false // Keep plain locations

        // Drop room if we can't ensure it's available
        val availableBookableResources = getBookableResources(calendarId) ?: return@takeUnless true

        // Drop room if we can't find the room in the list of available rooms
        availableBookableResources.none { it.uuid.value == room.id }
    }

    private fun EventDetailTiming.timeZoneOr(default: TimeZone): TimeZone =
        (this as? EventDetailTiming.Precise)?.timeZone ?: default

    private fun adaptTimeBounds(event: EventDetailUi, defaultTimeZone: TimeZone): TimeBounds {
        val start = event.start.atTimeZone
        val end = event.end.atTimeZone
        // KMP ends an all-day event on the day after it, the form shows its last day
        val endDate = if (event.isAllDay) end.date.minus(1, DateTimeUnit.DAY) else end.date

        val startTimeZone = event.start.timeZoneOr(defaultTimeZone)
        val endTimeZone = event.end.timeZoneOr(defaultTimeZone)

        return TimeBounds(
            start = start,
            endDate = endDate,
            endTime = end.time,
            startTimeZone = startTimeZone,
            endTimeZone = endTimeZone,
            duration = end.toInstant(endTimeZone) - start.toInstant(startTimeZone),
            isAllDay = event.isAllDay,
        )
    }
}

internal data class TimeBounds(
    val start: LocalDateTime,
    val endDate: LocalDate,
    val endTime: LocalTime,
    private val startTimeZone: TimeZone,
    private val endTimeZone: TimeZone,
    private val duration: Duration,
    private val isAllDay: Boolean,
) {
    /**
     * Preserves the wall clock times of both bounds but shifts bounds day range so the range starts on [date]
     */
    fun shiftedTo(date: LocalDate): TimeBounds {
        val dayShift = start.date.daysUntil(date)

        return copy(
            start = date.atTime(start.time),
            endDate = endDate.plus(dayShift, DateTimeUnit.DAY),
        )
    }

    fun overlapDueToDst(): Boolean {
        if (isAllDay || duration <= Duration.ZERO) return false
        return endInstant <= startInstant
    }

    /**
     * Preserves the wall clock times of the start bound and preserve the duration of the initial range without preserving wall
     * clock times. This is a fallback strategy when preserving wall clock times lead to negative duration event bounds.
     */
    fun preserveDuration(): TimeBounds {
        val end = (startInstant + duration).toLocalDateTime(endTimeZone)
        return copy(endDate = end.date, endTime = end.time)
    }

    private val startInstant get() = start.toInstant(startTimeZone)
    private val endInstant get() = endDate.atTime(endTime).toInstant(endTimeZone)
}
