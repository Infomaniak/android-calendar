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

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.infomaniak.calendar.extensions.appGraph
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventThisOrAllEventsScope
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationReply
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** Sends the reply picked in an invitation notification, which is put back if it can't be sent. */
class InvitationReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val occurrenceIdJson = intent.getStringExtra(EXTRA_OCCURRENCE_ID_JSON) ?: return
        val occurrenceId = Json.decodeFromString(OccurrenceId.serializer(), occurrenceIdJson)
        val reply = intent.getStringExtra(EXTRA_REPLY)?.let(ParticipationReply::valueOf) ?: return
        val scope = intent.getStringExtra(EXTRA_SCOPE)?.let(RecurrentEventThisOrAllEventsScope::valueOf) ?: return
        val change = InvitationChange.NewInvitation(occurrenceId)

        NotificationManagerCompat.from(context).cancel(change.notificationTag, InvitationNotifier.NOTIFICATION_ID)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val isSent = context.appGraph.backgroundEventComposer.updateParticipationStatus(occurrenceId, scope, reply)
                if (!isSent) {
                    SentryLog.w(TAG, "Failed to send an invitation reply from its notification")
                    context.appGraph.invitationNotifier.notify(change)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "InvitationReplyReceiver"
        private const val EXTRA_OCCURRENCE_ID_JSON = "occurrenceIdJson"
        private const val EXTRA_REPLY = "reply"
        private const val EXTRA_SCOPE = "scope"

        fun pendingIntent(
            context: Context,
            occurrenceIdJson: String,
            reply: ParticipationReply,
            scope: RecurrentEventThisOrAllEventsScope,
        ): PendingIntent {
            val intent = Intent(context, InvitationReplyReceiver::class.java)
                .setAction("$occurrenceIdJson#$reply")
                .putExtra(EXTRA_OCCURRENCE_ID_JSON, occurrenceIdJson)
                .putExtra(EXTRA_REPLY, reply.name)
                .putExtra(EXTRA_SCOPE, scope.name)
            return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
