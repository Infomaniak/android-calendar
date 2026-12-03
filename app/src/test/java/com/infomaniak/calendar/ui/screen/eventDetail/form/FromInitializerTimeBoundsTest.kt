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

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class FromInitializerTimeBoundsTest {

    @Test
    fun shiftedCrossTimeZoneEvent_preservesDurationWhenItOverlaps() {
        val bounds = FormInitializer.TimeBounds(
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
        val bounds = FormInitializer.TimeBounds(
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
}
