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

import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.component.items.ClickableItem
import com.infomaniak.calendar.components.eventdetail.component.items.ItemIcon
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.CircularArrowsClockwise

@Composable
internal fun Recurrence(text: suspend () -> String?, shapes: ListItemShapes, modifier: Modifier = Modifier) {
    val recurrenceText by produceState<String?>(null, text) {
        value = text()
    }

    SegmentedListItem(
        modifier = modifier,
        shapes = shapes,
        colors = CustomColors.EventFormItemColors,
        leadingContent = { RecurrenceIcon() },
        content = { recurrenceText?.let { Text(text = it) } },
    )
}

/** @param text The recurrence's description, `null` when the event doesn't repeat. */
@Composable
internal fun RecurrenceEditable(
    text: @Composable () -> String?,
    onClick: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    ClickableItem(
        text = text() ?: stringResource(R.string.recurrenceLabel),
        leadingContent = { RecurrenceIcon() },
        onClick = onClick,
        shapes = shapes,
        modifier = modifier,
    )
}

@Composable
private fun RecurrenceIcon() {
    ItemIcon(EsdsIcons.CircularArrowsClockwise)
}

@Preview
@Composable
private fun PreviewRecurrence() {
    MaterialTheme {
        Surface {
            Recurrence({ "Every day" }, shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1))
        }
    }
}

@Preview
@Composable
private fun PreviewRecurrenceEditable() {
    MaterialTheme {
        Surface {
            RecurrenceEditable(
                text = { "Every day" },
                onClick = {},
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewRecurrenceEditableNotRepeating() {
    MaterialTheme {
        Surface {
            RecurrenceEditable(text = { null }, onClick = {}, shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1))
        }
    }
}
