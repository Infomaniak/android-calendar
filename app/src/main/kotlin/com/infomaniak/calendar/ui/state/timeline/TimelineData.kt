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

import androidx.compose.ui.unit.Dp
import com.infomaniak.calendar.data.CalendarDataValues
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.manager.DayEventsLoader
import com.infomaniak.calendar.manager.SyncEventsManager
import com.infomaniak.calendar.manager.VisibleMonthManager
import com.infomaniak.calendar.ui.model.EventDurationUiState
import com.infomaniak.calendar.ui.model.TimelineUiState
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class TimelineData(
    @Assisted scope: CoroutineScope,
    dayEventsLoader: DayEventsLoader,
    syncEventsManager: SyncEventsManager,
    visibleMonthManager: VisibleMonthManager,
    private val calendarDataValues: CalendarDataValues,
    settingsDataValues: SettingsDataValues,
) {
    val isLoadingEvents: Flow<Boolean> = syncEventsManager.isLoadingEvents

    val events: StateFlow<TimelineUiState> = dayEventsLoader.observeEventsByDateWithGroupedAllDay

    val eventDots = visibleMonthManager.eventDots
        .stateIn(scope = scope, started = SharingStarted.Lazily, initialValue = emptyMap())

    val showWeekNumbers: StateFlow<Boolean> = settingsDataValues.showWeekNumbers.flow
        .stateIn(scope = scope, started = SharingStarted.WhileSubscribed(5.seconds), initialValue = false)

    val newEventDuration: StateFlow<EventDurationUiState> = settingsDataValues.defaultEventDuration.flow
        .map(EventDurationUiState::Loaded)
        .stateIn(scope = scope, started = SharingStarted.Eagerly, initialValue = EventDurationUiState.Loading)

    // Keeps the height across configuration changes so the grid can open at the right hour on its first frame.
    val hourHeight: StateFlow<Dp?> = calendarDataValues.dayViewHourHeight.flow
        .stateIn(scope = scope, started = SharingStarted.Eagerly, initialValue = null)

    suspend fun saveHourHeight(hourHeight: Dp) = calendarDataValues.dayViewHourHeight.setValue(hourHeight)

    @AssistedFactory
    fun interface Factory {
        fun create(@Assisted scope: CoroutineScope): TimelineData
    }
}
