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
import android.util.Log
import androidx.work.WorkManager
import androidx.work.await
import com.google.firebase.FirebaseApp
import com.infomaniak.calendar.MainApplication
import com.infomaniak.core.notifications.registration.NotificationsRegistrationManager
import com.infomaniak.core.twofactorauth.back.notifications.TwoFactorAuthNotifications
import kotlinx.coroutines.launch

class StandardApplication : MainApplication() {
    override val userDataCleanableList
        get() = super.userDataCleanableList + NotificationsRegistrationManager

    override fun onCreate() {
        super.onCreate()

        if (FirebaseApp.getApps(this).isEmpty()) {
            Log.w(TAG, "2FA push disabled: Calendar Firebase configuration is missing.")
            applicationScope.launch {
                WorkManager.getInstance(this@StandardApplication)
                    .cancelAllWorkByTag(RegisterUserDeviceWorker::class.java.name)
                    .await()
            }
            return
        }

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(TwoFactorAuthNotifications.channel())
        applicationScope.launch {
            NotificationsRegistrationManager.scheduleWorkerOnUpdate<RegisterUserDeviceWorker> {
                notificationManager.observeApprovalTopics()
            }
        }
    }

    private companion object {
        const val TAG = "CalendarApprovalPush"
    }
}
