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
package com.infomaniak.calendar.manager

import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class SyncOnAccountChangesTest {

    private val timeSource = TestTimeSource()
    private val accountIds = MutableStateFlow(emptySet<AccountId>())
    private val syncRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val calls = mutableListOf<String>()

    private fun TestScope.startObserving(
        loadRange: suspend () -> Unit = { calls += "range" },
        sync: suspend () -> Unit = { calls += "sync" },
    ) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            syncOnAccountChanges(accountIds, syncRequests, timeSource, loadRange, sync)
        }
    }

    private fun accounts(vararg ids: Long) = ids.mapTo(mutableSetOf(), ::AccountId)

    @Test
    fun `nothing happens without connected accounts`() = runTest {
        startObserving()

        syncRequests.emit(Unit)

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `connected accounts at startup load the range then synchronize`() = runTest {
        accountIds.value = accounts(1)
        startObserving()

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `requests during the cooldown are dropped and the one after it is accepted`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        calls.clear()

        timeSource += 59.seconds
        syncRequests.emit(Unit)
        timeSource += 1.seconds
        syncRequests.emit(Unit)

        assertEquals(listOf("sync"), calls)
    }

    @Test
    fun `the same account ids emitted again do nothing`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        calls.clear()

        accountIds.value = accounts(1)

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `a new account bypasses the cooldown`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        calls.clear()

        accountIds.value = accounts(1, 2)

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `removing an account neither downloads nor synchronizes`() = runTest {
        accountIds.value = accounts(1, 2)
        startObserving()
        calls.clear()

        accountIds.value = accounts(1)

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `removing the last account stops synchronizations and adding one resumes them`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        calls.clear()

        accountIds.value = emptySet()
        timeSource += 60.seconds
        syncRequests.emit(Unit)
        assertEquals(emptyList<String>(), calls)

        accountIds.value = accounts(1)
        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `an account added during a synchronization waits for it then gets its own`() = runTest {
        val release = CompletableDeferred<Unit>()
        var syncCount = 0
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync${++syncCount}"
            if (syncCount == 1) release.await()
        })

        accountIds.value = accounts(1, 2)
        assertEquals(listOf("range", "sync1"), calls)
        release.complete(Unit)

        assertEquals(listOf("range", "sync1", "range", "sync2"), calls)
    }

    @Test
    fun `removing an account during a synchronization does not cancel it`() = runTest {
        val release = CompletableDeferred<Unit>()
        accountIds.value = accounts(1, 2)
        startObserving(sync = {
            calls += "sync"
            release.await()
            calls += "done"
        })

        accountIds.value = accounts(1)
        release.complete(Unit)

        assertEquals(listOf("range", "sync", "done"), calls)
    }

    @Test
    fun `removing an account keeps the cooldown running`() = runTest {
        accountIds.value = accounts(1, 2)
        startObserving()
        calls.clear()

        accountIds.value = accounts(1)
        syncRequests.emit(Unit)

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `a new account restarts the cooldown`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        timeSource += 59.seconds
        accountIds.value = accounts(1, 2)
        calls.clear()

        timeSource += 59.seconds
        syncRequests.emit(Unit)

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `a request during a synchronization is not synchronized again afterwards`() = runTest {
        val release = CompletableDeferred<Unit>()
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync"
            release.await()
        })

        syncRequests.emit(Unit)
        release.complete(Unit)

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `a request buffered during a long synchronization is dropped`() = runTest {
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync"
            syncRequests.tryEmit(Unit)
            timeSource += 120.seconds
        })

        testScheduler.runCurrent()

        assertEquals(listOf("sync"), calls.filterNot { it == "range" })
    }

    @Test
    fun `queued account addition is ignored when all accounts disconnect`() = runTest {
        val release = CompletableDeferred<Unit>()
        var syncCount = 0
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync${++syncCount}"
            if (syncCount == 1) release.await()
        })

        accountIds.value = accounts(1, 2)
        testScheduler.runCurrent()
        accountIds.value = emptySet()
        testScheduler.runCurrent()
        release.complete(Unit)
        testScheduler.runCurrent()

        assertEquals(listOf("range", "sync1"), calls)
    }

    @Test
    fun `queued account addition is ignored when the added account disconnects`() = runTest {
        val release = CompletableDeferred<Unit>()
        var syncCount = 0
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync${++syncCount}"
            if (syncCount == 1) release.await()
        })

        accountIds.value = accounts(1, 2)
        testScheduler.runCurrent()
        accountIds.value = accounts(1)
        testScheduler.runCurrent()
        release.complete(Unit)
        testScheduler.runCurrent()

        assertEquals(listOf("range", "sync1"), calls)
    }

    @Test
    fun `queued account addition is processed when one added account remains connected`() = runTest {
        val release = CompletableDeferred<Unit>()
        var syncCount = 0
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync${++syncCount}"
            if (syncCount == 1) release.await()
        })

        accountIds.value = accounts(1, 2, 3)
        testScheduler.runCurrent()
        accountIds.value = accounts(1, 3)
        testScheduler.runCurrent()
        release.complete(Unit)
        testScheduler.runCurrent()

        assertEquals(listOf("range", "sync1", "range", "sync2"), calls)
    }

    @Test
    fun `discarded account addition does not restart the cooldown`() = runTest {
        val release = CompletableDeferred<Unit>()
        var syncCount = 0
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync${++syncCount}"
            if (syncCount == 1) release.await()
        })

        accountIds.value = accounts(1, 2)
        testScheduler.runCurrent()
        accountIds.value = accounts(1)
        testScheduler.runCurrent()
        release.complete(Unit)
        testScheduler.runCurrent()
        assertEquals(listOf("range", "sync1"), calls)
        calls.clear()

        timeSource += 59.seconds
        syncRequests.emit(Unit)
        testScheduler.runCurrent()
        assertEquals(emptyList<String>(), calls)

        timeSource += 1.seconds
        syncRequests.emit(Unit)
        testScheduler.runCurrent()
        assertEquals(listOf("sync2"), calls)
    }

    @Test
    fun `cancelling the scope during a synchronization leaves nothing locked`() = runTest {
        accountIds.value = accounts(1)
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        scope.launch {
            syncOnAccountChanges(accountIds, syncRequests, timeSource, loadRange = {}, sync = { awaitCancellationAndRecord() })
        }

        scope.cancel()

        assertEquals(listOf("cancelled"), calls)
        startObserving()
        assertEquals(listOf("cancelled", "range", "sync"), calls)
    }

    private suspend fun awaitCancellationAndRecord() {
        try {
            awaitCancellation()
        } finally {
            calls += "cancelled"
        }
    }
}
