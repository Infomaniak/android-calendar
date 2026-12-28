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
package com.infomaniak.calendar.ui.screen.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.R
import com.infomaniak.calendar.ui.component.drawer.DrawerPreviewProvider
import com.infomaniak.calendar.ui.component.drawer.MenuDrawerViewModel
import com.infomaniak.calendar.ui.component.topAppBar.TopAppBarButtons
import com.infomaniak.calendar.ui.model.UserCalendarsUi
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.designsystem.core.theme.EsdsTheme

@Composable
fun AccountsListScreen(
    goToAddAccount: () -> Unit,
    goBack: () -> Unit,
    goToAccountActions: (Int) -> Unit,
    modifier: Modifier = Modifier,
    menuDrawerViewModel: MenuDrawerViewModel = viewModel(),
) {
    val calendarsUsers by menuDrawerViewModel.calendarsUsers.collectAsStateWithLifecycle()

    AccountsListContent(
        calendarsUsers = { calendarsUsers },
        modifier = modifier,
        onAddAccount = goToAddAccount,
        onBack = goBack,
        onAccountClick = goToAccountActions,
    )
}

@Composable
private fun AccountsListContent(
    calendarsUsers: () -> List<UserCalendarsUi>,
    onAddAccount: () -> Unit,
    onAccountClick: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.accountsTitle)) },
                navigationIcon = { TopAppBarButtons.BackButton(onClick = onBack) },
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        val users = calendarsUsers()
        LazyColumn(
            contentPadding = paddingValues,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.padding(horizontal = EsdsTheme.spacing.xl),
        ) {
            itemsIndexed(
                items = users,
                key = { _, userCalendars -> userCalendars.user.id },
            ) { index, userCalendars ->
                AccountClickableItem(
                    user = userCalendars.user,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = users.size),
                    onClick = { onAccountClick(userCalendars.user.id) },
                )
            }

            item {
                FilledTonalButton(
                    onClick = onAddAccount,
                    shape = EsdsTheme.radius.full,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = EsdsTheme.spacing.xl),
                ) {
                    Text(stringResource(R.string.buttonAddAccount), modifier = Modifier.padding(vertical = EsdsTheme.spacing.md))
                }
            }
        }
    }
}

@Preview
@Composable
private fun AccountsListPreview(
    @PreviewParameter(DrawerPreviewProvider::class) calendarsUsers: List<UserCalendarsUi>,
) {
    CalendarThemeForPreview {
        AccountsListContent(calendarsUsers = { calendarsUsers }, onBack = {}, onAddAccount = {}, onAccountClick = {})
    }
}
