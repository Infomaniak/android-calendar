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

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The reminders options offered when adding one. For a timed event it's calculated before its start, for an all-day event
 * before midnight the day of the event. */
internal enum class ReminderPreset(val offset: Duration?, val isForAllDay: Boolean) {
    None(offset = null, isForAllDay = false),
    AtStart(Duration.ZERO, isForAllDay = false),
    FiveMinutesBefore((-5).minutes, isForAllDay = false),
    TenMinutesBefore((-10).minutes, isForAllDay = false),
    FifteenMinutesBefore((-15).minutes, isForAllDay = false),
    ThirtyMinutesBefore((-30).minutes, isForAllDay = false),
    OneHourBefore((-1).hours, isForAllDay = false),
    OneDayBefore((-1).days, isForAllDay = false),

    // All day event options
    SameDayAtNine(9.hours, isForAllDay = true),
    OneDayBeforeAtNine((-1).days + 9.hours, isForAllDay = true),
    TwoDaysBeforeAtNine((-2).days + 9.hours, isForAllDay = true),
    OneWeekBeforeAtNine((-7).days + 9.hours, isForAllDay = true);

    companion object {
        fun presetsFor(isAllDay: Boolean): List<ReminderPreset> = entries.filter { it.isForAllDay == isAllDay }
    }
}
