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

import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.model.settings.SettingThemeOption
import com.infomaniak.calendar.ui.navigation.NavDestination
import kotlinx.datetime.TimeZone

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Loaded(
        val isUserConnected: Boolean,
        val lastCalendarView: NavDestination.CalendarView,
        val theme: SettingThemeOption,
        val weekNumbering: WeekNumbering,
        val showWeekNumbers: Boolean,
        val timeZone: TimeZone,
    ) : MainUiState
}
