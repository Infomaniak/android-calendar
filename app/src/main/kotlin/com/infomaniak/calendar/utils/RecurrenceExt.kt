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

import com.infomaniak.calendar.components.eventdetail.form.component.recurrence.RecurrenceState
import com.infomaniak.calendar.components.eventdetail.models.DayRecurrenceType
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi.Custom
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi.Custom.End
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi.Custom.Pattern
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi.Preset
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.MonthlyMode
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrenceEnd
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrencePattern
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.RecurrencePreset
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.SimpleRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.UiRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.YearlyMode
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.recurrenceStartDate
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.toRecurrenceRule
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.RecurrenceRule
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.toLocalizedString
import com.infomaniak.scrollpicker.durationPicker.BigDurationScrollPickerUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import com.infomaniak.calendar.components.eventdetail.form.component.recurrence.RecurrenceEnd as RecurrenceStateEnd

/** Edits this recurrence, every unit it leaves unused starting at its default. */
fun EventRecurrenceUi.toRecurrenceState(eventStartDate: LocalDate): RecurrenceState {
    return toCustom(eventStartDate).toRecurrenceState(eventStartDate)
}

private fun EventRecurrenceUi.toCustom(startDate: LocalDate): Custom = when (this) {
    is Custom -> this
    Preset.EveryDay -> Custom(interval = 1, pattern = Pattern.Daily, end = End.Never)
    Preset.EveryWeek -> Custom(interval = 1, pattern = Pattern.Weekly(setOf(startDate.dayOfWeek)), end = End.Never)
    Preset.EveryMonth -> Custom(interval = 1, pattern = Pattern.Monthly(DayRecurrenceType.OnTheDay), end = End.Never)
    Preset.EveryYear -> Custom(interval = 1, pattern = Pattern.Yearly(DayRecurrenceType.OnTheDay), end = End.Never)
}

private fun Custom.toRecurrenceState(eventStartDate: LocalDate): RecurrenceState = RecurrenceState(
    eventStartDate = eventStartDate,
    initialDurationQuantity = interval,
    initialDurationUnit = pattern.toBigDurationScrollPickerUnit(),
    initialEnd = end.toRecurrenceStateEnd(eventStartDate),
    initialOccurrenceLimit = (end as? End.After)?.occurrences ?: RecurrenceState.DefaultOccurrenceLimit,
    initialSelectedDays = (pattern as? Pattern.Weekly)?.days
        ?: RecurrenceState.defaultSelectedDays(eventStartDate),
    initialSelectedMonthDay = (pattern as? Pattern.Monthly)?.day ?: RecurrenceState.DefaultDayRecurrenceType,
    initialSelectedYearDay = (pattern as? Pattern.Yearly)?.day ?: RecurrenceState.DefaultDayRecurrenceType,
)

fun RecurrenceState.toEventRecurrenceUi(): Custom = Custom(
    interval = durationState.quantity,
    pattern = when (durationState.unit) {
        BigDurationScrollPickerUnit.Day -> Pattern.Daily
        BigDurationScrollPickerUnit.Week -> Pattern.Weekly(selectedDays.toSet())
        BigDurationScrollPickerUnit.Month -> Pattern.Monthly(selectedMonthDay.value)
        BigDurationScrollPickerUnit.Year -> Pattern.Yearly(selectedYearDay.value)
    },
    end = when (val end = selectedEnd) {
        RecurrenceStateEnd.Never -> End.Never
        RecurrenceStateEnd.AfterNumberOfTime -> End.After(selectedCoercedOccurrenceCount)
        is RecurrenceStateEnd.UntilDate -> End.OnDate(end.date)
    },
)

fun EventRecurrenceUi.toRecurrenceRule(timing: EventTiming): RecurrenceRule {
    return toSimpleRecurrence(timing.recurrenceStartDate).toRecurrenceRule(timing)
}

