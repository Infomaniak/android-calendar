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

import com.infomaniak.calendar.di.metroAndroidExtensions.AppStartupHook
import com.infomaniak.calendar.wear.WearSyncManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo

/**
 * Contributes the wear sync accessors to [com.infomaniak.calendar.di.AppGraph]. Declared in the
 * standard flavor source set only: on fdroid builds this interface does not exist and `AppGraph`
 * is unaffected, so the wear feature stays entirely out of the F-Droid distribution.
 *
 * Also implements [AppStartupHook] so the phone pushes planning updates whenever its data changes
 * while the app process is alive, without `MainApplication` ever referencing a standard-flavor type.
 */
@ContributesTo(AppScope::class)
interface WearSyncGraph : AppStartupHook {

    val wearSyncManager: WearSyncManager

    override fun onAppCreated() {
        wearSyncManager.startObservation()
    }
}
