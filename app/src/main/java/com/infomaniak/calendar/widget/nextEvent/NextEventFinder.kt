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

import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * Picks the event the next event widget shows: the ongoing event that started first, kept until its end (the one ending
 * first among those starting together), otherwise the next one to start. All-day events count like the others, cancelled
 * ones are skipped.
 */
object NextEventFinder {

    fun find(events: Iterable<EventSummary>, now: Instant, timeZone: TimeZone): EventSummary? {
        val candidates = candidates(events, now, timeZone)
        val (ongoing, upcoming) = candidates.partition { it.start <= now }
        val byStart = compareBy<Candidate> { it.start }.thenBy { it.end }
        return (ongoing.minWithOrNull(byStart) ?: upcoming.minWithOrNull(byStart))?.event
    }

    /** The next time [find] may pick another event: an event starting or ending. */
    fun nextChange(events: Iterable<EventSummary>, now: Instant, timeZone: TimeZone): Instant? {
        return candidates(events, now, timeZone).minOfOrNull { if (it.start > now) it.start else it.end }
    }

    private fun candidates(events: Iterable<EventSummary>, now: Instant, timeZone: TimeZone): List<Candidate> {
        return events
            .filter { it.status != EventStatus.CANCELLED }
            .distinctBy { it.occurrenceId }
            .map { Candidate(it, it.timing.startInstant(timeZone), it.timing.endInstant(timeZone)) }
            .filter { it.end > now }
            .sortedBy { it.event.occurrenceId.value }
    }

    private data class Candidate(val event: EventSummary, val start: Instant, val end: Instant)
}
