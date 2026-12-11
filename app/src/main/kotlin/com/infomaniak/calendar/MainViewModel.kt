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
package com.infomaniak.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.infomaniak.calendar.components.foundation.manager.AvatarFinder
import com.infomaniak.calendar.data.CalendarDataValues
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.manager.AppAvatarFinder
import com.infomaniak.calendar.manager.BackgroundEventComposer
import com.infomaniak.calendar.manager.SyncEventsManager
import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.manager.VisibleDateManager
import com.infomaniak.calendar.ui.navigation.NavDestination
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.core.auth.models.user.User
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@AssistedInject
class MainViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val accountUtils: AccountUtils,
    private val syncEventsManager: SyncEventsManager,
    backgroundEventComposer: BackgroundEventComposer,
    private val calendarDataValues: CalendarDataValues,
    settingsDataValues: SettingsDataValues,
    timeZoneManager: TimeZoneManager,
    visibleDateManager: VisibleDateManager,
    appAvatarFinder: AppAvatarFinder,
) : ViewModel() {
    val loadingEventsError: ReceiveChannel<SyncEventsManager.SyncError> = syncEventsManager.loadingError
    val savingEventError: ReceiveChannel<Unit> = backgroundEventComposer.savingError

    val uiState: StateFlow<MainUiState> = combine(
        accountUtils.users,
        calendarDataValues.lastCalendarView.flow,
        settingsDataValues.theme.flow,
        combine(settingsDataValues.firstDayOfWeek.flow, settingsDataValues.showWeekNumbers.flow, ::Pair),
        timeZoneManager.timeZone,
    ) { users, lastCalendarView, theme, (firstDayOfWeek, showWeekNumbers), timeZone ->
        MainUiState.Loaded(
            isUserConnected = users.isNotEmpty(),
            lastCalendarView = lastCalendarView,
            theme = theme,
            weekNumbering = WeekNumbering(firstDayOfWeek),
            showWeekNumbers = showWeekNumbers,
            timeZone = timeZone,
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = MainUiState.Loading)

    val visibleDate = visibleDateManager.visibleDate

    val avatarFinder: AvatarFinder = appAvatarFinder

    init {
        visibleDateManager.bindTo(savedStateHandle)
        syncEventsForConnectedUsers()
    }

    fun saveCalendarView(calendarView: NavDestination.CalendarView) {
        viewModelScope.launch { calendarDataValues.lastCalendarView.setValue(calendarView) }
    }

    private fun syncEventsForConnectedUsers() {
        var previousUserIds = emptySet<Int>()

        viewModelScope.launch {
            accountUtils.users
                .map { users -> users.mapTo(mutableSetOf(), User::id) }
                .distinctUntilChanged()
                .collectLatest { userIds ->
                    val hasNewUser = !previousUserIds.containsAll(userIds)
                    previousUserIds = userIds
                    if (!hasNewUser) return@collectLatest

                    syncEventsManager.loadCurrentMonths(visibleDate = visibleDate.value)
                }
        }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(MainViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): MainViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): MainViewModel
    }
}
