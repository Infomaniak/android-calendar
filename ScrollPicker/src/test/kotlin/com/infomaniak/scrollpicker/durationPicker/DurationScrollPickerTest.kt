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

import com.infomaniak.scrollpicker.indexOfMatchingLabel
import com.infomaniak.scrollpicker.isAmbiguousInput
import com.infomaniak.scrollpicker.representativesFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DurationScrollPickerTest {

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

    @Test
    fun matchingLabelWaitsForAnUnambiguousPrefix() {
        val labels = listOf("Day", "Daylight", "Week")

        assertNull(labels.indexOfMatchingLabel("D"))
        assertEquals(1, labels.indexOfMatchingLabel("Dayl"))
        assertEquals(2, labels.indexOfMatchingLabel("w"))
        assertEquals(true, labels.isAmbiguousInput("D"))
        assertEquals(false, labels.isAmbiguousInput("Dayl"))
        assertEquals(false, labels.isAmbiguousInput("w"))
    }

    @Test
    fun matchingLabelAcceptsAnExactLabelThatPrefixesAnotherLabel() {
        val labels = listOf("Day", "Daylight")

        assertEquals(0, labels.indexOfMatchingLabel("day"))
        assertNull(labels.indexOfMatchingLabel(""))
    }
}
