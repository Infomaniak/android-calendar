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
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.infomaniak.calendar.di.metroAndroidExtensions.worker.MetroWorker
import com.infomaniak.calendar.di.metroAndroidExtensions.worker.WorkerInstanceFactory
import com.infomaniak.calendar.manager.PeriodicSyncOutcome
import com.infomaniak.calendar.manager.SyncEventsManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

class SyncEventsWorker private constructor(
    appContext: Context,
    params: WorkerParameters,
    private val syncPeriodically: suspend () -> PeriodicSyncOutcome,
) : CoroutineWorker(appContext, params) {

    @AssistedInject
    constructor(
        appContext: Context,
        @Assisted params: WorkerParameters,
        syncEventsManager: SyncEventsManager,
    ) : this(appContext, params, syncEventsManager::syncPeriodically)

    internal constructor(
        appContext: Context,
        params: WorkerParameters,
        periodicSyncOutcome: PeriodicSyncOutcome,
    ) : this(appContext, params, { periodicSyncOutcome })

    override suspend fun doWork(): Result = when (syncPeriodically()) {
        PeriodicSyncOutcome.Success -> Result.success()
        PeriodicSyncOutcome.Failure -> Result.failure()
        PeriodicSyncOutcome.Retry -> Result.retry()
    }

    @MetroWorker(SyncEventsWorker::class)
    @ContributesIntoMap(scope = AppScope::class, binding = binding<WorkerInstanceFactory<*>>())
    @AssistedFactory
    interface Factory : WorkerInstanceFactory<SyncEventsWorker>

    companion object {
        fun schedule(context: Context) {
            schedule(WorkManager.getInstance(context))
        }

        internal fun schedule(workManager: WorkManager) {
            workManager.enqueueUniquePeriodicWork(
                uniqueWorkName = UNIQUE_WORK_NAME,
                existingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP,
                request = createPeriodicWorkRequest(),
            )
        }

        internal fun createPeriodicWorkRequest(): PeriodicWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            return PeriodicWorkRequestBuilder<SyncEventsWorker>(
                repeatInterval = SYNC_INTERVAL_MINUTES,
                repeatIntervalTimeUnit = TimeUnit.MINUTES,
            ).setConstraints(constraints)
                .setInitialDelay(INITIAL_DELAY_MINUTES, TimeUnit.MINUTES)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    RETRY_BACKOFF_SECONDS.seconds.inWholeMilliseconds,
                    TimeUnit.MILLISECONDS,
                ).build()
        }

        internal const val UNIQUE_WORK_NAME = "sync-events"
        internal const val SYNC_INTERVAL_MINUTES = 15L
        internal const val INITIAL_DELAY_MINUTES = 15L
        internal const val RETRY_BACKOFF_SECONDS = 30L
    }
}
