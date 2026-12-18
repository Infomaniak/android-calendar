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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.form.component.PickerSectionTitle
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check

private val reminderTypes = listOf(EventDetailUi.Reminder.Type.Push, EventDetailUi.Reminder.Type.Email)

@Composable
internal fun ReminderTypeSection(
    selectedType: EventDetailUi.Reminder.Type,
    onTypeSelect: (EventDetailUi.Reminder.Type) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        PickerSectionTitle(stringResource(R.string.otherReminderAlarmKindLabel))

        Column(Modifier.selectableGroup()) {
            reminderTypes.forEachIndexed { index, type ->
                val isSelected = selectedType == type

                SegmentedListItem(
                    selected = isSelected,
                    colors = CustomColors.EventFormItemColors,
                    onClick = { onTypeSelect(type) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = reminderTypes.size),
                    trailingContent = if (isSelected) ({ Icon(EsdsIcons.Check.Small, null) }) else null,
                    content = { Text(text = stringResource(type.label)) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface {
            ReminderTypeSection(selectedType = EventDetailUi.Reminder.Type.Push, onTypeSelect = {})
        }
    }
}
