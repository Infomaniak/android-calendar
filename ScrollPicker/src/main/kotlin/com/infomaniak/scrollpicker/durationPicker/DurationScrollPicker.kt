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
package com.infomaniak.scrollpicker.durationPicker

import android.content.res.Resources
import android.os.Parcelable
import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.scrollpicker.R
import com.infomaniak.scrollpicker.ScrollPicker
import com.infomaniak.scrollpicker.ScrollPickerGroupState
import com.infomaniak.scrollpicker.ScrollPickerState
import kotlinx.parcelize.Parcelize

private val PreferredQuantityWheelWidth = 70.dp
private val PreferredUnitWheelWidth = 180.dp
private val UnitRange = 1.rangeTo(999).toList() // Like all other calendar apps

@Composable
fun DurationScrollPicker(
    state: DurationScrollPickerState,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        QuantityPicker(
            state = state,
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(min = PreferredQuantityWheelWidth),
        )
        UnitPicker(
            state = state,
            modifier = Modifier
                .weight(2f, fill = false)
                .widthIn(min = PreferredUnitWheelWidth),
        )
    }
}

@Composable
private fun QuantityPicker(state: DurationScrollPickerState, modifier: Modifier = Modifier) {
    ScrollPicker(
        items = UnitRange,
        state = state.quantityScrollPickerState,
        contentDescription = null, // TODO
        loop = true,
        onInput = String::toIntOrNull,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

@Composable
private fun UnitPicker(state: DurationScrollPickerState, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    ScrollPicker(
        items = DurationScrollPickerUnit.entries,
        state = state.unitScrollPickerState,
        contentDescription = null, // TODO
        loop = false,
        itemLabel = { unit -> unit.getLabel(resources, state.quantity) },
        onInput = { DurationScrollPickerUnit.Day }, // TODO
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        modifier = modifier,
    )
}

@Composable
fun rememberDurationScrollPickerState(
    initialQuantity: Int = 1,
    initialUnit: DurationScrollPickerUnit = DurationScrollPickerUnit.Day,
): DurationScrollPickerState {
    return rememberSaveable(saver = DurationScrollPickerState.Saver) { DurationScrollPickerState(initialQuantity, initialUnit) }
}

@Stable
class DurationScrollPickerState(initialQuantity: Int, initialUnit: DurationScrollPickerUnit) {
    val group = ScrollPickerGroupState()
    internal val quantityScrollPickerState = ScrollPickerState(initialIndex = initialQuantity - 1, group = group)
    internal val unitScrollPickerState = ScrollPickerState(initialIndex = initialUnit.ordinal, group = group)

    val quantity: Int get() = quantityScrollPickerState.selectedIndex + 1
    val unit: DurationScrollPickerUnit get() = DurationScrollPickerUnit.entries[unitScrollPickerState.selectedIndex]

    companion object {
        val Saver = Saver<DurationScrollPickerState, SavedPickerDuration>(
            save = { SavedPickerDuration(it.quantity, it.unit) },
            restore = { DurationScrollPickerState(it.quantity, it.unit) },
        )

        @Parcelize
        data class SavedPickerDuration(val quantity: Int, val unit: DurationScrollPickerUnit) : Parcelable
    }
}

// TODO: Turn into an interface so we can create multiple enums with varying units
enum class DurationScrollPickerUnit(@PluralsRes private val labelRes: Int) {
    Day(R.plurals.unitDays),
    Week(R.plurals.unitWeeks),
    Month(R.plurals.unitMonths),
    Year(R.plurals.unitYears);

    fun getLabel(resources: Resources, unitQuantity: Int): String = resources.getQuantityString(labelRes, unitQuantity)
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Scaffold {
            DurationScrollPicker(
                rememberDurationScrollPickerState(10, DurationScrollPickerUnit.Day),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(top = 56.dp),
            )
        }
    }
}

@Preview(widthDp = 240)
@Composable
private fun PrevieNarrow() {
    MaterialTheme {
        Scaffold {
            DurationScrollPicker(
                rememberDurationScrollPickerState(10, DurationScrollPickerUnit.Day),
                modifier = Modifier
                    .padding(it)
                    .padding(top = 56.dp),
            )
        }
    }
}
