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
package com.infomaniak.calendar.wear.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.YearWeek
import com.infomaniak.calendar.components.wear.WearPlanningData
import com.infomaniak.calendar.wear.sync.WearDataRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

/** Exposes the phone-synced planning in the shape [PlanningWear][com.infomaniak.calendar.components.wear.planning.PlanningWear] consumes. */
@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class PlanningWearViewModel(repository: WearDataRepository) : ViewModel() {

    val planningData: StateFlow<WearPlanningData?> = repository.planning

    val weekEvents: StateFlow<Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>> = repository.planning
        .map { it?.toEventsByWeekAndDay() ?: emptyMap() }
        // Parsing 60+ day strings and rebuilding the maps is pure CPU work — keep it off the
        // main thread of the watch.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
}
