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

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DateFormatterTest {
    @Test
    fun `full date in a sentence keeps the locale's casing and shows the year only outside the current one`() {
        val date = LocalDate(2026, 12, 21)

        assertEquals("Monday, December 21", date.formatFullDateInSentence(Locale.ENGLISH, currentYear = 2026))
        assertEquals("lundi 21 décembre", date.formatFullDateInSentence(Locale.FRENCH, currentYear = 2026))
        assertEquals("lundi 21 décembre 2026", date.formatFullDateInSentence(Locale.FRENCH, currentYear = 2027))
    }
}
