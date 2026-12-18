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
package com.infomaniak.calendar.model.settings

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Moon
import com.infomaniak.designsystem.icons.symbols.Smartphone
import com.infomaniak.designsystem.icons.symbols.SmartphoneTablet
import com.infomaniak.designsystem.icons.symbols.Sun
import com.infomaniak.designsystem.icons.symbols.Symbol
import com.infomaniak.core.common.R as RCore

enum class SettingThemeOption(
    @StringRes private val titleRes: Int,
    val symbol: Symbol,
    @AppCompatDelegate.NightMode val nightMode: Int,
) {
    System(RCore.string.themeSystem, EsdsIcons.SmartphoneTablet, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    Light(RCore.string.themeLight, EsdsIcons.Sun, AppCompatDelegate.MODE_NIGHT_NO),
    Dark(RCore.string.themeDark, EsdsIcons.Moon, AppCompatDelegate.MODE_NIGHT_YES);

    val title: String @Composable get() = stringResource(titleRes)
}
