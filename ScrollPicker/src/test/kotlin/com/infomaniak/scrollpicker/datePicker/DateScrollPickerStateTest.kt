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
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DateScrollPickerStateTest {

    @Test
    fun pickingAShorterMonth_bringsTheDayBackWithinIt() = runTest {
        val state = DateScrollPickerState(LocalDate(2026, 1, 31), yearRange = 2020..2030)
        backgroundScope.launch { state.syncWheels { state.date = it } }
        settle()

        state.monthState.select(Month.FEBRUARY.ordinal)
        settle()
        assertEquals(LocalDate(2026, 2, 28), state.date)
    }

    @Test
    fun wheelsGoBackWhenAPickIsRejected() = runTest {
        val state = DateScrollPickerState(LocalDate(2026, 1, 15), yearRange = 2020..2030)
        backgroundScope.launch { state.syncWheels {} }
        settle()

        state.yearState.select(2027 - 2020)
        settle()
        assertEquals(2026 - 2020, state.yearState.selectedIndex)
    }

    @Test
    fun datesOutsideTheYearRange_areCoercedToItsBounds() {
        val state = DateScrollPickerState(LocalDate(2019, 6, 15), yearRange = 2020..2030)
        assertEquals(LocalDate(2020, 1, 1), state.date)

        state.date = LocalDate(2031, 3, 10)
        assertEquals(LocalDate(2030, 12, 31), state.date)
    }

    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        runCurrent()
    }
}
