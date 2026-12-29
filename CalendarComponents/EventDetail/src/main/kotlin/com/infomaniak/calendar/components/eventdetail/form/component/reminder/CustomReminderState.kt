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
package com.infomaniak.calendar.components.eventdetail.form.component.reminder

import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPickerState
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPickerUnit
import com.infomaniak.scrollpicker.timePicker.TimeScrollPickerState
import com.infomaniak.scrollpicker.timePicker.rememberTimeScrollPickerState
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import com.infomaniak.scrollpicker.R as RPicker

private val ReminderDaysRange = 0..365
private val DefaultAllDayReminderTime = LocalTime(9, 0)

/**
 * A custom reminder being made. A timed event's reminder is a duration before its start ([TimedReminderUnit]); an all-day
 * event's is a number of days or weeks before it ([AllDayReminderUnit]), at the time of day picked in [timeState].
 */
@Stable
class CustomReminderState(
    val isAllDay: Boolean,
    val durationState: DurationScrollPickerState<ReminderUnit>,
    val timeState: TimeScrollPickerState,
    val type: MutableState<EventDetailUi.Reminder.Type>,
) {
    /** The reminder's offset from the event's start, midnight for an all-day event. */
    val offset: Duration
        get() {
            val before = -durationState.unit.duration * durationState.quantity
            return if (isAllDay) before + timeState.time.toSecondOfDay().seconds else before
        }

    fun toNotification(): EventDetailUi.Reminder {
        return EventDetailUi.Reminder(type = type.value, time = ReminderTime.Offset(offset))
    }
}

sealed interface ReminderUnit : DurationScrollPickerUnit {
    val duration: Duration
}

enum class TimedReminderUnit(
    override val duration: Duration,
    override val quantityRange: IntRange,
    @PluralsRes override val labelRes: Int,
) : ReminderUnit {
    Minutes(1.minutes, 0..360, R.plurals.unitMinutes),
    Hours(1.hours, 0..24, R.plurals.unitHours),
    Days(1.days, ReminderDaysRange, R.plurals.unitDays),
}

enum class AllDayReminderUnit(
    override val duration: Duration,
    override val quantityRange: IntRange,
    @PluralsRes override val labelRes: Int,
) : ReminderUnit {
    Days(1.days, ReminderDaysRange, R.plurals.unitDays),
    Weeks(7.days, 0..52, RPicker.plurals.unitWeeks),
}

/** @param initialType The type the reminder starts with, still changeable through [CustomReminderState.type]. */
@Composable
fun rememberCustomReminderState(
    isAllDay: Boolean,
    initialType: EventDetailUi.Reminder.Type = EventDetailUi.Reminder.Type.Push,
): CustomReminderState {
    val units: List<ReminderUnit> = if (isAllDay) AllDayReminderUnit.entries else TimedReminderUnit.entries
    val durationState = rememberSaveable(units, saver = DurationScrollPickerState.Saver(units)) {
        if (isAllDay) {
            DurationScrollPickerState(units, initialQuantity = 1, initialUnit = AllDayReminderUnit.Days)
        } else {
            DurationScrollPickerState(units, initialQuantity = 20, initialUnit = TimedReminderUnit.Minutes)
        }
    }

    return CustomReminderState(
        isAllDay = isAllDay,
        durationState = durationState,
        timeState = rememberTimeScrollPickerState(DefaultAllDayReminderTime),
        type = rememberSaveable { mutableStateOf(initialType) },
    )
}
