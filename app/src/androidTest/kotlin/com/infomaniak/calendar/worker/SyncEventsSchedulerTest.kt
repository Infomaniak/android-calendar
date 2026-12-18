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
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class SyncEventsSchedulerTest {
    private lateinit var workManager: WorkManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManager.getInstance(context)
            .cancelUniqueWork(SyncEventsWorker.UNIQUE_WORK_NAME)
            .result
            .get()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
    }

    @Test
    fun scheduleKeepsOriginalUniquePeriodicWork() {
        SyncEventsWorker.schedule(workManager)
        val original = workManager.getWorkInfosForUniqueWork(SyncEventsWorker.UNIQUE_WORK_NAME).get()
        SyncEventsWorker.schedule(workManager)
        val afterSecondSchedule = workManager.getWorkInfosForUniqueWork(SyncEventsWorker.UNIQUE_WORK_NAME).get()

        assertEquals(1, original.size)
        assertEquals(1, afterSecondSchedule.size)
        assertEquals(original.single().id, afterSecondSchedule.single().id)
        assertEquals(SyncEventsWorker::class.java.name, original.single().workerClassName)
        assertEquals(NetworkType.CONNECTED, original.single().constraints.requiredNetworkType)
        assertEquals(TimeUnit.MINUTES.toMillis(15), original.single().periodicityInfo?.repeatIntervalMillis)
        assertEquals(TimeUnit.MINUTES.toMillis(15), original.single().initialDelayMillis)
    }

    @After
    fun tearDown() {
        workManager.cancelUniqueWork(SyncEventsWorker.UNIQUE_WORK_NAME).result.get()
        WorkManagerTestInitHelper.closeWorkDatabase()
    }
}
