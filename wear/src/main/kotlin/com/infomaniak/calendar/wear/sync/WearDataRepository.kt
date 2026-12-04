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
package com.infomaniak.calendar.wear.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.infomaniak.calendar.components.wear.WearEvent
import com.infomaniak.calendar.components.wear.WearEventDetail
import com.infomaniak.calendar.components.wear.WearPlanningData
import com.infomaniak.calendar.components.wear.WearProtocolJson
import com.infomaniak.calendar.components.wear.WearSyncProtocol
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Watch side of the phone ↔ watch synchronization (mirror of the phone's `WearSyncManager`).
 *
 * Pull-on-demand model: on [start] the latest planning DataItem is read (it persists across app
 * launches), listeners are registered for updates, and the phone is asked for fresh data. Opening an
 * event sends a one-shot detail request; the phone's answer arrives as a message routed here by the
 * registered [MessageClient] listener.
 */
@Inject
@SingleIn(AppScope::class)
class WearDataRepository(private val context: Context) {

    /** State of an event detail requested from the phone. */
    sealed interface DetailState {
        data object Idle : DetailState

        /** The tapped planning row, shown optimistically while the phone answers. */
        data class Loading(val event: WearEvent) : DetailState
        data class Loaded(val detail: WearEventDetail) : DetailState

        /** The phone answered that the occurrence no longer exists. */
        data object Unavailable : DetailState
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _planning = MutableStateFlow<WearPlanningData?>(null)
    val planning: StateFlow<WearPlanningData?> = _planning.asStateFlow()

    private val _detailState = MutableStateFlow<DetailState>(DetailState.Idle)
    val detailState: StateFlow<DetailState> = _detailState.asStateFlow()

    private val dataListener = DataClient.OnDataChangedListener(::handleDataEvents)
    private val messageListener = MessageClient.OnMessageReceivedListener(::onMessageReceived)

    /** Starts observing the planning DataItem and asks the phone for fresh data. */
    fun start() {
        scope.launch {
            withContext(Dispatchers.IO) {
                Wearable.getDataClient(context).addListener(dataListener)
                Wearable.getMessageClient(context).addListener(messageListener)
                // The listener only sees changes after registration; read the persisted DataItem too.
                readExistingPlanning()
            }
            requestSync()
        }
    }

    fun stop() {
        scope.launch {
            withContext(Dispatchers.IO) {
                Wearable.getDataClient(context).removeListener(dataListener)
                Wearable.getMessageClient(context).removeListener(messageListener)
            }
        }
    }

    /** Asks the connected phone to push fresh planning data. */
    fun requestSync() {
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val nodes = Tasks.await(Wearable.getNodeClient(context).connectedNodes)
                    Log.d(TAG, "requestSync: ${nodes.size} connected node(s)")
                    nodes.firstOrNull()?.let { node ->
                        Tasks.await(
                            Wearable.getMessageClient(context)
                                .sendMessage(node.id, WearSyncProtocol.MESSAGE_REQUEST_SYNC, byteArrayOf()),
                        )
                    }
                }.onFailure { Log.e(TAG, "requestSync failed", it) }
            }
        }
    }

    /** Requests the full detail of the tapped [event]; the row is shown optimistically meanwhile. */
    fun requestDetail(event: WearEvent) {
        _detailState.value = DetailState.Loading(event)
        scope.launch {
            // Sent to every connected node; the calendar phone answers.
            sendToConnectedNodes(
                path = WearSyncProtocol.MESSAGE_GET_EVENT_DETAIL,
                payload = event.occurrenceId.encodeToByteArray(),
            )
        }
    }

    /** Looks the tapped planning row back up from its [EventSummaryUi] id (`dayOccurrenceId`). */
    fun findEvent(dayOccurrenceId: String): WearEvent? = _planning.value?.weeks
        ?.asSequence()
        ?.flatMap { week -> week.days.asSequence() }
        ?.flatMap { day -> day.events.asSequence() }
        ?.firstOrNull { it.dayOccurrenceId == dayOccurrenceId }

    /** Sends [payload] to every connected node on [path]; the calendar phone answers. */
    private suspend fun sendToConnectedNodes(path: String, payload: ByteArray = byteArrayOf()) {
        withContext(Dispatchers.IO) {
            runCatching {
                val nodes = Tasks.await(Wearable.getNodeClient(context).connectedNodes)
                if (nodes.isEmpty()) {
                    Log.w(TAG, "send $path skipped: no connected phone node")
                }
                nodes.forEach { node ->
                    Tasks.await(Wearable.getMessageClient(context).sendMessage(node.id, path, payload))
                }
            }.onFailure { Log.e(TAG, "send $path failed", it) }
        }
    }

    /** Entry point of the watch-side message listener. */
    private fun onMessageReceived(message: MessageEvent) {
        when (message.path) {
            WearSyncProtocol.MESSAGE_EVENT_DETAIL -> runCatching { WearProtocolJson.decodeDetail(message.data.decodeToString()) }
                .onSuccess { detail -> _detailState.value = DetailState.Loaded(detail) }

            WearSyncProtocol.MESSAGE_EVENT_DETAIL_UNAVAILABLE -> _detailState.value = DetailState.Unavailable
        }
    }

    private fun handleDataEvents(dataEvents: DataEventBuffer) {
        Log.d(TAG, "onDataChanged: ${dataEvents.count} event(s)")
        dataEvents
            .filter { it.type == DataEvent.TYPE_CHANGED && it.dataItem.uri.path == WearSyncProtocol.DATA_ITEM_PATH }
            .forEach { dataEvent ->
                val raw = dataEvent.dataItem.data
                Log.d(TAG, "planning event: ${raw?.size ?: 0} bytes, head=${raw?.decodeToString(0, minOf(40, raw?.size ?: 0))}")
                raw?.let(::decodePlanning)?.let { planning ->
                    Log.d(TAG, "planning received: ${planning.weeks.size} weeks")
                    _planning.value = planning
                }
            }
    }

    private suspend fun readExistingPlanning() {
        runCatching {
            // `getDataItem` requires an exact `wear://<nodeId><path>` URI and the pushing node is
            // unknown here; scan the (tiny) DataItem set for our planning path instead.
            val buffer = Tasks.await(Wearable.getDataClient(context).getDataItems())
            try {
                for (index in 0 until buffer.count) {
                    val item = buffer.get(index)
                    if (item.uri.path != WearSyncProtocol.DATA_ITEM_PATH) continue
                    item.data?.let { raw ->
                        decodePlanning(raw)?.let { planning ->
                            Log.d(TAG, "persisted planning decoded: ${planning.weeks.size} weeks")
                            _planning.value = planning
                        }
                    }
                }
            } finally {
                buffer.release()
            }
        }.onFailure { Log.e(TAG, "reading persisted planning failed", it) }
    }

    private fun decodePlanning(raw: ByteArray): WearPlanningData? = runCatching {
        WearProtocolJson.decodePlanningBytes(raw)
    }.onFailure { Log.e(TAG, "planning decode failed", it) }.getOrNull()

    private companion object {
        const val TAG = "WearDataRepository"
    }
}
