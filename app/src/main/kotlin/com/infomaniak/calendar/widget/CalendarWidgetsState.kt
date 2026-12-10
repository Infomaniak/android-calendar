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
package com.infomaniak.calendar.widget

import androidx.compose.runtime.Immutable
import com.infomaniak.calendar.widget.planning.PlanningWidgetDay
import com.infomaniak.calendar.widget.nextEvent.NextEventUi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * What the calendar widgets show: [today] in the settings time zone and the [event] to come, if any. It must be refreshed
 * at [nextRefresh], when the event or the day changes.
 */
@Immutable
data class CalendarWidgetsState(
    val today: LocalDate,
    val timeZone: TimeZone,
    val event: NextEventUi?,
    val planning: List<PlanningWidgetDay>,
    val nextRefresh: Instant,
) {
    /** The day the event is shown on: today for an event already started, its first day otherwise. */
    val eventDate: LocalDate? get() = event?.let { maxOf(it.start.date, today) }
}
