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
package com.infomaniak.calendar.components.days.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.roundToInt

/** The minutes of a day from [start] to [end], [end] being up to [MINUTES_PER_DAY]. */
@Immutable
internal data class MinuteSpan(val start: Int, val end: Int)

/** The span a long press at [pressedMinute] draws, on the hour pressed: `08:00 - 09:00` at 8:37, lasting an hour. */
internal fun newEventSpan(pressedMinute: Float, duration: Int, minDuration: Int): MinuteSpan {
    val start = (pressedMinute.toInt() / MINUTES_PER_HOUR * MINUTES_PER_HOUR).coerceIn(0, MINUTES_PER_DAY - minDuration)
    return MinuteSpan(start, (start + maxOf(duration, minDuration)).coerceAtMost(MINUTES_PER_DAY))
}

/**
 * The span from [anchor] to [edgeMinute], snapped to the nearest multiple of [step] or to [initialEdge] when nearer, and
 * at least [minDuration] long: `08:00 - 10:50` from `08:00 - 10:45` dragged to 10:48. Dragged above [anchor], it ends there.
 */
internal fun resizedSpan(anchor: Int, initialEdge: Int, edgeMinute: Float, minDuration: Int, step: Int): MinuteSpan {
    val gridMinute = (edgeMinute / step).roundToInt() * step
    val edge = if (abs(edgeMinute - initialEdge) < abs(edgeMinute - gridMinute)) initialEdge else gridMinute

    return if (edgeMinute >= anchor || anchor < minDuration) {
        MinuteSpan(anchor, edge.coerceIn(anchor + minDuration, MINUTES_PER_DAY))
    } else {
        MinuteSpan(edge.coerceIn(0, anchor - minDuration), anchor)
    }
}
