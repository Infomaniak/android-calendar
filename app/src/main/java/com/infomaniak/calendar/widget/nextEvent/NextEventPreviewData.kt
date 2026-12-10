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

import com.infomaniak.calendar.widget.CalendarWidgetsState
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Sample data for the widget's previews. */
internal object NextEventPreviewData {
    val today = LocalDate(2026, 9, 21)

    fun event(
        title: String = "Product meeting",
        location: String? = "Room Léman",
        isAllDay: Boolean = false,
        date: LocalDate = today,
        meetUrl: String? = null,
        mapsQuery: String? = null,
    ) = NextEventUi(
        duration = if (isAllDay) 24.hours else 1.hours,
        occurrenceId = OccurrenceId.Master(EventId("event://preview")),
        title = title,
        location = location,
        isAllDay = isAllDay,
        start = LocalDateTime(date, if (isAllDay) LocalTime(0, 0) else LocalTime(8, 0)),
        end = if (isAllDay) {
            LocalDateTime(date.plus(1, DateTimeUnit.DAY), LocalTime(0, 0))
        } else {
            LocalDateTime(date, LocalTime(9, 0))
        },
        colors = NextEventColorsUi(
            accentColor = 0xFF0098FF.toInt(),
            containerColor = 0xFFD9EEFF.toInt(),
            onContainerLightColor = 0xFF003B66.toInt(),
            onContainerDarkColor = 0xFF003B66.toInt(),
        ),
        meetUrl = meetUrl,
        mapsQuery = mapsQuery,
    )

    const val MEET_URL = "https://kmeet.infomaniak.com/preview"

    /** An event with all its quick actions: joining its meeting, then finding its place. */
    fun eventWithActions(
        title: String = "Product meeting",
        location: String = "Room Léman",
        date: LocalDate = today,
    ) = event(title = title, location = location, date = date, meetUrl = MEET_URL, mapsQuery = location)

    fun state(event: NextEventUi?) = CalendarWidgetsState(
        today = today,
        timeZone = TimeZone.of("Europe/Zurich"),
        event = event,
        planning = emptyList(),
        nextRefresh = Instant.DISTANT_FUTURE,
    )
}
