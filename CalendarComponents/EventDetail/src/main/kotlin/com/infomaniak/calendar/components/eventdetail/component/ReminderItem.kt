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
package com.infomaniak.calendar.components.eventdetail.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.plus
import androidx.compose.material3.ComposeMaterial3Flags
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.component.items.ItemIcon
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.eventdetail.modifier.reminderSharedBounds
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatDateTime
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.reminderOffsetText
import com.infomaniak.core.common.utils.today
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Cross
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import com.infomaniak.core.common.R as RCommon


@Composable
internal fun ReminderItem(
    reminder: EventDetailUi.Reminder,
    isAnAllDayEvent: Boolean,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    SegmentedListItem(
        shapes = shapes,
        colors = CustomColors.EventFormItemColors,
        overlineContent = {
            Text(
                text = stringResource(reminder.type.label),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        leadingContent = { ItemIcon(reminder.type.icon) },
        contentPadding = contentPadding + ListItemDefaults.ContentPadding,
        content = {
            Text(
                text = reminderTimeText(reminder.time, isAnAllDayEvent),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        modifier = modifier.reminderSharedBounds(reminder),
    )
}

@Composable
internal fun reminderTimeText(time: ReminderTime, isAllDay: Boolean): String {
    return when (time) {
        is ReminderTime.Offset -> reminderOffsetText(time.duration, isAllDay)
        is ReminderTime.Absolute -> {
            val timeZone = LocalTimeZone.current
            val currentYear = Clock.today(timeZone).year
            time.instant.formatDateTime(timeZone = timeZone, currentYear = currentYear)
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderItemEditable(
    reminder: EventDetailUi.Reminder,
    isAnAllDayEvent: Boolean,
    onRemoveClick: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider() {
        SegmentedListItem(
            modifier = modifier,
            shapes = shapes,
            colors = CustomColors.EventFormItemColors,
            overlineContent = {
                Text(
                    text = stringResource(reminder.type.label),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            leadingContent = { ItemIcon(reminder.type.icon) },
            content = {
                Text(
                    text = reminderTimeText(reminder.time, isAnAllDayEvent),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            trailingContent = {
                IconButton(onClick = onRemoveClick) {
                    Icon(EsdsIcons.Cross.Small, contentDescription = stringResource(RCommon.string.deleteButton))
                }
            },
        )
    }
}

@Preview
@Composable
private fun PreviewReminderItemEditable() {
    MaterialTheme {
        Surface {
            ReminderItemEditable(
                isAnAllDayEvent = false,
                reminder = EventDetailUi.Reminder(
                    type = EventDetailUi.Reminder.Type.Push,
                    time = ReminderTime.Offset((-15).minutes),
                ),
                onRemoveClick = {},
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview(name = "Absolute reminder")
@Composable
private fun PreviewAbsoluteReminder() {
    MaterialTheme {
        Surface {
            ReminderItem(
                isAnAllDayEvent = false,
                reminder =
                    EventDetailUi.Reminder(
                        EventDetailUi.Reminder.Type.Email,
                        ReminderTime.Absolute(Instant.parse("2026-05-20T07:00:00Z")),
                    ),
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview(name = "Absolute reminder next year")
@Composable
private fun PreviewAbsoluteReminderNextYear() {
    MaterialTheme {
        Surface {
            ReminderItem(
                isAnAllDayEvent = false,
                reminder = EventDetailUi.Reminder(
                    EventDetailUi.Reminder.Type.Email,
                    ReminderTime.Absolute(Instant.parse("2027-05-20T07:00:00Z")),
                ),
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview(name = "Offset reminder")
@Composable
private fun PreviewOffsetReminder() {
    MaterialTheme {
        Surface {
            ReminderItem(
                isAnAllDayEvent = false,
                reminder = EventDetailUi.Reminder(
                    EventDetailUi.Reminder.Type.Push,
                    ReminderTime.Offset((-90).minutes),
                ),
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview(name = "Long Offset reminder")
@Composable
private fun PreviewLongOffsetReminder() {
    MaterialTheme {
        Surface {
            ReminderItem(
                isAnAllDayEvent = false,
                reminder = EventDetailUi.Reminder(
                    EventDetailUi.Reminder.Type.Push,
                    ReminderTime.Offset(90.days + 30.minutes),
                ),
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview(name = "Offset reminder at start")
@Composable
private fun PreviewOffsetReminderAtStart() {
    MaterialTheme {
        Surface {
            ReminderItem(
                isAnAllDayEvent = false,
                reminder = EventDetailUi.Reminder(
                    EventDetailUi.Reminder.Type.Push,
                    ReminderTime.Offset((0).seconds),
                ),
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}
