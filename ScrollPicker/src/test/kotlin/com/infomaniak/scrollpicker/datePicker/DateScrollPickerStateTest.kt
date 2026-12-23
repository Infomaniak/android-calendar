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

import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DateScrollPickerStateTest {

    @Test
    fun pickingAShorterMonth_bringsTheDayBackWithinIt() = runTest {
        val state = DateScrollPickerState(LocalDate(2026, 1, 31), yearRange = 2020..2030)
        backgroundScope.launch { state.followWheels() }
        settle()

        state.monthState.select(Month.FEBRUARY.ordinal)
        settle()
        assertEquals(LocalDate(2026, 2, 28), state.date)
    }

    @Test
    fun aDayWheelStillOnALongerMonthsDay_picksTheLastDayOfTheShorterMonth() = runTest {
        val state = DateScrollPickerState(LocalDate(2026, 3, 31), yearRange = 2020..2030)
        backgroundScope.launch { state.followWheels() }
        settle()

        state.monthState.select(Month.FEBRUARY.ordinal)
        settle()
        state.dayState.select(30)
        settle()
        assertEquals(LocalDate(2026, 2, 28), state.date)
    }

    @Test
    fun pickingAYear_movesToItsNearestSelectableDate() = runTest {
        val state = DateScrollPickerState(LocalDate(2027, 1, 3), yearRange = 2020..2030, fromDecember8th2026)
        backgroundScope.launch { state.followWheels() }
        settle()

        state.yearState.select(state.years.indexOf(2026))
        settle()
        assertEquals(LocalDate(2026, 12, 8), state.date)
        assertEquals(listOf(YearMonth(2026, Month.DECEMBER)), state.months)
        assertEquals(8, state.days.first().day)
    }

    @Test
    fun yearsWithoutSelectableDates_areHidden() {
        val state = DateScrollPickerState(LocalDate(2027, 1, 3), yearRange = 2020..2030, fromDecember8th2026)
        assertEquals((2026..2030).toList(), state.years)
    }

    @Test
    fun anUnselectableDate_keepsItsYearShown() {
        val state = DateScrollPickerState(LocalDate(2022, 5, 1), yearRange = 2020..2030, fromDecember8th2026)
        assertEquals(listOf(2022) + (2026..2030), state.years)
    }

    @Test
    fun datesOutsideTheYearRange_areCoercedToItsBounds() {
        val state = DateScrollPickerState(LocalDate(2019, 6, 15), yearRange = 2020..2030)
        assertEquals(LocalDate(2020, 1, 1), state.date)

        state.date = LocalDate(2031, 3, 10)
        assertEquals(LocalDate(2030, 12, 31), state.date)
    }

    @Test
    fun unselectableYears_areHidden() {
        val state = DateScrollPickerState(
            initialDate = LocalDate(2027, 1, 3),
            yearRange = 2020..2030,
            selectableDates = object : SelectableDates {
                override fun isSelectableYear(year: Int) = year != 2028
            },
        )
        assertEquals(listOf(2020, 2021, 2022, 2023, 2024, 2025, 2026, 2027, 2029, 2030), state.years)
    }

    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    private val fromDecember8th2026 = object : SelectableDates {
        override fun isSelectableDate(date: LocalDate) = date >= LocalDate(2026, 12, 8)
    }
}
