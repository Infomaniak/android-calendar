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

import androidx.compose.ui.graphics.toArgb
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.EventDraft
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.foundation.models.AttendeeUi
import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.calendar.components.foundation.models.OrganizerUi
import com.infomaniak.calendar.ui.screen.eventDetail.AttendeesUpdatePayload
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.AlarmListEdit
import com.infomaniak.multiplatform_calendar.core.domain.model.event.AttendeeEdit
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Classification
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventEditData
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSourceColor
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.MeetRoom
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Organizer
import com.infomaniak.multiplatform_calendar.core.domain.model.event.TimeBlocking
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ZonedWallClock
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.AlarmAction
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.AlarmTrigger
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.EventAlarm
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.TriggerRelation
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.UiRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.uiRecurrence
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

val EventDraft.typedCalendarId: CalendarId get() = CalendarId(calendarId)

/** Drops UI-only distinctions so drafts with the same event settings compare equal. */
fun EventDraft.withoutUiState(): EventDraft = copy(
    location = when (val currentLocation = location) {
        is LocationUi.Room -> LocationUi.Room(
            id = currentLocation.id,
            name = "",
            seats = null,
            floor = null,
            address = null,
            availability = null,
        )
        else -> currentLocation
    },
    reminders = reminders.withoutUiId(),
)

/**
 * Writes the form's fields for both creation and edition: a field added to the form only needs its line here.
 * [defaultOrganizer] organizes the event when it gets attendees without having an organizer yet.
 * [meetRoomOf] is only asked for a room when [EventDraft.kMeetUrl] differs from the one [editData] already has.
 */
suspend fun EventDraft.applyTo(
    editData: EventEditData,
    storedAlarms: List<EventAlarm>,
    defaultOrganizer: Organizer?,
    meetRoomOf: suspend (String) -> MeetRoom,
): EventEditData = editData.copy(
    title = title,
    timing = createEventTiming(currentTiming = editData.timing),
    location = location.toLocation(editData.location),
    timeBlocking = availability.toTimeBlocking(),
    classification = classification.toClassification(),
    calendarId = typedCalendarId,
    eventColor = color?.let { EventSourceColor(it.toArgb()) },
    attendees = attendees.toAttendeeEdit(),
    description = description,
    meetRoom = resolveMeetRoom(editData.meetRoom, meetRoomOf),
    organizer = (initialOrganizer?.toOrganizer() ?: defaultOrganizer).takeIf { attendees.isNotEmpty() },
    // Stored alarms KMP can't read are missing from storedAlarms, replacing the list would delete them
    alarms = if (reminders.withoutUiId() == storedAlarms.mapNotNull { it.toNotification() }.withoutUiId()) {
        editData.alarms
    } else {
        AlarmListEdit.Replace(reminders.toAlarms(storedAlarms))
    },
)

fun EventEditData.updateWithAttendeesAndOrganizer(
    attendeesUpdatePayload: AttendeesUpdatePayload,
    defaultOrganizer: Organizer?,
): EventEditData {
    return copy(
        attendees = attendeesUpdatePayload.attendees.toAttendeeEdit(),
        organizer = (attendeesUpdatePayload.organizer?.toOrganizer() ?: defaultOrganizer)
            .takeIf { attendeesUpdatePayload.attendees.isNotEmpty() },
    )
}

/** Keeps the [existing] room when it is for [EventDraft.kMeetUrl], otherwise asks [meetRoomOf] for a room on that URL. */
private suspend fun EventDraft.resolveMeetRoom(existing: MeetRoom?, meetRoomOf: suspend (String) -> MeetRoom): MeetRoom? {
    val url = kMeetUrl ?: return null
    return existing?.takeIf { it.url == url } ?: meetRoomOf(url)
}

suspend fun EventDraft.toNewEventEditData(
    defaultOrganizer: Organizer?,
    meetRoomOf: suspend (String) -> MeetRoom,
): EventEditData = applyTo(
    storedAlarms = emptyList(),
    defaultOrganizer = defaultOrganizer,
    meetRoomOf = meetRoomOf,
    editData = EventEditData(
        title = "",
        timing = EventTiming(bounds = bounds()),
        location = null,
        description = null,
        timeBlocking = null,
        calendarId = typedCalendarId,
        eventColor = null,
        alarms = AlarmListEdit.Replace(emptyList()),
        attendees = emptyList(),
        organizer = null,
        meetRoom = null,
    ),
)

fun List<AttendeeUi>.toAttendeeEdit(): List<AttendeeEdit> = map { AttendeeEdit(email = it.email, displayName = it.displayName) }

