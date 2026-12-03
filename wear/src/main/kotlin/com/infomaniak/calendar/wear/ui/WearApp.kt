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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.infomaniak.calendar.wear.di.WearSyncGraph
import com.infomaniak.calendar.wear.extensions.wearAppGraph
import com.infomaniak.calendar.wear.planning.PlanningWearViewModel

@Composable
fun WearApp(modifier: Modifier = Modifier) {
    val repository = (LocalContext.current.wearAppGraph as WearSyncGraph).wearDataRepository

    // Created at the activity scope, outside the nav host: a `NavBackStackEntry` builds its own
    // default factory and would skip the Metro factory wired on `WearMainActivity`.
    val planningViewModel: PlanningWearViewModel = viewModel()

    // The watch app only needs live data while it is on screen: the planning DataItem persists on
    // its own, so listeners are registered for the composition lifetime and released on dispose.
    DisposableEffect(repository) {
        repository.start()
        onDispose { repository.stop() }
    }

    val navController = rememberSwipeDismissableNavController()

    SwipeDismissableNavHost(
        navController = navController,
        startDestination = WearNavDestination.Planning.route,
        modifier = modifier,
    ) {
        composable(WearNavDestination.Planning.route) {
            PlanningScreenWear(
                repository = repository,
                viewModel = planningViewModel,
                onEventClick = { tapped ->
                    repository.requestDetail(tapped)
                    navController.navigate(WearNavDestination.EventDetail.route)
                },
            )
        }

        composable(WearNavDestination.EventDetail.route) {
            EventDetailScreenWear(repository = repository)
        }
    }
}
