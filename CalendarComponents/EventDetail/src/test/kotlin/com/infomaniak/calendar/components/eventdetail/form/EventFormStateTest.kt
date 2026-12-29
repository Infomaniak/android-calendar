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

import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendar
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class EventFormStateTest {

    private val timed = listOf(reminder((-15).minutes), reminder((-1).hours, EventDetailUi.Reminder.Type.Email))
    private val allDay = listOf(reminder((-15).hours))

    private fun reminder(offset: Duration, type: EventDetailUi.Reminder.Type = EventDetailUi.Reminder.Type.Push) =
        EventDetailUi.Reminder(type, ReminderTime.Offset(offset))

    private fun form() = EventFormState.default(
        calendar = previewEventDetailCalendar,
        start = LocalDateTime(2026, 5, 20, 10, 0),
        end = LocalDateTime(2026, 5, 20, 11, 0),
        timeZone = TimeZone.UTC,
        calendars = emptyList(),
        recurrenceFormatter = { _, _ -> "" },
    ).apply { defaultReminders = DefaultReminders(timed, allDay) }

    private fun EventFormState.reminderContents() = reminders.map { it.type to it.time }

    private fun List<EventDetailUi.Reminder>.contents() = map { it.type to it.time }

    @Test
    fun applyDefaultReminders_replacesTheRemindersWithTheDefaultsOfTheEventKind() = with(form()) {
        reminders.add(reminder((-5).minutes))

        applyDefaultReminders()

        assertEquals(timed.contents(), reminderContents())
    }

    @Test
    fun appliedDefaultReminders_areNewReminders() = with(form()) {
        applyDefaultReminders()
        val first = reminders.toList()
        applyDefaultReminders()

        assertTrue(reminders.none { reminder -> first.any { it.uiId == reminder.uiId } })
        assertTrue(reminders.none { reminder -> timed.any { it.uiId == reminder.uiId } })
    }

    @Test
    fun switchingBetweenAllDayAndTimed_swapsToTheDefaultsOfTheNewKind() = with(form()) {
        applyDefaultReminders()

        updateIsAllDay(true)
        assertEquals(allDay.contents(), reminderContents())

        updateIsAllDay(false)
        assertEquals(timed.contents(), reminderContents())
    }

    @Test
    fun keepingTheSameKind_keepsTheReminders() = with(form()) {
        reminders.add(reminder((-5).minutes))

        updateIsAllDay(false)

        assertEquals(listOf(reminder((-5).minutes)).contents(), reminderContents())
    }
}
