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
import com.infomaniak.calendar.components.eventdetail.models.EventDraft
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.multiplatform_calendar.core.domain.model.event.AlarmListEdit
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventEditData
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrence.IcalDateValue
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.Frequency
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.RecurrenceRule
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.WeekDayNum
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Saving an edit must never rewrite a series whose recurrence the user didn't touch. */
class EventDraftExtTest {

    private val zone = TimeZone.of("Europe/Paris")

    // Every Monday from Monday, January 5, 2026, its January 12 occurrence deleted
    private val weeklyOnMonday = RecurrenceRule(freq = Frequency.Weekly, byDay = listOf(WeekDayNum(dayOfWeek = DayOfWeek.MONDAY)))
    private val exDates = listOf(IcalDateValue.Zoned(LocalDateTime(2026, 1, 12, 10, 0).toInstant(zone), zone.id))
    private val storedTiming = EventTiming(
        bounds = eventBounds(false, LocalDateTime(2026, 1, 5, 10, 0), zone, LocalDateTime(2026, 1, 5, 11, 0), zone),
        recurrenceRule = weeklyOnMonday,
        exDates = exDates,
    )

    @Test
    fun untouchedRecurrence_openedOnAnOccurrenceMovedToThursday_keepsTheStoredRule() {
        // The edit data carries the occurrence's Thursday slot, from which the form reads "every Monday", not "every week"
        val onThursday = storedTiming.copy(
            bounds = eventBounds(false, LocalDateTime(2026, 1, 8, 10, 0), zone, LocalDateTime(2026, 1, 8, 11, 0), zone),
        )
        val everyMonday = EventRecurrenceUi.Custom(
            interval = 1,
            pattern = EventRecurrenceUi.Custom.Pattern.Weekly(setOf(DayOfWeek.MONDAY)),
            end = EventRecurrenceUi.Custom.End.Never,
        )

        val saved = thursdayDraft(recurrenceUi = everyMonday).savedOver(onThursday)

        assertEquals(weeklyOnMonday, saved.recurrenceRule)
        assertEquals(exDates, saved.exDates)
    }

    @Test
    fun untouchedRecurrence_withAnUnchangedStartDate_keepsTheStoredRule() {
        val mondayDraft = thursdayDraft(recurrenceUi = EventRecurrenceUi.Preset.EveryWeek)
            .copy(start = LocalDateTime(2026, 1, 5, 10, 0), end = LocalDateTime(2026, 1, 5, 11, 0))

        val saved = mondayDraft.savedOver(storedTiming)

        assertEquals(weeklyOnMonday, saved.recurrenceRule)
        assertEquals(exDates, saved.exDates)
    }

    @Test
    fun onTheDayRecurrence_withAMovedStartDate_followsTheNewDay() {
        // Every month on the 5th, its start date moved to the 8th
        val monthlyOnThe5th = storedTiming.copy(recurrenceRule = RecurrenceRule(freq = Frequency.Monthly, byMonthDay = listOf(5)))

        val saved = thursdayDraft(recurrenceUi = EventRecurrenceUi.Preset.EveryMonth).savedOver(monthlyOnThe5th)

        assertEquals(RecurrenceRule(freq = Frequency.Monthly, byMonthDay = listOf(8)), saved.recurrenceRule)
        assertEquals(exDates, saved.exDates)
    }

    @Test
    fun movedStartDate_onAnOnTheDayRecurrence_changesTheRecurrence() {
        val monthlyOnThe5th = storedTiming.copy(recurrenceRule = RecurrenceRule(freq = Frequency.Monthly, byMonthDay = listOf(5)))
        val onThe5th = thursdayDraft(recurrenceUi = EventRecurrenceUi.Preset.EveryMonth)
            .copy(start = LocalDateTime(2026, 1, 5, 10, 0), end = LocalDateTime(2026, 1, 5, 11, 0))

        assertTrue(onThe5th.isRecurrenceEqualWhenUpdatedTo(monthlyOnThe5th))
        assertFalse(thursdayDraft(recurrenceUi = EventRecurrenceUi.Preset.EveryMonth).isRecurrenceEqualWhenUpdatedTo(monthlyOnThe5th))
    }

