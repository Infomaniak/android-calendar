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

/**
 * What the event card shows in the lines the widget has room for, from the day it happens to its location: 3 in the
 * compact layout, 4 in the regular one. The quick actions take a row of their own, or share the location's line when
 * it leaves enough width to read it, never the timing's: its wrapping is estimated on the card's whole width. The
 * location makes room for them otherwise, and without a line left, they're left out (the event detail has them).
 */
data class NextEventCardLayout(val showLocation: Boolean, val actionsPlacement: NextEventActionsPlacement) {

    companion object {
        private const val COMPACT_LINES = 3
        private const val REGULAR_LINES = 4

        /** The narrowest a location is still worth reading beside the actions: about 8 characters. */
        internal val MinLocationWidth = 48.dp

        /**
         * Places [actionsWidth] of actions (none at zero), for a card whose texts are [textWidth] wide, both measured
         * like [NextEventCard] lays them out.
         */
        fun of(
            isCompact: Boolean,
            hasDay: Boolean,
            isTimingWrapping: Boolean,
            hasLocation: Boolean,
            textWidth: Dp,
            actionsWidth: Dp,
        ): NextEventCardLayout {
            val lines = if (isCompact) COMPACT_LINES else REGULAR_LINES
            val linesBeforeLocation = (if (hasDay) 1 else 0) + (if (isTimingWrapping) 2 else 1)
            val hasRoomForLocation = hasLocation && linesBeforeLocation < lines

            return when {
                actionsWidth <= 0.dp -> NextEventCardLayout(hasRoomForLocation, NextEventActionsPlacement.None)
                hasRoomForLocation && linesBeforeLocation + 1 < lines -> {
                    NextEventCardLayout(showLocation = true, NextEventActionsPlacement.OwnRow)
                }
                hasRoomForLocation && textWidth - actionsWidth >= MinLocationWidth -> {
                    NextEventCardLayout(showLocation = true, NextEventActionsPlacement.BesideLocation)
                }
                linesBeforeLocation < lines -> NextEventCardLayout(showLocation = false, NextEventActionsPlacement.OwnRow)
                else -> NextEventCardLayout(showLocation = false, NextEventActionsPlacement.None)
            }
        }
    }
}
