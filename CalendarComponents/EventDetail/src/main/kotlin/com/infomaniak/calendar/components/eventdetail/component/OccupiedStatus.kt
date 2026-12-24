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

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.component.animatedicon.BouncyBriefcase
import com.infomaniak.calendar.components.eventdetail.component.items.DialogSelector
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.resources.R

@Composable
internal fun OccupiedStatus(
    availability: EventDetailUi.Availability,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        content = { Text(text = stringResource(R.string.slotLabel)) },
        leadingContent = { OccupiedIcon(availability) },
        trailingContent = { Text(text = stringResource(availability.label), style = MaterialTheme.typography.labelLarge) },
        colors = CustomColors.EventFormItemColors,
        shapes = shapes,
        modifier = modifier,
    )
}

@Composable
internal fun OccupiedStatusEditable(
    isOccupied: () -> Boolean,
    onSelect: (isOccupied: Boolean) -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    val availability = if (isOccupied()) EventDetailUi.Availability.Occupied else EventDetailUi.Availability.Available

    DialogSelector(
        title = stringResource(R.string.slotLabel),
        options = EventDetailUi.Availability.entries,
        selectedOption = availability,
        optionLabel = { it.label },
        onSelect = { onSelect(it == EventDetailUi.Availability.Occupied) },
        leadingContent = { OccupiedIcon(availability) },
        shapes = shapes,
        modifier = modifier,
    )
}

@Composable
private fun OccupiedIcon(availability: EventDetailUi.Availability) {
    BouncyBriefcase(isOpened = availability == EventDetailUi.Availability.Available)
}

@Preview
@Composable
private fun PreviewOccupiedStatus() {
    MaterialTheme {
        Surface {
            Column {
                EventDetailUi.Availability.entries.forEach {
                    OccupiedStatus(
                        availability = it,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewEditable() {
    MaterialTheme {
        Surface {
            Column {
                OccupiedStatusEditable(isOccupied = { true }, onSelect = {}, shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2))
                OccupiedStatusEditable(isOccupied = { false }, onSelect = {}, shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2))
            }
        }
    }
}
