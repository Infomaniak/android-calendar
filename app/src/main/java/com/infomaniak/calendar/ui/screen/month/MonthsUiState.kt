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
package com.infomaniak.calendar.ui.screen.month

import com.infomaniak.calendar.components.month.model.MonthUi
import com.infomaniak.calendar.ui.screen.month.pendingKmp.buildMonth
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.YearMonth

/** The months of the month screen. */
sealed interface MonthsUiState {
    /** Waits for the settings that lay out the months. */
    data object Loading : MonthsUiState

    /** Lays out the months, each shown as its empty grid while its events load. */
    sealed interface Displayable : MonthsUiState {
        val firstDayOfWeek: DayOfWeek

        fun monthOf(month: YearMonth): MonthUi
    }

    data class WaitingForEvents(override val firstDayOfWeek: DayOfWeek) : Displayable {
        override fun monthOf(month: YearMonth) = emptyMonth(month, firstDayOfWeek)
    }

    data class Success(override val firstDayOfWeek: DayOfWeek, val months: Map<YearMonth, MonthUi>) : Displayable {
        override fun monthOf(month: YearMonth) = months[month] ?: emptyMonth(month, firstDayOfWeek)
    }
}

private fun emptyMonth(month: YearMonth, firstDayOfWeek: DayOfWeek) = buildMonth(month, firstDayOfWeek, eventsByDate = emptyMap())
