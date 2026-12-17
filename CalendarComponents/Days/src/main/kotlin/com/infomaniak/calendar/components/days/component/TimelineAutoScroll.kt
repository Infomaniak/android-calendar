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
package com.infomaniak.calendar.components.days.component

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.state.TimelineState

private const val NANOS_PER_SECOND = 1_000_000_000f

/**
 * Scrolls the timeline until cancelled while the finger at [fingerY], in the window, is near the top or bottom of
 * [visibleBounds], faster as it gets closer to that edge. [onScrolled] follows each frame that scrolled.
 */
internal suspend fun TimelineState.autoScrollNearEdges(
    density: Density,
    fingerY: () -> Float,
    visibleBounds: () -> Rect,
    onScrolled: () -> Unit,
) {
    val edgeHeight = with(density) { TimelineDefaults.AutoScrollEdgeHeight.toPx() }
    val maxSpeed = with(density) { TimelineDefaults.AutoScrollMaxSpeed.toPx() }
    var previousFrame = withFrameNanos { it }

    while (true) {
        val frame = withFrameNanos { it }
        val elapsedSeconds = (frame - previousFrame) / NANOS_PER_SECOND
        previousFrame = frame

        val bounds = visibleBounds()
        val y = fingerY()
        val speedRatio = when {
            y > bounds.bottom - edgeHeight -> (y - bounds.bottom + edgeHeight) / edgeHeight
            y < bounds.top + edgeHeight -> (y - bounds.top - edgeHeight) / edgeHeight
            else -> 0f
        }.coerceIn(-1f, 1f)

        if (speedRatio != 0f && scrollState.dispatchRawDelta(speedRatio * maxSpeed * elapsedSeconds) != 0f) onScrolled()
    }
}
