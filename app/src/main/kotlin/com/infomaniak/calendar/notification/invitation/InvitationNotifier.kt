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

import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import androidx.core.app.NotificationManagerCompat
import com.infomaniak.calendar.R
import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.utils.avatarData
import com.infomaniak.core.common.cancellable
import com.infomaniak.core.notifications.buildNotificationChannel
import com.infomaniak.core.notifications.createNotificationChannels
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Event
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Notifies the invitations [InvitationChangesSource] reports, in a channel of their own. */
@Inject
@SingleIn(AppScope::class)
class InvitationNotifier(
    private val appContext: Context,
    private val calendarManager: CalendarManager,
    private val timeZoneManager: TimeZoneManager,
    private val invitationChangesSource: InvitationChangesSource,
    private val avatarLoader: InvitationAvatarLoader,
) {
    fun startObserving(scope: CoroutineScope) {
        scope.launch {
            invitationChangesSource.changes.collect { change -> notify(change) }
        }
    }

    suspend fun notify(change: InvitationChange) {
        runCatching { postNotification(change) }
            .cancellable()
            .onFailure { exception -> SentryLog.e(TAG, "Failed to notify an invitation change", exception) }
    }

    private suspend fun postNotification(change: InvitationChange) {
        val timeZone = timeZoneManager.timeZone.first()
        val event = calendarManager.getOccurrence(change.occurrenceId, timeZone) ?: return
        createChannel()
        val avatar = loadAvatar(change, event)
        val notification = InvitationNotificationBuilder.build(appContext, CHANNEL_ID, change, event, avatar, timeZone)
            ?: return

        val notificationManager = NotificationManagerCompat.from(appContext)
        if (notificationManager.areNotificationsEnabled()) {
            runCatching { notificationManager.notify(change.notificationTag, NOTIFICATION_ID, notification) }
        }
    }

    /** The organizer's avatar for an invitation, the attendee's for their reply. */
    private suspend fun loadAvatar(change: InvitationChange, event: Event): Bitmap? = when (change) {
        is InvitationChange.NewInvitation -> event.organizer?.let {
            avatarLoader.load(it.displayName, it.email, it.avatar?.avatarData)
        }
        is InvitationChange.AttendeeReplied -> {
            val attendee = event.attendees.firstOrNull { it.email.equals(change.attendeeEmail, ignoreCase = true) }
            avatarLoader.load(attendee?.displayName, change.attendeeEmail, attendee?.avatarData)
        }
    }

    /** Created again before each notification, which only updates its name and description to the current language. */
    private fun createChannel() {
        val channel = buildNotificationChannel(
            channelId = CHANNEL_ID,
            name = appContext.getString(R.string.notificationChannelInvitationsTitle),
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            description = appContext.getString(R.string.notificationChannelInvitationsDescription),
        )
        appContext.createNotificationChannels(listOf(channel))
    }

    companion object {
        private const val TAG = "InvitationNotifier"
        private const val CHANNEL_ID = "event_invitations"
        const val NOTIFICATION_ID = 0
    }
}
