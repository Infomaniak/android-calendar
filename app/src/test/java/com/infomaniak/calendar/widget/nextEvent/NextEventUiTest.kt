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
package com.infomaniak.calendar.widget.nextEvent

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NextEventUiTest {

    @Test
    fun `an event ending at midnight ends on the day before`() {
        val event = event(start = LocalDateTime(2026, 11, 1, 23, 30), end = LocalDateTime(2026, 11, 2, 0, 0))

        assertEquals(LocalDate(2026, 11, 1), event.lastDay)
        assertFalse(event.isOnSeveralDays)
    }

    @Test
    fun `an event ending after midnight takes up the next day`() {
        val event = event(start = LocalDateTime(2026, 11, 1, 23, 30), end = LocalDateTime(2026, 11, 2, 0, 30))

        assertEquals(LocalDate(2026, 11, 2), event.lastDay)
        assertTrue(event.isOnSeveralDays)
    }

    @Test
    fun `an event ending at midnight a few days later takes up the days until then`() {
        val event = event(start = LocalDateTime(2026, 11, 1, 10, 0), end = LocalDateTime(2026, 11, 4, 0, 0))

        assertEquals(LocalDate(2026, 11, 3), event.lastDay)
        assertTrue(event.isOnSeveralDays)
    }

    private fun event(start: LocalDateTime, end: LocalDateTime) = NextEventPreviewData.event().copy(start = start, end = end)
}
