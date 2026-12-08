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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.infomaniak.calendar.components.eventdetail.component.items.ClickableItem
import com.infomaniak.calendar.components.eventdetail.component.items.ItemIcon
import com.infomaniak.calendar.components.foundation.models.AttendeeUi
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus.Accepted
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus.Declined
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus.NeedsAction
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus.Tentative
import com.infomaniak.calendar.components.foundation.preview.previewAttendees
import com.infomaniak.calendar.components.foundation.utils.fromAttendee
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.core.avatar.components.Avatar
import com.infomaniak.core.avatar.models.AvatarType
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.core.theme.EsdsTheme.extendedColorScheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.ChevronRight
import com.infomaniak.designsystem.icons.symbols.UsersStacked

private const val AVATAR_STACK_LIMIT = 3

@Composable
internal fun AttendeesButton(
    attendees: () -> List<AttendeeUi>,
    onClick: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val attendeeList = attendees()

    ClickableItem(
        contentPadding = contentPadding,
        onClick = onClick,
        shapes = shapes,
        leadingIcon = EsdsIcons.UsersStacked,
        text = if (attendeeList.isEmpty()) {
            stringResource(R.string.attendees)
        } else {
            pluralStringResource(R.plurals.attendeesCount, attendeeList.size, attendeeList.size)
        },
        supportingContent = if (attendeeList.isEmpty()) {
            null
        } else {
            { Text(text = participationSummary(attendeeList)) }
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (attendeeList.isEmpty()) {
                    Text(stringResource(R.string.noAttendeesLabel))
                } else {
                    StackedAvatars(attendeeList)
                }
                ItemIcon(EsdsIcons.ChevronRight)
            }
        },
        modifier = modifier,
    )
}

private val participationSummaryOrder = listOf(Accepted, Tentative, Declined, NeedsAction)

@Composable
@ReadOnlyComposable
private fun participationSummary(attendees: List<AttendeeUi>): String {
    val countByStatus = attendees.groupingBy { it.status }.eachCount()

    return participationSummaryOrder.mapNotNull { status ->
        val count = countByStatus[status] ?: return@mapNotNull null
        pluralStringResource(status.countPluralRes, count, count)
    }.joinToString(", ")
}

@Composable
private fun StackedAvatars(attendees: List<AttendeeUi>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(-EsdsTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface)
        val size = EsdsTheme.icon.sizeLg

        attendees.take(AVATAR_STACK_LIMIT).forEachIndexed { index, attendee ->
            Avatar(
                AvatarType.fromAttendee(attendee).value,
                Modifier
                    .size(size)
                    .zIndex((AVATAR_STACK_LIMIT - index).toFloat()),
                border,
            )
        }
        if (attendees.size > AVATAR_STACK_LIMIT) ExtraCountIndicator(attendees.size, border, Modifier.size(size))
    }
}

@Composable
private fun ExtraCountIndicator(extraCount: Int, border: BorderStroke, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(MaterialTheme.extendedColorScheme.datavizGray.copy(alpha = EsdsTheme.opacity.medium), CircleShape)
            .border(border, CircleShape),
    ) {
        val textColor = MaterialTheme.extendedColorScheme.onDatavizGray
        val textStyle = MaterialTheme.typography.labelLargeEmphasized

        BasicText(
            text = "+${extraCount - AVATAR_STACK_LIMIT}",
            style = textStyle,
            color = { textColor },
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = textStyle.fontSize),
            maxLines = 1,
        )
    }
}

@Preview
@Composable
private fun PreviewAttendeesButton() {
    MaterialTheme {
        Surface {
            AttendeesButton({ previewAttendees }, onClick = {}, shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1))
        }
    }
}

@Preview
@Composable
private fun PreviewEmptyList() {
    MaterialTheme {
        Surface {
            AttendeesButton({ emptyList() }, onClick = {}, shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1))
        }
    }
}
