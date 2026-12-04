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
package com.infomaniak.calendar.widget.nextEvent

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class CoalescedRequestsTest {

    @Test
    fun `requests made during a run lead to a single run after it`() = runBlocking {
        val requests = CoalescedRequests()
        val firstRunStarted = CompletableDeferred<Unit>()
        val releaseFirstRun = CompletableDeferred<Unit>()
        var runCount = 0
        val worker = launch {
            requests.process {
                runCount++
                if (runCount == 1) {
                    firstRunStarted.complete(Unit)
                    releaseFirstRun.await()
                }
            }
        }

        firstRunStarted.await()
        val waiters = List(3) { async { requests.requestAndAwait() } }
        repeat(3) { yield() }
        releaseFirstRun.complete(Unit)
        withTimeout(5.seconds) { waiters.forEach { it.await() } }

        assertEquals(2, runCount)
        worker.cancel()
    }

    @Test
    fun `a run started before a request doesn't complete it`() = runBlocking {
        val requests = CoalescedRequests()
        val runStarted = CompletableDeferred<Unit>()
        val releaseRun = CompletableDeferred<Unit>()
        var isRequested = false
        var runsStartedAfterRequest = 0
        val worker = launch {
            requests.process {
                if (isRequested) runsStartedAfterRequest++
                runStarted.complete(Unit)
                releaseRun.await()
            }
        }

        runStarted.await()
        isRequested = true
        val waiter = async { requests.requestAndAwait() }
        repeat(3) { yield() }
        releaseRun.complete(Unit)
        withTimeout(5.seconds) { waiter.await() }

        assertEquals(1, runsStartedAfterRequest)
        worker.cancel()
    }
}
