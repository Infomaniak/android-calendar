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
package com.infomaniak.calendar.ui.screen.settings.dataManagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infomaniak.calendar.MatomoCalendar
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.core.privacymanagement.tracker.Tracker
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class SettingTrackerViewModel(private val settingsDataValues: SettingsDataValues) : ViewModel() {
    private val isSentryAuthorized = settingsDataValues.isSentryAuthorized.flow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), initialValue = null)

    // Matomo's SDK stores the consent itself. Its first read builds the tracker, which reads its preferences: off the main thread.
    private val isMatomoAuthorized by lazy {
        MutableStateFlow<Boolean?>(null).also { state ->
            viewModelScope.launch(Dispatchers.IO) { state.value = !MatomoCalendar.tracker.isOptOut }
        }
    }

    fun isAuthorized(tracker: Tracker): StateFlow<Boolean?> = when (tracker) {
        Tracker.Sentry -> isSentryAuthorized
        Tracker.Matomo -> isMatomoAuthorized
    }

    fun setAuthorized(tracker: Tracker, isAuthorized: Boolean) {
        when (tracker) {
            Tracker.Sentry -> viewModelScope.launch { settingsDataValues.isSentryAuthorized.setValue(isAuthorized) }
            Tracker.Matomo -> {
                MatomoCalendar.tracker.isOptOut = !isAuthorized
                isMatomoAuthorized.value = isAuthorized
            }
        }
    }
}
