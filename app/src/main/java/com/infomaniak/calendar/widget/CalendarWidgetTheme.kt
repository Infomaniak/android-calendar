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

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.material3.ColorProviders
import com.infomaniak.core.ui.compose.theme.selectSchemeForContrast
import com.infomaniak.designsystem.calendar.CalendarDarkHighContrastTheme
import com.infomaniak.designsystem.calendar.CalendarDarkMediumContrastTheme
import com.infomaniak.designsystem.calendar.CalendarDarkTheme
import com.infomaniak.designsystem.calendar.CalendarLightHighContrastTheme
import com.infomaniak.designsystem.calendar.CalendarLightMediumContrastTheme
import com.infomaniak.designsystem.calendar.CalendarLightTheme
import com.infomaniak.designsystem.core.theme.EsdsTheme
import androidx.compose.ui.platform.LocalContext as PlatformLocalContext

internal val LocalWidgetSurfaceColors = staticCompositionLocalOf {
    CalendarLightTheme.materialColorScheme.surface to CalendarDarkTheme.materialColorScheme.surface
}

/** The app's theme for home screen widgets, following the system's light or dark theme as launchers do. */
@Composable
fun CalendarWidgetTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = context.resources.configuration
    val isDark = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    // Glance provides no Compose UI LocalContext, which selectSchemeForContrast reads to pick the contrast level.
    CompositionLocalProvider(PlatformLocalContext provides context) {
        val lightScheme = selectSchemeForContrast(
            isDark = false,
            darkScheme = CalendarDarkTheme,
            lightScheme = CalendarLightTheme,
            mediumContrastDarkColorScheme = CalendarDarkMediumContrastTheme,
            mediumContrastLightColorScheme = CalendarLightMediumContrastTheme,
            highContrastDarkColorScheme = CalendarDarkHighContrastTheme,
            highContrastLightColorScheme = CalendarLightHighContrastTheme,
        )
        val darkScheme = selectSchemeForContrast(
            isDark = true,
            darkScheme = CalendarDarkTheme,
            lightScheme = CalendarLightTheme,
            mediumContrastDarkColorScheme = CalendarDarkMediumContrastTheme,
            mediumContrastLightColorScheme = CalendarLightMediumContrastTheme,
            highContrastDarkColorScheme = CalendarDarkHighContrastTheme,
            highContrastLightColorScheme = CalendarLightHighContrastTheme,
        )
        val lightColors = lightScheme.materialColorScheme
        val darkColors = darkScheme.materialColorScheme
        CompositionLocalProvider(
            EsdsTheme.LocalEsdsTheme provides if (isDark) darkScheme else lightScheme,
            LocalWidgetSurfaceColors provides (lightColors.surface to darkColors.surface),
        ) {
            GlanceTheme(colors = ColorProviders(light = lightColors, dark = darkColors), content = content)
        }
    }
}
