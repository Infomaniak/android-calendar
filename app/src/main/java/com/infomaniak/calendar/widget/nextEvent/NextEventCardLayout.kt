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

/**
 * What the event card shows in the lines the widget has room for, from the day it happens to its location: 3 in the
 * compact layout, 4 in the regular one. A row of quick actions takes a line, or shares the last one when none is left:
 * the action buttons are about a line high.
 */
data class NextEventCardLayout(val showLocation: Boolean, val actionsPlacement: NextEventActionsPlacement) {

    companion object {
        private const val COMPACT_LINES = 3
        private const val REGULAR_LINES = 4

        fun of(
            isCompact: Boolean,
            hasDay: Boolean,
            isTimingWrapping: Boolean,
            hasLocation: Boolean,
            hasActions: Boolean,
        ): NextEventCardLayout {
            val lines = if (isCompact) COMPACT_LINES else REGULAR_LINES
            val linesBeforeLocation = (if (hasDay) 1 else 0) + (if (isTimingWrapping) 2 else 1)
            val showLocation = hasLocation && linesBeforeLocation < lines
            val textLines = linesBeforeLocation + if (showLocation) 1 else 0
            val actionsPlacement = when {
                !hasActions -> NextEventActionsPlacement.None
                textLines < lines -> NextEventActionsPlacement.OwnRow
                else -> NextEventActionsPlacement.BesideLastLine
            }
            return NextEventCardLayout(showLocation, actionsPlacement)
        }
    }
}
