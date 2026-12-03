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
package com.infomaniak.calendar.wear.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import com.infomaniak.calendar.components.foundation.models.YearWeek
import com.infomaniak.calendar.components.resources.R as ResourcesR
import com.infomaniak.calendar.components.wear.WearEvent
import com.infomaniak.calendar.components.wear.planning.PlanningWear
import com.infomaniak.calendar.wear.R
import com.infomaniak.calendar.wear.planning.PlanningWearViewModel
import com.infomaniak.calendar.wear.sync.WearDataRepository
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The planning screen: phone-synced weeks, or a waiting state while no data has arrived yet.
 *
 * The list auto-scrolls to today the first time data arrives, so the watch face opens on the
 * current day like the phone planning does.
 */
@Composable
fun PlanningScreenWear(
    repository: WearDataRepository,
    onEventClick: (WearEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: PlanningWearViewModel = viewModel()
    val planning by viewModel.planningData.collectAsState()
    val weekEvents by viewModel.weekEvents.collectAsState()

    val listState: TransformingLazyColumnState = rememberTransformingLazyColumnState()
    var scrolledToToday by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(weekEvents) {
        if (!scrolledToToday && weekEvents.isNotEmpty()) {
            weekEvents.indexOfToday()?.let { index -> listState.requestScrollToItem(index) }
            scrolledToToday = true
        }
    }

    when {
        planning == null -> WaitingForPhoneWear(modifier = modifier)
        weekEvents.isEmpty() -> NothingPlannedWear(modifier = modifier)
        else -> PlanningWear(
            weekEvents = { weekEvents },
            onEventClick = { event -> repository.findEvent(event.id)?.let(onEventClick) },
            listState = listState,
            modifier = modifier,
        )
    }
}

/** Index of today's first row (the event or placeholder right under its day header), if in range. */
private fun Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>.indexOfToday(): Int? {
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    var index = 0

    entries.forEach { (_, days) ->
        index++ // Week header

        days.forEach { (date, events) ->
            index++ // Day header
            if (date == today) return index
            index += events.size
        }
    }

    return null
}

@Composable
private fun WaitingForPhoneWear(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircularProgressIndicator()
            Text(
                text = stringResource(R.string.planningWaitingForPhoneLabel),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun NothingPlannedWear(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(ResourcesR.string.planningNothingPlanned),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
