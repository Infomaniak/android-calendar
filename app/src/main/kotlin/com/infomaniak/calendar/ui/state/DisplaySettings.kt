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
package com.infomaniak.calendar.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.infomaniak.calendar.components.foundation.models.WeekNumbering
import com.infomaniak.calendar.components.foundation.state.LocalShowWeekNumbers
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import kotlinx.datetime.TimeZone

/** The settings changing how the whole app displays dates, provided to every screen by [ProvideDisplaySettings]. */
data class DisplaySettings(
    val weekNumbering: WeekNumbering,
    val showWeekNumbers: Boolean,
    val timeZone: TimeZone,
)

/** Maps [settings] to the composition locals reading them, the only place the app does so. */
@Composable
fun ProvideDisplaySettings(settings: DisplaySettings, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalWeekNumbering provides settings.weekNumbering,
        LocalShowWeekNumbers provides settings.showWeekNumbers,
        LocalTimeZone provides settings.timeZone,
        content = content,
    )
}
