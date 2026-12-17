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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.form.component.reminder.CustomReminderState
import com.infomaniak.calendar.components.eventdetail.form.component.PickerSectionTitle
import com.infomaniak.calendar.components.eventdetail.form.component.reminder.rememberCustomReminderState
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatReminderOffset
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPicker
import com.infomaniak.scrollpicker.timepicker.TimeScrollPicker

@Composable
internal fun ReminderOffsetSection(state: CustomReminderState, modifier: Modifier = Modifier) {
    val reminderOffsetTitle = "${stringResource(R.string.reminderTitle)}: ${state.offset.formatReminderOffset(state.isAllDay)}"
    Column(modifier) {
        PickerSectionTitle(reminderOffsetTitle)
        PickerCard { DurationScrollPicker(state.durationState, modifier = Modifier.fillMaxWidth()) }

        if (state.isAllDay) {
            PickerSectionTitle(stringResource(R.string.atReminder))
            PickerCard { TimeScrollPicker(state.timeState, modifier = Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun PickerCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CustomColors.EventFormItemContainerColor),
        shape = MaterialTheme.shapes.large,
    ) {
        content()
    }
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface {
            ReminderOffsetSection(rememberCustomReminderState(isAllDay = false))
        }
    }
}

@Preview
@Composable
private fun PreviewAllDay() {
    MaterialTheme {
        Surface {
            ReminderOffsetSection(rememberCustomReminderState(isAllDay = true))
        }
    }
}
