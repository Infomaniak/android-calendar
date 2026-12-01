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
package com.infomaniak.calendar.ui.screen.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.ui.component.topAppBar.TopAppBarButtons
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.core.ui.compose.theme.LocalIsThemeDarkMode
import com.infomaniak.designsystem.core.theme.EsdsTheme

/**
 * Default aspect of a setting screen scaffold for most simple cases.
 */
@Composable
fun SettingScaffold(
    title: String,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    SettingTopAppBarScaffold(title, goBack, modifier) { contentPadding ->
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = EsdsTheme.spacing.xl),
            content = content,
        )
    }
}

/**
 * Setting screen scaffold for content that lays itself out and scrolls on its own, like the screens shared through Core.
 */
@Composable
fun SettingTopAppBarScaffold(
    title: String,
    goBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            // The TopAppBar background naturally animates its color when it changes. This triggers by error when changing between
            // light and dark theme here. Restarts TopAppBar's container color animation so it skips animating.
            key(LocalIsThemeDarkMode.current) {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = { goBack?.let { TopAppBarButtons.BackButton(onClick = it) } },
                )
            }
        },
        modifier = modifier,
        content = content,
    )
}

@Preview
@Composable
private fun Preview() {
    CalendarThemeForPreview {
        SettingScaffold(title = "Settings", goBack = {}) {
            Text("Hello", style = MaterialTheme.typography.displayLargeEmphasized)
        }
    }
}

@Preview
@Composable
private fun TopAppBarScaffoldPreview() {
    CalendarThemeForPreview {
        SettingTopAppBarScaffold(title = "Settings", goBack = {}) { contentPadding ->
            Text("Hello", style = MaterialTheme.typography.displayLargeEmphasized, modifier = Modifier.padding(contentPadding))
        }
    }
}
