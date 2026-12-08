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
package com.infomaniak.calendar.components.event

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.preview.LocalEventColorsUiFactory
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatTimeRange
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.DoorOpen
import com.infomaniak.designsystem.icons.symbols.MapPin
import com.infomaniak.designsystem.icons.symbols.ProductKmeet
import com.infomaniak.designsystem.icons.symbols.Symbol
import com.infomaniak.designsystem.icons.symbols.UsersStacked
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Without [onClick], the event is only shown: it takes no click, long or not. */
@Composable
fun EventItem(
    event: EventSummaryUi.Normal,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    allDayContentModifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    allDayTextOverflow: TextOverflow = TextOverflow.Ellipsis,
    allDayTrailingContent: @Composable () -> Unit = {},
    accentBarOffset: (() -> Int)? = null,
) {
    EventItem(
        start = event.start,
        end = event.end,
        title = event.title,
        location = event.location,
        status = event.toEventItemStatus(),
        trailingIcons = event.toEventIcons(),
        isAllDay = event.isAllDay,
        onClick = onClick,
        modifier = modifier,
        onLongClick = onLongClick,
        allDayTextOverflow = allDayTextOverflow,
        allDayTrailingContent = allDayTrailingContent,
        allDayContentModifier = allDayContentModifier,
        accentBarOffset = accentBarOffset,
    )
}

@Composable
internal fun EventItem(
    start: Instant,
    end: Instant,
    title: String,
    location: String?,
    status: EventItemStatus,
    trailingIcons: Set<EventIcons>,
    isAllDay: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    allDayContentModifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    allDayTextOverflow: TextOverflow = TextOverflow.Ellipsis,
    allDayTrailingContent: @Composable () -> Unit = {},
    accentBarOffset: (() -> Int)? = null,
) {
    EventItemCard(
        status,
        onClick = onClick,
        modifier = modifier,
        onLongClick = onLongClick,
        accentBarOffset = accentBarOffset,
    ) {
        if (isAllDay) {
            AllDayContent(
                title = title,
                textDecoration = status.textDecoration,
                textOverflow = allDayTextOverflow,
                trailingContent = allDayTrailingContent,
                modifier = allDayContentModifier,
            )
        } else {
            PartialDayContent(start, end, title, location, trailingIcons, status.textDecoration)
        }
    }
}

@Composable
private fun AllDayContent(
    title: String,
    textDecoration: TextDecoration?,
    textOverflow: TextOverflow,
    modifier: Modifier = Modifier,
    trailingContent: @Composable () -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.xs),
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = EventItemDefaults.AllDayTitleStyle,
            textDecoration = textDecoration,
            maxLines = 1,
            overflow = textOverflow,
            modifier = Modifier.weight(1f),
        )
        trailingContent()
    }
}

@Composable
private fun PartialDayContent(
    start: Instant,
    end: Instant,
    title: String,
    location: String?,
    trailingIcons: Set<EventIcons>,
    textDecoration: TextDecoration?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.sm),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.twoXs),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textDecoration = textDecoration,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatTimeRange(start, end),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                textDecoration = textDecoration,
            )

            if (location != null) {
                Text(
                    text = location,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    textDecoration = textDecoration,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

        }

        if (trailingIcons.isNotEmpty()) TrailingIcons(trailingIcons)
    }

    EventSizeSpacer(end - start)
}

@Composable
private fun TrailingIcons(trailingIcons: Set<EventIcons>) {
    Row(horizontalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.xs)) {
        EventIcons.entries.forEach {
            if (it in trailingIcons) it.TrailingIcon()
        }
    }
}

fun EventSummaryUi.Normal.toEventIcons(): Set<EventIcons> = buildSet {
    if (hasRoom) add(EventIcons.Room) else if (location != null) add(EventIcons.Location)
    if (hasAttendees) add(EventIcons.Attendees)
    // TODO: Detect kMeet links
}

enum class EventIcons(
    private val icon: Symbol,
    @StringRes private val contentDescription: Int,
) {
    Location(EsdsIcons.MapPin, R.string.contentDescriptionHasLocation),
    Room(EsdsIcons.DoorOpen, R.string.contentDescriptionHasRoom),
    Kmeet(EsdsIcons.ProductKmeet, R.string.contentDescriptionHasKMeetLink),
    Attendees(EsdsIcons.UsersStacked, R.string.contentDescriptionHasAttendees);

    @Composable
    fun TrailingIcon(modifier: Modifier = Modifier, size: Dp = TrailingIconSize) {
        Icon(icon.ExtraSmall, stringResource(contentDescription), modifier = modifier.size(size))
    }

    companion object {
        /** An icon trails a title, so a card shrinking its title scales its icons down with it. */
        val TrailingIconSize: Dp = 16.dp
    }
}

object EventItemDefaults {
    val AllDayTitleStyle: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.bodySmallEmphasized

    val AllDayLabel = @Composable {
        Text(stringResource(R.string.allDayLabel), style = MaterialTheme.typography.bodySmall)
    }
}

@Preview
@Composable
private fun Preview() {
    @Composable
    fun EventItemForStatus(
        status: EventItemStatus,
        title: String = "Event title",
        location: String? = null,
        trailingIcons: Set<EventIcons> = emptySet(),
        isAllDay: Boolean = false,
        modifier: Modifier = Modifier,
    ) {
        EventItem(
            start = Clock.System.now(),
            end = Clock.System.now() + 1.hours,
            isAllDay = isAllDay,
            title = title,
            location = location,
            status = status,
            trailingIcons = trailingIcons,
            onClick = {},
            modifier = modifier,
            allDayTrailingContent = EventItemDefaults.AllDayLabel,
        )
    }

    MaterialTheme {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.sm)) {
                val eventColors = LocalEventColorsUiFactory.current.create(0x0)

                EventItemForStatus(EventItemStatus.Default(eventColors), isAllDay = true, modifier = Modifier.fillMaxWidth())
                EventItemForStatus(
                    status = EventItemStatus.Default(eventColors),
                    title = "How to not get fired. An important guide on how to navigate the workspace",
                    location = "Salle Tokyo",
                    trailingIcons = setOf(EventIcons.Room, EventIcons.Attendees),
                )
                EventItemForStatus(
                    status = EventItemStatus.Default(eventColors),
                    location = "Rue Eugène-Marziano 25",
                    trailingIcons = setOf(EventIcons.Location),
                )
                EventItemForStatus(EventItemStatus.Maybe(eventColors))
                EventItemForStatus(EventItemStatus.Declined(eventColors))
                EventItemForStatus(EventItemStatus.Pending(eventColors))
            }
        }
    }
}
