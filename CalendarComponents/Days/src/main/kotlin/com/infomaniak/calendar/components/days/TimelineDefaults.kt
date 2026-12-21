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
package com.infomaniak.calendar.components.days

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

object TimelineDefaults {
    val HourHeight: Dp = 64.dp
    val MinHourHeight: Dp = 64.dp
    val MaxHourHeight: Dp = 200.dp
    val HourGutterWidth: Dp = 64.dp

    /**
     * Room between the end of the timeline's content and the edge of the screen. The hour lines,
     * the events and the current time indicator all stop at the same x, so they share this value.
     */
    val TimelineEndPadding: Dp
        @Composable get() = EsdsTheme.spacing.xl

    /** The shortest event drawn on the grid, however close to its other edge one is dragged. */
    val EventMinDuration: Duration = 15.minutes

    /**
     * The grid a new event's start and dragged edges, and a dropped event's start, snap to, counted from midnight: pressed
     * at 11:44, it starts at 11:45, and from 10:40, it grows to 10:45.
     */
    val EventTimeStep: Duration = 15.minutes

    /** How close to the top or bottom of the timeline a dragging finger starts scrolling it. */
    val AutoScrollEdgeHeight: Dp = 48.dp

    /** How far the timeline scrolls in a second once the dragging finger reaches its top or bottom. */
    val AutoScrollMaxSpeed: Dp = 800.dp
}
