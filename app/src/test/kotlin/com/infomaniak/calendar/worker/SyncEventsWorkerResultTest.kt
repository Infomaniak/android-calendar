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

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.infomaniak.calendar.manager.PeriodicSyncOutcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SyncEventsWorkerResultTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun successfulSynchronizationReturnsSuccess() {
        assertWorkerResult(PeriodicSyncOutcome.Success, Result.success())
    }

    @Test
    fun permanentSynchronizationFailureReturnsFailure() {
        assertWorkerResult(PeriodicSyncOutcome.Failure, Result.failure())
    }

    @Test
    fun retryableSynchronizationFailureReturnsRetry() {
        assertWorkerResult(PeriodicSyncOutcome.Retry, Result.retry())
    }

    private fun assertWorkerResult(outcome: PeriodicSyncOutcome, expected: Result) = runBlocking {
        val worker = TestListenableWorkerBuilder<SyncEventsWorker>(context)
            .setWorkerFactory(TestSyncEventsWorkerFactory(outcome))
            .build()

        assertEquals(expected, worker.doWork())
    }

    private class TestSyncEventsWorkerFactory(
        private val outcome: PeriodicSyncOutcome,
    ) : WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters,
        ): ListenableWorker? = when (workerClassName) {
            SyncEventsWorker::class.java.name -> SyncEventsWorker(appContext, workerParameters, outcome)
            else -> null
        }
    }
}
