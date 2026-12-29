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
package com.infomaniak.calendar.ui.state.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infomaniak.calendar.components.days.model.DayEvents
import com.infomaniak.calendar.components.days.state.TimelineState
import com.infomaniak.calendar.components.days.state.rememberDayTimelineState
import com.infomaniak.calendar.components.foundation.models.EventColorsUi
import com.infomaniak.calendar.components.foundation.state.VisibleDayState
import com.infomaniak.calendar.ui.effects.ApplyJumpToNowRequests
import com.infomaniak.calendar.ui.model.EventDurationUiState
import com.infomaniak.calendar.ui.state.LocalVisibleDayState
import kotlinx.datetime.LocalDate
import kotlin.time.Duration

@Composable
fun rememberTimelineScreenState(data: TimelineData): TimelineScreenState? {
    val events by data.events.collectAsStateWithLifecycle()
    val isLoadingEvents by data.isLoadingEvents.collectAsStateWithLifecycle(initialValue = false)
    val eventDots by data.eventDots.collectAsStateWithLifecycle()
    val showWeekNumbers by data.showWeekNumbers.collectAsStateWithLifecycle()
    val newEventDuration by data.newEventDuration.collectAsStateWithLifecycle()

    val visibleDayState = LocalVisibleDayState.current ?: return null
    val storedHourHeight by data.hourHeight.collectAsStateWithLifecycle()
    // Waits for the saved height because the grid uses it to scroll to the opening hour on first measure.
    val timelineState = rememberDayTimelineState(
        initialHourHeight = storedHourHeight ?: return null,
        onHourHeightSaveRequest = data::saveHourHeight,
    )

    ApplyJumpToNowRequests(visibleDayState, timelineState)

    return remember(data, visibleDayState, timelineState) {
        TimelineScreenState(
            visibleDayState = visibleDayState,
            timelineState = timelineState,
            eventsOf = { events.eventsOf(it) },
            isLoadingEvents = { isLoadingEvents },
            eventDots = { eventDots },
            showWeekNumbers = { showWeekNumbers },
            newEventDurationUiState = { newEventDuration },
        )
    }
}

@Composable
internal fun previewTimelineScreenState(visibleDayState: VisibleDayState) = TimelineScreenState(
    visibleDayState = visibleDayState,
    timelineState = rememberDayTimelineState({}),
    eventsOf = { DayEvents.Empty },
    isLoadingEvents = { false },
    eventDots = { emptyMap() },
    showWeekNumbers = { true },
    newEventDurationUiState = { EventDurationUiState.Loading },
)

class TimelineScreenState(
    val visibleDayState: VisibleDayState,
    val timelineState: TimelineState,
    val eventsOf: (LocalDate) -> DayEvents,
    val isLoadingEvents: () -> Boolean,
    val eventDots: () -> Map<LocalDate, List<EventColorsUi>>,
    val showWeekNumbers: () -> Boolean,
    private val newEventDurationUiState: () -> EventDurationUiState,
) {
    fun newEventDuration(): Duration? = (newEventDurationUiState() as? EventDurationUiState.Loaded)?.duration
}
