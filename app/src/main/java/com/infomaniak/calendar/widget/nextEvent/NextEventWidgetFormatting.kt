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
package com.infomaniak.calendar.widget.nextEvent

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.text.format.DateFormat

/**
 * The settings the widgets are drawn, formatted and measured with, so they're drawn again in the new ones when these
 * change: the language, the time format, night mode and contrast, and the font size, bold text and display size their
 * lines are counted with.
 */
data class NextEventWidgetFormatting(
    val locales: LocaleList,
    val is24Hour: Boolean,
    val nightMode: Int,
    val contrast: Float,
    val fontScale: Float,
    val fontWeightAdjustment: Int,
    val densityDpi: Int,
) {

    companion object {
        fun of(context: Context): NextEventWidgetFormatting {
            val configuration = context.resources.configuration
            return NextEventWidgetFormatting(
                locales = configuration.locales,
                is24Hour = DateFormat.is24HourFormat(context),
                nightMode = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK,
                contrast = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    context.getSystemService(UiModeManager::class.java).contrast
                } else {
                    0f
                },
                fontScale = configuration.fontScale,
                fontWeightAdjustment = configuration.fontWeightAdjustmentCompat,
                densityDpi = configuration.densityDpi,
            )
        }
    }
}
