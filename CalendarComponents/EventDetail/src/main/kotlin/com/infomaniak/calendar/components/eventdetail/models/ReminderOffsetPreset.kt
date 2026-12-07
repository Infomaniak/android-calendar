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


/** A reminder option offered when adding one, [offset] from the event's start. */
internal sealed interface ReminderPreset {
    val offset: Duration

    companion object {
        fun presetsFor(isAllDay: Boolean): List<ReminderPreset> {
            return if (isAllDay) AllDayReminderPreset.entries else TimedReminderPreset.entries
        }
    }
}

/** A timed event's reminder options, before its start. */
internal enum class TimedReminderPreset(override val offset: Duration) : ReminderPreset {
    AtStart(Duration.ZERO),
    FiveMinutesBefore((-5).minutes),
    TenMinutesBefore((-10).minutes),
    FifteenMinutesBefore((-15).minutes),
    ThirtyMinutesBefore((-30).minutes),
    OneHourBefore((-1).hours),
    OneDayBefore((-1).days),
}

/** An all-day event's reminder options, counted from its start at midnight. */
internal enum class AllDayReminderPreset(override val offset: Duration) : ReminderPreset {
    SameDayAtNine(9.hours),
    OneDayBeforeAtNine((-1).days + 9.hours),
    TwoDaysBeforeAtNine((-2).days + 9.hours),
    OneWeekBeforeAtNine((-7).days + 9.hours),
}
