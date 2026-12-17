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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.parcelize.Parcelize

@Immutable
sealed interface EventRecurrenceUi : Parcelable {
    /** How an event repeats, every [interval] [pattern] until its [end], with days relative to the event's start date. */
    @Parcelize
    data class Custom(val interval: Int, val pattern: Pattern, val end: End) : EventRecurrenceUi {
        sealed interface Pattern : Parcelable {
            @Parcelize
            data object Daily : Pattern

            @Parcelize
            data class Weekly(val days: Set<DayOfWeek>) : Pattern

            @Parcelize
            data class Monthly(val day: DayRecurrenceType) : Pattern

            @Parcelize
            data class Yearly(val day: DayRecurrenceType) : Pattern
        }

        sealed interface End : Parcelable {
            @Parcelize
            data object Never : End

            @Parcelize
            data class After(val occurrences: Int) : End

            @Parcelize
            data class OnDate(val date: LocalDate) : End
        }
    }

    sealed interface Preset : EventRecurrenceUi {
        @Parcelize
        data object EveryDay : Preset

        @Parcelize
        data object EveryWeek : Preset

        @Parcelize
        data object EveryMonth : Preset

        @Parcelize
        data object EveryYear : Preset
    }

    companion object {
        val Default = Custom(interval = 1, pattern = Custom.Pattern.Daily, end = Custom.End.Never)
    }
}

/** Which day of a month or a year an event repeats on, relative to the event's start date. */
enum class DayRecurrenceType {
    OnTheDay,
    FirstOccurrence,
    LastOccurrence,
}
