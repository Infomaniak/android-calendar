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
package com.infomaniak.calendar.components.eventdetail.component.recurrence

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.component.dialog.PresetAlertDialog
import com.infomaniak.calendar.components.eventdetail.component.dialog.PresetDialogItem
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.calendar.components.resources.R

@Composable
internal fun RecurrencePresetDialog(
    selectedItem: EventRecurrenceUi?,
    onRecurrenceClick: (RecurrencePreset) -> Unit,
    onDismissRequest: () -> Unit,
) {
    PresetAlertDialog(onDismissRequest) {

        val presets = remember { RecurrencePreset.entries.filterNot { it == RecurrencePreset.Custom } }
        presets.forEach { preset ->
            PresetDialogItem(
                text = stringResource(preset.labelRes),
                selected = { selectedItem == preset.eventRecurrenceUi },
                onClick = { onRecurrenceClick(preset) },
            )
        }

        PresetDialogItem(
            text = stringResource(R.string.customAlarmLabel),
            selected = { selectedItem is EventRecurrenceUi.Custom },
            onClick = { onRecurrenceClick(RecurrencePreset.Custom) },
        )
    }
}

internal enum class RecurrencePreset(@StringRes val labelRes: Int, internal val eventRecurrenceUi: EventRecurrenceUi?) {
    None(R.string.recurrenceNone, null),
    EveryDay(R.string.recurrenceFrequencyDaily, EventRecurrenceUi.Preset.EveryDay),
    EveryWeek(R.string.recurrenceFrequencyWeekly, EventRecurrenceUi.Preset.EveryWeek),
    EveryMonth(R.string.recurrenceFrequencyMonthly, EventRecurrenceUi.Preset.EveryMonth),
    EveryYear(R.string.recurrenceFrequencyYearly, EventRecurrenceUi.Preset.EveryYear),
    Custom(R.string.customAlarmLabel, null),
}

@Preview(showSystemUi = true)
@Composable
private fun Preview() {
    MaterialTheme {
        RecurrencePresetDialog(
            selectedItem = EventRecurrenceUi.Preset.EveryDay,
            onRecurrenceClick = {},
            onDismissRequest = {},
        )
    }
}
