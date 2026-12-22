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
import kotlin.math.roundToInt

/** The minutes of a day from [start] to [end], [end] being up to [MINUTES_PER_DAY]. */
@Immutable
internal data class MinuteSpan(val start: Int, val end: Int)

/** The multiple of [step] nearest to [minute]: `45` for 38 by 15 minutes. */
internal fun snapToStep(minute: Float, step: Int): Int = (minute / step).roundToInt() * step

internal fun MinuteSpan.toRange(): ClosedFloatingPointRange<Float> = start.toFloat()..end.toFloat()

internal fun newEventStart(pressedMinute: Float, minDuration: Int, step: Int): Int {
    return snapToStep(pressedMinute, step).coerceIn(0, MINUTES_PER_DAY - minDuration)
}

/** The span a long press at [pressedMinute] draws from the nearest [step]: `08:45 - 09:45` at 8:38 by 15 minutes. */
internal fun newEventSpan(pressedMinute: Float, duration: Int, minDuration: Int, step: Int): MinuteSpan {
    val start = newEventStart(pressedMinute, minDuration, step)
    return MinuteSpan(start, (start + maxOf(duration, minDuration)).coerceAtMost(MINUTES_PER_DAY))
}

/** This span stretched to the [step] nearest to [fingerMinute]: `07:30 - 09:00` from `08:00 - 09:00` dragged to 7:34. */
internal fun MinuteSpan.stretchedTo(fingerMinute: Float, step: Int): MinuteSpan {
    val edge = snapToStep(fingerMinute, step).coerceIn(0, MINUTES_PER_DAY)
    return MinuteSpan(minOf(start, edge), maxOf(end, edge))
}

/** This span stretched to [fingerMinute], unsnapped: `07:34 - 09:00` from `08:00 - 09:00` dragged to 7:34. */
internal fun MinuteSpan.stretchedRange(fingerMinute: Float): ClosedFloatingPointRange<Float> {
    val edge = fingerMinute.coerceIn(0f, MINUTES_PER_DAY.toFloat())
    return minOf(start.toFloat(), edge)..maxOf(end.toFloat(), edge)
}
