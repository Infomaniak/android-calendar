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

import androidx.compose.runtime.snapshotFlow
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceState
import com.infomaniak.calendar.components.eventdetail.models.DayRecurrenceType
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.MonthlyMode
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrenceEnd
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrencePattern
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.SimpleRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.YearlyMode
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.recurrenceStartDate
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.toRecurrenceRule
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.toLocalizedString
import com.infomaniak.scrollpicker.durationPicker.BigDurationScrollPickerUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapLatest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceEnd as RecurrenceStateEnd

/** Edits this recurrence, every unit it leaves unused starting at its default. */
fun EventRecurrenceUi.toRecurrenceState(eventStartDate: LocalDate): RecurrenceState = RecurrenceState(
    eventStartDate = eventStartDate,
    initialDurationQuantity = interval,
    initialDurationUnit = pattern.toBigDurationScrollPickerUnit(),
    initialEnd = end.toRecurrenceStateEnd(eventStartDate),
    initialOccurrenceLimitIndex = (end as? EventRecurrenceUi.End.After)
        ?.let { it.occurrences - RecurrenceState.OccurrenceLimitRange.first }
        ?: RecurrenceState.DefaultOccurrenceLimitIndex,
    initialSelectedDays = (pattern as? EventRecurrenceUi.Pattern.Weekly)?.days
        ?: RecurrenceState.defaultSelectedDays(eventStartDate),
    initialSelectedMonthDay = (pattern as? EventRecurrenceUi.Pattern.Monthly)?.day ?: RecurrenceState.DefaultDayRecurrenceType,
    initialSelectedYearDay = (pattern as? EventRecurrenceUi.Pattern.Yearly)?.day ?: RecurrenceState.DefaultDayRecurrenceType,
)

fun RecurrenceState.toEventRecurrenceUi(): EventRecurrenceUi = EventRecurrenceUi(
    interval = durationState.quantity,
    pattern = when (durationState.unit) {
        BigDurationScrollPickerUnit.Day -> EventRecurrenceUi.Pattern.Daily
        BigDurationScrollPickerUnit.Week -> EventRecurrenceUi.Pattern.Weekly(selectedDays.toSet())
        BigDurationScrollPickerUnit.Month -> EventRecurrenceUi.Pattern.Monthly(selectedMonthDay.value)
        BigDurationScrollPickerUnit.Year -> EventRecurrenceUi.Pattern.Yearly(selectedYearDay.value)
    },
    end = when (val end = selectedEnd) {
        RecurrenceStateEnd.Never -> EventRecurrenceUi.End.Never
        RecurrenceStateEnd.AfterNumberOfTime -> EventRecurrenceUi.End.After(
            RecurrenceState.OccurrenceLimitRange.first + occurrenceLimitPickerState.selectedIndex,
        )
        is RecurrenceStateEnd.UntilDate -> EventRecurrenceUi.End.OnDate(end.date)
    },
)

/**
 * The localized text of the recurrence [recurrence] reads, following the form's timing as it is edited.
 * Emits nothing while [recurrence] reads `null`, since there is then no recurrence to describe.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun EventFormState.recurrenceText(recurrence: () -> EventRecurrenceUi?): Flow<String> {
    return snapshotFlow { recurrence() to toEventTiming() }
        .mapLatest { (recurrence, timing) -> recurrence?.toLocalizedString(timing) }
        .filterNotNull()
}

/** Describes this recurrence in the user's language, as it repeats an event happening at [timing]. */
private suspend fun EventRecurrenceUi.toLocalizedString(timing: EventTiming): String {
    val rule = toSimpleRecurrence(timing.recurrenceStartDate).toRecurrenceRule(timing)
    return when (val bounds = timing.bounds) {
        is EventBounds.AllDay -> rule.toLocalizedString(bounds.start.atTime(0, 0))
        is EventBounds.Floating -> rule.toLocalizedString(bounds.start)
        is EventBounds.Zoned -> rule.toLocalizedString(bounds.start.wallClock, bounds.start.timeZone)
    }
}

/** [startDate] must be the event's recurrence start date (`EventTiming.recurrenceStartDate`). */
fun EventRecurrenceUi.toSimpleRecurrence(startDate: LocalDate): SimpleRecurrence = SimpleRecurrence(
    interval = interval,
    pattern = when (val pattern = pattern) {
        EventRecurrenceUi.Pattern.Daily -> RecurrencePattern.Daily
        is EventRecurrenceUi.Pattern.Weekly -> RecurrencePattern.Weekly(pattern.days)
        is EventRecurrenceUi.Pattern.Monthly -> RecurrencePattern.Monthly(pattern.day.toMonthlyMode(startDate))
        is EventRecurrenceUi.Pattern.Yearly -> RecurrencePattern.Yearly(pattern.day.toYearlyMode(startDate))
    },
    end = when (val end = end) {
        EventRecurrenceUi.End.Never -> RecurrenceEnd.Never
        is EventRecurrenceUi.End.After -> RecurrenceEnd.After(end.occurrences)
        is EventRecurrenceUi.End.OnDate -> RecurrenceEnd.OnDate(end.dateFrom(startDate))
    },
)

private fun EventFormState.toEventTiming(): EventTiming = EventTiming(bounds = bounds())

private fun EventRecurrenceUi.Pattern.toBigDurationScrollPickerUnit(): BigDurationScrollPickerUnit = when (this) {
    EventRecurrenceUi.Pattern.Daily -> BigDurationScrollPickerUnit.Day
    is EventRecurrenceUi.Pattern.Weekly -> BigDurationScrollPickerUnit.Week
    is EventRecurrenceUi.Pattern.Monthly -> BigDurationScrollPickerUnit.Month
    is EventRecurrenceUi.Pattern.Yearly -> BigDurationScrollPickerUnit.Year
}

private fun EventRecurrenceUi.End.toRecurrenceStateEnd(eventStartDate: LocalDate): RecurrenceStateEnd = when (this) {
    EventRecurrenceUi.End.Never -> RecurrenceStateEnd.Never
    is EventRecurrenceUi.End.After -> RecurrenceStateEnd.AfterNumberOfTime
    is EventRecurrenceUi.End.OnDate -> RecurrenceStateEnd.UntilDate(dateFrom(eventStartDate))
}

/**
 * Moves the end date up to the event's start, in case the start moved past it.
 * Otherwise, the recurrence ends before it begins.
 */
private fun EventRecurrenceUi.End.OnDate.dateFrom(eventStartDate: LocalDate): LocalDate = maxOf(date, eventStartDate)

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
