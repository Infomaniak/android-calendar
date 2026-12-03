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
package com.infomaniak.calendar.wear.di

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metrox.viewmodel.ViewModelGraph

/**
 * Root dependency graph for the Wear OS application, scoped to [AppScope].
 *
 * Unlike the phone app, the watch has no KMP Core dependency: all calendar data arrives from the
 * phone via the Wear OS Data Layer, so the graph only owns the watch-side bindings (data repository,
 * ViewModels). ViewModels are auto-discovered via multibinding: any class annotated with
 * `@Inject @ContributesIntoMap(AppScope::class) @ViewModelKey` is resolved by
 * [dev.zacsweers.metrox.viewmodel.MetroViewModelFactory] (provided by [ViewModelGraph]).
 */
@DependencyGraph(AppScope::class)
interface WearAppGraph : ViewModelGraph {

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides appContext: Context): WearAppGraph
    }
}
