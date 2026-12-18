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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.scrollpicker.R
import com.infomaniak.scrollpicker.ScrollPicker
import com.infomaniak.scrollpicker.ScrollPickerDefaults
import com.infomaniak.scrollpicker.ScrollPickerState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.onDay
import kotlinx.datetime.yearMonth
import java.time.format.TextStyle

/**
 * Needs a bounded width: its wheels share the width it is given.
 *
 * @param onDateChange called with each date picked on the wheels, which it commits to [state] itself, like a text field's
 * `onValueChange`, so it may correct or reject it.
 */
@Composable
fun DateScrollPicker(
    state: DateScrollPickerState,
    modifier: Modifier = Modifier,
    onDateChange: (LocalDate) -> Unit = { state.date = it },
) {
    val currentOnDateChange by rememberUpdatedState(onDateChange)
    LaunchedEffect(state) { state.syncWheels { currentOnDateChange(it) } }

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

/** Holds the days of the selected date's month, so the wheel loops over 28 to 31 days. */
@Composable
private fun DayPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    val dayCount = state.date.yearMonth.numberOfDays
    val days = remember(dayCount) { (1..dayCount).toList() }

    ScrollPicker(
        items = days,
        state = state.dayState,
        contentDescription = pluralStringResource(R.plurals.unitDays, 1),
        loop = true,
        modifier = modifier,
    )
}

@Composable
private fun MonthPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val labels = remember(locale) {
        Month.entries.map { java.time.Month.of(it.number).getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
    }

    ScrollPicker(
        items = labels,
        state = state.monthState,
        contentDescription = pluralStringResource(R.plurals.unitMonths, 1),
        loop = true,
        modifier = modifier,
    )
}

@Composable
private fun YearPicker(state: DateScrollPickerState, modifier: Modifier = Modifier) {
    val years = remember(state.yearRange) { state.yearRange.toList() }

    ScrollPicker(
        items = years,
        state = state.yearState,
        contentDescription = pluralStringResource(R.plurals.unitYears, 1),
        modifier = modifier,
    )
}

@Composable
fun rememberDateScrollPickerState(initialDate: LocalDate, yearRange: IntRange): DateScrollPickerState {
    return rememberSaveable(yearRange, saver = DateScrollPickerState.Saver(yearRange)) {
        DateScrollPickerState(initialDate, yearRange)
    }
}

/**
 * The single source of truth of a [DateScrollPicker], as `TextFieldState` is for a text field: the wheels only show [date]
 * and hand it the dates picked on them. Only [date] is saved, the wheels being rebuilt from it, so they can't restore another.
 *
 * @param yearRange The years of the year wheel. Dates outside of it are brought back to its nearest bound.
 */
@Stable
class DateScrollPickerState(initialDate: LocalDate, val yearRange: IntRange) {
    private val dates = LocalDate(yearRange.first, Month.JANUARY, 1)..LocalDate(yearRange.last, Month.DECEMBER, 31)

    private var _date by mutableStateOf(initialDate.coerceIn(dates))

    /** The date shown by the wheels, coerced into [yearRange]. Setting it moves the wheels there. */
    var date: LocalDate
        get() = _date
        set(date) {
            _date = date.coerceIn(dates)
        }

    internal val dayState = ScrollPickerState(initialIndex = _date.day - 1)
    internal val monthState = ScrollPickerState(initialIndex = _date.month.ordinal)
    internal val yearState = ScrollPickerState(initialIndex = _date.year - yearRange.first)

    /**
     * The date the wheels point at. Brings the day back within the month, in case the day wheel still holds the 31 days of
     * the previous month.
     */
    private val wheelDate: LocalDate
        get() {
            val month = YearMonth(yearRange.first + yearState.selectedIndex, Month.entries[monthState.selectedIndex])
            return month.onDay((dayState.selectedIndex + 1).coerceAtMost(month.numberOfDays))
        }

    private val isScrolling: Boolean
        get() = dayState.isScrollInProgress || monthState.isScrollInProgress || yearState.isScrollInProgress

    /** Moves the wheels to [date] when it's set, and hands the dates picked on them to [onPick], while the picker is shown. */
    internal suspend fun syncWheels(onPick: (LocalDate) -> Unit) = coroutineScope {
        // Jumps to [date] before observing the wheels, because they keep their position while the picker is hidden.
        if (wheelDate != date) moveWheelsTo(date, ScrollPickerState::select)

        launch { snapshotFlow { date }.collect { if (wheelDate != it) animateWheelsTo(it) } }
        launch {
            // Waits for every wheel to settle. Otherwise, a fling commits each month it passes and its shorter months clamp the day.
            snapshotFlow { wheelDate.takeUnless { isScrolling } }.filterNotNull().collect {
                if (it == date) return@collect
                onPick(it)
                // Brings the wheels back even when [onPick] leaves [date] unchanged, in case it rejects the pick.
                if (wheelDate != date) animateWheelsTo(date)
            }
        }
    }

    private fun animateWheelsTo(date: LocalDate) = moveWheelsTo(date) { selectedIndex = it }

    private inline fun moveWheelsTo(date: LocalDate, move: ScrollPickerState.(index: Int) -> Unit) {
        dayState.move(date.day - 1)
        monthState.move(date.month.ordinal)
        yearState.move(date.year - yearRange.first)
    }

    companion object {
        fun Saver(yearRange: IntRange): Saver<DateScrollPickerState, String> = Saver(
            save = { it.date.toString() },
            restore = { DateScrollPickerState(LocalDate.parse(it), yearRange) },
        )
    }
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
