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

import androidx.compose.runtime.Immutable
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** The event shown by the next event widget, its bounds read on the settings time zone's clock. */
@Immutable
data class NextEventUi(
    val occurrenceId: OccurrenceId,
    val title: String,
    val location: String?,
    val isAllDay: Boolean,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val colors: NextEventColorsUi,
) {
    /** The last day the event takes up, its [end] being exclusive: an event ending at midnight ends on the day before. */
    val lastDay: LocalDate
        get() = if (end.time == LocalTime(0, 0) && end.date > start.date) end.date.minus(1, DateTimeUnit.DAY) else end.date

    /** Whether the event lasts 24 hours or more, by the clock: shorter ones are shown with their times only. */
    val lastsADayOrMore: Boolean get() = end >= LocalDateTime(start.date.plus(1, DateTimeUnit.DAY), start.time)
}
