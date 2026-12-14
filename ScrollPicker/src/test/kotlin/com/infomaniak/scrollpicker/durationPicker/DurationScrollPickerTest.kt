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

import androidx.compose.runtime.snapshots.Snapshot
import com.infomaniak.scrollpicker.R
import com.infomaniak.scrollpicker.representativesFor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DurationScrollPickerTest {

    @Test
    fun quantityStaysTheSameAcrossUnitsWithDifferentRanges() = runTest {
        val state = DurationScrollPickerState(TestUnit.entries, initialQuantity = 3, initialUnit = TestUnit.FromOne)
        backgroundScope.launch { state.keepQuantityAcrossUnits() }
        settle()

        state.unitScrollPickerState.select(TestUnit.FromZero.ordinal)
        settle()
        assertEquals(3, state.quantity)

        state.unitScrollPickerState.select(TestUnit.FromOne.ordinal)
        state.quantityScrollPickerState.select(9)
        settle()
        state.unitScrollPickerState.select(TestUnit.FromZero.ordinal)
        settle()
        assertEquals(5, state.quantity)
    }

    @Test
    fun representativesKeepTheFirstQuantityOfEveryCategory() {
        val categories = setOf("one", "few", "other")
        var categoryReads = 0
        val quantities = (1..10).representativesFor(categoryCount = categories.size) { quantity ->
            categoryReads++
            when {
                quantity == 1 -> "one"
                quantity < 5 -> "few"
                else -> "other"
            }
        }
        assertEquals(listOf(1, 2, 5), quantities)
        assertEquals(5, categoryReads)
    }

    @Test
    fun representativesScanTheWholeRangeWhenACategoryIsUnreachable() {
        var categoryReads = 0

        (1..10).representativesFor(
            categoryCount = 2,
            categoryOf = { "one".also { categoryReads++ } },
        )

        assertEquals(10, categoryReads)
    }

    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    private enum class TestUnit(override val quantityRange: IntRange) : DurationScrollPickerUnit {
        FromOne(1..10),
        FromZero(0..5);

        override val labelRes = R.plurals.unitDays
    }
}
