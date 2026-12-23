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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.scrollpicker.R
import com.infomaniak.scrollpicker.ScrollPicker
import com.infomaniak.scrollpicker.ScrollPickerDefaults
import com.infomaniak.scrollpicker.ScrollPickerGroupState
import com.infomaniak.scrollpicker.ScrollPickerState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth
import java.time.format.TextStyle
import kotlin.math.abs

/** Needs a bounded width: its wheels share the width it is given. */
@Composable
fun DateScrollPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    LaunchedEffect(state) { state.followWheels() }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        // Wheels share the width they are given, shrinking below MinWheelWidth when it runs out.
        val wheelModifier = Modifier
            .weight(1f, fill = false)
            .widthIn(min = ScrollPickerDefaults.MinWheelWidth)

        DayPicker(state, modifier = wheelModifier)
        MonthPicker(state, modifier = wheelModifier)
        YearPicker(state, modifier = wheelModifier)
    }
}

@Composable
private fun DayPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    ScrollPicker(
        state = state.dayState,
        contentDescription = pluralStringResource(R.plurals.unitDays, 1),
        loop = true,
        modifier = modifier,
        itemLabel = { it.day.toString() },
        onInput = { text -> text.toIntOrNull()?.let { day -> state.days.firstOrNull { it.day == day } } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
    )
}

@Composable
private fun MonthPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val labels = remember(locale) {
        Month.entries.map { java.time.Month.of(it.number).getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
    }

    ScrollPicker(
        state = state.monthState,
        contentDescription = pluralStringResource(R.plurals.unitMonths, 1),
        loop = true,
        modifier = modifier,
        itemLabel = { labels[it.month.ordinal] },
        onInput = { text ->
            state.months.firstOrNull {
                text.isNotEmpty() && labels[it.month.ordinal].startsWith(text, ignoreCase = true)
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
    )
}

@Composable
private fun YearPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    ScrollPicker(
        state = state.yearState,
        contentDescription = pluralStringResource(R.plurals.unitYears, 1),
        modifier = modifier,
        onInput = String::toIntOrNull,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
    )
}

@Composable
fun rememberDateScrollPickerState(
    initialDate: LocalDate,
    yearRange: IntRange,
    selectableDates: SelectableDates = object : SelectableDates {},
): DateScrollPickerState {
    return rememberSaveable(yearRange, saver = DateScrollPickerState.Saver(yearRange, selectableDates)) {
        DateScrollPickerState(initialDate, yearRange, selectableDates)
    }
}

/**
 * The single source of truth of a [DateScrollPicker], as `TextFieldState` is for a text field: the wheels only show [date]
 * and set it to the dates picked on them. Only [date] is saved, the wheels being rebuilt from it, so they can't restore another.
 *
 * @param yearRange The years of the year wheel. Dates outside of it are brought back to its nearest bound.
 * @param selectableDates The dates that may be picked. The year, month and day wheels only show the selectable ones.
 */
@Stable
class DateScrollPickerState(
    initialDate: LocalDate,
    val yearRange: IntRange,
    private val selectableDates: SelectableDates = object : SelectableDates {},
) {
    private val dates = LocalDate(yearRange.first, Month.JANUARY, 1)..LocalDate(yearRange.last, Month.DECEMBER, 31)

    private var _date by mutableStateOf(initialDate.coerceIn(dates))

    /** The date shown by the wheels, coerced into [yearRange]. Setting it moves the wheels there. */
    var date: LocalDate
        get() = _date
        set(date) {
            _date = date.coerceIn(dates)
            moveWheelsTo(_date)
        }

    /** Skips the days of the years [SelectableDates.isSelectableYear] rules out, which would otherwise all be checked. */
    private val selectableYears: List<Int> = yearRange.filter { year ->
        selectableDates.isSelectableYear(year) &&
                Month.entries.any { month -> YearMonth(year, month).days.any(selectableDates::isSelectableDate) }
    }

    internal val years: List<Int> by derivedStateOf {
        if (date.year in selectableYears) selectableYears else (selectableYears + date.year).sorted()
    }
    internal val months: List<YearMonth> by derivedStateOf { shownMonthsOf(date.year) }
    internal val days: List<LocalDate> by derivedStateOf { shownDaysOf(date.yearMonth) }

    private val group = ScrollPickerGroupState()
    val isEditing: Boolean get() = group.isEditing

    internal val yearState = ScrollPickerState(
        initialIndex = years.indexOf(_date.year),
        group = group,
        items = { years },
    )
    internal val monthState = ScrollPickerState(
        initialIndex = months.indexOf(_date.yearMonth),
        group = group,
        items = { months },
    )
    internal val dayState = ScrollPickerState(
        initialIndex = days.indexOf(_date),
        group = group,
        items = { days },
    )

    /** The date nearest to the one the wheels point at, moving to the nearest month and day shown in the picked year and month. */
    private val pickedDate: LocalDate
        get() {
            val month = monthState.selectedItem.month
            val day = dayState.selectedItem.day
            val yearMonth = shownMonthsOf(yearState.selectedItem).minBy { abs(it.month.ordinal - month.ordinal) }
            return shownDaysOf(yearMonth).minBy { abs(it.day - day) }
        }

    /** Sets [date] to the dates picked on the wheels, while the picker is shown. */
    internal suspend fun followWheels() {
        snapshotFlow { pickedDate }.collect { date = it }
    }

    private fun shownMonthsOf(year: Int): List<YearMonth> = Month.entries.map { YearMonth(year, it) }.filter { month ->
        month.days.any(::isShown)
    }

    private fun shownDaysOf(month: YearMonth): List<LocalDate> = month.days.filter(::isShown)

    /**
     * Whether the wheels show [date], even an unselectable one when it's the selected [date]. Otherwise, the wheels have no row
     * for an unselectable date set from code.
     */
    private fun isShown(date: LocalDate): Boolean = date == this.date || selectableDates.isSelectable(date)

    private fun moveWheelsTo(date: LocalDate) {
        yearState.moveTo(years.indexOf(date.year))
        monthState.moveTo(months.indexOf(date.yearMonth))
        dayState.moveTo(days.indexOf(date))
    }

    companion object {
        fun Saver(yearRange: IntRange, selectableDates: SelectableDates): Saver<DateScrollPickerState, String> = Saver(
            save = { it.date.toString() },
            restore = { DateScrollPickerState(LocalDate.parse(it), yearRange, selectableDates) },
        )
    }
}

/**
 * Animates the wheel to [index], leaving a wheel already there alone. Otherwise, the animation stops the wheel being scrolled.
 */
private fun ScrollPickerState<*>.moveTo(index: Int) {
    if (selectedIndex != index) selectedIndex = index
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Scaffold {
            DateScrollPicker(
                state = rememberDateScrollPickerState(LocalDate(2026, 1, 31), yearRange = 1900..2100),
                modifier = Modifier
                    .padding(it)
                    .padding(top = 56.dp),
            )
        }
    }
}

@Preview(name = "From December 8th, 2026")
@Composable
private fun PreviewSelectableDates() {
    val startDate = LocalDate(2026, 12, 8)
    MaterialTheme {
        Scaffold {
            DateScrollPicker(
                state = rememberDateScrollPickerState(
                    initialDate = startDate,
                    yearRange = 1900..2100,
                    selectableDates = remember {
                        object : SelectableDates {
                            override fun isSelectableDate(date: LocalDate) = date >= startDate
                            override fun isSelectableYear(year: Int) = year >= startDate.year
                        }
                    },
                ),
                modifier = Modifier
                    .padding(it)
                    .padding(top = 56.dp),
            )
        }
    }
}
