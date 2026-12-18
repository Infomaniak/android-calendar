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
package com.infomaniak.scrollpicker.datePicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.scrollpicker.ScrollPickerDefaults
import kotlinx.datetime.Month

@Composable
fun DateScrollPicker(
    state: DateScrollPickerState,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        DayPicker(
            state = state,
            modifier = Modifier.widthIn(min = ScrollPickerDefaults.MinWheelWidth),
        )
        MonthPicker(
            state = state,
            modifier = Modifier.widthIn(min = ScrollPickerDefaults.MinWheelWidth),
        )
        YearPicker(
            state = state,
            modifier = Modifier.widthIn(min = ScrollPickerDefaults.MinWheelWidth),
        )
    }
}

@Composable
private fun DayPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    TODO("Not yet implemented")
}

@Composable
private fun MonthPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    TODO("Not yet implemented")
}

@Composable
private fun YearPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    TODO("Not yet implemented")
}

class DateScrollPickerState(initialDay: Int, initialMonth: Month, initialYear: Int) {
    var day: Int by mutableIntStateOf(initialDay)
    var month: Month by mutableStateOf(initialMonth)
    var year: Int by mutableIntStateOf(initialYear)

    companion object {
        val Saver = listSaver(
            save = { listOf(it.day, it.month.ordinal, it.year) },
            restore = { DateScrollPickerState(it[0], Month.entries[it[1]], it[2]) },
        )
    }
}

@Composable
fun rememberDateScrollPickerState(
    initialDay: Int,
    initialMonth: Month,
    initialYear: Int,
): DateScrollPickerState = rememberSaveable(saver = DateScrollPickerState.Saver) {
    DateScrollPickerState(initialDay, initialMonth, initialYear)
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface {
            DateScrollPicker(state = DateScrollPickerState(1, Month.JANUARY, 2024))
        }
    }
}
