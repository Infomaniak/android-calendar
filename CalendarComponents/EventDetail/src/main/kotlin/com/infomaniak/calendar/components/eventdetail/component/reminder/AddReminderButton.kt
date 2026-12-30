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
package com.infomaniak.calendar.components.eventdetail.component.reminder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.component.items.ItemIcon
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Plus

/** Adds a reminder of the given [type], laid out like the reminders of that type above it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AddReminderButton(
    type: EventDetailUi.Reminder.Type,
    onClick: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        modifier = modifier,
        shapes = shapes,
        colors = CustomColors.EventFormItemColors,
        onClick = onClick,
        overlineContent = { Text(text = stringResource(type.label)) },
        leadingContent = { ItemIcon(type.icon) },
        content = { Text(text = stringResource(R.string.buttonAddReminder)) },
        trailingContent = {
            // Sized like the remove button of the reminders above, so their icons line up
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(IconButtonDefaults.smallContainerSize()),
                contentAlignment = Alignment.Center,
            ) {
                ItemIcon(EsdsIcons.Plus)
            }
        },
    )
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                EventDetailUi.Reminder.Type.entries.forEachIndexed { index, type ->
                    AddReminderButton(
                        type = type,
                        onClick = {},
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = EventDetailUi.Reminder.Type.entries.size),
                    )
                }
            }
        }
    }
}
