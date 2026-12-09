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

/** An all-day [event] over the columns [startColumn] to [endColumn] (inclusive) of a page, running on past the page's end if told. */
internal class AllDaySpan(
    val event: EventSummaryUi.Normal,
    val startColumn: Int,
    val endColumn: Int,
    val continuesAfter: Boolean,
)

/**
 * Packs the all-day [events] seen over [dates] into lanes, one continuous [AllDaySpan] per event, cut to the page.
 * An event keeps its lane from [previousLanes] (event id to lane) while it overlaps no other there, so the bars don't
 * swap rows as days enter or leave the view. The others go in the first lane where they overlap no other, the earliest
 * and longest ones first, on their whole dates rather than the cut ones. Lanes left empty are dropped.
 */
internal fun packAllDaySpans(
    events: List<EventSummaryUi.Normal>,
    dates: List<LocalDate>,
    timeZone: TimeZone,
    previousLanes: Map<String, Int> = emptyMap(),
): List<List<AllDaySpan>> {
    val firstDate = dates.first()
    val lastColumn = dates.lastIndex

    val spans = events.mapNotNull { event ->
        val startDate = event.start.toLocalDateTime(timeZone).date
        // The end is exclusive, at midnight.
        val endDate = event.end.toLocalDateTime(timeZone).date.minus(1, DateTimeUnit.DAY).coerceAtLeast(startDate)
        val startColumn = firstDate.daysUntil(startDate).coerceAtLeast(0)
        val endColumn = firstDate.daysUntil(endDate).coerceAtMost(lastColumn)
        if (startColumn > endColumn) null else DatedSpan(
            span = AllDaySpan(
                event = event,
                startColumn = startColumn,
                endColumn = endColumn,
                continuesAfter = endDate > dates.last(),
            ),
            startDate = startDate,
            endDate = endDate,
        )
    }.sortedWith(compareBy<DatedSpan> { it.startDate }.thenByDescending { it.endDate }).map { it.span }

    val lanes = mutableListOf<MutableList<AllDaySpan>>()
    fun MutableList<AllDaySpan>.fits(span: AllDaySpan) = none { it.startColumn <= span.endColumn && span.startColumn <= it.endColumn }

    val others = mutableListOf<AllDaySpan>()
    spans.forEach { span ->
        val index = previousLanes[span.event.id]
        if (index == null) {
            others.add(span)
            return@forEach
        }
        while (lanes.size <= index) lanes.add(mutableListOf())
        if (lanes[index].fits(span)) lanes[index].add(span) else others.add(span)
    }
    others.forEach { span ->
        val lane = lanes.firstOrNull { it.fits(span) }
        if (lane != null) lane.add(span) else lanes.add(mutableListOf(span))
    }
    return lanes.filter { it.isNotEmpty() }.map { lane -> lane.sortedBy { it.startColumn } }
}

private class DatedSpan(val span: AllDaySpan, val startDate: LocalDate, val endDate: LocalDate)

private fun LocalDate.coerceAtLeast(other: LocalDate): LocalDate = if (this < other) other else this
