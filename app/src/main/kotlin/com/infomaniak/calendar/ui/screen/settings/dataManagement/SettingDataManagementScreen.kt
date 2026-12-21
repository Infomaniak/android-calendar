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

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.ui.screen.settings.components.SettingIcon
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.core.privacymanagement.screencontent.PrivacyManagementHomeContent
import com.infomaniak.core.privacymanagement.tracker.Tracker
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.ChevronRight
import kotlinx.collections.immutable.toImmutableList
import com.infomaniak.core.common.R as RCore

@Composable
fun SettingDataManagementScreen(
    goToTracker: (Tracker) -> Unit,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    DataManagementScaffold(
        title = stringResource(RCore.string.trackingManagementTitle),
        goBack = goBack,
        modifier = modifier,
    ) { contentModifier, contentPadding ->
        PrivacyManagementHomeContent(
            sourceUrl = SOURCE_CODE_URL,
            trackerList = Tracker.entries.toImmutableList(),
            onTrackerClick = goToTracker,
            modifier = contentModifier,
            contentPadding = contentPadding,
            divider = { Spacer(Modifier.height(ListItemDefaults.SegmentedGap)) },
            rightIcon = { SettingIcon(EsdsIcons.ChevronRight) },
        )
    }
}

private const val SOURCE_CODE_URL = "https://github.com/Infomaniak/android-calendar"

@Preview
@Composable
private fun Preview() {
    CalendarThemeForPreview {
        SettingDataManagementScreen(goToTracker = {}, goBack = {})
    }
}
