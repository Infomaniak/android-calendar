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
import android.content.Context
import android.util.Log
import androidx.work.WorkerParameters
import com.infomaniak.calendar.di.metroAndroidExtensions.worker.MetroWorker
import com.infomaniak.calendar.di.metroAndroidExtensions.worker.WorkerInstanceFactory
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.core.common.isChannelEnabled
import com.infomaniak.core.common.isChannelEnabledFlow
import com.infomaniak.core.notifications.registration.AbstractNotificationsRegistrationWorker
import com.infomaniak.core.twofactorauth.back.notifications.TwoFactorAuthNotifications
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

@AssistedInject
class RegisterUserDeviceWorker(
    appContext: Context,
    @Assisted params: WorkerParameters,
    private val accountUtils: AccountUtils,
) : AbstractNotificationsRegistrationWorker(appContext, params) {
    override suspend fun getConnectedHttpClient(userId: Int) = accountUtils.getHttpClient(userId)

    override suspend fun currentTopicsForUser(userId: Int): List<String> = applicationContext
        .getSystemService(NotificationManager::class.java)
        .currentApprovalTopics()

    @MetroWorker(RegisterUserDeviceWorker::class)
    @ContributesIntoMap(scope = AppScope::class, binding = binding<WorkerInstanceFactory<*>>())
    @AssistedFactory
    interface Factory : WorkerInstanceFactory<RegisterUserDeviceWorker>
}

internal fun NotificationManager.observeApprovalTopics() = isChannelEnabledFlow(TwoFactorAuthNotifications.CHANNEL_ID)
    .map { it.toApprovalTopics() }
    .onStart { emit(currentApprovalTopics()) }
    .distinctUntilChanged()

private fun NotificationManager.currentApprovalTopics() =
    isChannelEnabled(TwoFactorAuthNotifications.CHANNEL_ID).toApprovalTopics()

internal fun Boolean?.toApprovalTopics(onMissingChannel: () -> Unit = {
    Log.w("CalendarApprovalPush", "The 2FA notification channel is missing.")
}): List<String> = when (this) {
    true -> listOf(TwoFactorAuthNotifications.TOPIC)
    false -> emptyList()
    null -> {
        onMissingChannel()
        emptyList()
    }
}