/** The form and KMP both use the inclusive last day of an all-day event. */
private fun EventDraft.bounds(): EventBounds = eventBounds(isAllDay, start, startTimeZone, end, endTimeZone)

/** The bounds the form's dates and times describe, without reading its other fields. */
fun EventFormState.bounds(): EventBounds = with(dateAndTimeState) {
    eventBounds(isAllDay, start.dateTime, start.timeZone, end.dateTime, end.timeZone)
}

/**
 * The [currentTiming] timing moved to the form's bounds, keeping its exception and extra dates.
 * Its rule is only rebuilt when the recurrence changed: either the user picked one ([EventDraft.isRecurrenceEdited]),
 * or an untouched recurrence reads differently from the stored rule at the new start date — KMP rewrites the series on
 * any rule change, but the form's days are relative to the start date, so a moved start date must move them too (an
 * "on the day" rule follows the new day). An untouched rule the form can't show is always kept.
 */
private fun EventDraft.createEventTiming(currentTiming: EventTiming): EventTiming {
    val timing = currentTiming.copy(bounds = bounds())
    if (isRecurrenceEqualWhenUpdatedTo(currentTiming)) return timing
    return timing.copy(recurrenceRule = recurrenceUi?.toRecurrenceRule(timing))
}

/** Whether saving this draft over [currentTiming] keeps its rule (see [createEventTiming]). */
fun EventDraft.isRecurrenceEqualWhenUpdatedTo(currentTiming: EventTiming): Boolean {
    // We detect recurrence edition to avoid overriding both scenarios we can't detect otherwise.
    // | Scenario (initial state, user action)            | What we want to avoid                                                  |
    // |--------------------------------------------------|------------------------------------------------------------------------|
    // | Unsupported rule, user only moves the start date | re-read may come back non-null → null != <rule> → rule wrongly deleted |
    // | Unsupported rule, user taps "None"               | null == null → "unchanged" → rule kept wrongly                         |
    if (isRecurrenceEdited) return false

    // An untouched rule the form can't show is kept, whichever way the new start date reads it back
    if (currentTiming.uiRecurrence is UiRecurrence.Unsupported) return true

    // We need to check if the recurrence has changed because the user could've changed its event start date
    val timing = currentTiming.copy(bounds = bounds())
    return recurrenceUi == timing.uiRecurrence.toEventRecurrenceUi()
}

/** The bounds of an event edited from [start] to [end], both included, when it [isAllDay]. */
fun eventBounds(
    isAllDay: Boolean,
    start: LocalDateTime,
    startTimeZone: TimeZone,
    end: LocalDateTime,
    endTimeZone: TimeZone,
): EventBounds = if (isAllDay) {
    EventBounds.AllDay(start = start.date, endInclusive = end.date)
} else {
    EventBounds.Zoned(start = ZonedWallClock(start, startTimeZone), end = ZonedWallClock(end, endTimeZone))
}

private fun EventDetailUi.Availability.toTimeBlocking(): TimeBlocking = when (this) {
    EventDetailUi.Availability.Available -> TimeBlocking.DoesNotBlock
    EventDetailUi.Availability.Occupied -> TimeBlocking.Blocks
}

private fun EventDetailUi.Classification.toClassification(): Classification = when (this) {
    EventDetailUi.Classification.Public -> Classification.Public
    EventDetailUi.Classification.Private -> Classification.Private
}

private fun OrganizerUi.toOrganizer(): Organizer = Organizer(email, displayName)

/** Alarms stored without id get a new random [EventDetailUi.Reminder.uiId] each time they're read. */
fun List<EventDetailUi.Reminder>.withoutUiId() = map { it.copy(uiId = "") }

/**
 * A notification read from a stored alarm gives that alarm back, found by its id, so it keeps the properties the form doesn't show.
 * Stored alarms the form can't show are kept as well.
 */
private fun List<EventDetailUi.Reminder>.toAlarms(storedAlarms: List<EventAlarm>): List<EventAlarm> {
    val alarms = map { notification ->
        notification.sourceId?.let { sourceId -> storedAlarms.find { it.id?.value == sourceId } } ?: notification.toAlarm()
    }

    return alarms + storedAlarms.filter { it.toNotification() == null }
}

private fun EventDetailUi.Reminder.toAlarm(): EventAlarm = EventAlarm(
    action = when (type) {
        EventDetailUi.Reminder.Type.Push -> AlarmAction.Display
        EventDetailUi.Reminder.Type.Email -> AlarmAction.Email
    },
    trigger = when (val time = time) {
        is ReminderTime.Offset -> AlarmTrigger.Relative(time.duration, TriggerRelation.Start)
        is ReminderTime.Absolute -> AlarmTrigger.Absolute(time.instant)
    },
)
