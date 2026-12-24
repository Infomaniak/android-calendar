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
package com.infomaniak.calendar.components.eventdetail.component.items

import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.eventdetail.component.dialog.PresetAlertDialog
import com.infomaniak.calendar.components.eventdetail.component.dialog.PresetDialogItem
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Briefcase

/** A [DropDownItem] showing the [selectedOption] of a short list of [options] (labelled by the string resource [optionLabel] maps them to), opening a dialog to pick another. */
@Composable
internal fun <T> DialogSelector(
    title: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> Int,
    onSelect: (T) -> Unit,
    leadingContent: @Composable () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    var isDialogVisible by rememberSaveable { mutableStateOf(false) }

    DropDownItem(
        content = { Text(title) },
        trailingContent = { Text(stringResource(optionLabel(selectedOption))) },
        onClick = { isDialogVisible = true },
        itemCount = options.size,
        shapes = shapes,
        leadingContent = leadingContent,
        modifier = modifier,
    )

    if (isDialogVisible) {
        PresetAlertDialog(onDismissRequest = { isDialogVisible = false }) {
            options.forEach { option ->
                PresetDialogItem(
                    text = stringResource(optionLabel(option)),
                    selected = { option == selectedOption },
                    onClick = {
                        isDialogVisible = false
                        onSelect(option)
                    },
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
            DialogSelector(
                title = stringResource(R.string.slotLabel),
                options = listOf(R.string.occupiedLabel, R.string.availableLabel),
                selectedOption = R.string.occupiedLabel,
                optionLabel = { it },
                onSelect = {},
                leadingContent = { ItemIcon(EsdsIcons.Briefcase) },
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}
