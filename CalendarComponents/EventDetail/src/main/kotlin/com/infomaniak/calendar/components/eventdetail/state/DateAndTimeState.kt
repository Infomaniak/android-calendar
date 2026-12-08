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
package com.infomaniak.calendar.components.eventdetail.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.infomaniak.core.common.utils.today
import com.infomaniak.scrollpicker.timepicker.TimeScrollPickerState
import com.infomaniak.scrollpicker.timepicker.rememberTimeScrollPickerState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toKotlinLocalDateTime
import kotlinx.datetime.toLocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

@Stable
data class DateAndTimeState(
    val start: Entry,
    val end: Entry,
    val hasEndEverBeenTouched: MutableState<Boolean>,
) {
    fun Entry.pickDate(date: LocalDate) = edit { this.date = date }

    fun Entry.pickTimeZone(timeZone: TimeZone) = edit {
        val isEditingStart = this == start
        if (isEditingStart) {
            val areEntriesSynced = start.timeZone == end.timeZone
            if (areEntriesSynced) end.timeZone = timeZone
            start.timeZone = timeZone
        } else {
            end.timeZone = timeZone
        }
    }

    /**
     * Applies [change], then corrects the other values. A time session passes the [sessionRange] it began with, so the rows its
     * wheel passes don't shrink the interval, otherwise the other entry is only moved if the edited one went past it.
     */
    // TODO: This interval displacement doesn't work if the user is setting an all day event and the time component of
    //  both entries are at 0:00 and the range comprises a day of 23 or 25 hours.
    //  Adapt the interval computation to take into account days 23 or 25 hours. Changing the date, should not change the time.
    internal fun Entry.edit(sessionRange: Pair<Instant, Instant>? = null, change: () -> Unit) {
        val (initialStart, initialEnd) = sessionRange ?: (start.instant to end.instant)
        val initialInterval = initialEnd - initialStart

        change()

        val isEditingStart = this == start
        if (isEditingStart.not()) hasEndEverBeenTouched.value = true

        // Read after [change], so a plain edit is compared with the other entry's new value (a time zone moves both)
        applyCorrections(isEditingStart, initialInterval, bounds = sessionRange ?: (start.instant to end.instant))
    }

    /**
     * Single place adjusting the other values after the user picked a new one, once the edited entry went past the other's
     * [bounds].
     */
    private fun applyCorrections(isEditingStart: Boolean, initialInterval: Duration, bounds: Pair<Instant, Instant>) {
        val (startBound, endBound) = bounds
        if (isEditingStart) {
            when {
                hasEndEverBeenTouched.value.not() -> end.instant = start.instant + initialInterval
                // Only pushes the end forward, so it stays put when the start is scrolled back again
                start.instant > endBound -> end.instant = maxOf(end.instant, start.instant + initialInterval)
            }
        } else {
            // Only pushes the start back, so it stays put when the end is scrolled forward again
            if (end.instant < startBound) start.instant = minOf(start.instant, end.instant - initialInterval)
        }
    }

    @Stable
    class Entry(
        date: MutableState<LocalDate>,
        internal val timeState: TimeScrollPickerState,
        timeZone: MutableState<TimeZone>,
    ) {
        var date by date
            internal set

        var time by timeState::time
            internal set

        var timeZone by timeZone
            internal set

        internal var instant: Instant
            get() = date.atTime(time).toInstant(timeZone)
            set(value) {
                val dateTime = value.toLocalDateTime(timeZone)
                date = dateTime.date
                time = dateTime.time
            }
    }

    companion object {
        /**
         * Dummy instance just to have something non-null to compute layout sizes on
         */
        val Dummy = DateAndTimeState(
            start = Entry(
                date = mutableStateOf(LocalDate(2000, 12, 31)),
                timeState = TimeScrollPickerState(LocalTime(11, 0)),
                timeZone = mutableStateOf(TimeZone.UTC),
            ),
            end = Entry(
                date = mutableStateOf(LocalDate(2000, 12, 31)),
                timeState = TimeScrollPickerState(LocalTime(11, 0)),
                timeZone = mutableStateOf(TimeZone.UTC),
            ),
            hasEndEverBeenTouched = mutableStateOf(false),
        )
    }
}

