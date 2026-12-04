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
package com.infomaniak.calendar.components.wear.eventdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnDefaults
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatDateRange
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatDateTimeRange
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.calendar.components.wear.WearAttendee
import com.infomaniak.calendar.components.wear.WearEventDetail
import com.infomaniak.calendar.components.wear.WearEventStatus
import com.infomaniak.calendar.components.wear.WearParticipationStatus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Read-only detail of one event for Wear OS, mirroring the phone detail screen's content — title,
 * status, date/time, calendar with its color, location, description and attendees — laid out as a
 * scaling [TransformingLazyColumn] for round screens.
 *
 * The screen is intentionally action-free (no edit, no RSVP): the watch is a companion view of the
 * phone's data. Dismissing the screen is the Wear-native swipe-back handled by the host app.
 */
@Composable
fun EventDetailWear(
    detail: WearEventDetail,
    modifier: Modifier = Modifier,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    contentPadding: PaddingValues = ScreenScaffoldDefaults.contentPadding,
) {
    val transformationSpec = rememberTransformationSpec()
    val timeZone = TimeZone.currentSystemDefault()
    val start = Instant.fromEpochMilliseconds(detail.startEpochMs).toLocalDateTime(timeZone)
    val end = Instant.fromEpochMilliseconds(detail.endEpochMs).toLocalDateTime(timeZone)
    val isCancelled = detail.status == WearEventStatus.CANCELLED
    val isTentative = detail.status == WearEventStatus.TENTATIVE
    val timeLabel = if (detail.isAllDay) {
        // The wire end bound is exclusive: a one-day all-day event spans 00:00 → next day 00:00.
        formatDateRange(start.date, end.date.minus(1, DateTimeUnit.DAY))
    } else {
        formatDateTimeRange(start, end)
    }

    TransformingLazyColumn(
        state = listState,
        contentPadding = contentPadding,
        flingBehavior = TransformingLazyColumnDefaults.snapFlingBehavior(listState),
        rotaryScrollableBehavior = RotaryScrollableDefaults.snapBehavior(listState),
        modifier = modifier,
    ) {
        item(key = "title", contentType = TitleContentType) {
            ListHeader(
                transformation = SurfaceTransformation(transformationSpec),
                modifier = Modifier
                    .transformedHeight(this@item, transformationSpec)
                    .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isCancelled || isTentative) {
                        Text(
                            text = stringResource(
                                if (isCancelled) R.string.eventStatusCancelled else R.string.eventStatusTentative,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.titleLarge,
                        textDecoration = if (isCancelled) TextDecoration.LineThrough else null,
                    )
                }
            }
        }

        item(key = "time", contentType = RowContentType) {
            DetailRowWear(
                label = null,
                text = timeLabel,
                modifier = Modifier.transformedHeight(this@item, transformationSpec),
            )
        }

        detail.calendarName.takeIf { it.isNotBlank() }?.let { calendarName ->
            item(key = "calendar", contentType = RowContentType) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .transformedHeight(this@item, transformationSpec)
                        .fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(detail.calendarColor)),
                    )
                    Text(
                        text = calendarName,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        detail.location?.takeIf { it.isNotBlank() }?.let { location ->
            item(key = "location", contentType = RowContentType) {
                DetailRowWear(
                    label = stringResource(R.string.sectionLocationHeader),
                    text = location,
                    modifier = Modifier.transformedHeight(this@item, transformationSpec),
                )
            }
        }

        detail.description?.takeIf { it.isNotBlank() }?.let { description ->
            item(key = "description", contentType = RowContentType) {
                DetailRowWear(
                    label = stringResource(R.string.descriptionTitle),
                    text = description,
                    modifier = Modifier.transformedHeight(this@item, transformationSpec),
                )
            }
        }

        if (detail.attendees.isNotEmpty()) {
            item(key = "attendeesHeader", contentType = RowContentType) {
                Text(
                    text = pluralStringResource(R.plurals.attendeesCount, detail.attendees.size, detail.attendees.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.transformedHeight(this@item, transformationSpec),
                )
            }

            detail.attendees.forEach { attendee ->
                item(key = attendee.email, contentType = RowContentType) {
                    Text(
                        text = attendee.displayName ?: attendee.email,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.transformedHeight(this@item, transformationSpec),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRowWear(label: String?, text: String, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

private const val TitleContentType = "title"
private const val RowContentType = "row"

// `wear-tooling-preview` device ids, inlined: the library is debugImplementation-only, so
// referencing `WearDevices` here would break the release variants.
private const val SmallRoundDevice = "id:wearos_small_round"

@Preview(device = SmallRoundDevice)
@Composable
private fun Preview() {
    MaterialTheme {
        EventDetailWear(
            detail = WearEventDetail(
                occurrenceId = """{"type":"Master","masterId":{"url":"https://example.com/event-1"}}""",
                title = "Design review",
                status = WearEventStatus.CONFIRMED,
                startEpochMs = 1_764_757_200_000,
                endEpochMs = 1_764_760_800_000,
                isAllDay = false,
                sourceColor = 0xFF2196F3.toInt(),
                calendarColor = 0xFF2196F3.toInt(),
                calendarName = "Pro",
                location = "Meeting room 2",
                description = "Weekly sync on the calendar redesign.\nBring the latest mockups.",
                attendees = listOf(
                    WearAttendee(email = "me@example.com", displayName = "Me", status = WearParticipationStatus.ACCEPTED, isMe = true),
                    WearAttendee(email = "alex@example.com", displayName = "Alex", status = WearParticipationStatus.TENTATIVE),
                ),
            ),
        )
    }
}
