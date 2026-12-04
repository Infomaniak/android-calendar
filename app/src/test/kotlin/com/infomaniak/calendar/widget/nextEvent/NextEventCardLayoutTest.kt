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
package com.infomaniak.calendar.widget.nextEvent

import org.junit.Assert.assertEquals
import org.junit.Test

class NextEventCardLayoutTest {

    @Test
    fun `the actions get their own row when a line is left`() {
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.OwnRow),
            layout(isCompact = false, hasDay = true, isTimingWrapping = false),
        )
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.OwnRow),
            layout(isCompact = true, hasDay = false, isTimingWrapping = false, hasLocation = false),
        )
    }

    @Test
    fun `the actions share the last line when none is left`() {
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.BesideLastLine),
            layout(isCompact = true, hasDay = false, isTimingWrapping = true),
        )
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.BesideLastLine),
            layout(isCompact = false, hasDay = true, isTimingWrapping = true),
        )
    }

    @Test
    fun `the compact layout leaves the location out under a day and a wrapping timing, the actions sharing its line`() {
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.BesideLastLine),
            layout(isCompact = true, hasDay = true, isTimingWrapping = true),
        )
    }

    @Test
    fun `without actions, only the location depends on the room left`() {
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.None),
            layout(isCompact = true, hasDay = true, isTimingWrapping = false, hasActions = false),
        )
    }

    private fun layout(
        isCompact: Boolean,
        hasDay: Boolean,
        isTimingWrapping: Boolean,
        hasLocation: Boolean = true,
        hasActions: Boolean = true,
    ) = NextEventCardLayout.of(isCompact, hasDay, isTimingWrapping, hasLocation, hasActions)
}
