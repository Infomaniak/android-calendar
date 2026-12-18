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
package com.infomaniak.calendar.ui.screen.eventDetail.form

import androidx.compose.ui.graphics.Color
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.models.EventDetailTiming
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailUi
import com.infomaniak.calendar.ui.screen.eventDetail.model.EventCreationCalendars
import com.infomaniak.calendar.utils.bounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class FromInitializerTimeBoundsTest {

    @Test
    fun editingAllDayEvents_preservesTheInclusiveLastDay() {
        val start = LocalDate(2026, 12, 17)
        for (end in listOf(start, LocalDate(2026, 12, 19))) {
            val event = previewEventDetailUi.copy(
                isAllDay = true,
                start = EventDetailTiming.Floating(start.atTime(0, 0)),
                end = EventDetailTiming.Floating(end.atTime(0, 0)),
            )
            val form = FormInitializer.editForm(event, TimeZone.UTC, 1.hours)

            assertEquals(EventBounds.AllDay(start = start, endInclusive = end), form.bounds())
        }
    }

    @Test
    fun shiftedCrossTimeZoneEvent_preservesDurationWhenItOverlaps() {
        val bounds = TimeBounds(
            start = LocalDateTime(2026, 3, 15, 9, 0),
            endDate = LocalDate(2026, 3, 15),
            endTime = LocalTime(14, 30),
            startTimeZone = TimeZone.of("America/New_York"),
            endTimeZone = TimeZone.of("Europe/Paris"),
            duration = 30.minutes,
            isAllDay = false,
        )

        val shifted = bounds.shiftedTo(LocalDate(2026, 1, 15))

        assertTrue(shifted.overlapDueToDst())
        assertEquals(LocalTime(15, 30), shifted.preserveDuration().endTime)
    }

    @Test
    fun shiftedEventAcrossDst_keepsItsWallClockTimesWhenItDoesNotOverlap() {
        val bounds = TimeBounds(
            start = LocalDateTime(2026, 1, 5, 9, 0),
            endDate = LocalDate(2026, 1, 7),
            endTime = LocalTime(9, 0),
            startTimeZone = TimeZone.of("America/New_York"),
            endTimeZone = TimeZone.of("America/New_York"),
            duration = 48.hours,
            isAllDay = false,
        )

        val shifted = bounds.shiftedTo(LocalDate(2026, 3, 7))

        assertFalse(shifted.overlapDueToDst())
        assertEquals(LocalTime(9, 0), shifted.endTime)
    }

    @Test
    fun drawnRangeInDstGap_keepsItsDrawnDuration() {
        val form = timeRangeForm(start = LocalDateTime(2026, 3, 29, 2, 0), end = LocalDateTime(2026, 3, 29, 3, 0))

        assertEquals(LocalDateTime(2026, 3, 29, 2, 0), form.dateAndTimeState.start.dateTime)
        assertEquals(LocalDateTime(2026, 3, 29, 4, 0), form.dateAndTimeState.end.dateTime)
    }

    @Test
    fun drawnRangeUntilMidnight_keepsItsWallClockTimes() {
        val form = timeRangeForm(start = LocalDateTime(2026, 3, 28, 23, 0), end = LocalDateTime(2026, 3, 29, 0, 0))

        assertEquals(LocalDateTime(2026, 3, 28, 23, 0), form.dateAndTimeState.start.dateTime)
        assertEquals(LocalDateTime(2026, 3, 29, 0, 0), form.dateAndTimeState.end.dateTime)
    }

    private fun timeRangeForm(start: LocalDateTime, end: LocalDateTime) = FormInitializer.timeRangeForm(
        start = start,
        end = end,
        timeZone = TimeZone.of("Europe/Zurich"),
        creationCalendars = EventCreationCalendars(
            calendars = emptyList(),
            initialCalendar = EventDetailCalendar(id = "id", name = "name", color = Color.Red, organizerAttendeeUi = null),
        ),
    )
}
