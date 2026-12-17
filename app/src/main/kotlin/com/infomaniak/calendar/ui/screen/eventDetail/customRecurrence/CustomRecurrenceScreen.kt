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
package com.infomaniak.calendar.ui.screen.eventDetail.customRecurrence

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.components.eventdetail.form.component.CustomRecurrence
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceState
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.calendar.ui.component.topAppBar.SubmitTopAppBar
import com.infomaniak.calendar.ui.navigation.LocalSharedViewModelStoreOwner
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormViewModel
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.calendar.utils.toEventRecurrenceUi
import com.infomaniak.calendar.utils.toRecurrenceState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

@Composable
fun CustomRecurrenceScreen(
    goBack: () -> Unit,
    modifier: Modifier = Modifier,
    eventFormViewModel: EventFormViewModel = viewModel(LocalSharedViewModelStoreOwner.current), // shared from parent
) {
    val formState = eventFormViewModel.formState ?: return // The parent provides it right away, so nothing to show
    val firstDayOfWeek by eventFormViewModel.firstDayOfWeek.collectAsStateWithLifecycle(initialValue = null)
    val recurrenceState = rememberSaveable(saver = RecurrenceState.Saver) {
        (formState.recurrenceUi ?: EventRecurrenceUi.Default).toRecurrenceState(formState.dateAndTimeState.start.date)
    }

    CustomRecurrenceScreen(
        recurrenceState = recurrenceState,
        firstDayOfWeek = { firstDayOfWeek },
        recurrenceText = { formState.formatRecurrence(recurrenceState.toEventRecurrenceUi()) },
        onSubmit = {
            formState.recurrenceUi = recurrenceState.toEventRecurrenceUi()
            goBack()
        },
        goBack = goBack,
        modifier = modifier,
    )
}

@Composable
private fun CustomRecurrenceScreen(
    recurrenceState: RecurrenceState,
    firstDayOfWeek: () -> DayOfWeek?,
    recurrenceText: @Composable () -> String,
    onSubmit: () -> Unit,
    goBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            SubmitTopAppBar(
                goBack = goBack,
                onSubmit = { onSubmit() },
                isRecurring = false,
                title = { Text(stringResource(R.string.customAlarmLabel)) },
            )
        },
        modifier = modifier,
    ) { contentPadding ->
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(Dimens.EventDetailScreensHorizontalPadding),
        ) {
            CustomRecurrence(
                recurrenceState = recurrenceState,
                firstDayOfWeek = firstDayOfWeek,
                recurrenceText = recurrenceText,
            )
        }
    }
}

@Preview
@Composable
private fun Preview() {
    CalendarThemeForPreview {
        CustomRecurrenceScreen(
            firstDayOfWeek = { DayOfWeek.MONDAY },
            recurrenceText = { "Every 2 days, forever" },
            recurrenceState = EventRecurrenceUi.Default.toRecurrenceState(LocalDate(2026, 1, 1)),
            goBack = {},
            onSubmit = {},
        )
    }
}
