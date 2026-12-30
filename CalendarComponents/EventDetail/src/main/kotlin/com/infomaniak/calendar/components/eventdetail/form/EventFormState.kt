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
package com.infomaniak.calendar.components.eventdetail.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.setValue
import com.infomaniak.calendar.components.eventdetail.models.EventColorChoice
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendarGroup
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.EventDraft
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.calendar.components.eventdetail.state.DateAndTimeState
import com.infomaniak.calendar.components.eventdetail.state.computeDefaultValues
import com.infomaniak.calendar.components.foundation.models.AttendeeUi
import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.calendar.components.foundation.models.OrganizerSource
import com.infomaniak.calendar.components.foundation.models.ParticipantUi
import com.infomaniak.scrollpicker.timePicker.TimeScrollPickerState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlin.time.Duration

fun interface RecurrenceFormatter {
    @Composable
    fun format(formState: EventFormState, recurrence: EventRecurrenceUi): String
}

/**
 * The editable state of an event form, one state per field.
 *
 * @param organizerSource [OrganizerSource.Dynamic] for a new event, which follows the selected calendar.
 * @param calendars The calendars the event can be put in.
 */
@Stable
class EventFormState(
    val titleTextState: TextFieldState,
    calendar: EventDetailCalendar,
    eventColor: EventColorChoice,
    isAllDay: Boolean,
    start: LocalDateTime,
    startTimeZone: TimeZone,
    end: LocalDateTime,
    endTimeZone: TimeZone,
    hasEndEverBeenTouched: Boolean,
    recurrence: EventRecurrenceUi?,
    isRecurrenceEdited: Boolean = false,
    private val recurrenceFormatter: RecurrenceFormatter,
    location: LocationUi?,
    participants: Set<ParticipantUi>,
    organizerSource: OrganizerSource?,
    isKMeetUrlEnabled: Boolean,
    kMeetUrlState: KMeetUrlState,
    val descriptionTextState: TextFieldState,
    reminders: List<EventDetailUi.Reminder>,
    availability: EventDetailUi.Availability,
    classification: EventDetailUi.Classification,
    val calendars: List<EventDetailCalendarGroup>,
) {
    val eventColorState = mutableStateOf(eventColor)
    var calendar by mutableStateOf(calendar)
        private set
    var isAllDay by mutableStateOf(isAllDay)
        private set
    val dateAndTimeState = DateAndTimeState(
        start = DateAndTimeState.Entry(
            date = mutableStateOf(start.date),
            timeState = TimeScrollPickerState(start.time),
            timeZone = mutableStateOf(startTimeZone),
        ),
        end = DateAndTimeState.Entry(
            date = mutableStateOf(end.date),
            timeState = TimeScrollPickerState(end.time),
            timeZone = mutableStateOf(endTimeZone),
        ),
        hasEndEverBeenTouched = mutableStateOf(hasEndEverBeenTouched),
    )
    /** How the event repeats, `null` when it doesn't. */
    var recurrenceUi by mutableStateOf(recurrence)
        private set
    /** Whether the user picked a recurrence here, so saving rewrites the rule even when it reads as the stored one. */
    var isRecurrenceEdited by mutableStateOf(isRecurrenceEdited)
        private set
    val recurrenceText: String?
        @Composable get() = recurrenceUi?.let { formatRecurrence(it) }

    var location by mutableStateOf(location)
    val participants = mutableStateSetOf<ParticipantUi>().apply { addAll(participants) }
    var organizerSource by mutableStateOf(organizerSource)
        private set
    val isKMeetUrlEnabled = mutableStateOf(isKMeetUrlEnabled)
    var kMeetUrlState by mutableStateOf(kMeetUrlState)
        private set
    val reminders = mutableStateListOf<EventDetailUi.Reminder>().apply { addAll(reminders) }
    val availability = mutableStateOf(availability)
    val classification = mutableStateOf(classification)

    val attendees: List<AttendeeUi> by derivedStateOf {
        val me = (this.organizerSource as? OrganizerSource.Dynamic)?.owner
        this.participants.mapNotNull { it.toAttendeeUi(me) }
    }

    internal val start get() = dateAndTimeState.start.date.atTime(dateAndTimeState.start.time)
    internal val end get() = dateAndTimeState.end.date.atTime(dateAndTimeState.end.time)

    @Composable
    fun formatRecurrence(recurrence: EventRecurrenceUi): String = recurrenceFormatter.format(this, recurrence)

    fun isValid(): Boolean = descriptionTextState.text.length <= DESCRIPTION_MAX_CHARACTERS
            && titleTextState.text.length <= TITLE_MAX_CHARACTERS
            && isKMeetUrlValid()

    private val kMeetUrl: String? get() = kMeetUrlState.text?.trim()?.ifEmpty { null }

    /** The typed kMeet URL in the chosen calendar, for the host to check and report with [setKMeetUrlValidity]. */
    val kMeetUrlToCheck: KMeetUrlCheck? get() = kMeetUrl?.let { KMeetUrlCheck(calendarId = calendar.id, url = it) }

    private var checkedKMeetUrl by mutableStateOf<CheckedKMeetUrl?>(null)

    /** Whether the typed kMeet URL was checked and found invalid, `false` while it is being checked. */
    val isKMeetUrlInvalid: Boolean
        get() {
            val check = kMeetUrlToCheck ?: return false
            return checkedKMeetUrl == CheckedKMeetUrl(check, isValid = false)
        }

    fun setKMeetUrlValidity(check: KMeetUrlCheck, isValid: Boolean) {
        checkedKMeetUrl = CheckedKMeetUrl(check, isValid)
    }

    /** No kMeet URL, or the typed one was checked and found valid: not saveable while it is being checked. */
    private fun isKMeetUrlValid(): Boolean {
        val check = kMeetUrlToCheck ?: return true
        return checkedKMeetUrl == CheckedKMeetUrl(check, isValid = true)
    }

    private data class CheckedKMeetUrl(val check: KMeetUrlCheck, val isValid: Boolean)

    fun clearKMeetUrl() {
        kMeetUrlState = KMeetUrlState.Empty
    }

    fun beginKMeetUrlGeneration() {
        kMeetUrlState = KMeetUrlState.Loading
    }

    fun setKMeetUrl(url: String) {
        kMeetUrlState = KMeetUrlState.Filled(TextFieldState(url))
    }

    fun restoreKMeetUrlAfterGeneration() {
        if (kMeetUrlState == KMeetUrlState.Loading) {
            kMeetUrlState = KMeetUrlState.Empty
        }
    }

    /** Commits a recurrence the user picked, marking the recurrence as edited. */
    fun pickRecurrence(recurrence: EventRecurrenceUi?) {
        recurrenceUi = recurrence
        isRecurrenceEdited = true
    }

    /** Organizing a new event as the owner of [calendar], who must then not also be one of its attendees. */
    fun selectCalendar(calendar: EventDetailCalendar) {
        this.calendar = calendar
        val owner = calendar.organizerAttendeeUi
        if (organizerSource is OrganizerSource.Static || owner == null) return

        participants.removeAll { it is AttendeeUi && it.email.equals(owner.email, ignoreCase = true) }
        organizerSource = OrganizerSource.Dynamic(owner)
    }

    /** Switches the event between all-day and timed, clearing its reminders. */
    fun updateIsAllDay(isAllDay: Boolean) {
        if (isAllDay == this.isAllDay) return
        this.isAllDay = isAllDay
        reminders.clear()
    }

    fun toEventDraft(): EventDraft {
        return EventDraft(
            title = titleTextState.text.toString(),
            color = eventColorState.value.getColorToStore(),
            calendarId = calendar.id,
            isAllDay = isAllDay,
            start = start,
            startTimeZone = dateAndTimeState.start.timeZone,
            end = end,
            endTimeZone = dateAndTimeState.end.timeZone,
            recurrenceUi = recurrenceUi,
            isRecurrenceEdited = isRecurrenceEdited,
            location = location,
            attendees = attendees,
            initialOrganizer = (organizerSource as? OrganizerSource.Static)?.organizer,
            kMeetUrl = kMeetUrl,
            description = descriptionTextState.text.toString().ifEmpty { null },
            reminders = reminders.toList(),
            availability = availability.value,
            classification = classification.value,
        )
    }

    companion object {
        const val DESCRIPTION_MAX_CHARACTERS = 10_000
        const val TITLE_MAX_CHARACTERS = 150
        const val MAX_REMINDERS = 5

        /** A new event on [date] in [calendar], lasting [eventDuration]. */
        fun default(
            calendar: EventDetailCalendar,
            date: LocalDate,
            timeZone: TimeZone,
            eventDuration: Duration,
            calendars: List<EventDetailCalendarGroup>,
            recurrenceFormatter: RecurrenceFormatter,
        ): EventFormState {
            val (start, end) = computeDefaultValues(date, timeZone, eventDuration)
            return default(calendar, start, end, timeZone, calendars, recurrenceFormatter)
        }

        fun default(
            calendar: EventDetailCalendar,
            start: LocalDateTime,
            end: LocalDateTime,
            timeZone: TimeZone,
            calendars: List<EventDetailCalendarGroup>,
            recurrenceFormatter: RecurrenceFormatter,
        ): EventFormState {
            return EventFormState(
                titleTextState = TextFieldState(),
                calendar = calendar,
                eventColor = EventColorChoice.Default,
                isAllDay = false,
                start = start,
                startTimeZone = timeZone,
                end = end,
                endTimeZone = timeZone,
                hasEndEverBeenTouched = false,
                recurrence = null,
                recurrenceFormatter = recurrenceFormatter,
                location = null,
                participants = emptySet(),
                organizerSource = calendar.organizerAttendeeUi?.let(OrganizerSource::Dynamic),
                isKMeetUrlEnabled = false,
                kMeetUrlState = KMeetUrlState.Empty,
                descriptionTextState = TextFieldState(),
                reminders = emptyList(),
                availability = EventDetailUi.Availability.Occupied,
                classification = EventDetailUi.Classification.Public,
                calendars = calendars,
            )
        }
    }
}

/** A kMeet [url] to check, valid or not depending on the organisations of the account owning [calendarId]. */
data class KMeetUrlCheck(val calendarId: String, val url: String)

@Stable
sealed interface KMeetUrlState {
    data object Empty : KMeetUrlState

    data class Filled(val textFieldState: TextFieldState) : KMeetUrlState

    data object Loading : KMeetUrlState
}

private val KMeetUrlState.text: String?
    get() = when (this) {
        KMeetUrlState.Empty, KMeetUrlState.Loading -> null
        is KMeetUrlState.Filled -> textFieldState.text.toString()
    }
