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
package com.infomaniak.calendar.components.calendar.component.datepicker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearMonth
import kotlin.time.Clock

/**
 * Creates a [CalendarDatePickerState] that survives configuration changes, like Material's `rememberDatePickerState`.
 *
 * @param initialDisplayedMonth The month shown first, the one of [initialSelectedDate] or else the current one.
 */
@Composable
fun rememberCalendarDatePickerState(
    initialSelectedDate: LocalDate? = null,
    initialDisplayedMonth: YearMonth = initialSelectedDate?.yearMonth ?: Clock.System.todayIn(LocalTimeZone.current).yearMonth,
    yearRange: IntRange = CalendarDatePickerDefaults.YearRange,
    selectableDates: SelectableDates = CalendarDatePickerDefaults.AllDates,
): CalendarDatePickerState = rememberSaveable(saver = CalendarDatePickerState.Saver(selectableDates)) {
    CalendarDatePickerState(initialSelectedDate, initialDisplayedMonth, yearRange, selectableDates)
}

/**
 * The state of a [CalendarDatePicker], like Material's `DatePickerState` but in `kotlinx-datetime` dates, so no
 * UTC milliseconds conversion is needed.
 *
 * @param yearRange The years the picker pages through. Dates outside of it can't be selected or displayed.
 */
@Stable
class CalendarDatePickerState(
    initialSelectedDate: LocalDate?,
    initialDisplayedMonth: YearMonth,
    val yearRange: IntRange = CalendarDatePickerDefaults.YearRange,
    val selectableDates: SelectableDates = CalendarDatePickerDefaults.AllDates,
) {
    // TODO: Reject a date outside of yearRange in a custom setter with require(date.year in yearRange), like
    //  Material's setSelection does, so a pager page can never be asked for a month it doesn't hold.
    /** The selected date, `null` while nothing is selected. */
    var selectedDate: LocalDate? by mutableStateOf(initialSelectedDate)

    // TODO: Same require(month.year in yearRange) in a custom setter. Setting it pages the picker there, which is
    //  what the future previous/next arrows of the header do with displayedMonth.plus(1, DateTimeUnit.MONTH).
    /** The month on screen. Swiping updates it, and setting it pages the picker to it. */
    var displayedMonth: YearMonth by mutableStateOf(initialDisplayedMonth)

    // TODO: Check the init values the same way, with require() in an init block.

    companion object {
        /** Saves the dates and range only, since [selectableDates] holds code and comes back from the caller. */
        fun Saver(selectableDates: SelectableDates): Saver<CalendarDatePickerState, Any> = listSaver(
            save = { listOf(it.selectedDate?.toString(), it.displayedMonth.toString(), it.yearRange.first, it.yearRange.last) },
            restore = { saved ->
                CalendarDatePickerState(
                    initialSelectedDate = (saved[0] as String?)?.let(LocalDate::parse),
                    initialDisplayedMonth = YearMonth.parse(saved[1] as String),
                    yearRange = saved[2] as Int..saved[3] as Int,
                    selectableDates = selectableDates,
                )
            },
        )
    }
}

/** Whether the user may pick [date], which takes both [CalendarDatePickerState.yearRange] and its selectable dates. */
internal fun CalendarDatePickerState.isSelectable(date: LocalDate): Boolean {
    // TODO: date.year in yearRange && selectableDates.isSelectableYear(date.year) && selectableDates.isSelectableDate(date).
    //  The year range check matters for the neighbouring days of the first and last months, which lie outside of it.
    return true
}
