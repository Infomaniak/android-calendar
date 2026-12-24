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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class SyncOnAccountChangesTest {

    private val timeSource = TestTimeSource()
    private val accountIds = MutableStateFlow(emptySet<AccountId>())
    private val syncRequests = Channel<Unit>(Channel.CONFLATED)
    private val calls = mutableListOf<String>()

    private fun TestScope.startObserving(
        initialAccountIds: Set<AccountId> = accountIds.value,
        loadRange: suspend () -> Unit = { calls += "range" },
        sync: suspend () -> Unit = { calls += "sync" },
    ) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            syncOnAccountChanges(
                initialAccountIds = initialAccountIds,
                accountIds = accountIds,
                syncRequests = syncRequests.receiveAsFlow(),
                timeSource = timeSource,
                loadRange = loadRange,
                sync = sync,
            )
        }
    }

    private fun accounts(vararg ids: Long) = ids.mapTo(mutableSetOf(), ::AccountId)

    private fun sendForeground() {
        syncRequests.trySend(Unit)
    }

    @Test
    fun `nothing happens without connected accounts`() = runTest {
        startObserving()

        sendForeground()

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `restored accounts do not trigger work until the first foreground request`() = runTest {
        accountIds.value = accounts(1)
        startObserving()

        assertEquals(emptyList<String>(), calls)

        sendForeground()

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `initial foreground downloads the range before synchronizing`() = runTest {
        accountIds.value = accounts(1)
        startObserving()

        assertEquals(emptyList<String>(), calls)
        sendForeground()
        assertEquals(listOf("range", "sync"), calls)

        calls.clear()
        timeSource += 60.seconds
        sendForeground()

        assertEquals(listOf("sync"), calls)
    }

    @Test
    fun `a new account range completes restored-date waiting without another foreground`() = runTest {
        val rangeDate = LocalDate(2026, 12, 22)
        val firstRangeDate = CompletableDeferred<LocalDate>()
        var restoredRangeDate: LocalDate? = null
        accountIds.value = accounts(1)
        startObserving(
            initialAccountIds = accounts(1),
            loadRange = {
                calls += "range"
                firstRangeDate.complete(rangeDate)
            },
        )

        accountIds.value = accounts(1, 2)

        assertEquals(listOf("range", "sync"), calls)
        loadRestoredRangeIfNotAlreadyLoaded(firstRangeDate, rangeDate) { restoredRangeDate = it }

        assertEquals(null, restoredRangeDate)
    }

    @Test
    fun `restored range is skipped when the first range already loaded that month`() = runTest {
        val restoredDate = LocalDate(2026, 12, 22)
        val firstRangeDate = CompletableDeferred<LocalDate>()
        var loadedDate: LocalDate? = null
        val restoration = backgroundScope.launch {
            loadRestoredRangeIfNotAlreadyLoaded(firstRangeDate, restoredDate) {
                loadedDate = it
            }
        }

        assertEquals(false, restoration.isCompleted)
        firstRangeDate.complete(LocalDate(2026, 12, 21))
        restoration.join()

        assertEquals(null, loadedDate)
    }

    @Test
    fun `restored range loads when it differs from the first range date`() = runTest {
        val restoredDate = LocalDate(2026, 12, 22)
        val firstRangeDate = CompletableDeferred<LocalDate>()
        var loadedDate: LocalDate? = null
        val restoration = backgroundScope.launch {
            loadRestoredRangeIfNotAlreadyLoaded(firstRangeDate, restoredDate) {
                loadedDate = it
            }
        }

        firstRangeDate.complete(LocalDate(2026, 11, 22))
        restoration.join()

        assertEquals(restoredDate, loadedDate)
    }

    @Test
    fun `cancellation while waiting for the first range date is prompt`() = runTest {
        val firstRangeDate = CompletableDeferred<LocalDate>()
        val restoration = backgroundScope.launch {
            loadRestoredRangeIfNotAlreadyLoaded(firstRangeDate, LocalDate(2026, 12, 22)) {}
        }

        restoration.cancel()
        restoration.join()

        assertEquals(true, restoration.isCancelled)
    }

    @Test
    fun `foreground request buffered before observation is handled`() = runTest {
        accountIds.value = accounts(1)
        sendForeground()
        startObserving()

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `foreground requests buffered before observation are conflated`() = runTest {
        accountIds.value = accounts(1)
        sendForeground()
        sendForeground()
        startObserving()

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `a foreground without accounts does not consume the initial foreground`() = runTest {
        startObserving()
        sendForeground()
        accountIds.value = accounts(1)

        assertEquals(listOf("range", "sync"), calls)
        calls.clear()
        sendForeground()

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `an addition between the restored baseline and observation is synchronized`() = runTest {
        accountIds.value = accounts(1, 2)
        startObserving(initialAccountIds = accounts(1))

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `removing all accounts before the first account snapshot causes no work`() = runTest {
        startObserving(initialAccountIds = accounts(1))
        accountIds.value = emptySet()
        sendForeground()

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `a buffered request waits for the first account snapshot`() = runTest {
        val firstSnapshot = CompletableDeferred<Set<AccountId>>()
        val delayedAccountIds = flow { emit(firstSnapshot.await()) }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            syncOnAccountChanges(
                initialAccountIds = accounts(1),
                accountIds = delayedAccountIds,
                syncRequests = syncRequests.receiveAsFlow(),
                timeSource = timeSource,
                loadRange = { calls += "range" },
                sync = { calls += "sync" },
            )
        }

        sendForeground()
        assertEquals(emptyList<String>(), calls)
        firstSnapshot.complete(accounts(1))

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `a buffered request is revalidated against account removal before the first snapshot`() = runTest {
        val firstSnapshot = CompletableDeferred<Set<AccountId>>()
        val secondSnapshot = CompletableDeferred<Set<AccountId>>()
        val delayedAccountIds = flow {
            emit(firstSnapshot.await())
            emit(secondSnapshot.await())
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            syncOnAccountChanges(
                initialAccountIds = accounts(1),
                accountIds = delayedAccountIds,
                syncRequests = syncRequests.receiveAsFlow(),
                timeSource = timeSource,
                loadRange = { calls += "range" },
                sync = { calls += "sync" },
            )
        }

        sendForeground()
        firstSnapshot.complete(emptySet())
        assertEquals(emptyList<String>(), calls)

        secondSnapshot.complete(accounts(1))
        assertEquals(listOf("range", "sync"), calls)
        calls.clear()
        sendForeground()

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `cancellation while waiting for the first account snapshot is prompt`() = runTest {
        val waitingAccountIds = MutableStateFlow<Set<AccountId>?>(null)
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val job = scope.launch {
            syncOnAccountChanges(
                initialAccountIds = emptySet(),
                accountIds = waitingAccountIds.filterNotNull(),
                syncRequests = syncRequests.receiveAsFlow(),
                timeSource = timeSource,
                loadRange = { calls += "range" },
                sync = { calls += "sync" },
            )
        }

        sendForeground()
        job.cancel()
        job.join()

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `requests during the cooldown are dropped and the one after it is accepted`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        sendForeground()
        calls.clear()

        timeSource += 59.seconds
        sendForeground()
        timeSource += 1.seconds
        sendForeground()

        assertEquals(listOf("sync"), calls)
    }

    @Test
    fun `the same account ids emitted again do nothing`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        sendForeground()
        calls.clear()

        accountIds.value = accounts(1)

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `a new account bypasses the cooldown`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        sendForeground()
        calls.clear()

        accountIds.value = accounts(1, 2)

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `the first foreground bypasses the cooldown after a new account`() = runTest {
        startObserving()
        accountIds.value = accounts(1)
        timeSource += 59.seconds
        calls.clear()

        sendForeground()

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `removing an account neither downloads nor synchronizes`() = runTest {
        accountIds.value = accounts(1, 2)
        startObserving()
        sendForeground()
        calls.clear()

        accountIds.value = accounts(1)

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `removing the last account stops synchronizations and adding one resumes them`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        sendForeground()
        calls.clear()

        accountIds.value = emptySet()
        timeSource += 60.seconds
        sendForeground()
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
        sendForeground()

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
        sendForeground()

        accountIds.value = accounts(1)
        release.complete(Unit)

        assertEquals(listOf("range", "sync", "done"), calls)
    }

    @Test
    fun `removing an account keeps the cooldown running`() = runTest {
        accountIds.value = accounts(1, 2)
        startObserving()
        sendForeground()
        calls.clear()

        accountIds.value = accounts(1)
        sendForeground()

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `a new account restarts the cooldown`() = runTest {
        accountIds.value = accounts(1)
        startObserving()
        sendForeground()
        timeSource += 59.seconds
        accountIds.value = accounts(1, 2)
        calls.clear()

        timeSource += 59.seconds
        sendForeground()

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

        sendForeground()
        sendForeground()
        release.complete(Unit)

        assertEquals(listOf("range", "sync"), calls)
    }

    @Test
    fun `a request buffered during a long synchronization is dropped`() = runTest {
        accountIds.value = accounts(1)
        startObserving(sync = {
            calls += "sync"
            sendForeground()
            timeSource += 120.seconds
        })
        sendForeground()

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
        sendForeground()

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
        sendForeground()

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
        sendForeground()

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
        sendForeground()

        accountIds.value = accounts(1, 2)
        testScheduler.runCurrent()
        accountIds.value = accounts(1)
        testScheduler.runCurrent()
        release.complete(Unit)
        testScheduler.runCurrent()
        assertEquals(listOf("range", "sync1"), calls)
        calls.clear()

        timeSource += 59.seconds
        sendForeground()
        testScheduler.runCurrent()
        assertEquals(emptyList<String>(), calls)

        timeSource += 1.seconds
        sendForeground()
        testScheduler.runCurrent()
        assertEquals(listOf("sync2"), calls)
    }

    @Test
    fun `cancelling the scope during a synchronization leaves nothing locked`() = runTest {
        accountIds.value = accounts(1)
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        scope.launch {
            syncOnAccountChanges(
                initialAccountIds = accountIds.value,
                accountIds = accountIds,
                syncRequests = syncRequests.receiveAsFlow(),
                timeSource = timeSource,
                loadRange = {},
                sync = { awaitCancellationAndRecord() },
            )
        }

        sendForeground()
        scope.cancel()

        assertEquals(listOf("cancelled"), calls)
        startObserving()
        sendForeground()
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
