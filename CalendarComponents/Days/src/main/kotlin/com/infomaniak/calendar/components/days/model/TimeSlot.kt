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
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

/** A time range picked on an hour grid with a press or a long press, to create an event over it. [end] can be on the next day. */
@Immutable
data class TimeSlot(val start: LocalDateTime, val end: LocalDateTime)

internal fun LocalDate.timeSlot(startMinute: Int, endMinute: Int) = TimeSlot(atMinute(startMinute), atMinute(endMinute))

private fun LocalDate.atMinute(minute: Int): LocalDateTime {
    return plus(minute / MINUTES_PER_DAY, DateTimeUnit.DAY).atTime(timeOfDay(minute % MINUTES_PER_DAY))
}
