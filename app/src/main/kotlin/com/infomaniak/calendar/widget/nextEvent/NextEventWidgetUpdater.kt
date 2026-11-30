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

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Build.VERSION.SDK_INT
import android.util.Log
import androidx.core.content.getSystemService
import androidx.glance.appwidget.updateAll
import com.infomaniak.calendar.notification.AlarmScheduler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Keeps the next event widgets up to date while some are on the home screen: redrawn whenever what they show changes, and
 * woken up by an alarm when the time moves it on (an event ends or starts, the day changes), exact when allowed.
 */
@Inject
@SingleIn(AppScope::class)
class NextEventWidgetUpdater(
    private val appContext: Context,
    private val repository: NextEventRepository,
    private val alarmScheduler: AlarmScheduler,
) {
    private val alarmManager by lazy { appContext.getSystemService<AlarmManager>() }
    private val widgetChanges = MutableStateFlow(0)
    private val refreshMutex = Mutex()
    private val lastRequestId = AtomicLong()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun startObserving(scope: CoroutineScope) {
        scope.launch {
            widgetChanges
                .map { hasWidgets() }
                .distinctUntilChanged()
                .flatMapLatest { hasWidgets ->
                    if (hasWidgets) {
                        repository.state
                    } else {
                        cancelRefresh()
                        emptyFlow()
                    }
                }
                .collectLatest { state -> refreshAndReschedule(state) }
        }
    }

    /** To call when widgets are added or removed, to only observe the events while some are shown. */
    fun onWidgetsChanged() = widgetChanges.update { it + 1 }

    /**
     * The only path setting the widgets' alarm and redrawing them, from the observed [state], or from a fresh one read here
     * (as the time moved on or its format, the time zone or the language changed) when called from a broadcast, which
     * mustn't rely on [startObserving]'s collector. Calls run one at a time, and a call overtaken by a newer one leaves it
     * the alarm and the redraw, so an older state never arms the alarm last. Without a fresh state in time, a retry is set.
     */
    suspend fun refreshAndReschedule(state: NextEventWidgetState? = null) {
        val requestId = lastRequestId.incrementAndGet()

        refreshMutex.withLock {
            if (!hasWidgets()) return cancelRefresh()

            val currentState = state ?: withTimeoutOrNull(StateTimeout) { repository.loadState() }
            if (requestId != lastRequestId.get()) return

            if (currentState == null) {
                scheduleRefresh(at = Clock.System.now() + RetryDelay, exactIfAllowed = false)
                return
            }
            scheduleRefresh(at = currentState.nextRefresh)
            // The shared state, which the widgets draw, has to move on with the time too.
            if (state == null) repository.refresh()
            updateWidgets()
        }
    }

    private suspend fun updateWidgets() {
        runCatching { NextEventWidget().updateAll(appContext) }.onFailure { Log.w(TAG, "Failed to update the widgets", it) }
    }

    private fun hasWidgets(): Boolean {
        val receiver = ComponentName(appContext, NextEventWidgetReceiver::class.java)
        return runCatching { AppWidgetManager.getInstance(appContext).getAppWidgetIds(receiver).isNotEmpty() }.getOrDefault(false)
    }

    private fun scheduleRefresh(at: Instant, exactIfAllowed: Boolean = true) {
        val alarmManager = alarmManager ?: return
        // Not a wakeup alarm: a widget only needs to be up to date once the screen is on.
        runCatching {
            val atMs = at.toEpochMilliseconds()
            if (exactIfAllowed && alarmScheduler.canScheduleExactAlarms()) {
                alarmManager.setExact(AlarmManager.RTC, atMs, refreshPendingIntent(MAIN_REQUEST_CODE))
                if (isExactAlarmAccessRevocable) {
                    alarmManager.set(AlarmManager.RTC, atMs, refreshPendingIntent(FALLBACK_REQUEST_CODE))
                } else {
                    alarmManager.cancel(refreshPendingIntent(FALLBACK_REQUEST_CODE))
                }
            } else {
                alarmManager.set(AlarmManager.RTC, atMs, refreshPendingIntent(MAIN_REQUEST_CODE))
                alarmManager.cancel(refreshPendingIntent(FALLBACK_REQUEST_CODE))
            }
        }.onFailure { exception ->
            Log.w(TAG, "Failed to schedule the widget refresh", exception)
        }
    }

    private fun cancelRefresh() {
        runCatching {
            alarmManager?.cancel(refreshPendingIntent(MAIN_REQUEST_CODE))
            alarmManager?.cancel(refreshPendingIntent(FALLBACK_REQUEST_CODE))
        }
    }

    private fun refreshPendingIntent(requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        requestCode,
        Intent(appContext, NextEventWidgetRefreshReceiver::class.java).setAction(NextEventWidgetRefreshReceiver.ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val TAG = "NextEventWidgetUpdater"
        private const val MAIN_REQUEST_CODE = 0
        private const val FALLBACK_REQUEST_CODE = 1

        // Revoking the exact alarms access silently cancels them, before USE_EXACT_ALARM is granted (API 33).
        private val isExactAlarmAccessRevocable = SDK_INT in Build.VERSION_CODES.S..Build.VERSION_CODES.S_V2

        /** How long a broadcast receiver waits for [refreshAndReschedule], within the 10 seconds it's given. */
        val BroadcastRefreshTimeout = 8.seconds

        // Short enough for the alarm to be set again within BroadcastRefreshTimeout.
        private val StateTimeout = 5.seconds
        private val RetryDelay = 15.minutes
    }
}
