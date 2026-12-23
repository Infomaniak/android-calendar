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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.scrollpicker.R
import com.infomaniak.scrollpicker.ScrollPicker
import com.infomaniak.scrollpicker.ScrollPickerDefaults
import com.infomaniak.scrollpicker.ScrollPickerGroupState
import com.infomaniak.scrollpicker.ScrollPickerState
import com.infomaniak.scrollpicker.ScrollPickerUnitLabelProvider
import com.infomaniak.scrollpicker.allPluralForms
import com.infomaniak.scrollpicker.rememberWidestTextWidth
import kotlinx.coroutines.flow.filter
import kotlinx.parcelize.Parcelize
import kotlin.enums.enumEntries

// The calendar backend expands occurrences up to 500 times. If by then an occurrence lands further than the year 9999, it will
// fail at saving the event. To make sure it never happens in the next 100 years, limit each unit so it can never happen.
private val UnitRange = 1..99

@Composable
fun <T : DurationScrollPickerUnit> DurationScrollPicker(
    state: DurationScrollPickerState<T>,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state) { state.keepQuantityAcrossUnits() }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        QuantityPicker(
            state = state,
            modifier = Modifier.widthIn(min = ScrollPickerDefaults.MinWheelWidth),
        )
        UnitPicker(
            state = state,
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(min = ScrollPickerDefaults.MinWheelWidth),
        )
    }
}

@Composable
private fun <T : DurationScrollPickerUnit> QuantityPicker(
    state: DurationScrollPickerState<T>,
    modifier: Modifier = Modifier,
) {
    ScrollPicker(
        state = state.quantityScrollPickerState,
        contentDescription = stringResource(R.string.contentDescriptionAmount),
        loop = true,
        onInput = String::toIntOrNull,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = modifier,
    )
}

@Composable
private fun <T : DurationScrollPickerUnit> UnitPicker(
    state: DurationScrollPickerState<T>,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val locale = resources.configuration.locales[0]

    val allUnitLabels = remember(resources, locale, state.units) { resources.allPluralForms(state.units) }
    val unitWidth = rememberWidestTextWidth(
        texts = allUnitLabels,
        textStyle = ScrollPickerDefaults.textStyle,
        secondaryTextStyle = ScrollPickerDefaults.inactiveTextStyle,
    )

    ScrollPicker(
        state = state.unitScrollPickerState,
        contentDescription = stringResource(R.string.contentDescriptionUnit),
        loop = false,
        itemLabel = { unit -> unit.getLabel(resources, state.quantity.coerceIn(unit.quantityRange)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        modifier = modifier,
        intrinsicWidth = unitWidth,
    )
}

@Composable
fun rememberDurationScrollPickerState(
    initialQuantity: Int = 1,
    initialUnit: BigDurationScrollPickerUnit = BigDurationScrollPickerUnit.Day,
): DurationScrollPickerState<BigDurationScrollPickerUnit> {
    return rememberDurationScrollPickerState<BigDurationScrollPickerUnit>(initialUnit, initialQuantity)
}

@Composable
inline fun <reified T> rememberDurationScrollPickerState(
    initialUnit: T,
    initialQuantity: Int = 1,
): DurationScrollPickerState<T> where T : DurationScrollPickerUnit, T : Enum<T> {
    val units = enumEntries<T>()
    return rememberSaveable(units, saver = DurationScrollPickerState.Saver(units)) {
        DurationScrollPickerState(units, initialQuantity, initialUnit)
    }
}

@Stable
class DurationScrollPickerState<T>(
    internal val units: List<T>,
    initialQuantity: Int,
    initialUnit: T,
) where T : DurationScrollPickerUnit {
    val group = ScrollPickerGroupState()
    /** Range of the quantities on the quantity wheel, which follows [unit]'s once [keepQuantityAcrossUnits] carries the quantity over. */
    private var quantityRange by mutableStateOf(initialUnit.quantityRange)
    private val quantities by derivedStateOf { quantityRange.toList() }

    internal val quantityScrollPickerState = ScrollPickerState(
        initialIndex = initialQuantity.coerceIn(initialUnit.quantityRange) - initialUnit.quantityRange.first, // Coerce in case the input is outside the quantity range
        group = group,
        items = { quantities },
    )
    internal val unitScrollPickerState = ScrollPickerState(
        initialIndex = units.indexOf(initialUnit),
        group = group,
        items = { units },
    )

    val quantity: Int get() = quantityScrollPickerState.selectedItem
    val unit: T get() = unitScrollPickerState.selectedItem

    /** Keeps the selected quantity when the unit changes and when not all unit ranges start on the same value. */
    internal suspend fun keepQuantityAcrossUnits() {
        snapshotFlow { unit.quantityRange }
            .filter { it != quantityRange }
            .collect { range ->
                val quantity = quantity.coerceIn(range)
                quantityRange = range
                quantityScrollPickerState.selectedIndex = quantity - range.first
            }
    }

    companion object {
        fun <T : DurationScrollPickerUnit> Saver(
            units: List<T>,
        ) = Saver<DurationScrollPickerState<T>, SavedPickerDuration>(
            save = { SavedPickerDuration(it.quantity, units.indexOf(it.unit)) },
            restore = { DurationScrollPickerState(units, it.quantity, units[it.unitIndex]) },
        )

        @Parcelize
        data class SavedPickerDuration(val quantity: Int, val unitIndex: Int) : Parcelable
    }
}

interface DurationScrollPickerUnit : ScrollPickerUnitLabelProvider {
    @get:PluralsRes
    val labelRes: Int

    override fun getLabel(resources: Resources, unitQuantity: Int): String {
        return resources.getQuantityString(labelRes, unitQuantity)
    }
}

enum class BigDurationScrollPickerUnit(
    override val quantityRange: IntRange,
    @PluralsRes override val labelRes: Int,
) : DurationScrollPickerUnit {
    Day(UnitRange, R.plurals.unitDays),
    Week(UnitRange, R.plurals.unitWeeks),
    Month(UnitRange, R.plurals.unitMonths),
    Year(UnitRange, R.plurals.unitYears),
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Scaffold {
            DurationScrollPicker(
                rememberDurationScrollPickerState(10, BigDurationScrollPickerUnit.Day),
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
private fun PreviewNarrow() {
    MaterialTheme {
        Scaffold {
            DurationScrollPicker(
                rememberDurationScrollPickerState(10, BigDurationScrollPickerUnit.Month),
                modifier = Modifier
                    .padding(it)
                    .padding(top = 56.dp),
            )
        }
    }
}
