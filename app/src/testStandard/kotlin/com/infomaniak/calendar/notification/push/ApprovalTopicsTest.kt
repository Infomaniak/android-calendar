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

import com.infomaniak.core.twofactorauth.back.notifications.TwoFactorAuthNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApprovalTopicsTest {
    @Test
    fun `disabling notifications clears the registration topic and re-enabling restores it`() {
        val enabledTopic = listOf(TwoFactorAuthNotifications.TOPIC)

        assertEquals(listOf(enabledTopic, emptyList(), enabledTopic), listOf(true, false, true).map { it.toApprovalTopics() })
    }

    @Test
    fun `a missing channel clears the topic and reports the missing channel`() {
        var reportedMissing = false

        val topics = null.toApprovalTopics { reportedMissing = true }

        assertTrue(topics.isEmpty())
        assertTrue(reportedMissing)
    }
}
