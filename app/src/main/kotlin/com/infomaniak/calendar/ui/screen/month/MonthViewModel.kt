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
package com.infomaniak.calendar.ui.screen.month

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.manager.SyncEventsManager
import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.manager.VisibleMonthManager
import com.infomaniak.calendar.ui.screen.month.pendingKmp.buildMonths
import com.infomaniak.calendar.ui.screen.month.pendingKmp.toEventsByDate
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonthRange
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Duration.Companion.seconds

@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class MonthViewModel(
    private val calendarManager: CalendarManager,
    settingsDataValues: SettingsDataValues,
    visibleMonthManager: VisibleMonthManager,
    syncEventsManager: SyncEventsManager,
    timeZoneManager: TimeZoneManager,
) : ViewModel() {
    val isLoadingEvents: Flow<Boolean> = syncEventsManager.isLoadingEvents

    val showWeekNumbers: StateFlow<Boolean> = settingsDataValues.showWeekNumbers.flow
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5.seconds), initialValue = false)

    /** The last months laid out with their events, kept while other ones load, even across a resubscription. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val packedMonths: StateFlow<MonthsUiState.Success?> = combine(
        visibleMonthManager.loadedMonths,
        timeZoneManager.timeZone,
        settingsDataValues.firstDayOfWeek.flow,
        ::Triple,
    )
        .flatMapLatest { (months, timeZone, firstDayOfWeek) -> observeMonths(months, timeZone, firstDayOfWeek) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)

    /** The months around the visible one, as empty grids until laid out with their events. */
    val monthsUiState: StateFlow<MonthsUiState> = combine(
        settingsDataValues.firstDayOfWeek.flow,
        packedMonths,
    ) { firstDayOfWeek, packedMonths ->
        // If we changed firstDayOfWeek, do not reuse packed events that were associated with the previous firstDayOfWeek
        packedMonths?.takeIf { it.firstDayOfWeek == firstDayOfWeek } ?: MonthsUiState.Success(firstDayOfWeek, emptyMap())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), initialValue = MonthsUiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeMonths(
        months: YearMonthRange,
        timeZone: TimeZone,
        firstDayOfWeek: DayOfWeek,
    ): Flow<MonthsUiState.Success> {
        val daySlices = calendarManager.observeDaySlices(
            start = months.start.firstDay.atStartOfDayIn(timeZone),
            end = months.endInclusive.plus(1, DateTimeUnit.MONTH).firstDay.atStartOfDayIn(timeZone),
            timeZone = timeZone,
        )
        return daySlices.mapLatest { slicesByDate ->
            MonthsUiState.Success(firstDayOfWeek, buildMonths(months, firstDayOfWeek, slicesByDate.toEventsByDate(timeZone)))
        }
    }
}
