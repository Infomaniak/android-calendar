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

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DateTimeFormatterTest {
    @Before
    fun setUp() {
        Locale.setDefault(Locale.US)
    }

    @Test
    fun `timed event details show the full date and optional offset`() {
        val dateTime = LocalDateTime.parse("2026-05-20T08:00")
        fun format(offset: UtcOffset? = null) = dateTime.formatEventDateTime(Locale.US, true, offset, LocalDate(2027, 1, 1))

        assertEquals("Wednesday, May 20, 2026, 08:00", format())
        assertEquals("Wednesday, May 20, 2026, 08:00 (GMT+2)", format(offset = UtcOffset(hours = 2)))
    }

    @Test
    fun `all day details show the year only when the other date is in another year`() {
        val dateTime = LocalDateTime.parse("2026-05-20T00:00")
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            val crossYear = dateTime.formatEventDateTime(isAllDay = true, otherDate = LocalDate(2027, 1, 1))
            assertEquals("Wednesday, May 20, 2026, All day", crossYear)
            assertEquals("Wednesday, May 20, All day", dateTime.formatEventDateTime(isAllDay = true))
        }
    }

    @Test
    @Config(qualifiers = "fi")
    fun `Finnish event details use a comma for both all day and timed events`() {
        val dateTime = LocalDateTime.parse("2026-05-20T08:00")
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            val allDay = dateTime.formatEventDateTime(isAllDay = true)
            assertEquals("Keskiviikko 20. toukokuuta, Koko päivä", allDay)
        }
        val timed = dateTime.formatEventDateTime(Locale.forLanguageTag("fi"), true, null, LocalDate(2026, 5, 21))
        assertEquals("Keskiviikko 20. toukokuuta, 08:00", timed)
    }

    @Test
    fun `formatShortNumericDate omits year when it matches current year`() {
        val date = LocalDate(2026, 5, 20)

        assertEquals("5/20", date.formatShortNumericDate(Locale.US, 2026))
    }

    @Test
    fun `formatShortNumericDate includes year when it differs from current year`() {
        val date = LocalDate(2027, 5, 20)

        assertEquals("5/20/2027", date.formatShortNumericDate(Locale.US, 2026))
    }

    @Test
    fun `formatShortDateWithDayName includes the day name and the month`() {
        val date = LocalDate(2026, 12, 23)

        assertEquals("Wed, Dec 23", date.formatShortDateWithDayName(Locale.US))
        assertEquals("Mer. 23 déc.", date.formatShortDateWithDayName(Locale.FRANCE))
    }

    @Test
    fun `widget day headers retain their fixed layout in each locale`() {
        val date = LocalDate(2026, 12, 23)

        assertEquals("Wednesday 23", date.formatWidgetDay(Locale.US))
        assertEquals("Wed 23", date.formatWidgetShortDay(Locale.US))
        assertEquals("Mercredi 23", date.formatWidgetDay(Locale.FRANCE))
        assertEquals("Mer. 23", date.formatWidgetShortDay(Locale.FRANCE))
    }

    @Test
    fun `formatDateTime renders the local date and time for a date this year`() {
        val instant = Instant.parse("2026-05-20T06:00:00Z")
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        activity.setContent {
            val formatted = instant.formatDateTime(
                timeZone = TimeZone.of("Europe/Paris"),
                currentYear = 2026,
            )
            assertEquals("5/20, 08:00 AM", formatted)
        }
    }

    @Test
    fun `formatDateTime renders the local date and time for a date next year`() {
        val instant = Instant.parse("2027-05-20T06:00:00Z")
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        activity.setContent {
            val formatted = instant.formatDateTime(
                timeZone = TimeZone.of("Europe/Paris"),
                currentYear = 2026,
            )
            assertEquals("5/20/2027, 08:00 AM", formatted)
        }
    }
}
