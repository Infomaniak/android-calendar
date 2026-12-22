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

import androidx.annotation.StringRes
import com.infomaniak.calendar.MainApplication
import com.infomaniak.calendar.R
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.calendar.utils.account.accountId
import com.infomaniak.calendar.utils.discardOnCooldown
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.common.cancellable
import com.infomaniak.multiplatform_calendar.core.domain.model.exceptions.CalendarSdkException
import com.infomaniak.multiplatform_calendar.core.domain.model.sync.SyncOutcome
import com.infomaniak.multiplatform_calendar.core.domain.model.sync.SyncPolicy
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import com.infomaniak.multiplatform_calendar.data.remote.caldav.CaldavHttpException
import com.infomaniak.multiplatform_calendar.data.remote.caldav.RustNetworkException
import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource
import com.infomaniak.core.common.R as RCore

@SingleIn(AppScope::class)
class SyncEventsManager @Inject constructor(
    private val calendarManager: CalendarManager,
    private val timeZoneManager: TimeZoneManager,
    private val accountUtils: AccountUtils,
    private val visibleDateManager: VisibleDateManager,
) {

    private val rangeDownloadMutex = Mutex()
    private val rangeDownload = AtomicReference<Job?>(null)
    private val _isLoadingEvents = MutableStateFlow(false)
    @OptIn(ExperimentalCoroutinesApi::class)
    val isLoadingEvents: Flow<Boolean> = _isLoadingEvents.mapLatest { isLoading ->
        if (isLoading) delay(LOADING_INDICATOR_DELAY)
        isLoading
    }

    private val _loadingError = Channel<SyncError>(Channel.CONFLATED)
    val loadingError: ReceiveChannel<SyncError> = _loadingError

    private val syncRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /**
     * Suspends until stored accounts are initialized, then queues a foreground synchronization.
     *
     * Initialization failures are reported through [loadingError]. A successful request is dropped while on cooldown,
     * while no account is connected or before [startObserving] has started collecting it.
     */
    suspend fun requestSync() {
        accountUtils.awaitStoredAccountsInitialization()
            .onSuccess { syncRequests.tryEmit(Unit) }
            .onFailure { _loadingError.trySend(it.toSyncError()) }
    }

    /**
     * Waits until stored accounts are registered in KMP, then observes account changes and foreground requests.
     *
     * [MainApplication] calls this once for the application lifetime.
     */
    fun startObserving(scope: CoroutineScope) {
        scope.launch {
            observeSyncAfterAccountsReady(
                accountsReady = accountUtils.storedAccountsInitialized,
                observe = {
                    val accountIds = accountUtils.users.map { users ->
                        users.mapTo(mutableSetOf(), User::accountId)
                    }
                    syncOnAccountChanges(
                        accountIds = accountIds,
                        syncRequests = syncRequests,
                        loadRange = { loadCurrentMonths(visibleDateManager.visibleDate.value) },
                        sync = ::syncEvents,
                    )
                },
            )
        }
    }

    suspend fun syncPeriodically(): PeriodicSyncOutcome {
        return runPeriodicSync(
            initializeAccounts = accountUtils::awaitStoredAccountsInitialization,
            hasConnectedAccounts = { accountUtils.users.first().isNotEmpty() },
            syncEvents = { calendarManager.syncEvents(policy = SyncPolicy.SkipIfRunning) },
        )
    }

    /** Replaces the range download still running, if any. The mutex lets it reset the loading state before this one starts. */
    suspend fun loadCurrentMonths(visibleDate: LocalDate) = coroutineScope {
        val download = launch(start = CoroutineStart.LAZY) {
            rangeDownloadMutex.withLock { downloadAround(visibleDate) }
        }
        rangeDownload.getAndSet(download)?.cancel()
        download.start()
    }

    private suspend fun downloadAround(visibleDate: LocalDate) {
        val timeZone = timeZoneManager.timeZone.first()
        val firstDay = visibleDate.yearMonth.minus(SYNC_WINDOW_MONTHS_BEFORE, DateTimeUnit.MONTH).firstDay
        val lastDay = visibleDate.yearMonth.plus(SYNC_WINDOW_MONTHS_AFTER, DateTimeUnit.MONTH).lastDay.plus(1, DateTimeUnit.DAY)

        _isLoadingEvents.value = true
        try {
            downloadEventByRange(firstDay, timeZone, lastDay)
        } finally {
            _isLoadingEvents.value = false
        }
    }

    private suspend fun downloadEventByRange(
        firstDay: LocalDate,
        timeZone: TimeZone,
        lastDay: LocalDate,
    ) = runCatching {
        calendarManager.downloadEventsByRange(
            start = firstDay.atStartOfDayIn(timeZone),
            end = lastDay.atStartOfDayIn(timeZone),
        )
    }.cancellable().onFailure {
        _loadingError.trySend(it.toSyncError())
    }

    private suspend fun syncEvents() = runCatching {
        calendarManager.syncEvents(policy = SyncPolicy.Conflate)
    }.cancellable().onFailure {
        _loadingError.trySend(it.toSyncError())
    }

    enum class SyncError(@StringRes val errorRes: Int) {
        ErrorRetrieveEvents(errorRes = R.string.syncEventsError),
        ErrorNoConnection(errorRes = RCore.string.connectionError)
    }

    private fun Throwable.toSyncError(): SyncError {
        return if (cause is RustNetworkException) {
            SyncError.ErrorNoConnection
        } else {
            SyncError.ErrorRetrieveEvents
        }
    }

    companion object {
        private const val SYNC_WINDOW_MONTHS_BEFORE = 2
        private const val SYNC_WINDOW_MONTHS_AFTER = 3
        private val LOADING_INDICATOR_DELAY = 600.milliseconds
    }
}

