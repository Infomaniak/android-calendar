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

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatFullDateInSentence
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatTimingUnderDate
import com.infomaniak.calendar.notification.NotificationHelper
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventThisOrAllEventsScope
import com.infomaniak.calendar.utils.toLocationUi
import com.infomaniak.core.common.utils.today
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Event
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventBounds
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationReply
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationStatus
import com.infomaniak.multiplatform_calendar.core.domain.model.event.toLocalizedRecurrenceString
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.time.Clock
import com.infomaniak.calendar.components.resources.R as RComponents
import com.infomaniak.core.common.R as RCore

object InvitationNotificationBuilder {

    /** `null` for a reply the notifications don't tell about, such as one going back to needing an answer. */
    suspend fun build(
        context: Context,
        channelId: String,
        change: InvitationChange,
        event: Event,
        avatar: Bitmap?,
        timeZone: TimeZone,
    ): Notification? {
        val recurrence = event.toLocalizedRecurrenceString()?.replaceFirstChar { it.lowercase(context.locale) }
        val lines = when (change) {
            is InvitationChange.NewInvitation -> newInvitationLines(context, event, recurrence, timeZone)
            is InvitationChange.AttendeeReplied -> replyLines(context, change, event) ?: return null
        }
        val occurrenceIdJson = Json.encodeToString(OccurrenceId.serializer(), event.occurrenceId)
        val title = event.title.ifBlank { context.getString(R.string.notificationUntitledEvent) }
        val text = lines.joinToString("\n")

        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(NotificationHelper.createSmallIcon(context))
            .setContentTitle(title)
            .setContentText(lines.first())
            .setLargeIcon(avatar)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(NotificationHelper.createOpenOccurrenceIntent(context, occurrenceIdJson))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .apply {
                if (change is InvitationChange.NewInvitation) {
                    val scope = if (recurrence == null) {
                        RecurrentEventThisOrAllEventsScope.ThisEvent
                    } else {
                        RecurrentEventThisOrAllEventsScope.AllEvents
                    }
                    replyActions.forEach { (reply, label) ->
                        val intent = InvitationReplyReceiver.pendingIntent(context, occurrenceIdJson, reply, scope)
                        addAction(0, context.getString(label), intent)
                    }
                }
            }
            .build()
    }

    private fun newInvitationLines(context: Context, event: Event, recurrence: String?, timeZone: TimeZone): List<String> {
        val locale = context.locale
        val currentYear = Clock.today(timeZone).year
        val start = event.timing.startIn(timeZone)
        val startDate = start.date.formatFullDateInSentence(locale, currentYear)
        val allDayDates = (event.timing.bounds as? EventBounds.AllDay)?.let { it.start..it.endInclusive }

        return listOfNotNull(
            context.getString(R.string.notificationInvitation, recurrence ?: startDate),
            recurrence?.let { context.getString(R.string.notificationInvitationStarting, startDate) },
            formatTimingUnderDate(
                start = start,
                end = event.timing.endIn(timeZone),
                allDayDates = allDayDates,
                allDayText = context.getString(RComponents.string.notificationAllDay),
                locale = locale,
                use24HourFormat = DateFormat.is24HourFormat(context),
                currentYear = currentYear,
            ),
            event.location?.toLocationUi()?.toNotificationText(),
            event.organizer?.let { context.getString(R.string.notificationInvitationBy, it.displayName ?: it.email) },
        )
    }

    private fun replyLines(context: Context, change: InvitationChange.AttendeeReplied, event: Event): List<String>? {
        val headline = when (change.status) {
            ParticipationStatus.Accepted -> R.string.notificationInvitationAccepted
            ParticipationStatus.Declined -> R.string.notificationInvitationDeclined
            ParticipationStatus.Tentative -> R.string.notificationInvitationTentative
            ParticipationStatus.NeedsAction, ParticipationStatus.Delegated -> return null
        }
        val attendee = event.attendees.firstOrNull { it.email.equals(change.attendeeEmail, ignoreCase = true) }
        val attendeeName = attendee?.displayName ?: change.attendeeEmail

        return listOf(context.getString(headline), context.getString(R.string.notificationInvitationBy, attendeeName))
    }

    private fun LocationUi.toNotificationText(): String {
        val parts = when (this) {
            is LocationUi.Place -> listOfNotNull(name, address)
            is LocationUi.Room -> listOfNotNull(name, address)
        }
        return parts.flatMap { it.lines() }.filter { it.isNotBlank() }.joinToString(", ")
    }

    private val replyActions = listOf(
        ParticipationReply.Accepted to RCore.string.buttonYes,
        ParticipationReply.Tentative to RCore.string.buttonMaybe,
        ParticipationReply.Declined to RCore.string.buttonNo,
    )

    private val Context.locale: Locale get() = resources.configuration.locales[0]
}
