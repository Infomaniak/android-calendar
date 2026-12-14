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
package com.infomaniak.calendar.ui.screen.settings.dataManagement

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.core.privacymanagement.screencontent.PrivacyManagementTrackerContent
import com.infomaniak.core.privacymanagement.tracker.Tracker
import com.infomaniak.core.privacymanagement.tracker.TrackerPreviewParameterProvider

@Composable
fun SettingTrackerScreen(
    tracker: Tracker,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    settingTrackerViewModel: SettingTrackerViewModel = viewModel(),
) {
    val isAuthorized by settingTrackerViewModel.isAuthorized(tracker).collectAsStateWithLifecycle()

    SettingTrackerScreen(
        tracker = tracker,
        isAuthorized = { isAuthorized },
        onAuthorizationChange = { settingTrackerViewModel.setAuthorized(tracker, it) },
        goBack = goBack,
        modifier = modifier,
    )
}

@Composable
private fun SettingTrackerScreen(
    tracker: Tracker,
    isAuthorized: () -> Boolean?,
    onAuthorizationChange: (Boolean) -> Unit,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    DataManagementScaffold(stringResource(tracker.titleRes), goBack, modifier) { contentModifier, contentPadding ->
        // Waits for the stored consent before showing the switch. Otherwise, the switch shows a refusal and a tap writes the
        // opposite of a value the user never saw.
        val isLoaded = isAuthorized() != null
        if (isLoaded) PrivacyManagementTrackerContent(
            tracker = tracker,
            isTrackerEnabled = { isAuthorized() == true },
            onTrackerSwitchClick = onAuthorizationChange,
            modifier = contentModifier,
            contentPadding = contentPadding,
        )
    }
}

@Preview
@Composable
private fun Preview(@PreviewParameter(TrackerPreviewParameterProvider::class) tracker: Tracker) {
    CalendarThemeForPreview {
        SettingTrackerScreen(tracker = tracker, isAuthorized = { true }, onAuthorizationChange = {}, goBack = {})
    }
}
