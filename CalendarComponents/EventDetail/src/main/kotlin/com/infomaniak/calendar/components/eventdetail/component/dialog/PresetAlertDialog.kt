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
package com.infomaniak.calendar.components.eventdetail.component.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check

@Composable
internal fun PresetAlertDialog(
    onDismissRequest: () -> Unit,
    content: @Composable (ColumnScope.() -> Unit),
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
                    .padding(EsdsTheme.spacing.threeXl),
                content = content,
            )
        }
    }
}

/** A [PresetAlertDialog] option, highlighted with a check when [selected]. */
@Composable
internal fun PresetDialogItem(text: String, selected: () -> Boolean, onClick: () -> Unit) {
    val isSelected = selected()

    ListItem(
        selected = isSelected,
        trailingContent = if (isSelected) ({ Icon(EsdsIcons.Check.Small, null) }) else null,
        onClick = onClick,
        colors = ListItemDefaults.colors(containerColor = AlertDialogDefaults.containerColor),
    ) {
        Text(text)
    }
}

@Preview(showSystemUi = true)
@Composable
private fun Preview() {
    PresetAlertDialog(onDismissRequest = {}) {
        ListItem(content = { Text("Preset 1") }, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
        ListItem(content = { Text("Preset 2") }, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
    }
}
