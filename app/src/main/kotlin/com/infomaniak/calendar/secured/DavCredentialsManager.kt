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
package com.infomaniak.calendar.secured

import com.infomaniak.calendar.data.CalendarDataValues
import com.infomaniak.calendar.utils.account.accountId
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.common.cancellable
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_calendar.core.domain.model.account.DavCredentials
import com.infomaniak.multiplatform_calendar.core.managers.AccountManager
import com.infomaniak.multiplatform_core.account.domain.model.AccessToken
import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Manager to sync accounts with KMP.
 *
 * Credentials are transparently encrypted and decrypted by [CalendarDataValues] via its serializer.
 * Accounts are initialized via [AccountManager] when credentials are saved or loaded at startup.
 */
@SingleIn(AppScope::class)
class DavCredentialsManager @Inject constructor(
    private val dataValues: CalendarDataValues,
    private val accountManager: AccountManager,
) {
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Initializes the accounts of [users] that have stored credentials. */
    suspend fun initStoredCredentials(users: List<User>) {
        val credentialsByUserId = dataValues.davCredentials.flow.first()
        users.forEach { user ->
            credentialsByUserId[user.accountId.value]?.let { initAccount(user, it) }
        }
    }

    suspend fun addCredential(user: User, davCredentials: DavCredentials) {
        dataValues.davCredentials.update { current -> current + (user.accountId.value to davCredentials) }
        initAccount(user, davCredentials)
    }

    suspend fun removeCredential(userId: Long) {
        dataValues.davCredentials.update { it - userId }
        managerScope.launch {
            runCatching { accountManager.removeAccount(AccountId(userId)) }
                .cancellable()
                .onFailure {
                    SentryLog.e(TAG, "Failed to remove the data of a disconnected account", it)
                }
        }
    }

    private suspend fun initAccount(user: User, davCredentials: DavCredentials) {
        accountManager.initAccount(user.accountId, davCredentials, AccessToken(user.apiToken.accessToken))
    }

    companion object {
        private const val TAG = "DavCredentialsManager"
    }
}
