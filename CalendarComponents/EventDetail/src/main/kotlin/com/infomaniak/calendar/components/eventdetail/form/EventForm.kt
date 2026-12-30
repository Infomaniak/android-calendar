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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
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
import com.infomaniak.calendar.components.eventdetail.component.ReminderItemEditable
import com.infomaniak.calendar.components.eventdetail.component.Section
import com.infomaniak.calendar.components.eventdetail.component.TitleEditable
import com.infomaniak.calendar.components.eventdetail.component.dateAndTimeEditable
import com.infomaniak.calendar.components.eventdetail.component.item
import com.infomaniak.calendar.components.eventdetail.component.recurrence.RecurrencePreset
import com.infomaniak.calendar.components.eventdetail.component.recurrence.RecurrencePresetDialog
import com.infomaniak.calendar.components.eventdetail.component.rememberSelectedEntryState
import com.infomaniak.calendar.components.eventdetail.component.reminder.AddReminderButton
import com.infomaniak.calendar.components.eventdetail.component.reminder.ReminderOffsetDialog
import com.infomaniak.calendar.components.eventdetail.detail.component.DescriptionEditable
import com.infomaniak.calendar.components.eventdetail.detail.locations
import com.infomaniak.calendar.components.eventdetail.form.component.AllDaySwitch
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.eventdetail.modifier.EventSharedElement
import com.infomaniak.calendar.components.eventdetail.modifier.ProvideEventSharedTransition
import com.infomaniak.calendar.components.eventdetail.modifier.eventSharedBounds
import com.infomaniak.calendar.components.eventdetail.modifier.eventSharedElement
import com.infomaniak.calendar.components.eventdetail.modifier.reminderSharedBounds
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendarGroups
import com.infomaniak.calendar.components.foundation.models.RoomAvailability
import com.infomaniak.calendar.components.foundation.utils.rememberInitialFocusRequester
import com.infomaniak.core.common.utils.today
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
    onCustomReminderClick: () -> Unit,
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
                    isUrlInvalid = { state.isKMeetUrlInvalid },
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

        var isReminderOffsetDialogVisible by rememberSaveable { mutableStateOf(false) }

        ReminderItemsSection(
            reminders = state.reminders,
            isAllDay = state::isAllDay,
            onRemove = { reminder -> state.reminders.remove(reminder) },
            onAddClick = { isReminderOffsetDialogVisible = true },
        )

        ReminderDialog(
            reminders = state.reminders,
            isAllDay = state::isAllDay,
            onCustomReminderClick = onCustomReminderClick,
            isReminderOffsetDialogVisible = isReminderOffsetDialogVisible,
            setIsReminderOffsetDialogVisible = { isReminderOffsetDialogVisible = it },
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

@Composable
private fun ReminderDialog(
    reminders: SnapshotStateList<EventDetailUi.Reminder>,
    isAllDay: () -> Boolean,
    onCustomReminderClick: () -> Unit,
    isReminderOffsetDialogVisible: Boolean,
    setIsReminderOffsetDialogVisible: (Boolean) -> Unit,
) {
    if (isReminderOffsetDialogVisible) {
        ReminderOffsetDialog(
            isAllDay = isAllDay(),
            onOffsetSelect = { offset ->
                if (offset != null) {
                    reminders.add(
                        EventDetailUi.Reminder(
                            type = EventDetailUi.Reminder.Type.Push,
                            time = ReminderTime.Offset(offset),
                        ),
                    )
                }
                setIsReminderOffsetDialogVisible(false)
            },
            onCustomClick = {
                setIsReminderOffsetDialogVisible(false)
                onCustomReminderClick()
            },
            onDismissRequest = { setIsReminderOffsetDialogVisible(false) },
        )
    }
}

@Composable
private fun ReminderItemsSection(
    reminders: SnapshotStateList<EventDetailUi.Reminder>,
    isAllDay: () -> Boolean,
    onRemove: (EventDetailUi.Reminder) -> Unit,
    onAddClick: () -> Unit,
) {
    val initialReminders = remember { reminders.toSet() }

    // Removed reminders leave the state at once, but stay rendered until they've animated out
    var lastRenderedReminders by remember { mutableStateOf(reminders.toList()) }
    val renderedReminders = reminders.plusExitingFrom(lastRenderedReminders)
    // An exiting reminder keeps the mode it was made for, as the toggle clears the reminders
    val isAnAllDayReminder = remember { isAllDay() }
    SideEffect { lastRenderedReminders = renderedReminders }

    Section(Modifier.animateContentSize()) {
        renderedReminders.forEach { reminder ->
            item { shapes ->
                key(reminder) { // Required for proper appearance/disappearance animation
                    AnimatedReminderItem(
                        reminder = reminder,
                        isAllDay = isAnAllDayReminder,
                        isVisible = reminder in reminders,
                        onRemoveClick = { onRemove(reminder) },
                        onExitFinish = { lastRenderedReminders -= reminder },
                        // Reminders already there on entry don't animate in, nor clash with the shared-element transition
                        animateEnter = reminder !in initialReminders,
                        shapes = shapes,
                    )
                }
            }
        }

        if (reminders.size < EventFormState.MAX_REMINDERS) {
            item {
                AddReminderButton(onClick = onAddClick, shapes = it)
            }
        }
    }
}

/** A [ReminderItemEditable] that expands in, and shrinks out when no longer [isVisible], calling [onExitFinish] once gone. */
@Composable
private fun AnimatedReminderItem(
    reminder: EventDetailUi.Reminder,
    isVisible: Boolean,
    onRemoveClick: () -> Unit,
    onExitFinish: () -> Unit,
    shapes: ListItemShapes,
    isAllDay: Boolean,
    modifier: Modifier = Modifier,
    animateEnter: Boolean = true,
) {
    val visibility = remember { MutableTransitionState(!animateEnter) }
    visibility.targetState = isVisible

    AnimatedVisibility(
        visibleState = visibility,
        modifier = modifier,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        ReminderItemEditable(
            reminder = reminder,
            isAnAllDayEvent = isAllDay,
            shapes = shapes,
            onRemoveClick = onRemoveClick,
            modifier = Modifier.reminderSharedBounds(reminder),
        )
    }

    LaunchedEffect(visibility.isIdle) {
        if (visibility.isIdle && !visibility.targetState) onExitFinish()
    }
}

/** This list, plus the items of [previous] it no longer has (the ones exiting), put back at their former index. */
private fun <T> List<T>.plusExitingFrom(previous: List<T>): List<T> {
    val result = toMutableList()
    previous.forEachIndexed { index, item ->
        if (item !in this) result.add(index.coerceAtMost(result.size), item)
    }
    return result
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
