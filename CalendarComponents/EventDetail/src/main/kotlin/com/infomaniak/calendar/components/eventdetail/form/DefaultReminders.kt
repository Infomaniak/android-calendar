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
package com.infomaniak.calendar.components.eventdetail.form

import androidx.compose.runtime.Immutable
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi

/** The reminders an event gets by default, depending on whether it is all-day. */
@Immutable
data class DefaultReminders(val timed: List<EventDetailUi.Reminder>, val allDay: List<EventDetailUi.Reminder>) {
    fun of(isAllDay: Boolean): List<EventDetailUi.Reminder> = if (isAllDay) allDay else timed

    companion object {
        val None = DefaultReminders(timed = emptyList(), allDay = emptyList())
    }
}
