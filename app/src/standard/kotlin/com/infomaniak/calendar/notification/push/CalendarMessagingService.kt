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
package com.infomaniak.calendar.notification.push

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.infomaniak.calendar.MainApplication
import com.infomaniak.core.notifications.registration.NotificationsRegistrationManager
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.twofactorauth.back.notifications.TwoFactorAuthNotifications
import kotlinx.coroutines.runBlocking

class CalendarMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        NotificationsRegistrationManager.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        if (data["type"] != TwoFactorAuthNotifications.TYPE) {
            Log.w("CalendarApprovalPush", "Ignoring an unsupported FCM message type.")
            return
        }

        val appGraph = (application as MainApplication).appGraph
        val forwarded = runBlocking {
            routeApprovalPush(data, findUser = appGraph.accountUtils::getUserById) {
                appGraph.twoFactorAuthManager.onApprovalChallengePushed(
                    remoteMessageData = data,
                    remoteMessageSentTimeUtcMillis = message.sentTime,
                    remoteMessageTimeToLiveSeconds = message.ttl,
                )
            }
        }
        if (!forwarded) Log.w("CalendarApprovalPush", "Ignoring an approval push for an unknown or disconnected account.")
    }
}

/**
 * A push queued before a logout can arrive afterwards: only an account still connected can resolve its challenge.
 * Returns whether [onApproval] was called.
 */
internal suspend fun routeApprovalPush(
    data: Map<String, String>,
    findUser: suspend (Int) -> User?,
    onApproval: () -> Unit,
): Boolean {
    val userId = data["user_id"]?.toIntOrNull() ?: return false
    val user = findUser(userId) ?: return false
    if (user.apiToken.isTemporary) return false
    onApproval()
    return true
}
