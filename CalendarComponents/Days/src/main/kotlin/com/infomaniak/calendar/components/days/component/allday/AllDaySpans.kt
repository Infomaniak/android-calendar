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
package com.infomaniak.calendar.components.days.component.allday

import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/** An all-day [event] over the columns [startColumn] to [endColumn] (inclusive) of a page, running on past either side if told. */
internal class AllDaySpan(
    val event: EventSummaryUi.Normal,
    val startColumn: Int,
    val endColumn: Int,
    val continuesBefore: Boolean,
    val continuesAfter: Boolean,
) {
    val columnCount: Int get() = endColumn - startColumn + 1
}

/**
 * Packs the all-day [events] seen over [dates] into lanes, one continuous [AllDaySpan] per event, cut to the page.
 * An event goes in the first lane where it overlaps no other, the longest and earliest ones first.
 */
internal fun packAllDaySpans(
    events: List<EventSummaryUi.Normal>,
    dates: List<LocalDate>,
    timeZone: TimeZone,
): List<List<AllDaySpan>> {
    val firstDate = dates.first()
    val lastColumn = dates.lastIndex

    val spans = events.mapNotNull { event ->
        val startDate = event.start.toLocalDateTime(timeZone).date
        // The end is exclusive, at midnight.
        val endDate = event.end.toLocalDateTime(timeZone).date.minus(1, DateTimeUnit.DAY).coerceAtLeast(startDate)
        val startColumn = firstDate.daysUntil(startDate).coerceAtLeast(0)
        val endColumn = firstDate.daysUntil(endDate).coerceAtMost(lastColumn)
        if (startColumn > endColumn) null else AllDaySpan(
            event = event,
            startColumn = startColumn,
            endColumn = endColumn,
            continuesBefore = startDate < firstDate,
            continuesAfter = endDate > dates.last(),
        )
    }.sortedWith(compareBy<AllDaySpan> { it.startColumn }.thenByDescending { it.columnCount })

    val lanes = mutableListOf<MutableList<AllDaySpan>>()
    spans.forEach { span ->
        val lane = lanes.firstOrNull { it.last().endColumn < span.startColumn }
        if (lane != null) lane.add(span) else lanes.add(mutableListOf(span))
    }
    return lanes
}

private fun LocalDate.coerceAtLeast(other: LocalDate): LocalDate = if (this < other) other else this
