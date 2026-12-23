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
import com.infomaniak.scrollpicker.datePicker.DateScrollPickerState
import com.infomaniak.scrollpicker.datePicker.SelectableDates
import com.infomaniak.scrollpicker.datePicker.isSelectable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/**
 * Creates a [CalendarDatePickerState] that survives configuration changes, like Material's `rememberDatePickerState`.
 *
 * @param initialDisplayedMonth The month shown first, the one of [initialSelectedDate] by default.
 */
@Composable
fun rememberCalendarDatePickerState(
    initialSelectedDate: LocalDate,
    initialDisplayedMonth: YearMonth = initialSelectedDate.yearMonth,
    yearRange: IntRange = CalendarDatePickerDefaults.YearRange,
    selectableDates: SelectableDates = CalendarDatePickerDefaults.AllDates,
): CalendarDatePickerState = rememberSaveable(saver = CalendarDatePickerState.Saver(selectableDates)) {
    CalendarDatePickerState(initialSelectedDate, initialDisplayedMonth, yearRange, selectableDates)
}

/**
 * The state of a [CalendarDatePicker], like Material's `DatePickerState` but in `kotlinx-datetime` dates, so no
 * UTC milliseconds conversion is needed.
 *
 * @param yearRange The years the picker pages through. Dates outside of it are brought back to its nearest bound.
 */
@Stable
class CalendarDatePickerState(
    initialSelectedDate: LocalDate,
    initialDisplayedMonth: YearMonth = initialSelectedDate.yearMonth,
    val yearRange: IntRange = CalendarDatePickerDefaults.YearRange,
    val selectableDates: SelectableDates = CalendarDatePickerDefaults.AllDates,
    displayMode: DisplayMode = CalendarDatePickerDefaults.Mode,
) {
    /** The months of [yearRange], one per page of the picker. */
    internal val months = YearMonth(yearRange.first, Month.JANUARY)..YearMonth(yearRange.last, Month.DECEMBER)

    /** Holds [selectedDate], so the calendar grid and the wheels of [DisplayMode.Picker] always show the same date. */
    internal val dateScrollPickerState = DateScrollPickerState(initialSelectedDate, yearRange, selectableDates)

    /** The selected date, coerced into [yearRange]. */
    var selectedDate: LocalDate by dateScrollPickerState::date

    val isEditing: Boolean get() = dateScrollPickerState.isEditing

    private var _displayedMonth by mutableStateOf(initialDisplayedMonth.coerceIn(months))

    /** The month on screen, coerced into [yearRange]. Swiping updates it, and setting it pages the picker to it. */
    var displayedMonth: YearMonth
        get() = _displayedMonth
        set(month) {
            _displayedMonth = month.coerceIn(months)
        }

    /** Whether the component shows the calendar grid or the [ScrollPicker]s */
    var displayMode: DisplayMode by mutableStateOf(displayMode)

    companion object {
        /** Saves everything but [selectableDates], which holds code and comes back from the caller. */
        fun Saver(selectableDates: SelectableDates): Saver<CalendarDatePickerState, Any> = listSaver(
            save = {
                listOf(
                    it.selectedDate.toString(),
                    it.displayedMonth.toString(),
                    it.yearRange.first,
                    it.yearRange.last,
                    it.displayMode.name,
                )
            },
            restore = { saved ->
                CalendarDatePickerState(
                    initialSelectedDate = LocalDate.parse(saved[0] as String),
                    initialDisplayedMonth = YearMonth.parse(saved[1] as String),
                    yearRange = saved[2] as Int..saved[3] as Int,
                    selectableDates = selectableDates,
                    displayMode = DisplayMode.valueOf(saved[4] as String),
                )
            },
        )
    }
}

enum class DisplayMode {
    Calendar, Picker
}

/** Whether the user may pick [date], which takes both [CalendarDatePickerState.yearRange] and its selectable dates. */
internal fun CalendarDatePickerState.isSelectable(date: LocalDate): Boolean {
    // The year range check matters for the neighbouring days of the first and last months, which lie outside of it.
    return date.year in yearRange && selectableDates.isSelectable(date)
}

/**
 * Selects [date] and pages to its month, even from the same month. Otherwise, picking a neighbouring month's day leaves the
 * selection off screen.
 */
internal fun CalendarDatePickerState.selectAndShow(date: LocalDate) {
    selectedDate = date
    displayedMonth = date.yearMonth
}
