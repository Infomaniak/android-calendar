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
package com.infomaniak.calendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.UiModeManager
import android.appwidget.AppWidgetManager
import android.content.ComponentCallbacks
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Build.VERSION.SDK_INT
import android.util.Log
import androidx.core.content.getSystemService
import androidx.glance.appwidget.updateAll
import androidx.glance.appwidget.GlanceAppWidget
import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.model.settings.SettingTimeZone
import com.infomaniak.calendar.model.settings.toTimeZone
import com.infomaniak.calendar.notification.AlarmScheduler
import com.infomaniak.calendar.widget.date.DateWidget
import com.infomaniak.calendar.widget.date.DateWidgetReceiver
import com.infomaniak.calendar.widget.nextEvent.NextEventWidget
import com.infomaniak.calendar.widget.nextEvent.NextEventWidgetReceiver
import com.infomaniak.calendar.widget.planning.PlanningWidget
import com.infomaniak.calendar.widget.planning.PlanningWidgetReceiver
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Keeps the calendar widgets up to date while some are on the home screen: redrawn whenever what they show changes, and
 * woken up by an alarm when the time moves it on (an event ends or starts, the day changes), exact when allowed. Every
 * widget kind but the date one is drawn from the same [state], the next event's. The date is [today], read by every run before
 * the events, so a failed read can't leave it stale.
 *
 * Every trigger only requests a refresh, run by a single worker one at a time: it arms a retry first, so an alarm is
 * always set whatever happens next, then reads the state at that time, sets the alarm it calls for, draws it and only then
 * cancels the retry. The retry has its own alarm, so the previous one keeps its deadline until it's replaced.
 */
