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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.models.ReminderPreset
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatReminderOffset
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes


@Composable
internal fun ReminderOffsetDialog(
    isAllDay: Boolean,
    selectedOffset: Duration?,
    onOffsetSelect: (offset: Duration?) -> Unit,
    onCustomClick: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Column(
                Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState())
                    .padding(EsdsTheme.spacing.md),
            ) {
                val colors = ListItemDefaults.colors(containerColor = AlertDialogDefaults.containerColor)

                ReminderPreset.presetsFor(isAllDay).forEach { preset ->
                    val isSelected = preset.offset == selectedOffset

                    ListItem(
                        selected = isSelected,
                        onClick = { onOffsetSelect(preset.offset) },
                        trailingContent = if (isSelected) ({ Icon(EsdsIcons.Check.Small, null) }) else null,
                        colors = colors,
                    ) {
                        Text(preset.offset.formatReminderOffset(isAllDay))
                    }
                }

                if (!isAllDay) {
                    ListItem(onClick = onCustomClick, colors = colors) {
                        Text(stringResource(R.string.customAlarmLabel))
                    }
                }
            }
        }
    }
}

@Preview(showSystemUi = true)
@Composable
private fun Preview() {
    MaterialTheme {
        ReminderOffsetDialog(
            isAllDay = false,
            selectedOffset = -5.minutes,
            onOffsetSelect = {},
            onCustomClick = {},
            onDismissRequest = {},
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun PreviewAllDay() {
    MaterialTheme {
        ReminderOffsetDialog(
            isAllDay = true,
            selectedOffset = null,
            onOffsetSelect = {},
            onCustomClick = {},
            onDismissRequest = {},
        )
    }
}
