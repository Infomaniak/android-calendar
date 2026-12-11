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
package com.infomaniak.calendar.utils

import com.infomaniak.calendar.components.eventdetail.models.DayRecurrenceType
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.MonthlyMode
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrenceEnd
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrencePattern
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.SimpleRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.YearlyMode
import kotlinx.datetime.LocalDate

/** [startDate] must be the event's recurrence start date (`EventTiming.recurrenceStartDate`). */
fun EventRecurrence.toSimpleRecurrence(startDate: LocalDate): SimpleRecurrence = SimpleRecurrence(
    interval = interval,
    pattern = when (val pattern = pattern) {
        EventRecurrence.Pattern.Daily -> RecurrencePattern.Daily
        is EventRecurrence.Pattern.Weekly -> RecurrencePattern.Weekly(pattern.days)
        is EventRecurrence.Pattern.Monthly -> RecurrencePattern.Monthly(pattern.day.toMonthlyMode(startDate))
        is EventRecurrence.Pattern.Yearly -> RecurrencePattern.Yearly(pattern.day.toYearlyMode(startDate))
    },
    end = when (val end = end) {
        EventRecurrence.End.Never -> RecurrenceEnd.Never
        is EventRecurrence.End.After -> RecurrenceEnd.After(end.occurrences)
        is EventRecurrence.End.OnDate -> RecurrenceEnd.OnDate(end.date)
    },
)

private fun DayRecurrenceType.toMonthlyMode(startDate: LocalDate): MonthlyMode = when (this) {
    DayRecurrenceType.OnTheDay -> MonthlyMode.DayOfMonth(startDate.day)
    DayRecurrenceType.FirstOccurrence -> MonthlyMode.FirstWeekday(startDate.dayOfWeek)
    DayRecurrenceType.LastOccurrence -> MonthlyMode.LastWeekday(startDate.dayOfWeek)
}

private fun DayRecurrenceType.toYearlyMode(startDate: LocalDate): YearlyMode = when (this) {
    DayRecurrenceType.OnTheDay -> YearlyMode.FixedDate(startDate.month, startDate.day)
    DayRecurrenceType.FirstOccurrence -> YearlyMode.FirstWeekday(startDate.month, startDate.dayOfWeek)
    DayRecurrenceType.LastOccurrence -> YearlyMode.LastWeekday(startDate.month, startDate.dayOfWeek)
}