@Inject
@SingleIn(AppScope::class)
class CalendarWidgetsUpdater(
    private val appContext: Context,
    private val repository: CalendarWidgetsRepository,
    private val alarmScheduler: AlarmScheduler,
    private val timeZoneManager: TimeZoneManager,
) {
    private val widgetKinds = listOf(
        WidgetKind(NextEventWidgetReceiver::class.java, NextEventWidget()),
        WidgetKind(DateWidgetReceiver::class.java, DateWidget()),
        WidgetKind(PlanningWidgetReceiver::class.java, PlanningWidget()),
    )
    private val alarmManager by lazy { appContext.getSystemService<AlarmManager>() }
    private val widgetChanges = MutableStateFlow(0)
    private val refreshRequests = CoalescedRequests()
    private val _state = MutableStateFlow<CalendarWidgetsState?>(null)
    // The day and event the last published state shows, both of which the repository's observation depends on.
    private val observedShown = MutableStateFlow<Pair<LocalDate, OccurrenceId?>?>(null)
    private val stateLock = Any()
    private var stateGeneration = 0L // Guarded by stateLock.

    /** What the widgets show, set by the latest refresh, `null` while none is shown. */
    val state: StateFlow<CalendarWidgetsState?> = _state.asStateFlow()

    // Kept from the previous run if the settings' can't be read, the automatic one if it never was.
    private var timeZone: TimeZone = SettingTimeZone.Automatic.toTimeZone()
    private val _today = MutableStateFlow<LocalDate?>(null)

    /**
     * Today in the settings time zone, set by every refresh before the events are read, so it never depends on them. `null`
     * until the first run has read that zone, so a Custom one is never drawn as the device's day.
     */
    val today: StateFlow<LocalDate?> = _today.asStateFlow()

    /** Today in the automatic time zone, for a widget whose first run is too slow to read the settings' one. */
    fun automaticToday(): LocalDate = Clock.System.now().toLocalDateTime(SettingTimeZone.Automatic.toTimeZone()).date

    private val _formatting = MutableStateFlow(CalendarWidgetFormatting.of(appContext))

    /** Settings used to draw the widgets, read again by each refresh. */
    val formatting: StateFlow<CalendarWidgetFormatting> = _formatting.asStateFlow()

    // The one last drawn, so a run whose redraw failed leaves it to the next, even if no fresh state comes. Set by runs only.
    private var drawnFormatting: CalendarWidgetFormatting? = null
    private var drawnToday: LocalDate? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    fun startObserving(scope: CoroutineScope) {
        scope.launch { refreshRequests.process(::refresh) }
        // An app language picked in the system settings changes the app's configuration only, without any broadcast.
        appContext.registerComponentCallbacks(object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) = requestRefresh()
            @Deprecated("Deprecated in Java")
            override fun onLowMemory() = Unit
        })
        if (SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            requireNotNull(appContext.getSystemService<UiModeManager>()).addContrastChangeListener(appContext.mainExecutor) {
                requestRefresh()
            }
        }
        scope.launch {
            // Observed again on a new day, as the observed range starts on the day it's observed from, and for a new event
            // shown, whose meet room is only observed while it's the one shown.
            combine(widgetChanges.map { hasWidgets() }.distinctUntilChanged(), observedShown) { hasWidgets, _ -> hasWidgets }
                .flatMapLatest { hasWidgets -> if (hasWidgets) repository.state else emptyFlow() }
                .collect { requestRefresh() }
        }
    }

    /** To call when widgets are added, updated or removed, to only observe the events while some are shown. */
    fun onWidgetsChanged() {
        widgetChanges.update { it + 1 }
        requestRefresh()
    }

    /**
     * To call when a kind of widget loses its last one. Only when no widget of any kind remains is the state dropped, so a
     * run already reading it can't publish it to a new widget.
     */
    fun onLastWidgetRemoved() {
        if (!hasWidgets()) {
            synchronized(stateLock) {
                stateGeneration++
                _state.value = null
            }
        }
        onWidgetsChanged()
    }

    fun requestRefresh() = refreshRequests.request()

    /** Requests a refresh and waits for it, for broadcast receivers, which mustn't rely on [startObserving]'s collector. */
    suspend fun refreshAndAwait() = refreshRequests.requestAndAwait()

    private suspend fun refresh() {
        if (!hasWidgets()) {
            // Dropped, so a widget added later, maybe after a logout, waits for a fresh state rather than showing this one.
            _state.value = null
            return cancelRefresh()
        }

        scheduleRetry()
        // Published apart from the state, so the shown one is drawn again in a new language even if no fresh one comes.
        val formatting = CalendarWidgetFormatting.of(appContext)
        _formatting.value = formatting
        val today = readToday()
        val isStale = drawnFormatting != formatting || drawnToday != today
        val generation = synchronized(stateLock) { stateGeneration }
        val state = try {
            withTimeoutOrNull(StateTimeout) { repository.loadState() }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to read the widgets' state", exception)
            null
        } ?: return run {
            // The retry stays armed, but the next day must not wait for it: the date widget shows yesterday from midnight.
            // Its own alarm, so a pending event transition keeps its deadline.
            scheduleRefresh(at = nextMidnight(today), requestCode = MIDNIGHT_REQUEST_CODE)
            if (isStale) updateWidgets(formatting, today)
        }

        val isScheduled = scheduleRefresh(at = state.nextRefresh)
        // Once registered, that alarm covers midnight (`nextRefresh` never goes past it), so the fallback one isn't needed.
        if (isScheduled) cancelMidnight()
        // Read before the last widget was removed, maybe before a logout: the run requested since then will publish its own.
        val isPublished = synchronized(stateLock) { (stateGeneration == generation).also { if (it) _state.value = state } }
        if (!isPublished) return
        observedShown.value = state.today to state.event?.occurrenceId
        // Kept when no alarm replaces it, as it's then the only one left.
        if (updateWidgets(formatting, today) && isScheduled) cancelRetry()
    }

    private fun nextMidnight(today: LocalDate): Instant = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone)

    /** Publishes today in the settings time zone, kept from the previous run if it can't be read. */
    private suspend fun readToday(): LocalDate {
        try {
            withTimeoutOrNull(StateTimeout) { timeZoneManager.timeZone.first() }?.let { timeZone = it }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to read the time zone", exception)
        }
        return Clock.System.now().toLocalDateTime(timeZone).date.also { _today.value = it }
    }

    private suspend fun updateWidgets(formatting: CalendarWidgetFormatting, today: LocalDate): Boolean {
        // Each kind is drawn whatever the others' result, `updateAll` doing nothing for one with no widget.
        val results = widgetKinds.map { kind ->
            runCatching { kind.widget.updateAll(appContext) }.onFailure { Log.w(TAG, "Failed to update the widgets", it) }.isSuccess
        }
        return results.all { it }.also {
            if (it) {
                drawnFormatting = formatting
                drawnToday = today
            }
        }
    }

    private fun hasWidgets(): Boolean {
        val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return false
        return widgetKinds.any { kind ->
            runCatching { manager.getAppWidgetIds(ComponentName(appContext, kind.receiver)).isNotEmpty() }.getOrDefault(false)
        }
    }

    /** The safety net cancelled once a refresh succeeds, in case the state can't be read or the refresh is interrupted. */
    private fun scheduleRetry() {
        runCatching {
            val atMs = (Clock.System.now() + RetryDelay).toEpochMilliseconds()
            alarmManager?.set(AlarmManager.RTC, atMs, refreshPendingIntent(RETRY_REQUEST_CODE))
        }.onFailure { exception ->
            Log.w(TAG, "Failed to schedule the widget refresh retry", exception)
        }
    }

    private fun cancelRetry() {
        runCatching { alarmManager?.cancel(refreshPendingIntent(RETRY_REQUEST_CODE)) }
    }

    private fun cancelMidnight() {
        runCatching { alarmManager?.cancel(refreshPendingIntent(MIDNIGHT_REQUEST_CODE)) }
    }

    /** Sets the alarm of [requestCode] at [at], exact when allowed, and returns whether one was registered. */
    private fun scheduleRefresh(at: Instant, requestCode: Int = MAIN_REQUEST_CODE): Boolean {
        val alarmManager = alarmManager ?: return false
        val atMs = at.toEpochMilliseconds()
        fun register(kind: String, block: () -> Unit): Boolean {
            return runCatching(block).onFailure { Log.w(TAG, "Failed to schedule the $kind widget refresh", it) }.isSuccess
        }

        // Not a wakeup alarm: a widget only needs to be up to date once the screen is on.
        val isExact = alarmScheduler.canScheduleExactAlarms() && register("exact") {
            alarmManager.setExact(AlarmManager.RTC, atMs, refreshPendingIntent(requestCode))
        }
        val isRegistered = isExact || register("inexact") {
            alarmManager.set(AlarmManager.RTC, atMs, refreshPendingIntent(requestCode))
        }
        if (requestCode != MAIN_REQUEST_CODE) return isRegistered

        if (isExact && isExactAlarmAccessRevocable) {
            register("fallback") { alarmManager.set(AlarmManager.RTC, atMs, refreshPendingIntent(FALLBACK_REQUEST_CODE)) }
        } else {
            runCatching { alarmManager.cancel(refreshPendingIntent(FALLBACK_REQUEST_CODE)) }
        }

        return isRegistered
    }

    private fun cancelRefresh() {
        runCatching {
            alarmManager?.cancel(refreshPendingIntent(MAIN_REQUEST_CODE))
            alarmManager?.cancel(refreshPendingIntent(FALLBACK_REQUEST_CODE))
            alarmManager?.cancel(refreshPendingIntent(RETRY_REQUEST_CODE))
            alarmManager?.cancel(refreshPendingIntent(MIDNIGHT_REQUEST_CODE))
        }
    }

    private fun refreshPendingIntent(requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        requestCode,
        Intent(appContext, CalendarWidgetsRefreshReceiver::class.java).setAction(CalendarWidgetsRefreshReceiver.ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** A kind of widget, with the receiver providing it to the launcher. */
    private class WidgetKind(val receiver: Class<*>, val widget: GlanceAppWidget)

    companion object {
        private const val TAG = "CalendarWidgetsUpdater"
        private const val MAIN_REQUEST_CODE = 0
        private const val FALLBACK_REQUEST_CODE = 1
        private const val RETRY_REQUEST_CODE = 2
        private const val MIDNIGHT_REQUEST_CODE = 3

        // Revoking the exact alarms access silently cancels them, before USE_EXACT_ALARM is granted (API 33).
        private val isExactAlarmAccessRevocable = SDK_INT in Build.VERSION_CODES.S..Build.VERSION_CODES.S_V2

        /** How long a broadcast receiver waits for [refreshAndAwait], within the 10 seconds it's given. */
        val BroadcastRefreshTimeout = 8.seconds

        private val StateTimeout = 5.seconds
        private val RetryDelay = 15.minutes
    }
}
