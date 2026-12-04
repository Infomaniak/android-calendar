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

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class NextEventCardLayoutTest {

    @Test
    fun `the actions get their own row when a line is left`() {
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.OwnRow),
            layout(isCompact = false, hasDay = true, isTimingWrapping = false, textWidth = NarrowRegularText),
        )
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.OwnRow),
            layout(isCompact = true, hasDay = false, isTimingWrapping = false, hasLocation = false),
        )
    }

    @Test
    fun `the actions share the location's line when none is left and it stays wide enough`() {
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.BesideLocation),
            layout(isCompact = true, hasDay = true, isTimingWrapping = false, textWidth = WideCompactText),
        )
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.BesideLocation),
            layout(isCompact = true, hasDay = false, isTimingWrapping = true, textWidth = 78.dp, actionsWidth = 24.dp),
        )
    }

    @Test
    fun `a location too narrow beside the actions makes room for their own row`() {
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.OwnRow),
            layout(isCompact = true, hasDay = true, isTimingWrapping = false, textWidth = 78.dp, actionsWidth = 56.dp),
        )
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.OwnRow),
            layout(isCompact = false, hasDay = true, isTimingWrapping = true, textWidth = NarrowRegularText, actionsWidth = 32.dp),
        )
    }

    @Test
    fun `the actions never share the timing's line, left out when it fills the card`() {
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.None),
            layout(isCompact = true, hasDay = true, isTimingWrapping = true, textWidth = WideCompactText),
        )
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.None),
            layout(isCompact = true, hasDay = true, isTimingWrapping = true, hasLocation = false, textWidth = WideCompactText),
        )
    }

    @Test
    fun `without actions, only the location depends on the room left`() {
        assertEquals(
            NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.None),
            layout(isCompact = true, hasDay = true, isTimingWrapping = false, actionsWidth = 0.dp),
        )
        assertEquals(
            NextEventCardLayout(showLocation = false, actionsPlacement = NextEventActionsPlacement.None),
            layout(isCompact = true, hasDay = true, isTimingWrapping = true, actionsWidth = 0.dp),
        )
    }

    private fun layout(
        isCompact: Boolean,
        hasDay: Boolean,
        isTimingWrapping: Boolean,
        hasLocation: Boolean = true,
        textWidth: Dp = WideCompactText,
        actionsWidth: Dp = 56.dp,
    ) = NextEventCardLayout.of(isCompact, hasDay, isTimingWrapping, hasLocation, textWidth, actionsWidth)

    private companion object {
        // The texts' width in the widget's narrowest regular and widest compact sizes, from NextEventCard's measures.
        val NarrowRegularText = 66.dp
        val WideCompactText = 148.dp
    }
}
