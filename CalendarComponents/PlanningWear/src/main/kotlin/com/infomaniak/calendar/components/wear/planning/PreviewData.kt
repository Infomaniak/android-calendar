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
package com.infomaniak.calendar.components.wear.planning

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.infomaniak.calendar.components.foundation.models.EventColorsUi
import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.components.foundation.models.ThemedColorUi
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.models.YearWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Sample weeks consumed by the `PlanningWear` round and square previews. */
class WeekEventsWearPreviewParameter : PreviewParameterProvider<Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>> {

    override val values: Sequence<Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>> = sequenceOf(weekWithEvents())
}

/** Sample colors shared by the `PlanningWear` previews. */
internal val previewColors = EventColorsUi(
    _calendarSourceColor = 0xFF2196F3.toInt(),
    _sourceColor = 0xFF2196F3.toInt(),
    _containerColor = 0xFFE3F2FD.toInt(),
    _onContainerColor = ThemedColorUi(light = 0xFF0D47A1.toInt(), dark = 0xFFBBDEFB.toInt()),
    _containerVariantColor = 0xFFBBDEFB.toInt(),
    _onContainerVariantColor = ThemedColorUi(light = 0xFF0D47A1.toInt(), dark = 0xFF90CAF9.toInt()),
)

private fun previewEvent(
    id: String,
    title: String,
    start: Instant,
    duration: kotlin.time.Duration,
    isAllDay: Boolean = false,
    status: EventStatus = EventStatus.Confirmed,
): SimpleEventSummaryUi = SimpleEventSummaryUi(
    id = id,
    title = title,
    location = null,
    status = status,
    start = start,
    end = start + duration,
    isAllDay = isAllDay,
    colors = previewColors,
    hasAttendees = false,
    myStatus = null,
    hasRoom = false,
)

private fun weekWithEvents(): Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>> {
    val week = WeekNumbering.ISO_8601.weekOf(LocalDate(2026, 12, 2))
    val tuesday = LocalDate(2026, 12, 1)
    val wednesday = LocalDate(2026, 12, 2)
    val thursday = LocalDate(2026, 12, 3)

    return mapOf(
        week to mapOf(
            tuesday to listOf(
                previewEvent(id = "1", title = "Morning run", start = Instant.parse("2026-12-01T06:30:00Z"), duration = 1.hours),
                previewEvent(id = "2", title = "Team offsite", start = Instant.parse("2026-12-01T00:00:00Z"), duration = 24.hours, isAllDay = true),
            ),
            wednesday to listOf<EventSummaryUi>(EventSummaryUi.EmptyState(wednesday)),
            thursday to listOf(
                previewEvent(id = "3", title = "Design review", start = Instant.parse("2026-12-03T09:00:00Z"), duration = 1.hours, status = EventStatus.Tentative),
                previewEvent(id = "4", title = "Cancelled workshop", start = Instant.parse("2026-12-03T14:00:00Z"), duration = 2.hours, status = EventStatus.Cancelled),
            ),
        ),
    )
}
