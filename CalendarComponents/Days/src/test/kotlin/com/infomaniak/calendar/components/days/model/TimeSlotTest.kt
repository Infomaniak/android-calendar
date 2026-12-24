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
package com.infomaniak.calendar.components.days.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeSlotTest {

    private val date = LocalDate(2026, 12, 31)

    @Test
    fun `a slot within the day stays on its date`() {
        val expected = TimeSlot(LocalDateTime(2026, 12, 31, 8, 0), LocalDateTime(2026, 12, 31, 9, 15))
        assertEquals(expected, date.timeSlot(startMinute = 8 * 60, endMinute = 9 * 60 + 15))
    }

    @Test
    fun `a slot ending at midnight ends on the next day`() {
        val expected = TimeSlot(LocalDateTime(2026, 12, 31, 23, 0), LocalDateTime(2027, 1, 1, 0, 0))
        assertEquals(expected, date.timeSlot(startMinute = 23 * 60, endMinute = 24 * 60))
    }

    @Test
    fun `a slot passing midnight runs into the next day`() {
        val expected = TimeSlot(LocalDateTime(2026, 12, 31, 23, 45), LocalDateTime(2027, 1, 1, 0, 45))
        assertEquals(expected, date.timeSlot(startMinute = 23 * 60 + 45, endMinute = 24 * 60 + 45))
    }
}
