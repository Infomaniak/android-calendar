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
package com.infomaniak.scrollpicker.datePicker

import androidx.compose.runtime.Stable
import kotlinx.datetime.LocalDate

/** Which dates and years a date picker lets the user select, like Material's `SelectableDates`. */
@Stable
interface SelectableDates {

    fun isSelectableDate(date: LocalDate): Boolean = true

    /** When false, none of the year's dates are selectable, whatever [isSelectableDate] says. */
    fun isSelectableYear(year: Int): Boolean = true
}

/** Whether [date] may be picked, its year included. */
fun SelectableDates.isSelectable(date: LocalDate): Boolean = isSelectableYear(date.year) && isSelectableDate(date)
