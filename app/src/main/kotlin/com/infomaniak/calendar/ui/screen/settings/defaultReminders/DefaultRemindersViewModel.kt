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
package com.infomaniak.calendar.ui.screen.settings.defaultReminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.model.settings.StoredAllDayReminder
import com.infomaniak.calendar.model.settings.toReminder
import com.infomaniak.calendar.model.settings.toStoredAllDayReminder
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.calendar.utils.toDefaultReminder
import com.infomaniak.calendar.utils.toReminder
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_calendar.core.domain.model.settings.DefaultReminder
import com.infomaniak.multiplatform_calendar.core.domain.model.settings.DefaultReminderId
import com.infomaniak.multiplatform_calendar.core.managers.SettingsManager
import com.infomaniak.multiplatform_core.account.domain.model.AccountId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * The default reminders of an account: those of timed events, synced with the server, and those of all-day events, kept on
 * the device for now.
 *
 * Timed reminders show their edits at once, while they're saved one after the other; a failed save goes back to the server's
 * reminders once no other save is pending.
 */
@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class DefaultRemindersViewModel(
    accountUtils: AccountUtils,
    private val settingsManager: SettingsManager,
    private val settingsDataValues: SettingsDataValues,
) : ViewModel() {

    private val requestedUser = MutableStateFlow<RequestedUser?>(null)

    /** The timed reminders shown while they're being saved, in place of the server's ones. */
    private val pendingTimed = MutableStateFlow<TimedEntries?>(null)
    private var pendingTimedSaves = 0
    private var saveTimedJob: Job? = null

    /** The last timed reminders sent, whose new ones keep their [EventDetailUi.Reminder.uiId] once the server gives them an id. */
    private var lastSentTimed = emptyList<TimedEntry>()
    private val uiIdsByServerId = mutableMapOf<String, String>()
    private var shownTimed: TimedEntries? = null

    private val _saveErrors = Channel<Unit>(Channel.CONFLATED)
    val saveErrors: ReceiveChannel<Unit> = _saveErrors

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DefaultRemindersUiState> = combine(
        requestedUser.filterNotNull(),
        accountUtils.users.map { users -> users.sortedBy { it.displayName.orEmpty() } },
    ) { requested, users -> requested to users }
        .flatMapLatest { (requested, users) ->
            val user = if (requested.userId == null) users.singleOrNull() else users.find { it.id == requested.userId }
            when {
                user != null -> accountState(user, isShowingAccount = requested.userId != null)
                requested.userId == null -> flowOf(DefaultRemindersUiState.Accounts(users))
                else -> flowOf(DefaultRemindersUiState.Loading)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), DefaultRemindersUiState.Loading)

    /** @param userId The account to show, or `null` for the accounts, or the only account's reminders if there's only one. */
    fun bindUser(userId: Int?) {
        requestedUser.value = RequestedUser(userId)
    }

    fun addReminder(userId: Int, isAllDay: Boolean, reminder: EventDetailUi.Reminder) {
        if (isAllDay) {
            val storedReminder = reminder.toStoredAllDayReminder() ?: return
            editAllDayReminders(userId) { it + storedReminder }
        } else {
            editTimedReminders(AccountId(userId.toLong())) { it + TimedEntry(reminder, id = null) }
        }
    }

    fun removeReminder(userId: Int, isAllDay: Boolean, reminder: EventDetailUi.Reminder) {
        if (isAllDay) {
            editAllDayReminders(userId) { reminders -> reminders.filterNot { it.id == reminder.uiId } }
        } else {
            editTimedReminders(AccountId(userId.toLong())) { entries -> entries.filterNot { it.reminder == reminder } }
        }
    }

    private fun accountState(user: User, isShowingAccount: Boolean): Flow<DefaultRemindersUiState> {
        val accountId = AccountId(user.id.toLong())
        return combine(
            timedEntries(accountId),
            settingsDataValues.temporaryAllDayDefaultReminders.flow.map { remindersByAccount ->
                remindersByAccount[accountId.value].orEmpty().map { it.toReminder() }
            },
        ) { timed, allDay ->
            shownTimed = TimedEntries(accountId, timed)
            DefaultRemindersUiState.Account(
                user = user,
                isShowingAccount = isShowingAccount,
                timed = timed.map { it.reminder },
                allDay = allDay,
            )
        }
    }

    private fun timedEntries(accountId: AccountId): Flow<List<TimedEntry>> = combine(
        settingsManager.observeDefaultReminders(accountId),
        pendingTimed,
    ) { serverReminders, pending ->
        pending?.takeIf { it.accountId == accountId }?.entries ?: serverReminders.toTimedEntries()
    }

    private fun List<DefaultReminder>.toTimedEntries(): List<TimedEntry> {
        val unclaimedNewEntries = lastSentTimed.filterTo(mutableListOf()) { it.id == null }
        return mapNotNull { serverReminder ->
            val serverId = serverReminder.id?.value
            val reminder = serverReminder.toReminder() ?: return@mapNotNull null
            val uiId = serverId?.let(uiIdsByServerId::get)
                ?: unclaimedNewEntries.claimSame(reminder)?.reminder?.uiId
                ?: serverId
                ?: reminder.uiId
            if (serverId != null) uiIdsByServerId[serverId] = uiId
            TimedEntry(reminder.copy(uiId = uiId), serverReminder.id)
        }
    }

    /** Removes and returns the first entry of the same kind as [reminder], if any. */
    private fun MutableList<TimedEntry>.claimSame(reminder: EventDetailUi.Reminder): TimedEntry? {
        val index = indexOfFirst { it.reminder.type == reminder.type && it.reminder.time == reminder.time }
        return if (index == -1) null else removeAt(index)
    }

    private fun editTimedReminders(accountId: AccountId, edit: (List<TimedEntry>) -> List<TimedEntry>) {
        val currentEntries = (pendingTimed.value ?: shownTimed)?.takeIf { it.accountId == accountId }?.entries.orEmpty()
        pendingTimed.value = TimedEntries(accountId, edit(currentEntries))
        pendingTimedSaves++

        val previousSave = saveTimedJob
        saveTimedJob = viewModelScope.launch {
            previousSave?.join()
            // The latest edits, so edits made while a previous save ran are all sent at once
            val entries = pendingTimed.value?.entries.orEmpty()
            val isSaved = saveTimedReminders(accountId, entries)
            pendingTimedSaves--
            if (pendingTimedSaves == 0) {
                // Until the server's reminders are the saved ones, so they don't briefly show the previous ones
                if (isSaved) awaitServerReminders(accountId, entries)
                if (pendingTimedSaves == 0) pendingTimed.value = null
            }
        }
    }

    private suspend fun saveTimedReminders(accountId: AccountId, entries: List<TimedEntry>): Boolean = runCatching {
        lastSentTimed = entries
        settingsManager.setDefaultReminders(accountId, entries.mapNotNull { it.reminder.toDefaultReminder(it.id) })
    }.fold(
        onSuccess = { true },
        onFailure = {
            if (it is CancellationException) throw it
            SentryLog.e(TAG, "saveTimedReminders() failed", it)
            _saveErrors.trySend(Unit)
            false
        },
    )

    private suspend fun awaitServerReminders(accountId: AccountId, entries: List<TimedEntry>) {
        val sentReminders = entries.map { it.reminder.type to it.reminder.time }
        withTimeoutOrNull(SERVER_REMINDERS_TIMEOUT) {
            settingsManager.observeDefaultReminders(accountId).first { serverReminders ->
                serverReminders.mapNotNull { it.toReminder() }.map { it.type to it.time } == sentReminders
            }
        }
    }

    private fun editAllDayReminders(
        userId: Int,
        edit: (List<StoredAllDayReminder>) -> List<StoredAllDayReminder>,
    ) {
        val accountId = userId.toLong()
        viewModelScope.launch {
            settingsDataValues.temporaryAllDayDefaultReminders.update { remindersByAccount ->
                remindersByAccount + (accountId to edit(remindersByAccount[accountId].orEmpty()))
            }
        }
    }

    private data class RequestedUser(val userId: Int?)

    private data class TimedEntries(val accountId: AccountId, val entries: List<TimedEntry>)

    /** @param id The server's id of the reminder, `null` for one not saved yet. */
    private data class TimedEntry(val reminder: EventDetailUi.Reminder, val id: DefaultReminderId?)

    companion object {
        private const val TAG = "DefaultRemindersViewModel"
        private val SERVER_REMINDERS_TIMEOUT = 5.seconds
    }
}

sealed interface DefaultRemindersUiState {
    data object Loading : DefaultRemindersUiState

    data class Accounts(val users: List<User>) : DefaultRemindersUiState

    /** @param isShowingAccount Whether to show which account they are, when it isn't the only one. */
    data class Account(
        val user: User,
        val isShowingAccount: Boolean,
        val timed: List<EventDetailUi.Reminder>,
        val allDay: List<EventDetailUi.Reminder>,
    ) : DefaultRemindersUiState
}
