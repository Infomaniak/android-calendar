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
package com.infomaniak.calendar.wear

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.tasks.Tasks
import com.infomaniak.calendar.components.wear.WearProtocolJson
import com.infomaniak.calendar.components.wear.WearSyncProtocol
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.core.common.utils.today
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.encodeToString
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Phone side of the phone ↔ watch synchronization (standard flavor only: depends on Play Services).
 *
 * Two complementary flows:
 * - **Push on data change** — [startObservation], started from `MainApplication` via [WearSyncGraph],
 *   observes the same `CalendarManager` flow as the phone planning and pushes the compact planning
 *   DataItem on every debounced change; Google Play Services keeps delivering that DataItem to the
 *   watch even when this app is not running.
 * - **Pull on demand** — when the watch comes online or opens the planning it sends
 *   [WearSyncProtocol.MESSAGE_REQUEST_SYNC] and the phone answers by pushing the DataItem again;
 *   event details are fetched one at a time on request ([WearSyncProtocol.MESSAGE_GET_EVENT_DETAIL]).
 */
@Inject
@SingleIn(AppScope::class)
class WearSyncManager(
    private val context: Context,
    private val calendarManager: CalendarManager,
    private val accountUtils: AccountUtils,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var observationJob: Job? = null

    fun onMessageReceived(message: MessageEvent) {
        when (message.path) {
            WearSyncProtocol.MESSAGE_REQUEST_SYNC -> scope.launch { pushPlanning() }
            WearSyncProtocol.MESSAGE_GET_EVENT_DETAIL -> scope.launch { sendEventDetail(message) }
        }
    }

    /**
     * Continuously pushes the planning whenever the underlying calendar data changes (the
     * "pushed on data change" half of the sync contract), debounced to coalesce bursts of writes.
     * Started from `MainApplication` via [WearSyncGraph]; the watch can also pull on demand through
     * [onMessageReceived].
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun startObservation() {
        if (observationJob?.isActive == true) return

        observationJob = scope.launch {
            val timeZone = TimeZone.currentSystemDefault()
            val today = Clock.today(timeZone)
            val start = today.minus(PLANNING_DAYS_BEFORE, DateTimeUnit.DAY).atStartOfDayIn(timeZone)
            val end = today.plus(PLANNING_DAYS_AFTER, DateTimeUnit.DAY).atStartOfDayIn(timeZone)

            calendarManager.observeDaySlices(start = start, end = end, timeZone = timeZone)
                .distinctUntilChanged()
                .debounce(PLANNING_DEBOUNCE_MS)
                .collect { slices ->
                    Log.d(TAG, "day slices emitted: ${slices.size}")
                    pushPlanning()
                }
        }
    }

    /** Serializes the calendar data the watch planning shows and pushes it as the planning DataItem. */
    suspend fun pushPlanning() {
        val timeZone = TimeZone.currentSystemDefault()
        val now = Clock.System.now()
        val today = Clock.today(timeZone)
        val start = today.minus(PLANNING_DAYS_BEFORE, DateTimeUnit.DAY).atStartOfDayIn(timeZone)
        val end = today.plus(PLANNING_DAYS_AFTER, DateTimeUnit.DAY).atStartOfDayIn(timeZone)

        val planning = calendarManager
            .observeDaySlices(start = start, end = end, timeZone = timeZone)
            .first()
            .toWearPlanningData(generatedAtEpochMs = now.toEpochMilliseconds(), timeZone = timeZone)

        withContext(Dispatchers.IO) {
            // Raw bytes, not a DataMap: the watch reads `dataItem.data` directly, and the JSON
            // payload already carries `generatedAtEpochMs`. Gzipped: the plain JSON outgrows the
            // ~100 KB DataItem cap on busy calendars, the watch un-gzips by magic bytes.
            val rawJson = WearProtocolJson.encodePlanning(planning).encodeToByteArray()
            val payload = WearProtocolJson.gzip(rawJson)
            val request = PutDataRequest.create(WearSyncProtocol.DATA_ITEM_PATH)
                .setData(payload)
                .setUrgent()

            try {
                Tasks.await(Wearable.getDataClient(context).putDataItem(request))
                Log.d(TAG, "planning pushed: ${planning.weeks.size} weeks, ${rawJson.size} bytes -> ${payload.size} gzipped")
            } catch (e: Exception) {
                Log.e(TAG, "planning push failed", e)
            }
        }
    }

    /** Answers a watch detail request with the full event, or an explicit "unavailable" if it is gone. */
    private suspend fun sendEventDetail(message: MessageEvent) {
        val occurrenceId = runCatching {
            WearProtocolJson.json.decodeFromString<OccurrenceId>(message.data.decodeToString())
        }.getOrNull()

        val detail = occurrenceId
            ?.let { calendarManager.observeOccurrence(it).first() }
            ?.let { event ->
                calendarManager.observeCalendars().first()
                    .flatMap { it.calendars }
                    .find { it.id == event.calendarId }
                    ?.let { calendar ->
                        event.toWearEventDetail(
                            calendar = calendar,
                            emailsByUserId = accountUtils.emailsByUserId.first(),
                            deviceTimeZone = TimeZone.currentSystemDefault(),
                        )
                    }
            }

        when (detail) {
            null -> send(path = WearSyncProtocol.MESSAGE_EVENT_DETAIL_UNAVAILABLE, payload = message.data, nodeId = message.sourceNodeId)
            else -> send(path = WearSyncProtocol.MESSAGE_EVENT_DETAIL, payload = WearProtocolJson.encodeDetail(detail).encodeToByteArray(), nodeId = message.sourceNodeId)
        }
    }

    private suspend fun send(path: String, payload: ByteArray, nodeId: String) {
        withContext(Dispatchers.IO) {
            Tasks.await(Wearable.getMessageClient(context).sendMessage(nodeId, path, payload))
        }
    }

    private companion object {
        const val TAG = "WearSyncManager"
        const val PLANNING_DEBOUNCE_MS = 500L
        const val PLANNING_DAYS_BEFORE = 7L
        const val PLANNING_DAYS_AFTER = 49L
    }
}
