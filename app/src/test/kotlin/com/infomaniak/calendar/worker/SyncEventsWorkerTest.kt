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
package com.infomaniak.calendar.worker

import androidx.work.NetworkType
import com.infomaniak.calendar.manager.PeriodicSyncOutcome
import com.infomaniak.calendar.manager.runPeriodicSync
import com.infomaniak.calendar.manager.syncOnAccountChanges
import com.infomaniak.calendar.utils.account.AccountUtils.RecoverableInitialization
import com.infomaniak.multiplatform_calendar.core.domain.model.exceptions.CalendarSdkException
import com.infomaniak.multiplatform_calendar.core.domain.model.sync.SyncOutcome
import com.infomaniak.multiplatform_calendar.data.remote.caldav.CaldavHttpException
import com.infomaniak.multiplatform_calendar.data.remote.caldav.RustNetworkException
import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class SyncEventsWorkerTest {

    @Test
    fun `periodic request has sync scheduling contract`() {
        val request = SyncEventsWorker.createPeriodicWorkRequest()

        assertEquals(SyncEventsWorker::class.java.name, request.workSpec.workerClassName)
        assertEquals(TimeUnit.MINUTES.toMillis(15), request.workSpec.intervalDuration)
        assertEquals(TimeUnit.MINUTES.toMillis(15), request.workSpec.initialDelay)
        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun `completed synchronization succeeds`() = runTest {
        val outcome = runPeriodicSync(
            initializeAccounts = { Result.success(Unit) },
            hasConnectedAccounts = { true },
            syncEvents = { SyncOutcome.Completed },
        )

        assertEquals(PeriodicSyncOutcome.Success, outcome)
    }

    @Test
    fun `synchronization skipped while another is running succeeds`() = runTest {
        val outcome = runPeriodicSync(
            initializeAccounts = { Result.success(Unit) },
            hasConnectedAccounts = { true },
            syncEvents = { SyncOutcome.SkippedAlreadyRunning },
        )

        assertEquals(PeriodicSyncOutcome.Success, outcome)
    }

    @Test
    fun `account initialization failure retries without synchronizing`() = runTest {
        var syncCount = 0

        val outcome = runPeriodicSync(
            initializeAccounts = { Result.failure(IOException("credentials unavailable")) },
            hasConnectedAccounts = { true },
            syncEvents = {
                syncCount++
                SyncOutcome.Completed
            },
        )

        assertEquals(PeriodicSyncOutcome.Retry, outcome)
        assertEquals(0, syncCount)
    }

    @Test
    fun `synchronization failure retries`() = runTest {
        val outcome = runPeriodicSync(
            initializeAccounts = { Result.success(Unit) },
            hasConnectedAccounts = { true },
            syncEvents = { throw CalendarSdkException(cause = IOException("network unavailable")) },
        )

        assertEquals(PeriodicSyncOutcome.Retry, outcome)
    }

    @Test
    fun `cancellation propagates from initialization and synchronization`() = runTest {
        assertCancelled {
            runPeriodicSync(
                initializeAccounts = { throw CancellationException("worker cancelled") },
                hasConnectedAccounts = { true },
                syncEvents = { SyncOutcome.Completed },
            )
        }
        assertCancelled {
            runPeriodicSync(
                initializeAccounts = { Result.failure(CancellationException("worker cancelled")) },
                hasConnectedAccounts = { true },
                syncEvents = { SyncOutcome.Completed },
            )
        }
        assertCancelled {
            runPeriodicSync(
                initializeAccounts = { Result.success(Unit) },
                hasConnectedAccounts = { true },
                syncEvents = { throw CancellationException("worker cancelled") },
            )
        }
    }

    @Test
    fun `no connected account succeeds without requesting sync`() = runTest {
        var syncCount = 0

        val outcome = runPeriodicSync(
            initializeAccounts = { Result.success(Unit) },
            hasConnectedAccounts = { false },
            syncEvents = {
                syncCount++
                SyncOutcome.Completed
            },
        )

        assertEquals(PeriodicSyncOutcome.Success, outcome)
        assertEquals(0, syncCount)
    }

    @Test
    fun `worker waits for account initialization before checking accounts`() = runTest {
        val initialization = CompletableDeferred<Result<Unit>>()
        var accountCheckStarted = false
        val worker = async {
            runPeriodicSync(
                initializeAccounts = { initialization.await() },
                hasConnectedAccounts = {
                    accountCheckStarted = true
                    true
                },
                syncEvents = { SyncOutcome.Completed },
            )
        }
        testScheduler.runCurrent()

        assertEquals(false, accountCheckStarted)
        assertEquals(false, worker.isCompleted)

        initialization.complete(Result.success(Unit))
        assertEquals(PeriodicSyncOutcome.Success, worker.await())
        assertEquals(true, accountCheckStarted)
    }

    @Test
    fun `account check transient failure retries`() = runTest {
        val outcome = runPeriodicSync(
            initializeAccounts = { Result.success(Unit) },
            hasConnectedAccounts = { throw IOException("users unavailable") },
            syncEvents = { SyncOutcome.Completed },
        )

        assertEquals(PeriodicSyncOutcome.Retry, outcome)
    }

    @Test
    fun `account check cancellation and fatal error propagate`() = runTest {
        assertCancelled {
            runPeriodicSync(
                initializeAccounts = { Result.success(Unit) },
                hasConnectedAccounts = { throw CancellationException("worker cancelled") },
                syncEvents = { SyncOutcome.Completed },
            )
        }

        val fatal = AssertionError("fatal")
        try {
            runPeriodicSync(
                initializeAccounts = { Result.success(Unit) },
                hasConnectedAccounts = { throw fatal },
                syncEvents = { SyncOutcome.Completed },
            )
            fail("Expected fatal error")
        } catch (error: AssertionError) {
            assertEquals(fatal, error)
        }
    }

    @Test
    fun `accepted synchronization waits for KMP completion`() = runTest {
        val synchronization = CompletableDeferred<SyncOutcome>()
        val worker = async {
            runPeriodicSync(
                initializeAccounts = { Result.success(Unit) },
                hasConnectedAccounts = { true },
                syncEvents = { synchronization.await() },
            )
        }
        testScheduler.runCurrent()

        assertEquals(false, worker.isCompleted)

        synchronization.complete(SyncOutcome.Completed)
        assertEquals(PeriodicSyncOutcome.Success, worker.await())
    }

    @Test
    fun `permanent authentication failure does not retry`() = runTest {
        listOf(401, 403).forEach { statusCode ->
            val outcome = runPeriodicSync(
                initializeAccounts = { Result.success(Unit) },
                hasConnectedAccounts = { true },
                syncEvents = {
                    throw CalendarSdkException(
                        cause = CaldavHttpException(statusCode, "Discover", "Unauthorized", cause = null),
                    )
                },
            )

            assertEquals(PeriodicSyncOutcome.Failure, outcome)
        }
    }

    @Test
    fun `network and server failures retry`() = runTest {
        val network = RustNetworkException(message = "offline", cause = IOException())
        val nestedNetwork = CalendarSdkException(cause = RuntimeException(network))
        val server = CaldavHttpException(
            statusCode = 503,
            operation = "Sync",
            message = "Unavailable",
            cause = null,
        )

        listOf(network, nestedNetwork, server).forEach { cause ->
            val outcome = runPeriodicSync(
                initializeAccounts = { Result.success(Unit) },
                hasConnectedAccounts = { true },
                syncEvents = { throw CalendarSdkException(cause = cause) },
            )

            assertEquals(PeriodicSyncOutcome.Retry, outcome)
        }
    }

    @Test
    fun `unknown SDK causes fail without retry`() = runTest {
        val outcome = runPeriodicSync(
            initializeAccounts = { Result.success(Unit) },
            hasConnectedAccounts = { true },
            syncEvents = { throw CalendarSdkException(cause = IllegalStateException("programming failure")) },
        )

        assertEquals(PeriodicSyncOutcome.Failure, outcome)
    }

    @Test
    fun `fatal error wrapped by SDK propagates`() = runTest {
        val fatal = AssertionError("fatal")
        val wrapped = RuntimeException("nested native wrapper", fatal)

        try {
            runPeriodicSync(
                initializeAccounts = { Result.success(Unit) },
                hasConnectedAccounts = { true },
                syncEvents = { throw CalendarSdkException(cause = wrapped) },
            )
            fail("Expected fatal error")
        } catch (error: AssertionError) {
            assertEquals(fatal, error)
        }
    }

    @Test
    fun `cancelling initialization waiter does not cancel shared retryable initialization`() = runTest {
        val initialization = RecoverableInitialization(backgroundScope)
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var startCount = 0
        val initialize: suspend () -> Result<Unit> = {
            startCount++
            started.complete(Unit)
            finish.await()
            Result.success(Unit)
        }

        val firstWaiter = async { initialization.await(initialize) }
        started.await()
        firstWaiter.cancel()
        val secondWaiter = async { initialization.await(initialize) }
        finish.complete(Unit)

        assertCancelled { firstWaiter.await() }
        assertEquals(Result.success(Unit), secondWaiter.await())
        assertEquals(1, startCount)
    }

    @Test
    fun `failed shared initialization can be retried`() = runTest {
        val initialization = RecoverableInitialization(backgroundScope)
        var attempts = 0

        val first = initialization.await {
            attempts++
            Result.failure(IOException("temporary initialization failure"))
        }
        val second = initialization.await {
            attempts++
            Result.success(Unit)
        }

        assertEquals(true, first.isFailure)
        assertEquals(Result.success(Unit), second)
        assertEquals(2, attempts)
    }

    @Test
    fun `worker initialization observes restored accounts without work until foreground`() = runTest {
        val storedAccountIds = MutableStateFlow<Set<AccountId>?>(null)
        val accountIds = MutableStateFlow(setOf(AccountId(1)))
        val syncRequests = Channel<Unit>(Channel.CONFLATED)
        val timeSource = TestTimeSource()
        val observerCalls = mutableListOf<String>()
        var periodicSyncCount = 0

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            val initialAccountIds = storedAccountIds.filterNotNull().first()
            syncOnAccountChanges(
                initialAccountIds = initialAccountIds,
                accountIds = accountIds,
                syncRequests = syncRequests.receiveAsFlow(),
                timeSource = timeSource,
                loadRange = { observerCalls += "range" },
                sync = { observerCalls += "sync" },
            )
        }

        val firstAttempt = runPeriodicSync(
            initializeAccounts = {
                Result.failure(
                    CalendarSdkException(
                        cause = RustNetworkException(message = "credentials unavailable", cause = IOException()),
                    ),
                )
            },
            hasConnectedAccounts = { true },
            syncEvents = {
                periodicSyncCount++
                SyncOutcome.Completed
            },
        )
        assertEquals(PeriodicSyncOutcome.Retry, firstAttempt)
        assertEquals(emptyList<String>(), observerCalls)
        assertEquals(0, periodicSyncCount)

        val retry = runPeriodicSync(
            initializeAccounts = {
                storedAccountIds.value = accountIds.value.toSet()
                Result.success(Unit)
            },
            hasConnectedAccounts = { true },
            syncEvents = {
                periodicSyncCount++
                SyncOutcome.SkippedAlreadyRunning
            },
        )

        assertEquals(PeriodicSyncOutcome.Success, retry)
        assertEquals(emptyList<String>(), observerCalls)
        assertEquals(1, periodicSyncCount)

        syncRequests.trySend(Unit)

        assertEquals(listOf("range", "sync"), observerCalls)
    }

    private suspend fun assertCancelled(block: suspend () -> Unit) {
        try {
            block()
            fail("Expected CancellationException")
        } catch (_: CancellationException) {
            // Expected.
        }
    }
}
