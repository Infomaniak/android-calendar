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

import android.content.Context
import android.os.LocaleList
import android.text.format.DateFormat

/** The settings the widgets' texts are formatted with, so they're drawn again in the new ones when these change. */
data class NextEventWidgetFormatting(val locales: LocaleList, val is24Hour: Boolean) {

    companion object {
        fun of(context: Context) = NextEventWidgetFormatting(
            locales = context.resources.configuration.locales,
            is24Hour = DateFormat.is24HourFormat(context),
        )
    }
}
