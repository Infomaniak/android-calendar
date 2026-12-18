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

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarDatePickerStateTest {

    private fun state(initialSelectedDate: LocalDate = LocalDate(2026, 6, 15)) =
        CalendarDatePickerState(initialSelectedDate, yearRange = 2020..2030)

    @Test
    fun valuesWithinTheYearRange_areKeptAsIs() {
        val state = state()
        assertEquals(LocalDate(2026, 6, 15), state.selectedDate)
        assertEquals(YearMonth(2026, Month.JUNE), state.displayedMonth)

        state.selectedDate = LocalDate(2027, 2, 3)
        state.displayedMonth = YearMonth(2028, Month.SEPTEMBER)

        assertEquals(LocalDate(2027, 2, 3), state.selectedDate)
        assertEquals(YearMonth(2028, Month.SEPTEMBER), state.displayedMonth)
    }

    @Test
    fun initialValuesBeforeTheYearRange_areCoercedToItsFirstDayAndMonth() {
        val state = state(initialSelectedDate = LocalDate(2019, 6, 15))

        assertEquals(LocalDate(2020, 1, 1), state.selectedDate)
        assertEquals(YearMonth(2020, Month.JANUARY), state.displayedMonth)
    }

    @Test
    fun settingValuesAfterTheYearRange_coercesThemToItsLastDayAndMonth() = with(state()) {
        selectedDate = LocalDate(2031, 3, 10)
        displayedMonth = YearMonth(2031, Month.MARCH)

        assertEquals(LocalDate(2030, 12, 31), selectedDate)
        assertEquals(YearMonth(2030, Month.DECEMBER), displayedMonth)
    }

    @Test
    fun settingValuesOnTheYearRangeBounds_keepsThem() = with(state()) {
        selectedDate = LocalDate(2030, 12, 31)
        displayedMonth = YearMonth(2020, Month.JANUARY)

        assertEquals(LocalDate(2030, 12, 31), selectedDate)
        assertEquals(YearMonth(2020, Month.JANUARY), displayedMonth)
    }
}
