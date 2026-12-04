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
import android.icu.text.PluralRules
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.infomaniak.scrollpicker.ScrollPickerDefaults.indexOfMatchingLabel
import com.infomaniak.scrollpicker.ScrollPickerGroupState
import com.infomaniak.scrollpicker.ScrollPickerState
import com.infomaniak.scrollpicker.rememberWidestTextWidth
import com.infomaniak.scrollpicker.representativesFor
import kotlinx.parcelize.Parcelize
import java.util.Locale

private val UnitRange = 1..999 // Like all other calendar apps
private val UnitValues = UnitRange.toList()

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
                .widthIn(min = ScrollPickerDefaults.MinWheelWidth),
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
private fun QuantityPicker(state: DurationScrollPickerState, modifier: Modifier = Modifier) {
    ScrollPicker(
        items = UnitValues,
        state = state.quantityScrollPickerState,
        contentDescription = stringResource(R.string.contentDescriptionAmount),
        loop = true,
        onInput = String::toIntOrNull,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

@Composable
private fun UnitPicker(state: DurationScrollPickerState, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val locale = resources.configuration.locales[0]

    val allUnitLabels = remember(resources, locale) { resources.allUnitLabels(UnitRange, locale) }
    val unitWidth = rememberWidestTextWidth(
        texts = allUnitLabels,
        textStyle = ScrollPickerDefaults.textStyle,
        secondaryTextStyle = ScrollPickerDefaults.inactiveTextStyle,
    )

    val currentUnitLabels by remember(state.quantity, resources) {
        derivedStateOf {
            DurationScrollPickerUnit.entries.map { it.getLabel(resources, state.quantity) }
        }
    }

    ScrollPicker(
        items = DurationScrollPickerUnit.entries,
        state = state.unitScrollPickerState,
        contentDescription = stringResource(R.string.contentDescriptionUnit),
        loop = false,
        itemLabel = { unit -> unit.getLabel(resources, state.quantity) },
        onInput = { text ->
            currentUnitLabels.indexOfMatchingLabel(text)?.let(DurationScrollPickerUnit.entries::getOrNull)
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        modifier = modifier,
        intrinsicWidth = unitWidth,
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

private fun Resources.allUnitLabels(range: IntRange, locale: Locale): List<String> {
    val pluralRules = PluralRules.forLocale(locale)
    val representativeQuantities = range.representativesFor(pluralRules.keywords.size) {
        pluralRules.select(it.toDouble())
    }
    return buildSet(capacity = DurationScrollPickerUnit.entries.size * representativeQuantities.size) {
        DurationScrollPickerUnit.entries.forEach { unit ->
            representativeQuantities.forEach { quantity -> add(unit.getLabel(this@allUnitLabels, quantity)) }
        }
    }.toList()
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
private fun PreviewNarrow() {
    MaterialTheme {
        Scaffold {
            DurationScrollPicker(
                rememberDurationScrollPickerState(10, DurationScrollPickerUnit.Month),
                modifier = Modifier
                    .padding(it)
                    .padding(top = 56.dp),
            )
        }
    }
}
