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
package com.infomaniak.calendar.components.attendeessearch.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.foundation.component.HighlightedText
import com.infomaniak.calendar.components.foundation.component.QuickActionsBox
import com.infomaniak.calendar.components.foundation.component.SegmentedListItemClickable
import com.infomaniak.calendar.components.foundation.models.AttendeeUi
import com.infomaniak.calendar.components.foundation.models.AvatarStrategy
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.utils.fromAttendee
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.core.avatar.components.Avatar
import com.infomaniak.core.avatar.models.AvatarType
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check
import com.infomaniak.designsystem.icons.symbols.Trash
import kotlinx.coroutines.flow.drop
import kotlin.math.abs
import com.infomaniak.core.common.R as RCore

@Composable
internal fun SwipeableEventAttendee(
    attendee: AttendeeUi,
    onDismiss: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    query: () -> String = { "" },
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    state: SwipeToDismissBoxState = rememberSwipeToDismissBoxState(),
    enableDismissFromEndToStart: () -> Boolean = { true },
) {
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state) {
        snapshotFlow { state.targetValue }
            .drop(1)
            .collect { target ->
                haptics.performHapticFeedback(
                    if (target == SwipeToDismissBoxValue.Settled) {
                        HapticFeedbackType.LongPress
                    } else {
                        HapticFeedbackType.GestureThresholdActivate
                    },
                )
            }
    }

    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = enableDismissFromEndToStart(),
        onDismiss = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onDismiss()
        },
        content = {
            QuickActionsBox(
                actions = AttendeeQuickAction.entries,
                onActionClick = { action ->
                    when (action) {
                        AttendeeQuickAction.Delete -> onDismiss()
                    }
                },
                anchorToPress = true,
                popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(MenuAnchorPosition.Above),
            ) { onLongClick ->
                val onLongClick = onLongClick.takeIf { enableDismissFromEndToStart() }
                // long clicks need to always have a click to work
                val onClick = if (onLongClick != null) onClick ?: {} else onClick

                EventAttendee(
                    attendee,
                    shapes = shapes,
                    query = query,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    enabled = enabled,
                )
            }
        },
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) DeleteBackground(state)
        },
        modifier = modifier,
    )
}

@Composable
private fun EventAttendee(
    attendee: AttendeeUi,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    query: () -> String = { "" },
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    SegmentedListItemClickable(
        onClick = onClick.takeIf { enabled },
        onLongClick = onLongClick,
        shapes = shapes,
        modifier = modifier.semantics { if (!enabled) disabled() },
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Avatar(
                avatarType = AvatarType.fromAttendee(attendee).value,
                modifier = Modifier.size(EsdsTheme.icon.sizeXl),
            )
        },
        trailingContent = {
            if (!enabled) {
                Icon(imageVector = EsdsIcons.Check.Small, contentDescription = null)
            }
        },
        overlineContent = attendee.status?.let {
            { AttendeeParticipationStatus(it, attendee.isOrganizer) }
        },
        supportingContent = if (attendee.displayName.isNullOrEmpty()) {
            null
        } else {
            {
                HighlightedText(
                    text = attendee.email,
                    highlightedText = query,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        content = {
            Column {
                HighlightedText(
                    text = attendee.displayName ?: attendee.email,
                    highlightedText = query,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                )
            }
        },
    )
}

@Composable
private fun DeleteBackground(state: SwipeToDismissBoxState) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        val maxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val progress = abs(state.requireOffset() / maxWidthPx)
        val width = maxWidth * progress

        Box(
            modifier = Modifier
                .width(width)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = EsdsIcons.Trash.Small,
                contentDescription = stringResource(RCore.string.deleteButton),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun AttendeeParticipationStatus(status: ParticipationStatus, isOrganizer: Boolean, modifier: Modifier = Modifier) {
    return ParticipationStatusText(
        text = stringResource(status.labelRes),
        color = status.statusColor(),
        isOrganizer = isOrganizer,
        modifier = modifier,
    )
}

@Composable
private fun ParticipationStatusText(text: String, color: Color, isOrganizer: Boolean, modifier: Modifier = Modifier) {
    Row(modifier = modifier) {
        Text(
            text = text,
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium,
            overflow = TextOverflow.Ellipsis,
            color = color,
        )
        if (isOrganizer) {
            Text(
                text = " · ${stringResource(R.string.sectionOrganizerHeader)}",
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewAttendeeAccepted() {
    Surface {
        EventAttendee(
            AttendeeUi("alice@example.com", "Alice", ParticipationStatus.Accepted, AvatarStrategy.ToCompute, true),
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        )
    }
}

@Preview
@Composable
private fun PreviewAttendeeDeclined() {
    Surface {
        EventAttendee(
            AttendeeUi("alice@example.com", null, ParticipationStatus.Declined, AvatarStrategy.ToCompute),
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        )
    }
}

@Preview
@Composable
private fun PreviewAttendeeMaybe() {
    Surface {
        EventAttendee(
            AttendeeUi("alice@example.com", "Alice", ParticipationStatus.Tentative, AvatarStrategy.ToCompute),
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        )
    }
}

@Preview
@Composable
private fun PreviewAttendeePending() {
    Surface {
        EventAttendee(
            AttendeeUi("alice@example.com", "Alice", ParticipationStatus.NeedsAction, AvatarStrategy.ToCompute),
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        )
    }
}

@Preview
@Composable
private fun Preview() {
    Surface {
        EventAttendee(
            AttendeeUi("alice@example.com", "Alice", ParticipationStatus.Accepted, AvatarStrategy.ToCompute),
            enabled = false,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        )
    }
}

@Preview
@Composable
private fun SwipeableAttendeePreview() {
    Surface {
        SwipeableEventAttendee(
            AttendeeUi("alice@example.com", "Alice", ParticipationStatus.Accepted, AvatarStrategy.ToCompute),
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            onDismiss = {},
            state = rememberSwipeToDismissBoxState(initialValue = SwipeToDismissBoxValue.EndToStart),
        )
    }
}
