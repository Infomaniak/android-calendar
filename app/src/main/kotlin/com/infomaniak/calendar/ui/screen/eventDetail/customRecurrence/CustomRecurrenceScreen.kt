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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.form.component.CustomRecurrence
import com.infomaniak.calendar.components.eventdetail.form.component.RecurrenceState
import com.infomaniak.calendar.components.eventdetail.models.EventRecurrenceUi
import com.infomaniak.calendar.ui.component.topAppBar.SubmitTopAppBar
import com.infomaniak.calendar.ui.navigation.LocalSharedViewModelStoreOwner
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormViewModel
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.calendar.utils.bounds
import com.infomaniak.calendar.utils.toEventRecurrenceUi
import com.infomaniak.calendar.utils.toRecurrenceState
import com.infomaniak.calendar.utils.toSimpleRecurrence
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.recurrenceRule.ui.toRecurrenceRule
import com.infomaniak.multiplatform_calendar.recurrence.domain.model.event.recurrenceRule.toLocalizedString
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class CustomRecurrenceViewModel : ViewModel() { // TODO: Move to its own file
    @OptIn(ExperimentalCoroutinesApi::class)
    fun recurrenceText(
        recurrenceState: RecurrenceState,
        dateTime: LocalDateTime,
        timeZone: TimeZone,
        eventTiming: EventTiming,
    ): Flow<String> =
        snapshotFlow { recurrenceState.toEventRecurrenceUi().toSimpleRecurrence(dateTime.date) }
            .mapLatest { it.toRecurrenceRule(eventTiming).toLocalizedString(dateTime, timeZone) }
}

@Composable
fun CustomRecurrenceScreen(
    goBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomRecurrenceViewModel = viewModel(LocalSharedViewModelStoreOwner.current), // shared from parent
    eventFormViewModel: EventFormViewModel = viewModel(LocalSharedViewModelStoreOwner.current), // shared from parent
) {
    val formState = eventFormViewModel.formState ?: return // The parent provides it right away, so nothing to show
    val recurrenceState = rememberSaveable(saver = RecurrenceState.Saver) {
        (formState.recurrenceUi ?: EventRecurrenceUi.Default).toRecurrenceState(formState.dateAndTimeState.start.date)
    }

    // TODO: Check if these are the correct date inputs. Fix first day/last mismatch
    val recurrenceText by remember(recurrenceState, formState) {
        viewModel.recurrenceText(
            recurrenceState = recurrenceState,
            dateTime = formState.dateAndTimeState.start.dateTime,
            timeZone = formState.dateAndTimeState.start.timeZone,
            eventTiming = formState.toEventTiming(),
        )
    }.collectAsStateWithLifecycle(initialValue = "")

    CustomRecurrenceScreen(
        recurrenceState = recurrenceState,
        recurrenceText = { recurrenceText },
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
    recurrenceText: () -> String,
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
                // TODO: Add the title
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
                firstDayOfWeek = DayOfWeek.MONDAY, // TODO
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
            recurrenceText = { "Every 2 days, forever" },
            recurrenceState = EventRecurrenceUi.Default.toRecurrenceState(LocalDate(2026, 1, 1)),
            goBack = {},
            onSubmit = {},
        )
    }
}

private fun EventFormState.toEventTiming(): EventTiming = EventTiming(bounds = toEventDraft().bounds())
