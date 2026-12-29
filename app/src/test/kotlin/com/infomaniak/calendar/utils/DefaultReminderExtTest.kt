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

import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.multiplatform_calendar.core.domain.model.event.alarm.AlarmAction
import com.infomaniak.multiplatform_calendar.core.domain.model.settings.DefaultReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Default reminders are offsets before the start, which the form shows as negative offsets. */
class DefaultReminderExtTest {

    @Test
    fun `default reminders map to reminders before the start`() {
        val reminder = DefaultReminder(id = null, action = AlarmAction.Email, offset = 15.minutes).toReminder()

        assertEquals(EventDetailUi.Reminder.Type.Email, reminder?.type)
        assertEquals(ReminderTime.Offset(-15.minutes), reminder?.time)
    }

    @Test
    fun `default reminders the app doesn't show are skipped`() {
        assertNull(DefaultReminder(id = null, action = AlarmAction.Audio, offset = 15.minutes).toReminder())
    }

    @Test
    fun `reminders before the start map back to default reminders`() {
        val reminder = EventDetailUi.Reminder(EventDetailUi.Reminder.Type.Push, ReminderTime.Offset(-15.minutes))

        assertEquals(DefaultReminder(id = null, action = AlarmAction.Display, offset = 15.minutes), reminder.toDefaultReminder(id = null))
    }

    @Test
    fun `reminders after the start or at a fixed time can't be default reminders`() {
        val afterStart = EventDetailUi.Reminder(EventDetailUi.Reminder.Type.Push, ReminderTime.Offset(15.minutes))
        val fixedTime = EventDetailUi.Reminder(
            EventDetailUi.Reminder.Type.Push,
            ReminderTime.Absolute(Instant.parse("2026-05-20T09:00:00Z")),
        )

        assertNull(afterStart.toDefaultReminder(id = null))
        assertNull(fixedTime.toDefaultReminder(id = null))
    }
}
