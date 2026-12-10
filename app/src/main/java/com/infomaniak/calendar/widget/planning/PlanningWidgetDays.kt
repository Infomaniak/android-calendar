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
package com.infomaniak.calendar.widget.planning

import androidx.compose.runtime.Immutable
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** A day of the planning widget with the [events] it shows, never empty. */
@Immutable
data class PlanningWidgetDay(val date: LocalDate, val events: List<EventSummaryUi.Normal>)

/** One line of the planning widget's list: a day's label, or one of its events. */
sealed interface PlanningWidgetRow {
    /** Stable across refreshes, so the list keeps its rows in place when an earlier one leaves; unique among rows. */
    val itemId: Long

    data class DayLabel(val date: LocalDate) : PlanningWidgetRow {
        // Above every Int, where the events' ids lie.
        override val itemId: Long get() = DayLabelIdOffset + date.toEpochDays().toLong()
    }

    data class Event(val event: EventSummaryUi.Normal) : PlanningWidgetRow {
        override val itemId: Long get() = event.id.hashCode().toLong()
    }
}

private const val DayLabelIdOffset = 1L shl 32

/** Today and the next 6 days. */
const val PLANNING_WIDGET_DAYS = 7

/**
 * The days of [eventsByDay] with events left to show, by date. Today's timed events ended by [now] are left out, but
 * all-day ones stay all day, as in the calendar's planning. Empty-day placeholders are dropped.
 */
fun planningWidgetDays(
    eventsByDay: Map<LocalDate, List<EventSummaryUi>>,
    today: LocalDate,
    now: Instant,
): List<PlanningWidgetDay> = eventsByDay.entries.sortedBy { it.key }.mapNotNull { (date, events) ->
    val shown = events.filterIsInstance<EventSummaryUi.Normal>().filter { date != today || it.isAllDay || it.end > now }
    if (shown.isEmpty()) null else PlanningWidgetDay(date, shown)
}

/** When the first of today's shown timed events ends, leaving the list, or `null` without any. */
fun planningNextRefresh(days: List<PlanningWidgetDay>, today: LocalDate): Instant? =
    days.firstOrNull { it.date == today }?.events?.filterNot { it.isAllDay }?.minOfOrNull { it.end }

/** Today's events come right under the header, unlabelled, and every later day comes under its label. */
fun List<PlanningWidgetDay>.toRows(today: LocalDate): List<PlanningWidgetRow> = flatMap { day ->
    val events = day.events.map(PlanningWidgetRow::Event)
    if (day.date == today) events else listOf(PlanningWidgetRow.DayLabel(day.date)) + events
}
