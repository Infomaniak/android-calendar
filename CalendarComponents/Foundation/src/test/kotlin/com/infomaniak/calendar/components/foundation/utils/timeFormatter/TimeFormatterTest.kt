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
package com.infomaniak.calendar.components.foundation.utils.timeFormatter

import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TimeFormatterTest {

    @Test
    fun `formatCompactTime keeps the leading zero on 24 hours format`() {
        assertEquals("09:04", LocalTime(9, 4).formatCompactTime(Locale.US, use24HourFormat = true))
        assertEquals("14:04", LocalTime(14, 4).formatCompactTime(Locale.US, use24HourFormat = true))
    }

    @Test
    fun `formatCompactTime drops the leading zero and adds the period on 12 hours format`() {
        assertEquals("9:04 AM", LocalTime(9, 4).formatCompactTime(Locale.US, use24HourFormat = false))
        assertEquals("2:04 PM", LocalTime(14, 4).formatCompactTime(Locale.US, use24HourFormat = false))
    }
}
