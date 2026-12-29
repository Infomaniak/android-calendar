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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.eventdetail.form.EditableReminders
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import com.infomaniak.calendar.ui.navigation.state.LocalSharedSnackbarHostState
import com.infomaniak.calendar.ui.screen.accounts.AccountClickableItem
import com.infomaniak.calendar.ui.screen.accounts.AccountInformationItem
import com.infomaniak.calendar.ui.screen.settings.components.SettingScaffold
import com.infomaniak.calendar.ui.screen.settings.components.SettingSection
import com.infomaniak.calendar.ui.screen.settings.components.SettingShape
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.core.ui.compose.preview.previewparameter.dummyUserOf
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import com.infomaniak.core.common.R as RCore

/**
 * The default reminders of the account [userId], or with `null`, the accounts to pick one from, unless there's only one, whose
 * default reminders are then shown right away.
 */
@Composable
fun DefaultRemindersScreen(
    userId: Int?,
    goToAccount: (userId: Int) -> Unit,
    goToCustomReminder: (userId: Int, isAllDay: Boolean, EventDetailUi.Reminder.Type) -> Unit,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    defaultRemindersViewModel: DefaultRemindersViewModel = viewModel(),
) {
    LaunchedEffect(userId) { defaultRemindersViewModel.bindUser(userId) }

    val snackbarHostState = LocalSharedSnackbarHostState.current
    val errorText = stringResource(RCore.string.anErrorHasOccurred)
    LaunchedEffect(Unit) {
        for (error in defaultRemindersViewModel.saveErrors) snackbarHostState?.showSnackbar(errorText)
    }

    val uiState by defaultRemindersViewModel.uiState.collectAsStateWithLifecycle()

    DefaultRemindersScreen(
        uiState = uiState,
        onAccountClick = goToAccount,
        onAddReminder = defaultRemindersViewModel::addReminder,
        onRemoveReminder = defaultRemindersViewModel::removeReminder,
        onCustomReminderClick = goToCustomReminder,
        goBack = goBack,
        modifier = modifier,
    )
}

@Composable
private fun DefaultRemindersScreen(
    uiState: DefaultRemindersUiState,
    onAccountClick: (userId: Int) -> Unit,
    onAddReminder: (userId: Int, isAllDay: Boolean, EventDetailUi.Reminder) -> Unit,
    onRemoveReminder: (userId: Int, isAllDay: Boolean, EventDetailUi.Reminder) -> Unit,
    onCustomReminderClick: (userId: Int, isAllDay: Boolean, EventDetailUi.Reminder.Type) -> Unit,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    SettingScaffold(stringResource(R.string.generalSettingsDefaultRemindersLabel), goBack, modifier) {
        when (uiState) {
            DefaultRemindersUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            is DefaultRemindersUiState.Accounts -> SettingSection {
                uiState.users.forEachIndexed { index, user ->
                    AccountClickableItem(
                        user = user,
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = uiState.users.size),
                        onClick = { onAccountClick(user.id) },
                    )
                }
            }
            is DefaultRemindersUiState.Account -> AccountDefaultReminders(
                account = uiState,
                onAdd = { isAllDay, reminder -> onAddReminder(uiState.user.id, isAllDay, reminder) },
                onRemove = { isAllDay, reminder -> onRemoveReminder(uiState.user.id, isAllDay, reminder) },
                onCustomReminderClick = { isAllDay, type -> onCustomReminderClick(uiState.user.id, isAllDay, type) },
            )
        }
    }
}

@Composable
private fun AccountDefaultReminders(
    account: DefaultRemindersUiState.Account,
    onAdd: (isAllDay: Boolean, EventDetailUi.Reminder) -> Unit,
    onRemove: (isAllDay: Boolean, EventDetailUi.Reminder) -> Unit,
    onCustomReminderClick: (isAllDay: Boolean, EventDetailUi.Reminder.Type) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.xl), modifier = modifier) {
        if (account.isShowingAccount) AccountInformationItem(user = account.user, shapes = SettingShape.Single)

        RemindersSection(
            title = stringResource(R.string.generalSettingsEventLabel),
            reminders = account.timed,
            isAllDay = false,
            onAdd = onAdd,
            onRemove = onRemove,
            onCustomReminderClick = onCustomReminderClick,
        )
        RemindersSection(
            title = stringResource(R.string.generalSettingsAllDayEventLabel),
            reminders = account.allDay,
            isAllDay = true,
            onAdd = onAdd,
            onRemove = onRemove,
            onCustomReminderClick = onCustomReminderClick,
        )
    }
}

@Composable
private fun RemindersSection(
    title: String,
    reminders: List<EventDetailUi.Reminder>,
    isAllDay: Boolean,
    onAdd: (isAllDay: Boolean, EventDetailUi.Reminder) -> Unit,
    onRemove: (isAllDay: Boolean, EventDetailUi.Reminder) -> Unit,
    onCustomReminderClick: (isAllDay: Boolean, EventDetailUi.Reminder.Type) -> Unit,
) {
    SettingSection(title = title) {
        EditableReminders(
            reminders = reminders,
            isAllDay = { isAllDay },
            onAdd = { onAdd(isAllDay, it) },
            onRemove = { onRemove(isAllDay, it) },
            onCustomReminderClick = { type -> onCustomReminderClick(isAllDay, type) },
        )
    }
}

@Preview
@Composable
private fun AccountsPreview() {
    CalendarThemeForPreview {
        DefaultRemindersScreen(
            uiState = DefaultRemindersUiState.Accounts(
                users = listOf(dummyUserOf(1, "Jane", "Doe"), dummyUserOf(2, "John", "Doe")),
            ),
            onAccountClick = {},
            onAddReminder = { _, _, _ -> },
            onRemoveReminder = { _, _, _ -> },
            onCustomReminderClick = { _, _, _ -> },
            goBack = {},
        )
    }
}

@Preview
@Composable
private fun AccountPreview() {
    CalendarThemeForPreview {
        DefaultRemindersScreen(
            uiState = DefaultRemindersUiState.Account(
                user = dummyUserOf(1, "Jane", "Doe"),
                isShowingAccount = true,
                timed = listOf(
                    previewReminder(EventDetailUi.Reminder.Type.Push, ReminderTime.Offset(-15.minutes)),
                    previewReminder(EventDetailUi.Reminder.Type.Email, ReminderTime.Offset(-1.hours)),
                ),
                allDay = listOf(previewReminder(EventDetailUi.Reminder.Type.Push, ReminderTime.Offset(-1.days + 9.hours))),
            ),
            onAccountClick = {},
            onAddReminder = { _, _, _ -> },
            onRemoveReminder = { _, _, _ -> },
            onCustomReminderClick = { _, _, _ -> },
            goBack = {},
        )
    }
}

private fun previewReminder(type: EventDetailUi.Reminder.Type, time: ReminderTime) = EventDetailUi.Reminder(type, time)