    @Test
    fun untouchedUnsupportedRecurrence_keepsTheStoredRule() {
        // WKST isn't supported by the form, so it shows no recurrence
        val unsupported = weeklyOnMonday.copy(weekStart = DayOfWeek.SUNDAY)

        val saved = thursdayDraft(recurrenceUi = null).savedOver(storedTiming.copy(recurrenceRule = unsupported))

        assertEquals(unsupported, saved.recurrenceRule)
        assertEquals(exDates, saved.exDates)
    }

    @Test
    fun changedRecurrence_rebuildsTheRuleAndKeepsTheExceptionDates() {
        val saved = thursdayDraft(recurrenceUi = EventRecurrenceUi.Preset.EveryDay, isRecurrenceEdited = true)
            .savedOver(storedTiming)

        assertEquals(RecurrenceRule(freq = Frequency.Daily), saved.recurrenceRule)
        assertEquals(exDates, saved.exDates)
    }

    @Test
    fun removedRecurrence_removesTheRule() {
        val saved = thursdayDraft(recurrenceUi = null, isRecurrenceEdited = true).savedOver(storedTiming)

        assertNull(saved.recurrenceRule)
    }

    @Test
    fun removedRecurrence_onAnUnsupportedRule_removesTheRule() {
        // WKST isn't supported by the form, so it shows no recurrence; picking "None" must still remove it
        val unsupported = weeklyOnMonday.copy(weekStart = DayOfWeek.SUNDAY)

        val saved = thursdayDraft(recurrenceUi = null, isRecurrenceEdited = true)
            .savedOver(storedTiming.copy(recurrenceRule = unsupported))

        assertNull(saved.recurrenceRule)
    }

    @Test
    fun untouchedUnsupportedRecurrence_withAMovedStartDate_keepsTheStoredRule() {
        // Monthly on the 8th is unsupported from a start on the 5th, but the moved start reads it back: the untouched rule stays
        val monthlyOnThe8th = storedTiming.copy(recurrenceRule = RecurrenceRule(freq = Frequency.Monthly, byMonthDay = listOf(8)))

        val saved = thursdayDraft(recurrenceUi = null).savedOver(monthlyOnThe8th)

        assertEquals(monthlyOnThe8th.recurrenceRule, saved.recurrenceRule)
        assertEquals(exDates, saved.exDates)
    }

    @Test
    fun eventWithoutRecurrence_staysWithoutOne() {
        val saved = thursdayDraft(recurrenceUi = null).savedOver(storedTiming.copy(recurrenceRule = null, exDates = emptyList()))

        assertNull(saved.recurrenceRule)
    }

    private fun thursdayDraft(recurrenceUi: EventRecurrenceUi?, isRecurrenceEdited: Boolean = false) = EventDraft(
        title = "Meeting",
        color = null,
        calendarId = "1",
        isAllDay = false,
        start = LocalDateTime(2026, 1, 8, 10, 0),
        startTimeZone = zone,
        end = LocalDateTime(2026, 1, 8, 11, 0),
        endTimeZone = zone,
        recurrenceUi = recurrenceUi,
        isRecurrenceEdited = isRecurrenceEdited,
        location = null,
        attendees = emptyList(),
        initialOrganizer = null,
        kMeetUrl = null,
        description = null,
        reminders = emptyList(),
        availability = EventDetailUi.Availability.Occupied,
        classification = EventDetailUi.Classification.Private,
    )

    private fun EventDraft.savedOver(timing: EventTiming): EventTiming = runBlocking {
        val editData = EventEditData(
            title = title,
            timing = timing,
            location = null,
            description = null,
            timeBlocking = null,
            calendarId = typedCalendarId,
            eventColor = null,
            alarms = AlarmListEdit.Replace(emptyList()),
            attendees = emptyList(),
            organizer = null,
            meetRoom = null,
        )
        applyTo(editData, storedAlarms = emptyList(), defaultOrganizer = null, meetRoomOf = { error("No Meet room") }).timing
    }
}
