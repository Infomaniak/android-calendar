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

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.eventdetail.component.AttendeesButton
import com.infomaniak.calendar.components.eventdetail.component.CalendarEditable
import com.infomaniak.calendar.components.eventdetail.component.ClassificationStatusEditable
import com.infomaniak.calendar.components.eventdetail.component.KMeetEditable
import com.infomaniak.calendar.components.eventdetail.component.OccupiedStatusEditable
import com.infomaniak.calendar.components.eventdetail.component.RecurrenceEditable
import com.infomaniak.calendar.components.eventdetail.component.Section
import com.infomaniak.calendar.components.eventdetail.component.TitleEditable
import com.infomaniak.calendar.components.eventdetail.component.dateAndTimeEditable
import com.infomaniak.calendar.components.eventdetail.component.item
import com.infomaniak.calendar.components.eventdetail.component.recurrence.RecurrencePreset
import com.infomaniak.calendar.components.eventdetail.component.recurrence.RecurrencePresetDialog
import com.infomaniak.calendar.components.eventdetail.component.rememberSelectedEntryState
import com.infomaniak.calendar.components.eventdetail.detail.component.DescriptionEditable
import com.infomaniak.calendar.components.eventdetail.detail.locations
import com.infomaniak.calendar.components.eventdetail.form.component.AllDaySwitch
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.eventdetail.modifier.EventSharedElement
import com.infomaniak.calendar.components.eventdetail.modifier.ProvideEventSharedTransition
import com.infomaniak.calendar.components.eventdetail.modifier.eventSharedBounds
import com.infomaniak.calendar.components.eventdetail.modifier.eventSharedElement
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendarGroups
import com.infomaniak.calendar.components.foundation.models.RoomAvailability
import com.infomaniak.calendar.components.foundation.utils.rememberInitialFocusRequester
import com.infomaniak.core.common.utils.today
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Reusable component for both the creation and the edition of an event.
 *
 * [sharedTransitionScope] and [animatedVisibilityScope] animate associated components between detail and editing.
 */
@Composable
fun EventForm(
    state: EventFormState,
    firstDayOfWeek: DayOfWeek,
    roomAvailability: () -> RoomAvailability,
    onAttendeesClick: () -> Unit,
    onLocationClick: () -> Unit,
    onTimeZoneClick: (isStart: Boolean) -> Unit,
    onCustomReminderClick: (EventDetailUi.Reminder.Type) -> Unit,
    onCustomRecurrenceClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onGenerateKMeetUrl: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) = ProvideEventSharedTransition(sharedTransitionScope, animatedVisibilityScope) {
    var isRecurrencePresetDialogVisible by rememberSaveable { mutableStateOf(false) }

    Column(modifier.padding(contentPadding)) {
        val focusRequester = rememberInitialFocusRequester(shouldRequestFocus = { state.titleTextState.text.isEmpty() })
        Section {
            item {
                TitleEditable(
                    dotColor = { state.eventColorState.value.getColor(state.calendar) },
                    shapes = it,
                    textFieldState = state.titleTextState,
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .eventSharedElement(EventSharedElement.Title),
                )
            }
        }

        val selectedEntryState = rememberSelectedEntryState()
        Section {
            item { shapes ->
                AllDaySwitch(
                    checked = state::isAllDay,
                    onCheckedChange = state::updateIsAllDay,
                    shapes = shapes,
                )
            }

            dateAndTimeEditable(
                dateAndTimeState = state.dateAndTimeState,
                isAllDay = state::isAllDay,
                selectedEntryState = selectedEntryState,
                onTimeZoneClick = onTimeZoneClick,
                firstDayOfWeek = firstDayOfWeek,
            )

            item {
                RecurrenceEditable(
                    text = { state.recurrenceText },
                    onClick = { isRecurrencePresetDialogVisible = true },
                    shapes = it,
                )
            }
        }

        Section {
            item {
                AttendeesButton(
                    attendees = { state.attendees },
                    onClick = onAttendeesClick,
                    shapes = it,
                    modifier = Modifier.eventSharedElement(EventSharedElement.Attendees),
                )
            }

            item {
                KMeetEditable(
                    state = { state.kMeetUrlState },
                    shapes = it,
                    onGenerateKMeetUrl = onGenerateKMeetUrl,
                    onClearKMeetUrl = state::clearKMeetUrl,
                    modifier = Modifier
                        .eventSharedElement(EventSharedElement.KMeet)
                        .animateContentSize(),
                )
            }

            locations(
                location = { state.location },
                roomAvailability = roomAvailability,
                onClick = onLocationClick,
                onRemoveClick = { state.location = null },
            )
        }

        Section {
            item {
                DescriptionEditable(
                    state = state.descriptionTextState,
                    shapes = it,
                )
            }
        }

        EditableReminders(
            reminders = state.reminders,
            isAllDay = state::isAllDay,
            onAdd = state.reminders::add,
            onRemove = state.reminders::remove,
            onCustomReminderClick = onCustomReminderClick,
            modifier = Modifier.padding(top = EsdsTheme.spacing.md),
        )

        Section {
            item {
                OccupiedStatusEditable(
                    availability = state.availability::value,
                    onSelect = { state.availability.value = it },
                    modifier = Modifier.eventSharedBounds(EventSharedElement.OccupiedStatus),
                    shapes = it,
                )
            }

            item {
                ClassificationStatusEditable(
                    classification = state.classification::value,
                    onSelect = { state.classification.value = it },
                    modifier = Modifier.eventSharedBounds(EventSharedElement.ClassificationStatus),
                    shapes = it,
                )
            }

            item {
                CalendarEditable(
                    selectedCalendar = state.calendar,
                    calendarCount = state.calendars.sumOf { it.calendars.size },
                    onClick = onCalendarClick,
                    modifier = Modifier.eventSharedBounds(EventSharedElement.Calendar),
                    shapes = it,
                )
            }
        }
    }

    if (isRecurrencePresetDialogVisible) {
        RecurrencePresetDialog(
            selectedItem = state.recurrenceUi,
            onRecurrenceClick = {
                when (it) {
                    RecurrencePreset.Custom -> onCustomRecurrenceClick()
                    else -> state.pickRecurrence(it.eventRecurrenceUi)
                }
                isRecurrencePresetDialogVisible = false
            },
            onDismissRequest = { isRecurrencePresetDialogVisible = false },
        )
    }
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            val state = remember {
                EventFormState.default(
                    calendar = previewEventDetailCalendar,
                    date = Clock.today(),
                    timeZone = TimeZone.currentSystemDefault(),
                    eventDuration = 1.hours,
                    calendars = previewEventDetailCalendarGroups,
                    recurrenceFormatter = { _, _ -> "Every day" },
                ).apply {
                    titleTextState.setTextAndPlaceCursorAtEnd("Event title")
                    reminders.add(
                        EventDetailUi.Reminder(EventDetailUi.Reminder.Type.Push, ReminderTime.Offset((-15).minutes)),
                    )
                }
            }
            EventForm(
                state = state,
                firstDayOfWeek = DayOfWeek.MONDAY,
                roomAvailability = { RoomAvailability.Available },
                onAttendeesClick = {},
                onLocationClick = {},
                onTimeZoneClick = {},
                onCustomReminderClick = {},
                onCustomRecurrenceClick = {},
                onCalendarClick = {},
                onGenerateKMeetUrl = {},
                contentPadding = PaddingValues(16.dp),
            )
        }
    }
}
