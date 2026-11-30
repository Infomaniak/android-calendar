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
                .collectLatest { state ->
                    scheduleRefresh(at = state.nextRefresh)
                    updateWidgets()
                }
        }
    }

    /** To call when widgets are added or removed, to only observe the events while some are shown. */
    fun onWidgetsChanged() = widgetChanges.update { it + 1 }

    /**
     * Shows the widgets again, as the time moved on or its format, the time zone or the language changed, and sets the next
     * alarm, without relying on [startObserving]'s collector, which may not be running yet in a process just woken up.
     */
    suspend fun refresh() {
        repository.refresh()
        if (!hasWidgets()) {
            cancelRefresh()
            return
        }
        scheduleRefresh(at = repository.loadState().nextRefresh)
        updateWidgets()
    }

    private suspend fun updateWidgets() {
        runCatching { NextEventWidget().updateAll(appContext) }.onFailure { Log.w(TAG, "Failed to update the widgets", it) }
    }

    private fun hasWidgets(): Boolean {
        val receiver = ComponentName(appContext, NextEventWidgetReceiver::class.java)
        return runCatching { AppWidgetManager.getInstance(appContext).getAppWidgetIds(receiver).isNotEmpty() }.getOrDefault(false)
    }

    private fun scheduleRefresh(at: Instant) {
        val alarmManager = alarmManager ?: return
        // Not a wakeup alarm: a widget only needs to be up to date once the screen is on.
        runCatching {
            val atMs = at.toEpochMilliseconds()
            if (alarmScheduler.canScheduleExactAlarms()) {
                alarmManager.setExact(AlarmManager.RTC, atMs, refreshPendingIntent())
            } else {
                alarmManager.set(AlarmManager.RTC, atMs, refreshPendingIntent())
            }
        }.onFailure { exception ->
            Log.w(TAG, "Failed to schedule the widget refresh", exception)
        }
    }

    private fun cancelRefresh() {
        runCatching { alarmManager?.cancel(refreshPendingIntent()) }
    }

    private fun refreshPendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        0,
        Intent(appContext, NextEventWidgetRefreshReceiver::class.java).setAction(NextEventWidgetRefreshReceiver.ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val TAG = "NextEventWidgetUpdater"
    }
}
