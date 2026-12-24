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
package com.infomaniak.scrollpicker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollPickerStateTest {

    @Test
    fun selectedItemFollowsTheWheelRowAcrossConfigurationChanges() {
        var itemCount = 10
        val state = ScrollPickerState(initialIndex = 8, items = { List(itemCount) { it } })
        assertEquals(8, state.selectedIndex)

        assertEquals(10, state.showItems(loop = false))
        state.select(2)
        assertEquals(2, state.selectedListIndex)
        assertEquals(2, state.selectedIndex)

        assertEquals(Int.MAX_VALUE, state.showItems(loop = true))
        state.select(9)
        assertEquals(9, state.itemIndexOf(state.selectedListIndex))
        assertEquals(9, state.selectedIndex)

        val lastRow = state.selectedListIndex
        state.select(0)
        assertEquals(lastRow + 1, state.selectedListIndex)
        assertEquals(0, state.selectedIndex)
        state.select(9)

        itemCount = 4
        state.showItems(loop = true)
        assertEquals(3, state.selectedIndex)
        assertEquals(3, state.itemIndexOf(state.selectedListIndex))

        state.showItems(loop = false)
        assertEquals(3, state.selectedListIndex)
        assertEquals(3, state.selectedIndex)

        itemCount = 0
        state.showItems(loop = true)
        assertEquals(0, state.selectedIndex)
    }

    @Test
    fun selectionSetFromCodeIsSelectedBeforeTheWheelGetsThere() {
        val state = ScrollPickerState(initialIndex = 2, items = { List(10) { it } })
        state.showItems(loop = true)
        val wheelRow = state.selectedListIndex

        state.selectedIndex = 7
        assertEquals(7, state.selectedIndex)
        assertEquals(wheelRow, state.selectedListIndex)

        state.select(4)
        assertEquals(wheelRow + 2, state.selectedListIndex)
        assertEquals(4, state.selectedIndex)
    }

    @Test
    fun selectionStaysWithinItemsThatShrinkBeforeTheWheelShowsThem() {
        var items = List(31) { it + 1 }
        val state = ScrollPickerState(initialIndex = 30, items = { items })
        state.showItems(loop = true)

        items = List(28) { it + 1 }
        assertEquals(27, state.selectedIndex)
        assertEquals(28, state.selectedItem)
    }

    @Test
    fun showingShrunkItemsDropsATargetPastThem() {
        var items = List(31) { it + 1 }
        val state = ScrollPickerState(items = { items })
        state.selectedIndex = 30

        items = List(30) { it + 1 }
        state.showItems(loop = true)
        assertEquals(29, state.itemIndexOf(state.selectedListIndex))

        items = List(31) { it + 1 }
        assertEquals(29, state.selectedIndex)
    }

    @Test
    fun previousPickerLosingFocusDoesNotEndTheNewPickersEditing() {
        val group = ScrollPickerGroupState()
        val first = ScrollPickerState(group = group, items = { emptyList<Int>() })
        val second = ScrollPickerState(group = group, items = { emptyList<Int>() })

        group.setEditing(first, editing = true)
        group.setEditing(second, editing = true)
        group.setEditing(first, editing = false)
        assertTrue(group.isEditing)
        assertFalse(first.isEditing)
        assertTrue(second.isEditing)

        group.setEditing(second, editing = false)
        assertFalse(group.isEditing)
    }
}
