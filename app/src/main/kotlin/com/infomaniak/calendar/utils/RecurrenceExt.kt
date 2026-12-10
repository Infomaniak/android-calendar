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

import com.infomaniak.calendar.components.eventdetail.form.component.DayRecurrenceType
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceEnd
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceState
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.MonthlyMode
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrencePattern
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.SimpleRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.YearlyMode
import com.infomaniak.scrollpicker.durationPicker.BigDurationScrollPickerUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrenceEnd as KmpRecurrenceEnd

private val minOccurrenceCount get() = RecurrenceState.OccurrenceLimitRange.first

/** [startDate] must be the event's recurrence start date (`EventTiming.recurrenceStartDate`). */
fun RecurrenceState.toSimpleRecurrence(startDate: LocalDate): SimpleRecurrence = SimpleRecurrence(
    interval = durationState.quantity,
    pattern = when (durationState.unit) {
        BigDurationScrollPickerUnit.Day -> RecurrencePattern.Daily
        BigDurationScrollPickerUnit.Week -> RecurrencePattern.Weekly(selectedDays.toSet())
        BigDurationScrollPickerUnit.Month -> RecurrencePattern.Monthly(selectedMonthDay.value.toMonthlyMode(startDate))
        BigDurationScrollPickerUnit.Year -> RecurrencePattern.Yearly(selectedYearDay.value.toYearlyMode(startDate))
    },
    end = when (val end = selectedEnd) {
        RecurrenceEnd.Never -> KmpRecurrenceEnd.Never
        RecurrenceEnd.AfterNumberOfTime -> KmpRecurrenceEnd.After(minOccurrenceCount + occurrenceLimitPickerState.selectedIndex)
        is RecurrenceEnd.UntilDate -> KmpRecurrenceEnd.OnDate(end.date)
    },
)

/** [startDate] must be the event's recurrence start date (`EventTiming.recurrenceStartDate`). */
fun SimpleRecurrence.toRecurrenceState(startDate: LocalDate): RecurrenceState {
    val (unit, weekDays, monthDay, yearDay) = when (val pattern = pattern) {
        RecurrencePattern.Daily -> PatternFields(BigDurationScrollPickerUnit.Day)
        is RecurrencePattern.Weekly -> PatternFields(BigDurationScrollPickerUnit.Week, weekDays = pattern.days)
        is RecurrencePattern.Monthly -> PatternFields(BigDurationScrollPickerUnit.Month, monthDay = pattern.mode.toDayRecurrenceType())
        is RecurrencePattern.Yearly -> PatternFields(BigDurationScrollPickerUnit.Year, yearDay = pattern.mode.toDayRecurrenceType())
    }

    return RecurrenceState(
        eventStartDate = startDate,
        initialDurationQuantity = interval,
        initialDurationUnit = unit,
        initialEnd = end.toRecurrenceEnd(),
        initialOccurrenceLimitIndex = end.toOccurrenceLimitIndex(),
        initialSelectedDays = weekDays ?: RecurrenceState.defaultSelectedDays(startDate),
        initialSelectedMonthDay = monthDay,
        initialSelectedYearDay = yearDay,
    )
}

private fun KmpRecurrenceEnd.toRecurrenceEnd(): RecurrenceEnd = when (this) {
    KmpRecurrenceEnd.Never -> RecurrenceEnd.Never
    is KmpRecurrenceEnd.After -> RecurrenceEnd.AfterNumberOfTime
    is KmpRecurrenceEnd.OnDate -> RecurrenceEnd.UntilDate(date)
}

private fun KmpRecurrenceEnd.toOccurrenceLimitIndex(): Int = when (this) {
    is KmpRecurrenceEnd.After -> occurrences - minOccurrenceCount
    KmpRecurrenceEnd.Never, is KmpRecurrenceEnd.OnDate -> RecurrenceState.DefaultOccurrenceLimitIndex
}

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

private fun MonthlyMode.toDayRecurrenceType(): DayRecurrenceType = when (this) {
    is MonthlyMode.DayOfMonth -> DayRecurrenceType.OnTheDay
    is MonthlyMode.FirstWeekday -> DayRecurrenceType.FirstOccurrence
    is MonthlyMode.LastWeekday -> DayRecurrenceType.LastOccurrence
}

private fun YearlyMode.toDayRecurrenceType(): DayRecurrenceType = when (this) {
    is YearlyMode.FixedDate -> DayRecurrenceType.OnTheDay
    is YearlyMode.FirstWeekday -> DayRecurrenceType.FirstOccurrence
    is YearlyMode.LastWeekday -> DayRecurrenceType.LastOccurrence
}

private data class PatternFields(
    val unit: BigDurationScrollPickerUnit,
    val weekDays: Set<DayOfWeek>? = null,
    val monthDay: DayRecurrenceType = RecurrenceState.DefaultDayRecurrenceType,
    val yearDay: DayRecurrenceType = RecurrenceState.DefaultDayRecurrenceType,
)
