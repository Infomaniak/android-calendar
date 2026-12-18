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

import android.app.NotificationManager
import com.infomaniak.calendar.MainApplication
import com.infomaniak.core.notifications.registration.NotificationsRegistrationManager
import kotlinx.coroutines.launch

class StandardApplication : MainApplication() {
    override val userDataCleanableList
        get() = super.userDataCleanableList + NotificationsRegistrationManager

    override fun onCreate() {
        super.onCreate()

        // MainApplication has already created the approval channel the registration observes.
        val notificationManager = getSystemService(NotificationManager::class.java)
        applicationScope.launch {
            NotificationsRegistrationManager.scheduleWorkerOnUpdate<RegisterUserDeviceWorker> {
                notificationManager.observeApprovalTopics()
            }
        }
    }
}
