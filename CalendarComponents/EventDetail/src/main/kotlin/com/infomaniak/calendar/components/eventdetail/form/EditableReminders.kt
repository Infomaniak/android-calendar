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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.eventdetail.component.ReminderItemEditable
import com.infomaniak.calendar.components.eventdetail.component.reminder.AddReminderButton
import com.infomaniak.calendar.components.eventdetail.component.reminder.ReminderOffsetDialog
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.eventdetail.modifier.reminderSharedBounds
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * The [reminders] being edited, split by type: the notifications, then the emails. Each reminder is removable, and each group
 * ends with a button adding one of its type while there are fewer than [maxReminders] in total.
 *
 * The button opens the reminder offset dialog, which adds a reminder of that type or, for any other offset, calls
 * [onCustomReminderClick] with that type. Removed reminders animate out.
 *
 * @param isAllDay Whether the reminders are those of an all-day event, read once per reminder when it appears.
 */
@Composable
fun EditableReminders(
    reminders: List<EventDetailUi.Reminder>,
    isAllDay: () -> Boolean,
    onAdd: (EventDetailUi.Reminder) -> Unit,
    onRemove: (EventDetailUi.Reminder) -> Unit,
    onCustomReminderClick: (EventDetailUi.Reminder.Type) -> Unit,
    modifier: Modifier = Modifier,
    maxReminders: Int = EventFormState.MAX_REMINDERS,
) {
    var reminderOffsetDialogType by rememberSaveable { mutableStateOf<EventDetailUi.Reminder.Type?>(null) }
    val canAdd = reminders.size < maxReminders

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.md)) {
        ReminderTypeOrder.forEach { type ->
            ReminderItems(
                type = type,
                reminders = reminders.filter { it.type == type },
                isAllDay = isAllDay,
                canAdd = canAdd,
                onRemove = onRemove,
                onAddClick = { reminderOffsetDialogType = type },
            )
        }
    }

    reminderOffsetDialogType?.let { type ->
        ReminderOffsetDialog(
            isAllDay = isAllDay(),
            onOffsetSelect = { offset ->
                if (offset != null) onAdd(EventDetailUi.Reminder(type = type, time = ReminderTime.Offset(offset)))
                reminderOffsetDialogType = null
            },
            onCustomClick = {
                reminderOffsetDialogType = null
                onCustomReminderClick(type)
            },
            onDismissRequest = { reminderOffsetDialogType = null },
        )
    }
}

private val ReminderTypeOrder = listOf(EventDetailUi.Reminder.Type.Push, EventDetailUi.Reminder.Type.Email)

/** The [reminders] of one [type], followed by the button adding one of that type when [canAdd]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReminderItems(
    type: EventDetailUi.Reminder.Type,
    reminders: List<EventDetailUi.Reminder>,
    isAllDay: () -> Boolean,
    canAdd: Boolean,
    onRemove: (EventDetailUi.Reminder) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialReminders = remember { reminders.toSet() }

    // Removed reminders leave the state at once, but stay rendered until they've animated out
    var lastRenderedReminders by remember { mutableStateOf(reminders.toList()) }
    val renderedReminders = reminders.plusExitingFrom(lastRenderedReminders)
    SideEffect { lastRenderedReminders = renderedReminders }

    val count = renderedReminders.size + if (canAdd) 1 else 0
    Column(
        modifier = modifier.animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        renderedReminders.forEachIndexed { index, reminder ->
            key(reminder) { // Required for proper appearance/disappearance animation
                // A reminder keeps the kind of event it was made for, even while exiting after a switch to the other kind
                val isAnAllDayReminder = remember { isAllDay() }
                AnimatedReminderItem(
                    reminder = reminder,
                    isAllDay = isAnAllDayReminder,
                    isVisible = reminder in reminders,
                    onRemoveClick = { onRemove(reminder) },
                    onExitFinish = { lastRenderedReminders -= reminder },
                    // Reminders already there on entry don't animate in, nor clash with the shared-element transition
                    animateEnter = reminder !in initialReminders,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
                )
            }
        }

        if (canAdd) {
            AddReminderButton(
                type = type,
                onClick = onAddClick,
                shapes = ListItemDefaults.segmentedShapes(index = count - 1, count = count),
            )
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
            val reminders = remember {
                mutableStateListOf(
                    EventDetailUi.Reminder(EventDetailUi.Reminder.Type.Push, ReminderTime.Offset((-15).minutes)),
                    EventDetailUi.Reminder(EventDetailUi.Reminder.Type.Email, ReminderTime.Offset((-1).hours)),
                )
            }
            EditableReminders(
                reminders = reminders,
                isAllDay = { false },
                onAdd = reminders::add,
                onRemove = reminders::remove,
                onCustomReminderClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview
@Composable
private fun AllDayFullPreview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            val reminders = remember {
                mutableStateListOf(
                    *Array(EventFormState.MAX_REMINDERS) { index ->
                        val type = if (index % 2 == 0) EventDetailUi.Reminder.Type.Push else EventDetailUi.Reminder.Type.Email
                        EventDetailUi.Reminder(type, ReminderTime.Offset(-index.days + 9.hours))
                    },
                )
            }
            EditableReminders(
                reminders = reminders,
                isAllDay = { true },
                onAdd = reminders::add,
                onRemove = reminders::remove,
                onCustomReminderClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
