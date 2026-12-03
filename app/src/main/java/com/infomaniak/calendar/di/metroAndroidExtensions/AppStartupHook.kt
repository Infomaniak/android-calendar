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
package com.infomaniak.calendar.di.metroAndroidExtensions

/**
 * Flavor-contributed graph hook invoked from `MainApplication.onCreate`.
 *
 * Implemented by flavor-specific `@ContributesTo` graphs (e.g. the standard-flavor wear sync) that
 * need a start signal once the application is up. It lives in the main source set so
 * `MainApplication` can reference it on every flavor; flavors without such features simply have no
 * contributed implementation and the cast stays null.
 */
interface AppStartupHook {

    fun onAppCreated()
}
