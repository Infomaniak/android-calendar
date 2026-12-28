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

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.R
import com.infomaniak.calendar.ui.component.drawer.DrawerPreviewProvider
import com.infomaniak.calendar.ui.component.drawer.MenuDrawerViewModel
import com.infomaniak.calendar.ui.model.UserCalendarsUi
import com.infomaniak.calendar.ui.screen.settings.components.SettingItemOpen
import com.infomaniak.calendar.ui.screen.settings.components.SettingScaffold
import com.infomaniak.calendar.ui.screen.settings.components.SettingSection
import com.infomaniak.calendar.ui.screen.settings.components.SettingShape
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.network.AUTOLOG_URL
import com.infomaniak.core.network.LOGIN_ENDPOINT_URL
import com.infomaniak.core.network.TERMINATE_ACCOUNT_URL
import com.infomaniak.core.webview.ui.WebViewActivity
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.core.common.R as RCore

private val TERMINATE_ACCOUNT_FULL_URL = "$AUTOLOG_URL/?url=$TERMINATE_ACCOUNT_URL"
// The account deletion web page redirects to the login page once the account is deleted
private val URL_REDIRECT_SUCCESSFUL_ACCOUNT_DELETION = LOGIN_ENDPOINT_URL

@Composable
fun AccountActionsScreen(
    userId: Int,
    goBack: () -> Unit,
    modifier: Modifier = Modifier,
    accountsViewModel: AccountsViewModel = viewModel(),
    menuDrawerViewModel: MenuDrawerViewModel = viewModel(),
) {
    val calendarsUsers by menuDrawerViewModel.calendarsUsers.collectAsStateWithLifecycle()
    val user = calendarsUsers.firstOrNull { it.user.id == userId }?.user ?: return

    LaunchedEffect(accountsViewModel) {
        for (event in accountsViewModel.navigateBack) {
            goBack()
        }
    }

    val context = LocalContext.current
    val accountDeletionLauncher = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) accountsViewModel.removeUser(user.id)
    }

    AccountsActionsScreen(
        user = user,
        onBack = goBack,
        removeUser = { accountsViewModel.removeUser(user.id) },
        deleteAccount = { openAccountDeletion(context, user, accountDeletionLauncher) },
        modifier = modifier,
    )
}

private fun openAccountDeletion(context: Context, user: User, launcher: ActivityResultLauncher<Intent>) {
    WebViewActivity.startActivity(
        context = context,
        url = TERMINATE_ACCOUNT_FULL_URL,
        headers = mapOf("Authorization" to "Bearer ${user.apiToken.accessToken}"),
        urlToQuit = URL_REDIRECT_SUCCESSFUL_ACCOUNT_DELETION,
        activityResultLauncher = launcher,
    )
}

@Composable
private fun AccountsActionsScreen(
    user: User,
    onBack: () -> Unit,
    removeUser: () -> Unit,
    deleteAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLogoutDialog by remember { mutableStateOf(false) }

    SettingScaffold(title = user.displayName.toString(), goBack = onBack, modifier = modifier) {
        SettingSection {
            AccountItem(user = user, shapes = SettingShape.First)
            SettingItemOpen(
                shapes = SettingShape.Last,
                text = stringResource(R.string.buttonDeleteAccount),
                onClick = deleteAccount,
            )
        }

        FilledTonalButton(
            onClick = { showLogoutDialog = true },
            shape = EsdsTheme.radius.full,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = EsdsTheme.spacing.xl),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Text(
                stringResource(R.string.buttonLogOut),
                modifier = Modifier.padding(vertical = EsdsTheme.spacing.md),
            )
        }
    }

    if (showLogoutDialog) {
        LogoutDialog(
            user = user,
            onDismiss = { showLogoutDialog = false },
            onRemoveAccount = removeUser,
        )
    }
}

@Composable
private fun LogoutDialog(
    user: User,
    onDismiss: () -> Unit,
    onRemoveAccount: () -> Unit,
) {

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(RCore.string.confirmLogoutTitle)) },
        text = { Text(stringResource(RCore.string.confirmLogoutDescription, "${user.firstname} ${user.lastname}")) },
        confirmButton = {
            TextButton(
                onClick = {
                    onRemoveAccount()
                    onDismiss()
                },
            ) {
                Text(stringResource(RCore.string.buttonLogOut), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(RCore.string.buttonCancel)) }
        },
    )
}

@Preview
@Composable
private fun AccountsPreview(
    @PreviewParameter(DrawerPreviewProvider::class) calendarsUsers: List<UserCalendarsUi>,
) {
    CalendarThemeForPreview {
        AccountsActionsScreen(user = calendarsUsers.first().user, onBack = {}, removeUser = {}, deleteAccount = {})
    }
}
