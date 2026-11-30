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
package com.infomaniak.calendar.widget

import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import com.infomaniak.designsystem.calendar.CalendarDarkTheme
import com.infomaniak.designsystem.calendar.CalendarLightTheme

private val CalendarWidgetColors = ColorProviders(
    light = CalendarLightTheme.materialColorScheme,
    dark = CalendarDarkTheme.materialColorScheme,
)

/** The app's colors for home screen widgets, following the system's light or dark theme as launchers do. */
@Composable
fun CalendarWidgetTheme(content: @Composable () -> Unit) = GlanceTheme(colors = CalendarWidgetColors, content = content)
