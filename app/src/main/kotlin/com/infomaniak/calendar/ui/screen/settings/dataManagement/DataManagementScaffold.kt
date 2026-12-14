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

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.foundation.theme.ComponentColors
import com.infomaniak.calendar.ui.screen.settings.components.SettingShape
import com.infomaniak.calendar.ui.screen.settings.components.SettingTopAppBarScaffold
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.core.privacymanagement.theme.LocalPrivacyManagementTheme
import com.infomaniak.core.privacymanagement.theme.PrivacyManagementTheme
import com.infomaniak.designsystem.core.theme.EsdsTheme

/**
 * Setting scaffold for Core's privacy management content, styled like the other setting screens.
 *
 * [content] receives the [Modifier] placing it under the top app bar and the horizontal padding of the setting screens,
 * matching the `modifier` and `contentPadding` parameters of Core's content.
 */
@Composable
fun DataManagementScaffold(
    title: String,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable (modifier: Modifier, contentPadding: PaddingValues) -> Unit,
) {
    val horizontalPadding = PaddingValues(horizontal = EsdsTheme.spacing.xl)
    val theme = PrivacyManagementTheme(
        trackerContainerColor = ComponentColors.SegmentedItemColor,
        trackerContainerContentColor = MaterialTheme.colorScheme.onSurface,
        trackerContainerPadding = horizontalPadding,
        trackerContainerShape = SettingShape.Single.shape,
    )

    CompositionLocalProvider(LocalPrivacyManagementTheme provides theme) {
        SettingTopAppBarScaffold(title, goBack, modifier) { scaffoldPadding ->
            content(Modifier.padding(scaffoldPadding), horizontalPadding)
        }
    }
}

@Preview
@Composable
private fun Preview() {
    CalendarThemeForPreview {
        DataManagementScaffold(title = "Data management", goBack = {}) { modifier, contentPadding ->
            Text("Hello", modifier = modifier.padding(contentPadding))
        }
    }
}
