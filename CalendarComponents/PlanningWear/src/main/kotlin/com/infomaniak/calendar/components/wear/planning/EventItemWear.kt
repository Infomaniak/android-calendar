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
package com.infomaniak.calendar.components.wear.planning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardColors
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.infomaniak.calendar.components.foundation.models.EventColorsUi
import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatTimeRange
import com.infomaniak.calendar.components.resources.R
import kotlin.time.Instant

/** Corner radius of the leading color bar, allocated once for every item composition. */
private val ColorBarShape = RoundedCornerShape(2.dp)

/**
 * One planning event row for Wear OS: a colored card carrying a color bar, the event title and its
 * time range (or the all-day label). Mirrors the phone `EventItem` status semantics — declined or
 * cancelled events are struck through, a pending answer renders on the variant container — with the
 * compact layout a watch face needs.
 *
 * [transformation] comes from the enclosing `TransformingLazyColumn` item so the card scales with
 * the list's curvature.
 */
@Composable
fun EventItemWear(
    event: EventSummaryUi.Normal,
    onClick: () -> Unit,
    transformation: SurfaceTransformation,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        transformation = transformation,
        colors = event.cardColors(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 28.dp)
                    .clip(ColorBarShape)
                    .background(event.colors.sourceColor),
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (event.isDeclined) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (event.isAllDay) {
                    Text(text = stringResource(R.string.allDayLabel), style = MaterialTheme.typography.labelSmall)
                } else {
                    Text(text = formatTimeRange(event.start, event.end), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Container colors mirroring the phone `EventItemStatus` mapping: confirmed and tentative events use
 * the plain container, a pending answer uses the variant container.
 */
@Composable
private fun EventSummaryUi.Normal.cardColors(): CardColors = when {
    isPending -> CardDefaults.cardColors(
        containerColor = colors.containerVariantColor,
        contentColor = colors.onContainerVariantColor,
    )
    else -> CardDefaults.cardColors(
        containerColor = colors.containerColor,
        contentColor = colors.onContainerColor,
    )
}

private val EventSummaryUi.Normal.isDeclined: Boolean
    get() = status == EventStatus.Cancelled || myStatus == ParticipationStatus.Declined

private val EventSummaryUi.Normal.isPending: Boolean
    get() = myStatus == ParticipationStatus.NeedsAction

@Preview
@Composable
private fun Preview() {
    // SurfaceTransformation is built from a TransformingLazyColumn item scope, so the preview
    // provides one instead of using the library-internal no-op transformation.
    val transformationSpec = rememberTransformationSpec()

    MaterialTheme {
        TransformingLazyColumn {
            item {
                EventItemWear(
                    event = SimpleEventSummaryUi(
                        id = "1",
                        title = "Design review",
                        location = null,
                        status = EventStatus.Confirmed,
                        start = Instant.parse("2026-12-03T09:00:00Z"),
                        end = Instant.parse("2026-12-03T10:00:00Z"),
                        isAllDay = false,
                        colors = previewColors,
                        hasAttendees = false,
                        myStatus = null,
                        hasRoom = false,
                    ),
                    onClick = {},
                    transformation = SurfaceTransformation(transformationSpec),
                    modifier = Modifier.transformedHeight(this@item, transformationSpec),
                )
            }
        }
    }
}
