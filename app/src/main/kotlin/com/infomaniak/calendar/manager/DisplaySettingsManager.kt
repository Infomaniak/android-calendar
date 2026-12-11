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
package com.infomaniak.calendar.manager

import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.ui.state.DisplaySettings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Builds the [DisplaySettings] from the stored settings. A new app-wide display setting is added here and in that class. */
@Inject
@SingleIn(AppScope::class)
class DisplaySettingsManager(settingsDataValues: SettingsDataValues, timeZoneManager: TimeZoneManager) {
    val displaySettings: Flow<DisplaySettings> = combine(
        settingsDataValues.firstDayOfWeek.flow,
        settingsDataValues.showWeekNumbers.flow,
        timeZoneManager.timeZone,
    ) { firstDayOfWeek, showWeekNumbers, timeZone ->
        DisplaySettings(
            weekNumbering = WeekNumbering(firstDayOfWeek),
            showWeekNumbers = showWeekNumbers,
            timeZone = timeZone,
        )
    }
}
