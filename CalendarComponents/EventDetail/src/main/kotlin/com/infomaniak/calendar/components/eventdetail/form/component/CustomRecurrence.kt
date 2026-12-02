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

import android.os.Parcelable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.eventdetail.component.DateSelectionDialog
import com.infomaniak.calendar.components.eventdetail.component.reminder.SectionTitle
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortDateWithYear
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check
import com.infomaniak.scrollpicker.ScrollPicker
import com.infomaniak.scrollpicker.ScrollPickerDefaults
import com.infomaniak.scrollpicker.ScrollPickerState
import com.infomaniak.scrollpicker.durationPicker.BigDurationScrollPickerUnit
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPicker
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPickerState
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.parcelize.Parcelize
import com.infomaniak.scrollpicker.R as RPicker

@Composable
fun CustomRecurrence(
    recurrenceState: RecurrenceState,
    modifier: Modifier = Modifier,
) {
    var isDatePickerVisible by rememberSaveable { mutableStateOf(false) }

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
            DurationScrollPicker(recurrenceState.durationState, modifier = Modifier.fillMaxWidth())
        }

        Header("Se termine TODO")
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            Item(
                text = "Jamais TODO",
                checked = { recurrenceState.selectedEnd == RecurrenceEnd.Never },
                onCheckedChange = { recurrenceState.selectedEnd = RecurrenceEnd.Never },
                shapes = ListItemDefaults.segmentedShapes(0, 4),
            )

            Item(
                text = "Après un nombre de fois TODO",
                checked = { recurrenceState.selectedEnd == RecurrenceEnd.AfterNumberOfTime },
                onCheckedChange = { recurrenceState.selectedEnd = RecurrenceEnd.AfterNumberOfTime },
                shapes = ListItemDefaults.segmentedShapes(1, 4),
            )

            AnimatedVisibility(recurrenceState.selectedEnd == RecurrenceEnd.AfterNumberOfTime) {
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(2, 4),
                    content = {
                        OccurrenceLimitPicker(
                            state = recurrenceState.occurrenceLimitPickerState,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
            }

            val isUntilDateSelected by remember { derivedStateOf { recurrenceState.selectedEnd is RecurrenceEnd.UntilDate } }
            val string = (recurrenceState.selectedEnd as? RecurrenceEnd.UntilDate)?.date?.formatShortDateWithYear() ?: "une date"
            Item(
                text = "Jusqu'à $string TODO",
                checked = { isUntilDateSelected },
                onCheckedChange = {
                    if (recurrenceState.selectedEnd !is RecurrenceEnd.UntilDate) {
                        recurrenceState.selectedEnd = RecurrenceEnd.UntilDate(
                            recurrenceState.durationState.unit.initialDate(recurrenceState.eventStartDate),
                        )
                    }
                    isDatePickerVisible = true
                },
                shapes = ListItemDefaults.segmentedShapes(3, 4),
            )

            if (isDatePickerVisible) {
                DateSelectionDialog(
                    initialDate = (recurrenceState.selectedEnd as RecurrenceEnd.UntilDate).date,
                    onDateSelected = { recurrenceState.selectedEnd = RecurrenceEnd.UntilDate(it) },
                    onDismissRequest = { isDatePickerVisible = false },
                )
            }
        }
    }
}

@Composable
private fun OccurrenceLimitPicker(
    state: ScrollPickerState,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        ScrollPicker(
            items = (1..999).toList(),
            contentDescription = stringResource(RPicker.string.contentDescriptionAmount),
            state = state,
            modifier = Modifier.width(ScrollPickerDefaults.MinWheelWidth),
            loop = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            onInput = String::toIntOrNull,
        )

        Text("fois TODO", style = ScrollPickerDefaults.textStyle)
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
        content = { Text(text) },
    )
}

private fun BigDurationScrollPickerUnit.initialDate(startDay: LocalDate): LocalDate {
    val offset = when (this) {
        BigDurationScrollPickerUnit.Day -> DatePeriod(days = 7)
        BigDurationScrollPickerUnit.Week -> DatePeriod(months = 1)
        BigDurationScrollPickerUnit.Month -> DatePeriod(years = 1)
        BigDurationScrollPickerUnit.Year -> DatePeriod(years = 5)
    }
    return startDay + offset
}

class RecurrenceState(
    internal val eventStartDate: LocalDate,
    initialDurationQuantity: Int,
    initialDurationUnit: BigDurationScrollPickerUnit,
    initialEnd: RecurrenceEnd,
    initialOccurrenceLimitIndex: Int,
) {
    val durationState = DurationScrollPickerState(
        units = BigDurationScrollPickerUnit.entries,
        initialQuantity = initialDurationQuantity,
        initialUnit = initialDurationUnit,
    )

    var selectedEnd by mutableStateOf(initialEnd)

    val occurrenceLimitPickerState = ScrollPickerState(initialIndex = initialOccurrenceLimitIndex)

    companion object {
        val Saver = listSaver<RecurrenceState, Any?>(
            save = {
                listOf(
                    it.eventStartDate,
                    it.durationState.quantity,
                    it.durationState.unit,
                    it.selectedEnd,
                    it.occurrenceLimitPickerState.selectedIndex,
                )
            },
            restore = {
                RecurrenceState(
                    it[0] as LocalDate,
                    it[1] as Int,
                    it[2] as BigDurationScrollPickerUnit,
                    it[3] as RecurrenceEnd,
                    it[4] as Int,
                )
            },
        )
    }
}

sealed interface RecurrenceEnd : Parcelable {
    @Parcelize
    data object Never : RecurrenceEnd
    @Parcelize
    data object AfterNumberOfTime : RecurrenceEnd
    @Parcelize
    data class UntilDate(val date: LocalDate) : RecurrenceEnd
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            CustomRecurrence(
                modifier = Modifier.padding(16.dp),
                recurrenceState = remember {
                    RecurrenceState(LocalDate(2026, 1, 1), 2, BigDurationScrollPickerUnit.Day, RecurrenceEnd.AfterNumberOfTime, 0)
                },
            )
        }
    }
}
