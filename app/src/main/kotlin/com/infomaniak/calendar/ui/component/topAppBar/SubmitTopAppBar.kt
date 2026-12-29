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
package com.infomaniak.calendar.ui.component.topAppBar

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventScope
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.designsystem.core.theme.EsdsTheme

/** Submits the form with a plain [onSubmit], for forms that don't edit a recurrent event. */
@Composable
fun SubmitTopAppBar(
    goBack: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    isSubmitEnabled: () -> Boolean = { true },
    title: @Composable () -> Unit = {},
) {
    SubmitTopAppBar(
        goBack = goBack,
        modifier = modifier,
        title = title,
        submitButton = {
            TopAppBarButtons.SaveButton(onClick = onSubmit, enabled = isSubmitEnabled)
        },
    )
}

/**
 * Submits the form with the [RecurrentEventScope] the user picks when the edited event [isRecurring], and whether to notify
 * the attendees when it [hasAttendees].
 */
@Composable
fun SubmitTopAppBar(
    goBack: () -> Unit,
    onSubmit: (scope: RecurrentEventScope, notifyAttendees: Boolean) -> Unit,
    isRecurring: Boolean,
    hasExistingRecurrenceChanged: () -> Boolean,
    hasAttendees: () -> Boolean,
    modifier: Modifier = Modifier,
    isSubmitEnabled: () -> Boolean = { true },
    title: @Composable () -> Unit = {},
) {
    SubmitTopAppBar(
        goBack = goBack,
        modifier = modifier,
        title = title,
        submitButton = {
            TopAppBarButtons.SubmitButton(
                enabled = isSubmitEnabled,
                onSubmit = onSubmit,
                isRecurring = isRecurring,
                hasExistingRecurrenceChanged = hasExistingRecurrenceChanged,
                hasAttendees = hasAttendees,
            )
        },
    )
}

@Composable
private fun SubmitTopAppBar(
    goBack: () -> Unit,
    title: @Composable () -> Unit,
    submitButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        navigationIcon = { TopAppBarButtons.BackButton(onClick = goBack) },
        actions = { Row(Modifier.padding(end = EsdsTheme.spacing.lg)) { submitButton() } },
        title = title,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun SubmitTopAppBarPreview() {
    CalendarThemeForPreview {
        SubmitTopAppBar(goBack = {}, onSubmit = {}, title = { Text("Title") })
    }
}

@Preview
@Composable
private fun RecurrentSubmitTopAppBarPreview() {
    CalendarThemeForPreview {
        SubmitTopAppBar(
            goBack = {},
            onSubmit = { _, _ -> },
            isRecurring = true,
            hasExistingRecurrenceChanged = { false },
            hasAttendees = { false },
            isSubmitEnabled = { false },
        )
    }
}
