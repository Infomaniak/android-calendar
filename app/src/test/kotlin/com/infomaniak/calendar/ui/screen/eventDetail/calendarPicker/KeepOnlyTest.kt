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
package com.infomaniak.calendar.ui.screen.eventDetail.calendarPicker

import com.infomaniak.calendar.ui.model.CalendarSectionUi
import com.infomaniak.calendar.ui.model.CalendarUi
import com.infomaniak.calendar.ui.model.UserCalendarsUi
import com.infomaniak.calendar.utils.toCalendarColorsUi
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.auth.models.user.preferences.OrganizationPreference
import com.infomaniak.core.auth.models.user.preferences.Preferences
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarColors
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import org.junit.Assert.assertEquals
import org.junit.Test

class KeepOnlyTest {

    private val john = user(1)
    private val jane = user(2)

    private val usersCalendars = listOf(
        UserCalendarsUi(
            user = john,
            sections = listOf(
                section("1/1", calendar("private"), calendar("readOnly")),
                section("1/null", calendar("holidays")),
            ),
        ),
        UserCalendarsUi(user = jane, sections = listOf(section("2/2", calendar("team")))),
    )

    @Test
    fun `keeps only the given calendars, dropping emptied sections and accounts`() {
        val expected = listOf(UserCalendarsUi(user = john, sections = listOf(section("1/1", calendar("private")))))

        assertEquals(expected, usersCalendars.keepOnly(setOf("private")))
    }

    @Test
    fun `keeps everything when every calendar is given`() {
        assertEquals(usersCalendars, usersCalendars.keepOnly(setOf("private", "readOnly", "holidays", "team")))
    }

    private fun section(key: String, vararg calendars: CalendarUi) = CalendarSectionUi(key, key, calendars.toList())

    private fun calendar(url: String) = CalendarUi(
        id = CalendarId(url),
        accountId = AccountId(1),
        displayName = url,
        colors = CalendarColors.from(0xFF2196F3.toInt()).toCalendarColorsUi(),
        isVisible = true,
    )

    private fun user(id: Int) = User(
        id = id,
        displayName = "User $id",
        firstname = "User",
        lastname = "$id",
        email = "user$id@ik.me",
        avatar = null,
        login = "user$id",
        isStaff = false,
        preferences = Preferences(organizationPreference = OrganizationPreference(currentOrganizationId = 1)),
    )
}