internal suspend fun observeSyncAfterAccountsReady(
    accountsReady: Flow<Boolean>,
    observe: suspend () -> Unit,
) {
    accountsReady.first { it }
    observe()
}

enum class PeriodicSyncOutcome {
    Success,
    Failure,
    Retry,
}

internal suspend fun runPeriodicSync(
    initializeAccounts: suspend () -> Result<Unit>,
    hasConnectedAccounts: suspend () -> Boolean,
    syncEvents: suspend () -> SyncOutcome,
): PeriodicSyncOutcome {
    initializeAccounts().exceptionOrNull()?.let { exception ->
        if (exception is CancellationException) throw exception
        return exception.toPeriodicSyncOutcome()
    }
    try {
        if (!hasConnectedAccounts()) return PeriodicSyncOutcome.Success
    } catch (exception: Throwable) {
        return exception.toPeriodicSyncOutcome()
    }

    return try {
        when (syncEvents()) {
            SyncOutcome.Completed,
            SyncOutcome.SkippedAlreadyRunning -> PeriodicSyncOutcome.Success
        }
    } catch (exception: CalendarSdkException) {
        exception.toPeriodicSyncOutcome()
    }
}

internal fun Throwable.toPeriodicSyncOutcome(): PeriodicSyncOutcome = when (this) {
    is CancellationException -> throw this
    else -> {
        val causes = ArrayList<Throwable>(MAX_PERIODIC_SYNC_CAUSE_DEPTH)
        var current: Throwable? = this
        repeat(MAX_PERIODIC_SYNC_CAUSE_DEPTH) {
            val cause = current ?: return@repeat
            causes += cause
            current = cause.cause
        }
        causes.filterIsInstance<CancellationException>().firstOrNull()?.let { throw it }
        causes.filterIsInstance<Error>().firstOrNull()?.let { throw it }

        if (causes.any { it.isTransientSyncCause }) {
            PeriodicSyncOutcome.Retry
        } else {
            PeriodicSyncOutcome.Failure
        }
    }
}

private val Throwable.isTransientSyncCause: Boolean
    get() = this is RustNetworkException ||
            this is IOException ||
            this is CaldavHttpException && (statusCode == 408 || statusCode == 429 || statusCode in 500..599)

private const val MAX_PERIODIC_SYNC_CAUSE_DEPTH = 4

private sealed interface SyncTrigger {
    data object Foreground : SyncTrigger
    data class NewAccount(val accountIds: Set<AccountId>) : SyncTrigger
}

/**
 * Runs [sync] one at a time, never cancelling an ongoing one: a trigger received meanwhile waits for it.
 * Queued triggers are revalidated against the latest observed account ids before being processed, and the obsolete ones are
 * dropped before the cooldown so they don't restart it.
 * - [syncRequests] are dropped while no account is connected and during the [SYNC_MIN_INTERVAL] cooldown.
 * - An added account bypasses the cooldown: it runs [loadRange] then [sync], and restarts the cooldown. It is ignored if none
 * of the accounts it added is still connected.
 * - Removing an account (even the last one) never synchronizes.
 */
internal suspend fun syncOnAccountChanges(
    accountIds: Flow<Set<AccountId>>,
    syncRequests: Flow<Unit>,
    timeSource: TimeSource = TimeSource.Monotonic,
    loadRange: suspend () -> Unit,
    sync: suspend () -> Unit,
) {
    var knownAccountIds = emptySet<AccountId>()
    val latestAccountIds = AtomicReference(emptySet<AccountId>())

    val accountTriggers = accountIds
        .distinctUntilChanged()
        .onEach { latestAccountIds.set(it) }
        .mapNotNull { currentIds ->
            val added = currentIds - knownAccountIds
            knownAccountIds = currentIds

            added.takeIf { it.isNotEmpty() }?.let { SyncTrigger.NewAccount(it) }
        }

    merge(accountTriggers, syncRequests.map { SyncTrigger.Foreground })
        .filter { trigger ->
            val latest = latestAccountIds.get()

            when (trigger) {
                SyncTrigger.Foreground -> latest.isNotEmpty()
                is SyncTrigger.NewAccount -> trigger.accountIds.any(latest::contains)
            }
        }.discardOnCooldown(
            cooldown = SYNC_MIN_INTERVAL,
            timeSource = timeSource,
            bypassCooldown = { it is SyncTrigger.NewAccount },
        ).collect { trigger ->
            if (trigger is SyncTrigger.NewAccount) loadRange()
            sync()
        }
}

private val SYNC_MIN_INTERVAL = 1.minutes
