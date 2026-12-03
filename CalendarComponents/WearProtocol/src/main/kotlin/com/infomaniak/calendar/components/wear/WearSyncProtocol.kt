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
package com.infomaniak.calendar.components.wear

/**
 * Channel and message paths of the phone ↔ watch synchronization.
 *
 * The planning itself travels over a persistent DataItem: the phone pushes
 * it whenever its calendar data changes and Google Play Services delivers it to the watch even when
 * the watch app is not running. The watch answers with request messages when it comes online or
 * when the user opens an event.
 */
object WearSyncProtocol {

    /** DataItem path carrying the JSON of [WearPlanningData]. */
    const val DATA_ITEM_PATH = "/calendar/planning"

    /** Watch → phone: ask the phone to re-push the planning DataItem now. */
    const val MESSAGE_REQUEST_SYNC = "/calendar/request_sync"

    /** Watch → phone: payload is the opaque `occurrenceId` string, asking for a [WearEventDetail]. */
    const val MESSAGE_GET_EVENT_DETAIL = "/calendar/get_event_detail"

    /** Phone → watch: payload is the JSON of a [WearEventDetail], sent to the requesting node. */
    const val MESSAGE_EVENT_DETAIL = "/calendar/event_detail"

    /** Phone → watch: the requested occurrence no longer exists; payload is the opaque `occurrenceId`. */
    const val MESSAGE_EVENT_DETAIL_UNAVAILABLE = "/calendar/event_detail_unavailable"
}
