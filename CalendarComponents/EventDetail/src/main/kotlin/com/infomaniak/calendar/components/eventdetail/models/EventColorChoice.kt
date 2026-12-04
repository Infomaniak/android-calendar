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
package com.infomaniak.calendar.components.eventdetail.models

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.infomaniak.calendar.components.eventdetail.utils.ColorParceler
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.TypeParceler

@Immutable
sealed interface EventColorChoice : Parcelable {
    @Parcelize
    data object Default : EventColorChoice

    @Parcelize
    @TypeParceler<Color, ColorParceler>
    data class Custom(val color: Color) : EventColorChoice

    fun getColor(calendar: EventDetailCalendar): Color = when (this) {
        is Default -> calendar.color
        is Custom -> color
    }

    fun getColorToStore(): Color? = when (this) {
        is Default -> null
        is Custom -> color
    }
}