/** Describes this recurrence in the user's language, as it repeats an event happening at [timing]. */
suspend fun EventRecurrenceUi.toLocalizedString(timing: EventTiming): String {
    val rule = toRecurrenceRule(timing)
    return when (val bounds = timing.bounds) {
        is EventBounds.AllDay -> rule.toLocalizedString(bounds.start.atTime(0, 0))
        is EventBounds.Floating -> rule.toLocalizedString(bounds.start)
        is EventBounds.Zoned -> rule.toLocalizedString(bounds.start.wallClock, bounds.start.timeZone)
    }
}

/** [startDate] must be the event's recurrence start date (`EventTiming.recurrenceStartDate`). */
fun EventRecurrenceUi.toSimpleRecurrence(startDate: LocalDate): SimpleRecurrence =
    toCustom(startDate).toSimpleRecurrence(startDate)

/** The form's version of this recurrence, `null` when there is none or the form can't show it. */
fun UiRecurrence.toEventRecurrenceUi(): EventRecurrenceUi? = when (this) {
    UiRecurrence.None, is UiRecurrence.Unsupported -> null
    is UiRecurrence.Preset -> when (type) {
        RecurrencePreset.Daily -> Preset.EveryDay
        RecurrencePreset.Weekly -> Preset.EveryWeek
        RecurrencePreset.Monthly -> Preset.EveryMonth
        RecurrencePreset.Yearly -> Preset.EveryYear
    }
    is UiRecurrence.Custom -> Custom(
        interval = value.interval,
        pattern = when (val pattern = value.pattern) {
            RecurrencePattern.Daily -> Pattern.Daily
            is RecurrencePattern.Weekly -> Pattern.Weekly(pattern.days)
            is RecurrencePattern.Monthly -> Pattern.Monthly(pattern.mode.toDayRecurrenceType())
            is RecurrencePattern.Yearly -> Pattern.Yearly(pattern.mode.toDayRecurrenceType())
        },
        end = when (val end = value.end) {
            RecurrenceEnd.Never -> End.Never
            is RecurrenceEnd.After -> End.After(end.occurrences)
            is RecurrenceEnd.OnDate -> End.OnDate(end.date)
        },
    )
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

private fun Custom.toSimpleRecurrence(startDate: LocalDate): SimpleRecurrence = SimpleRecurrence(
    interval = interval,
    pattern = when (val pattern = pattern) {
        Pattern.Daily -> RecurrencePattern.Daily
        is Pattern.Weekly -> RecurrencePattern.Weekly(pattern.days)
        is Pattern.Monthly -> RecurrencePattern.Monthly(pattern.day.toMonthlyMode(startDate))
        is Pattern.Yearly -> RecurrencePattern.Yearly(pattern.day.toYearlyMode(startDate))
    },
    end = when (val end = end) {
        End.Never -> RecurrenceEnd.Never
        is End.After -> RecurrenceEnd.After(end.occurrences)
        is End.OnDate -> RecurrenceEnd.OnDate(end.dateFrom(startDate))
    },
)

private fun Pattern.toBigDurationScrollPickerUnit(): BigDurationScrollPickerUnit = when (this) {
    Pattern.Daily -> BigDurationScrollPickerUnit.Day
    is Pattern.Weekly -> BigDurationScrollPickerUnit.Week
    is Pattern.Monthly -> BigDurationScrollPickerUnit.Month
    is Pattern.Yearly -> BigDurationScrollPickerUnit.Year
}

private fun End.toRecurrenceStateEnd(eventStartDate: LocalDate): RecurrenceStateEnd = when (this) {
    End.Never -> RecurrenceStateEnd.Never
    is End.After -> RecurrenceStateEnd.AfterNumberOfTime
    is End.OnDate -> RecurrenceStateEnd.UntilDate(dateFrom(eventStartDate), eventStartDate)
}

/**
 * Moves the end date up to the event's start, in case the start moved past it.
 * Otherwise, the recurrence ends before it begins.
 */
private fun End.OnDate.dateFrom(eventStartDate: LocalDate): LocalDate = maxOf(date, eventStartDate)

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
