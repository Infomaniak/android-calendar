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
package com.infomaniak.calendar.notification.invitation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.infomaniak.calendar.extensions.appGraph
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/**
 * Debug-only way to show an invitation notification while the sync doesn't report them, e.g.
 * `adb shell am broadcast -n com.infomaniak.calendar/.notification.invitation.DebugInvitationReceiver --es status accepted`.
 *
 * Extras, all optional: `occurrenceId` (an `OccurrenceId.value`, the next event with attendees by default), `status`
 * (`accepted`, `declined` or `tentative` to notify a reply rather than a new invitation) and `attendee` (the email of who
 * replied, the event's first attendee by default).
 */
class DebugInvitationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                runCatching { notify(context, intent) }.onFailure { Log.e(TAG, "Failed to show a debug invitation", it) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun notify(context: Context, intent: Intent) {
        val appGraph = context.appGraph
        val timeZone = appGraph.timeZoneManager.timeZone.first()
        val occurrenceId = intent.getStringExtra(EXTRA_OCCURRENCE_ID)?.let(OccurrenceId::parse)
            ?: findNextEventWithAttendees(context, timeZone)
            ?: run { Log.w(TAG, "No upcoming event to notify"); return }

        val status = intent.getStringExtra(EXTRA_STATUS)?.let { status ->
            ParticipationStatus.entries.firstOrNull { it.name.equals(status, ignoreCase = true) }
        }
        val change = if (status == null) {
            InvitationChange.NewInvitation(occurrenceId)
        } else {
            val attendee = intent.getStringExtra(EXTRA_ATTENDEE)
                ?: appGraph.calendarManager.getOccurrence(occurrenceId, timeZone)?.attendees?.firstOrNull()?.email
                ?: run { Log.w(TAG, "No attendee to reply"); return }
            InvitationChange.AttendeeReplied(occurrenceId, attendee, status)
        }

        appGraph.invitationNotifier.notify(change)
    }

    private suspend fun findNextEventWithAttendees(context: Context, timeZone: TimeZone): OccurrenceId? {
        val now = Clock.System.now()
        val events = context.appGraph.calendarManager.getDaySlices(now, now + SEARCHED_DURATION, timeZone)
            .toSortedMap()
            .values
            .flatten()
            .map { it.event }
        return (events.firstOrNull { it.hasAttendees } ?: events.firstOrNull())?.occurrenceId
    }

    companion object {
        private const val TAG = "DebugInvitationReceiver"
        private const val EXTRA_OCCURRENCE_ID = "occurrenceId"
        private const val EXTRA_STATUS = "status"
        private const val EXTRA_ATTENDEE = "attendee"
        private val SEARCHED_DURATION = 30.days
    }
}
