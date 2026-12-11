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
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceState
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.MonthlyMode
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrenceEnd
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrencePattern
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.SimpleRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.YearlyMode
import com.infomaniak.scrollpicker.durationPicker.BigDurationScrollPickerUnit
import kotlinx.datetime.LocalDate
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceEnd as RecurrenceStateEnd

/** Edits this recurrence, every unit it leaves unused starting at its default. */
fun EventRecurrence.toRecurrenceState(eventStartDate: LocalDate): RecurrenceState = RecurrenceState(
    eventStartDate = eventStartDate,
    initialDurationQuantity = interval,
    initialDurationUnit = when (pattern) {
        EventRecurrence.Pattern.Daily -> BigDurationScrollPickerUnit.Day
        is EventRecurrence.Pattern.Weekly -> BigDurationScrollPickerUnit.Week
        is EventRecurrence.Pattern.Monthly -> BigDurationScrollPickerUnit.Month
        is EventRecurrence.Pattern.Yearly -> BigDurationScrollPickerUnit.Year
    },
    initialEnd = when (val end = end) {
        EventRecurrence.End.Never -> RecurrenceStateEnd.Never
        is EventRecurrence.End.After -> RecurrenceStateEnd.AfterNumberOfTime
        // Moves the end date up to the event's start, in case the start moved past it.
        // Otherwise, the recurrence ends before it begins.
        is EventRecurrence.End.OnDate -> RecurrenceStateEnd.UntilDate(maxOf(end.date, eventStartDate))
    },
    initialOccurrenceLimitIndex = (end as? EventRecurrence.End.After)
        ?.let { it.occurrences - RecurrenceState.OccurrenceLimitRange.first }
        ?: RecurrenceState.DefaultOccurrenceLimitIndex,
    initialSelectedDays = (pattern as? EventRecurrence.Pattern.Weekly)?.days
        ?: RecurrenceState.defaultSelectedDays(eventStartDate),
    initialSelectedMonthDay = (pattern as? EventRecurrence.Pattern.Monthly)?.day ?: RecurrenceState.DefaultDayRecurrenceType,
    initialSelectedYearDay = (pattern as? EventRecurrence.Pattern.Yearly)?.day ?: RecurrenceState.DefaultDayRecurrenceType,
)

fun RecurrenceState.toEventRecurrence(): EventRecurrence = EventRecurrence(
    interval = durationState.quantity,
    pattern = when (durationState.unit) {
        BigDurationScrollPickerUnit.Day -> EventRecurrence.Pattern.Daily
        BigDurationScrollPickerUnit.Week -> EventRecurrence.Pattern.Weekly(selectedDays.toSet())
        BigDurationScrollPickerUnit.Month -> EventRecurrence.Pattern.Monthly(selectedMonthDay.value)
        BigDurationScrollPickerUnit.Year -> EventRecurrence.Pattern.Yearly(selectedYearDay.value)
    },
    end = when (val end = selectedEnd) {
        RecurrenceStateEnd.Never -> EventRecurrence.End.Never
        RecurrenceStateEnd.AfterNumberOfTime -> EventRecurrence.End.After(
            RecurrenceState.OccurrenceLimitRange.first + occurrenceLimitPickerState.selectedIndex,
        )
        is RecurrenceStateEnd.UntilDate -> EventRecurrence.End.OnDate(end.date)
    },
)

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
