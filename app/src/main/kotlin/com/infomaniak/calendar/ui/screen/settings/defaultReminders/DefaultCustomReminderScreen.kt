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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.ui.navigation.LocalSharedViewModelStoreOwner
import com.infomaniak.calendar.ui.screen.eventDetail.customReminder.CustomReminderScreen

/**
 * Adds a custom default reminder, starting as an [initialType] one, to the account [userId], through the
 * [DefaultRemindersViewModel] of the screen it opens from.
 */
@Composable
fun DefaultCustomReminderScreen(
    userId: Int,
    isAllDay: Boolean,
    initialType: EventDetailUi.Reminder.Type,
    goBack: () -> Unit,
    modifier: Modifier = Modifier,
    defaultRemindersViewModel: DefaultRemindersViewModel = viewModel(LocalSharedViewModelStoreOwner.current), // shared from parent
) {
    CustomReminderScreen(
        isAllDay = isAllDay,
        initialType = initialType,
        onSubmit = { reminder ->
            defaultRemindersViewModel.addReminder(userId, isAllDay, reminder)
            goBack()
        },
        goBack = goBack,
        modifier = modifier,
    )
}