/**
 * Used when editing an existing event. It takes exactly all the data as provided in input.
 */
@Composable
fun rememberDateAndTimeState(
    startDate: LocalDate,
    startTime: LocalTime,
    startTimeZone: TimeZone,
    endDate: LocalDate,
    endTime: LocalTime,
    endTimeZone: TimeZone,
): DateAndTimeState {
    val start = DateAndTimeState.Entry(
        date = rememberSaveable { mutableStateOf(startDate) },
        timeState = rememberTimeScrollPickerState(startTime),
        timeZone = rememberSaveable(stateSaver = TimeZoneSaver) { mutableStateOf(startTimeZone) },
    )

    val end = DateAndTimeState.Entry(
        date = rememberSaveable { mutableStateOf(endDate) },
        timeState = rememberTimeScrollPickerState(endTime),
        timeZone = rememberSaveable(stateSaver = TimeZoneSaver) { mutableStateOf(endTimeZone) },
    )

    val hasEndEverBeenTouched = rememberSaveable { mutableStateOf(false) }

    return remember { DateAndTimeState(start = start, end = end, hasEndEverBeenTouched = hasEndEverBeenTouched) }
}

/**
 * Used when creating a new event. It will dynamically compute the right dates to use based on the inputs.
 */
@Composable
fun rememberDateAndTimeState(
    defaultEventDuration: Duration,
    timeZone: TimeZone,
    date: LocalDate = Clock.today(timeZone),
): DateAndTimeState {
    val (start, end) = computeDefaultValues(date, timeZone, defaultEventDuration)

    return rememberDateAndTimeState(
        startDate = start.date,
        startTime = start.time,
        startTimeZone = timeZone,
        endDate = end.date,
        endTime = end.time,
        endTimeZone = timeZone,
    )
}

/**
 * The start and end times of a timed event replacing an all-day one: the default ones of a new event on [startDate],
 * or 8:00 and [eventDuration] later when they pass midnight.
 */
fun getDefaultTimesForAllDay(
    startDate: LocalDate,
    timeZone: TimeZone,
    eventDuration: Duration,
): Pair<LocalTime, LocalTime> {
    val (defaultStart, defaultEnd) = computeDefaultValues(startDate, timeZone, eventDuration)
    val passesMidnight = defaultStart.date != startDate || defaultEnd.date != defaultStart.date

    val (start, end) = if (passesMidnight) startDate.atEightInTheMorning(timeZone, eventDuration) else defaultStart to defaultEnd
    return start.time to end.time
}

/**
 * Computes default start and end values for a new event.
 *
 * The start is the next full hour if the date is today, and the end is [eventDuration] after the start.
 * Otherwise, the start is 8:00 AM on the given date, and the end is [eventDuration] after the start.
 */
internal fun computeDefaultValues(
    date: LocalDate,
    timeZone: TimeZone,
    eventDuration: Duration,
): Pair<LocalDateTime, LocalDateTime> {
    val isToday = date == Clock.today(timeZone)

    val (start, end) = if (isToday) {
        Clock.System.now().nextWholeHour(timeZone, eventDuration)
    } else {
        date.atEightInTheMorning(timeZone, eventDuration)
    }

    return start to end
}

private fun Instant.nextWholeHour(timeZone: TimeZone, eventDuration: Duration): Pair<LocalDateTime, LocalDateTime> {
    val nowJavaDateTime = toLocalDateTime(timeZone).toJavaLocalDateTime()
    val startJava = nowJavaDateTime.truncatedTo(ChronoUnit.HOURS).plusHours(1)

    val start = startJava.toKotlinLocalDateTime()
    val end = start.toInstant(timeZone).plus(eventDuration).toLocalDateTime(timeZone)

    return start to end
}

private fun LocalDate.atEightInTheMorning(timeZone: TimeZone, eventDuration: Duration): Pair<LocalDateTime, LocalDateTime> {
    val start = atTime(8, 0)
    val end = start.toInstant(timeZone).plus(eventDuration).toLocalDateTime(timeZone)

    return start to end
}

internal val TimeZoneSaver = Saver<TimeZone, String>(
    save = { it.id },
    restore = { TimeZone.of(it) },
)
