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
package com.infomaniak.calendar.utils.account

import android.content.Context
import com.infomaniak.calendar.MainApplication
import com.infomaniak.calendar.secured.DavCredentialsManager
import com.infomaniak.core.auth.UserAccountUtils
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.common.cancellable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Inject
@SingleIn(AppScope::class)
class AccountUtils(
    appContext: Context,
    private val davCredentialsManager: DavCredentialsManager,
) : UserAccountUtils(appContext, { (appContext as MainApplication).userDataCleanableList }) {
    private val storedAccountsInitialization = RecoverableInitialization(
        CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineName("StoredAccountsInitialization")),
    )
    private val accountsMutex = Mutex()
    private val _areStoredAccountsInitialized = MutableStateFlow(false)
    val storedAccountsInitialized: Flow<Boolean> = _areStoredAccountsInitialized.asStateFlow()

    val emailsByUserId = users.map { user ->
        user.associateBy({ it.accountId }, { it.email })
    }

    /**
     * Makes stored accounts available to KMP and allows observers to await successful initialization.
     *
     * Failures do not publish readiness, so a later caller can retry. Cancellation is not converted to a recoverable result.
     */
    suspend fun awaitStoredAccountsInitialization(): Result<Unit> = storedAccountsInitialization.await {
        runCatching {
            accountsMutex.withLock {
                davCredentialsManager.initStoredCredentials(users.first())
                _areStoredAccountsInitialized.value = true
            }
        }.cancellable().onFailure { if (it is Error) throw it }
    }

    suspend fun addUser(calendarUser: CalendarUser) {
        accountsMutex.withLock {
            val user = calendarUser.user
            davCredentialsManager.addCredential(user = user, davCredentials = calendarUser.davCredentials)
            super.addUser(user)
        }
    }

    @Deprecated("Use addUser with a CalendarUser instead", replaceWith = ReplaceWith("addUser(calendarUser)"))
    override suspend fun addUser(user: User) {
        super.addUser(user)
    }

    override suspend fun removeUser(userId: Int) {
        accountsMutex.withLock {
            davCredentialsManager.removeCredential(userId.toLong())
            super.removeUser(userId)
        }
    }

    internal class RecoverableInitialization(private val scope: CoroutineScope) {
        private val mutex = Mutex()
        private var initialization: Deferred<Result<Unit>>? = null

        suspend fun await(initialize: suspend () -> Result<Unit>): Result<Unit> {
            val current = mutex.withLock {
                initialization?.takeIf { !it.isCompleted || it.awaitResult()?.isSuccess == true }?.let { return@withLock it }
                scope.async { initialize() }.also { initialization = it }
            }
            return runCatching { current.await().getOrThrow() }
                .cancellable()
                .onFailure { if (it is Error) throw it }
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun Deferred<Result<Unit>>.awaitResult(): Result<Unit>? = runCatching { getCompleted() }.getOrNull()
    }
}
