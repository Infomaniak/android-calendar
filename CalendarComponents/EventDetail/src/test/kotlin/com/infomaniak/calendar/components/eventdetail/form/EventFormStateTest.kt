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

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.graphics.Color
import com.infomaniak.calendar.components.eventdetail.models.EventDetailCalendar
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventFormStateTest {

    private fun calendar(id: String) = EventDetailCalendar(id, name = id, color = Color.Blue, organizerAttendeeUi = null)

    private fun formState() = EventFormState.default(
        calendar = calendar("first"),
        start = LocalDateTime(2026, 12, 30, 10, 0),
        end = LocalDateTime(2026, 12, 30, 11, 0),
        timeZone = TimeZone.UTC,
        calendars = emptyList(),
        recurrenceFormatter = { _, _ -> "" },
    )

    private fun EventFormState.typeKMeetUrl(url: String) {
        setKMeetUrl("")
        (kMeetUrlState as KMeetUrlState.Filled).textFieldState.setTextAndPlaceCursorAtEnd(url)
    }

    @Test
    fun withoutKMeetUrl_isValidWithoutCheck() = with(formState()) {
        typeKMeetUrl("  ")

        assertNull(kMeetUrlToCheck)
        assertTrue(isValid())
        assertFalse(isKMeetUrlInvalid)
    }

    @Test
    fun kMeetUrl_isNotValidUntilChecked() = with(formState()) {
        typeKMeetUrl(" https://kmeet.infomaniak.com/room ")
        val check = kMeetUrlToCheck!!

        assertEquals(KMeetUrlCheck(calendarId = "first", url = "https://kmeet.infomaniak.com/room"), check)
        assertFalse(isValid())
        assertFalse(isKMeetUrlInvalid)

        setKMeetUrlValidity(check, isValid = true)
        assertTrue(isValid())
    }

    @Test
    fun invalidKMeetUrl_isShownAsInvalid() = with(formState()) {
        typeKMeetUrl("https://meet.example.com/room")
        setKMeetUrlValidity(kMeetUrlToCheck!!, isValid = false)

        assertFalse(isValid())
        assertTrue(isKMeetUrlInvalid)
    }

    @Test
    fun checkedKMeetUrl_isCheckedAgainOnceEditedOrInAnotherCalendar() = with(formState()) {
        typeKMeetUrl("https://kmeet.infomaniak.com/room")
        setKMeetUrlValidity(kMeetUrlToCheck!!, isValid = false)

        typeKMeetUrl("https://kmeet.infomaniak.com/other")
        assertFalse(isKMeetUrlInvalid)
        setKMeetUrlValidity(kMeetUrlToCheck!!, isValid = true)
        assertTrue(isValid())

        selectCalendar(calendar("second"))
        assertEquals("second", kMeetUrlToCheck?.calendarId)
        assertFalse(isValid())
    }
}
