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
package com.infomaniak.calendar.utils.account

import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class StoredAccountSnapshotTest {

    @Test
    fun `credentials must initialize before restored ids publish and early additions are excluded`() = runTest {
        val snapshot = AccountUtils.StoredAccountSnapshot()
        val restoredId = AccountId(1)
        val addedId = AccountId(2)
        snapshot.recordAddition(addedId)
        var credentialsInitialized = false

        try {
            snapshot.initialize(setOf(restoredId, addedId)) {
                assertNull(snapshot.storedAccountIds.value)
                throw IOException("credentials unavailable")
            }
        } catch (_: IOException) {
            // A failed initialization must leave the baseline unpublished for a retry.
        }

        assertNull(snapshot.storedAccountIds.value)
        snapshot.initialize(setOf(restoredId, addedId)) {
            credentialsInitialized = true
            assertNull(snapshot.storedAccountIds.value)
        }

        assertEquals(true, credentialsInitialized)
        assertEquals(setOf(restoredId), snapshot.storedAccountIds.value)
    }

    @Test
    fun `successful initialization publishes an empty baseline`() = runTest {
        val snapshot = AccountUtils.StoredAccountSnapshot()

        snapshot.initialize(emptySet()) {}

        assertEquals(emptySet<AccountId>(), snapshot.storedAccountIds.value)
    }

    @Test
    fun `published restored baseline does not follow later account changes`() = runTest {
        val snapshot = AccountUtils.StoredAccountSnapshot()
        val restoredId = AccountId(1)

        snapshot.initialize(setOf(restoredId)) {}
        snapshot.recordAddition(AccountId(2))

        assertEquals(setOf(restoredId), snapshot.storedAccountIds.value)
    }
}
