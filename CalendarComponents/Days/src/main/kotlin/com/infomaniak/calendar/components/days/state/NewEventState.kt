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
package com.infomaniak.calendar.components.days.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.infomaniak.calendar.components.days.model.MINUTES_PER_DAY
import com.infomaniak.calendar.components.days.model.MINUTES_PER_HOUR
import com.infomaniak.calendar.components.days.model.MinuteSpan
import com.infomaniak.calendar.components.days.model.TimeSlot
import com.infomaniak.calendar.components.days.model.toRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlin.time.Duration

/** Null while [duration] is, nothing being drawn then. */
@Composable
internal fun rememberNewEventState(duration: Duration?, onDrawn: (TimeSlot) -> Unit): NewEventState? {
    duration ?: return null
    val currentDuration = rememberUpdatedState(duration)
    val currentOnDrawn = rememberUpdatedState(onDrawn)
    return remember { NewEventState(mutableStateOf(null), currentDuration, currentOnDrawn) }
}

/**
 * The new event a long press on an empty spot of the hour grid draws. It stays drawn once the finger lifts, while the
 * host opens its creation, until the next one is drawn.
 */
@Stable
internal class NewEventState(
    draft: MutableState<NewEventDraft?>,
    private val duration: State<Duration>,
    private val onDrawn: State<(TimeSlot) -> Unit>,
) {
    var draft by draft
        private set

    var isDrawing by mutableStateOf(false)
        private set

    val durationMinutes: Int get() = duration.value.inWholeMinutes.toInt()

    fun draw(date: LocalDate, span: MinuteSpan, outline: ClosedFloatingPointRange<Float> = span.toRange()) {
        draft = NewEventDraft(date, span, outline)
        isDrawing = true
    }

    fun release() {
        isDrawing = false
        draft?.let { onDrawn.value(it.toTimeSlot()) }
    }

    fun cancel() {
        isDrawing = false
        draft = null
    }
}

/** The [span] a new event will get, snapped to the grid, while its outline follows the finger over the [outline] minutes. */
@Immutable
internal data class NewEventDraft(val date: LocalDate, val span: MinuteSpan, val outline: ClosedFloatingPointRange<Float>) {
    fun toTimeSlot() = TimeSlot(start = date.atMinute(span.start), end = date.atMinute(span.end))

    private fun LocalDate.atMinute(minuteOfDay: Int): LocalDateTime {
        if (minuteOfDay == MINUTES_PER_DAY) return plus(1, DateTimeUnit.DAY).atTime(0, 0)
        return atTime(minuteOfDay / MINUTES_PER_HOUR, minuteOfDay % MINUTES_PER_HOUR)
    }
}
