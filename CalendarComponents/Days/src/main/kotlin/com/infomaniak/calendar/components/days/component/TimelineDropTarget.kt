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

import androidx.compose.ui.Modifier
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.model.MINUTES_PER_DAY
import com.infomaniak.calendar.components.days.model.snapToStep
import com.infomaniak.calendar.components.days.model.timeOfDay
import com.infomaniak.calendar.components.event.hold.EventHoldState
import com.infomaniak.calendar.components.event.hold.eventDropTarget
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Marks a day's timeline, running from midnight to midnight, as somewhere [state]'s event can be dropped on
 * [date], at the [TimelineDefaults.EventTimeStep] nearest to the card's top, where the event now starts.
 */
internal fun Modifier.timelineDropTarget(state: EventHoldState, date: LocalDate): Modifier {
    return eventDropTarget(state, date, timeAt = ::snappedTimeAt)
}

private fun snappedTimeAt(topFraction: Float): LocalTime {
    val step = TimelineDefaults.EventTimeStep.inWholeMinutes.toInt()
    return timeOfDay(snapToStep(topFraction * MINUTES_PER_DAY, step).coerceIn(0, MINUTES_PER_DAY - step))
}
