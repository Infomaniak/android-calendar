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
package com.infomaniak.calendar.components.eventdetail.detail

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.component.AttachmentFile
import com.infomaniak.calendar.components.eventdetail.component.AttendeesButton
import com.infomaniak.calendar.components.eventdetail.component.Calendar
import com.infomaniak.calendar.components.eventdetail.component.ClassificationStatus
import com.infomaniak.calendar.components.eventdetail.component.DateAndTime
import com.infomaniak.calendar.components.eventdetail.component.KMeet
import com.infomaniak.calendar.components.eventdetail.component.OccupiedStatus
import com.infomaniak.calendar.components.eventdetail.component.PlaceButton
import com.infomaniak.calendar.components.eventdetail.component.Recurrence
import com.infomaniak.calendar.components.eventdetail.component.ReminderItem
import com.infomaniak.calendar.components.eventdetail.component.Room
import com.infomaniak.calendar.components.eventdetail.component.Section
import com.infomaniak.calendar.components.eventdetail.component.Title
import com.infomaniak.calendar.components.eventdetail.component.item
import com.infomaniak.calendar.components.eventdetail.detail.component.DescriptionCollapsibleButton
import com.infomaniak.calendar.components.eventdetail.models.EventDetailRecurrence
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.modifier.EventSharedElement
import com.infomaniak.calendar.components.eventdetail.modifier.ProvideEventSharedTransition
import com.infomaniak.calendar.components.eventdetail.modifier.eventSharedBounds
import com.infomaniak.calendar.components.eventdetail.modifier.eventSharedElement
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailUi
import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.designsystem.core.theme.EsdsTheme

/**
 * [sharedTransitionScope] and [animatedVisibilityScope] animate associated components between detail and editing.
 */
@Composable
fun EventDetail(
    eventDetail: EventDetailUi,
    onJoinKMeet: () -> Unit,
    onShareKMeet: () -> Unit,
    onLocationClick: () -> Unit,
    goToEventAttendees: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) = ProvideEventSharedTransition(sharedTransitionScope, animatedVisibilityScope) {
    Column(modifier = modifier.padding(contentPadding)) {
        with(eventDetail) {
            Section {
                item {
                    Title(
                        dotColor = eventColor,
                        title = title,
                        shapes = it,
                        modifier = Modifier.eventSharedElement(EventSharedElement.Title),
                    )
                }
            }

            Section {
                item {
                    DateAndTime(
                        start = start,
                        end = end,
                        isAllDay = isAllDay,
                        shapes = it,
                        modifier = Modifier.eventSharedBounds(EventSharedElement.DateAndTime),
                    )
                }

                if (recurrence is EventDetailRecurrence.Recurrence) {
                    item { Recurrence(recurrence.getText, shapes = it) }
                }
            }

            Section {
                if (attendees.all.isNotEmpty()) {
                    item {
                        AttendeesButton(
                            shapes = it,
                            attendees = { attendees.all },
                            onClick = goToEventAttendees,
                            modifier = Modifier.eventSharedElement(EventSharedElement.Attendees),
                        )
                    }
                }

                if (kMeetUrl?.isNotBlank() == true) {
                    item {
                        KMeet(
                            shapes = it,
                            onJoin = onJoinKMeet,
                            onShare = onShareKMeet,
                            modifier = Modifier.eventSharedBounds(EventSharedElement.KMeet),
                        )
                    }
                }

                if (location is LocationUi.Room) {
                    item {
                        Room(
                            room = location,
                            onClick = onLocationClick,
                            modifier = Modifier.eventSharedBounds(EventSharedElement.Room),
                            shapes = it,
                        )
                    }
                }

                location?.nameAndAddress?.let {
                    item { shapes ->
                        PlaceButton(
                            name = it.name,
                            address = it.address,
                            onClick = onLocationClick,
                            modifier = Modifier.eventSharedBounds(EventSharedElement.Place),
                            shapes = shapes,
                        )
                    }
                }
            }

            Section {
                if (description?.isNotBlank() == true) {
                    item { DescriptionCollapsibleButton(description = description, shapes = it) }
                }

                files.forEach { file ->
                    item { AttachmentFile(file, onFileClick = { /*TODO[eventDetail]*/ }, shapes = it) }
                }
            }

            Section {
                reminders.forEach { reminder ->
                    item { ReminderItem(reminder = reminder, isAnAllDayEvent = isAllDay, shapes = it) }
                }
            }

            Section {
                item {
                    OccupiedStatus(
                        availability = availability,
                        modifier = Modifier.eventSharedBounds(EventSharedElement.OccupiedStatus),
                        shapes = it,
                    )
                }
                item {
                    ClassificationStatus(
                        classification = classification,
                        modifier = Modifier.eventSharedBounds(EventSharedElement.ClassificationStatus),
                        shapes = it,
                    )
                }

                item {
                    Calendar(
                        calendarColor = calendar.color,
                        calendarName = calendar.name,
                        shapes = it,
                        modifier = Modifier.eventSharedBounds(EventSharedElement.Calendar),
                    )
                }
            }
        }
    }
}

@Preview(heightDp = 1200)
@Composable
private fun PreviewEventDetail() {
    MaterialTheme {
        Surface {
            Scaffold {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    EventDetail(
                        eventDetail = previewEventDetailUi,
                        onJoinKMeet = {},
                        onShareKMeet = {},
                        onLocationClick = {},
                        goToEventAttendees = {},
                        contentPadding = PaddingValues(horizontal = EsdsTheme.spacing.lg) + it,
                    )
                }
            }
        }
    }
}
