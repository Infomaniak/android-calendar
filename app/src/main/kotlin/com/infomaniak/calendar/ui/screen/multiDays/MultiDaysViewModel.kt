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
package com.infomaniak.calendar.ui.screen.multiDays

import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infomaniak.calendar.data.CalendarDataValues
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.manager.DayEventsLoader
import com.infomaniak.calendar.manager.SyncEventsManager
import com.infomaniak.calendar.manager.VisibleMonthManager
import com.infomaniak.calendar.ui.model.TimelineUiState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.seconds

/**
 * View model for all the logic that's shared between the three days and week screens.
 */
@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class MultiDaysViewModel(
    dayEventsLoader: DayEventsLoader,
    syncEventsManager: SyncEventsManager,
    visibleMonthManager: VisibleMonthManager,
    private val calendarDataValues: CalendarDataValues,
    settingsDataValues: SettingsDataValues,
) : ViewModel() {
    val isLoadingEvents: Flow<Boolean> = syncEventsManager.isLoadingEvents

    val uiState: StateFlow<TimelineUiState> = dayEventsLoader.observeEventsByDate

    val eventDots = visibleMonthManager.eventDots
        .stateIn(scope = viewModelScope, started = SharingStarted.Lazily, initialValue = emptyMap())

    val showWeekNumbers: StateFlow<Boolean> = settingsDataValues.showWeekNumbers.flow
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5.seconds), initialValue = false)

    // Kept across configuration changes, so a recreated screen has it from its first frame.
    val hourHeight: StateFlow<Dp?> = calendarDataValues.dayViewHourHeight.flow
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = null)

    suspend fun saveHourHeight(hourHeight: Dp) = calendarDataValues.dayViewHourHeight.setValue(hourHeight)
}
