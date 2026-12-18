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
import java.net.URI
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** The event shown by the next event widget, its bounds read on the settings time zone's clock. */
@Immutable
data class NextEventUi(
    val occurrenceId: OccurrenceId,
    val title: String,
    val location: String?,
    val isAllDay: Boolean,
    val start: LocalDateTime,
    val end: LocalDateTime,
    /** The time elapsed from [start] to [end], their clock times being an hour off it across a DST change. */
    val duration: Duration,
    val colors: NextEventColorsUi,
    /** The event's kMeet room, only read for the event the widget shows. */
    val meetUrl: String?,
    /** What a maps app searches to find the event's place: its whole location, while [location] is its first line. */
    val mapsQuery: String?,
) {
    /** Joining the meeting first, then finding its place. The meeting is only opened as an https link. */
    val actions: List<NextEventAction>
        get() = listOfNotNull(
            // Trimmed, as the event detail and the reminders open it even with spaces around it.
            meetUrl?.trim()?.takeIf(::isHttpsLink)?.let(NextEventAction::JoinMeet),
            mapsQuery?.takeIf { it.isNotBlank() }?.let(NextEventAction::OpenMap),
        )

    /** The last day the event takes up, its [end] being exclusive: an event ending at midnight ends on the day before. */
    val lastDay: LocalDate
        get() = if (end.time == LocalTime(0, 0) && end.date > start.date) end.date.minus(1, DateTimeUnit.DAY) else end.date

    val isOnSeveralDays: Boolean get() = lastDay != start.date

    /** Whether 24 hours or more elapse during the event: a narrow widget shows shorter ones with their times only. */
    val lastsADayOrMore: Boolean get() = duration >= 24.hours

    private companion object {
        // Parsed strictly, so a link that only looks like one, or has no host, is never opened.
        fun isHttpsLink(url: String): Boolean {
            val uri = runCatching { URI(url) }.getOrNull() ?: return false
            return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrEmpty()
        }
    }
}
