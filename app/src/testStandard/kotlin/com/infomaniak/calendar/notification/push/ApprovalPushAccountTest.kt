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
package com.infomaniak.calendar.notification.push

import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.auth.models.user.preferences.OrganizationPreference
import com.infomaniak.core.auth.models.user.preferences.Preferences
import com.infomaniak.core.login.ApiToken
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApprovalPushAccountTest {
    @Test
    fun `a push for a connected account is forwarded`() {
        assertTrue(pushFor("42").isForConnectedAccount(listOf(user(id = 42))))
    }

    @Test
    fun `a push for an account removed since it was queued is ignored`() {
        assertFalse(pushFor("42").isForConnectedAccount(listOf(user(id = 7))))
        assertFalse(pushFor("42").isForConnectedAccount(emptyList()))
    }

    @Test
    fun `a push for an account whose session was cleared is ignored`() {
        assertFalse(pushFor("42").isForConnectedAccount(listOf(user(id = 42, isTemporary = true))))
    }

    @Test
    fun `a push without a valid user id is ignored`() {
        val users = listOf(user(id = 42))

        assertFalse(emptyMap<String, String>().isForConnectedAccount(users))
        assertFalse(pushFor("not-an-id").isForConnectedAccount(users))
    }

    private fun pushFor(userId: String) = mapOf("user_id" to userId)

    private fun user(id: Int, isTemporary: Boolean = false) = User(
        id = id,
        displayName = null,
        firstname = "",
        lastname = "",
        email = "",
        avatar = null,
        login = "",
        preferences = Preferences(organizationPreference = OrganizationPreference(currentOrganizationId = 0)),
        apiToken = ApiToken(accessToken = "", tokenType = "", userId = id, isTemporary = isTemporary),
    )
}
