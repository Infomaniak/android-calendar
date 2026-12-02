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
package com.infomaniak.calendar.components.eventdetail.form.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.eventdetail.component.reminder.SectionTitle
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPicker
import com.infomaniak.scrollpicker.durationPicker.rememberDurationScrollPickerState

@Composable
fun CustomRecurrence(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            "Cet évènement se répète tous les 2 jours, sans date de fin",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Header(text = "Tous les TODO")
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CustomColors.EventFormItemContainerColor),
            shape = MaterialTheme.shapes.large,
        ) {
            DurationScrollPicker(rememberDurationScrollPickerState(), modifier = Modifier.fillMaxWidth())
        }

        var selectedEnd by rememberSaveable { mutableStateOf(RecurrenceEnd.Never) }
        Header("Se termine TODO")
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            Item(
                text = "Jamais TODO",
                checked = { selectedEnd == RecurrenceEnd.Never },
                onCheckedChange = { selectedEnd = RecurrenceEnd.Never },
                shapes = ListItemDefaults.segmentedShapes(0, 3),
            )
            Item(
                text = "Après un nombre de fois TODO",
                checked = { selectedEnd == RecurrenceEnd.AfterNumberOfTime },
                onCheckedChange = { selectedEnd = RecurrenceEnd.AfterNumberOfTime },
                shapes = ListItemDefaults.segmentedShapes(1, 3),
            )
            Item(
                text = "Jusqu'à une date TODO",
                checked = { selectedEnd == RecurrenceEnd.UntilDate },
                onCheckedChange = { selectedEnd = RecurrenceEnd.UntilDate },
                shapes = ListItemDefaults.segmentedShapes(2, 3),
            )
        }
    }
}

@Composable
private fun Header(text: String, modifier: Modifier = Modifier) {
    SectionTitle(
        text = text,
        modifier = modifier
            .padding(horizontal = EsdsTheme.spacing.xl)
            .padding(top = EsdsTheme.spacing.threeXl),
    )
}

@Composable
private fun Item(
    shapes: ListItemShapes,
    text: String,
    checked: () -> Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    enabled: () -> Boolean = { true },
) {
    val isChecked = checked()

    SegmentedListItem(
        checked = isChecked,
        onCheckedChange = onCheckedChange,
        shapes = shapes,
        modifier = modifier,
        enabled = enabled(),
        trailingContent = if (isChecked) ({ Icon(EsdsIcons.Check.Small, null) }) else null,
        supportingContent = supportingText?.let { { Text(it) } },
        content = { Text(text) },
    )
}

enum class RecurrenceEnd {
    Never,
    AfterNumberOfTime,
    UntilDate,
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            CustomRecurrence(modifier = Modifier.padding(16.dp))
        }
    }
}
