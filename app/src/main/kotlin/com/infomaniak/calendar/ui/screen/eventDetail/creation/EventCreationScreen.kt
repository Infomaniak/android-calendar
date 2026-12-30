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
package com.infomaniak.calendar.ui.screen.eventDetail.creation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.eventdetail.form.EventForm
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendarGroups
import com.infomaniak.calendar.components.foundation.component.EmptyState
import com.infomaniak.calendar.components.foundation.models.RoomAvailability
import com.infomaniak.calendar.ui.component.topAppBar.SubmitTopAppBar
import com.infomaniak.calendar.ui.navigation.state.LocalSharedSnackbarHostState
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormNavigation
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormViewModel
import com.infomaniak.calendar.ui.screen.eventDetail.locationSearch.LocationSearchViewModel
import com.infomaniak.calendar.ui.state.LocalWeekNumbering
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.core.common.utils.today
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.CalendarCross
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import com.infomaniak.core.common.R as RCore

@Composable
fun EventCreationScreen(
    mode: EventCreationMode,
    goBack: () -> Unit,
    navigation: EventFormNavigation,
    modifier: Modifier = Modifier,
    eventCreationViewModel: EventCreationViewModel = viewModel(),
    eventFormViewModel: EventFormViewModel = viewModel(),
    locationSearchViewModel: LocationSearchViewModel = viewModel(),
) {
    val calendarsUiState by eventCreationViewModel.uiState.collectAsStateWithLifecycle()
    val roomAvailability by locationSearchViewModel.pickedRoomAvailability.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        eventFormViewModel.initCreation(mode)
    }

    val snackbarHostState = LocalSharedSnackbarHostState.current
    val errorText = stringResource(RCore.string.anErrorHasOccurred)

    LaunchedEffect(Unit) {
        for (error in eventFormViewModel.kMeetGenerationError) snackbarHostState?.showSnackbar(errorText)
    }

    val formState = eventFormViewModel.formState
    LaunchedEffect(formState) {
        formState?.let { locationSearchViewModel.followForm(it, editedOccurrenceId = null) }
    }

    val uiState = when (calendarsUiState) {
        EventCreationUiState.Loading -> EventCreationScreenState.Loading
        EventCreationUiState.NoWritableCalendar -> EventCreationScreenState.NoWritableCalendar
        is EventCreationUiState.Success -> {
            eventFormViewModel.formState?.let(EventCreationScreenState::Success) ?: EventCreationScreenState.Loading
        }
    }

    EventCreationScreen(
        uiState = uiState,
        roomAvailability = { roomAvailability },
        onGenerateKMeetUrl = { eventFormViewModel.generateKMeetUrl() },
        onSubmit = {
            val eventDraft = eventFormViewModel.formState?.toEventDraft() ?: return@EventCreationScreen
            if (eventCreationViewModel.submitEvent(eventDraft)) goBack()
        },
        modifier = modifier,
        goBack = goBack,
        navigation = navigation,
    )
}

@Composable
private fun EventCreationScreen(
    uiState: EventCreationScreenState,
    roomAvailability: () -> RoomAvailability,
    onGenerateKMeetUrl: () -> Unit,
    onSubmit: () -> Unit,
    goBack: () -> Unit,
    navigation: EventFormNavigation,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            SubmitTopAppBar(
                goBack = goBack,
                onSubmit = onSubmit,
                isSubmitEnabled = { isSubmitEnabled(uiState) },
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
        modifier = modifier,
    ) { contentPadding ->
        when (uiState) {
            EventCreationScreenState.Loading -> Unit
            EventCreationScreenState.NoWritableCalendar -> EmptyState(
                text = stringResource(R.string.noWritableCalendar),
                icon = EsdsIcons.CalendarCross,
                modifier = Modifier.padding(contentPadding),
            )
            is EventCreationScreenState.Success -> EventForm(
                state = uiState.eventFormState,
                firstDayOfWeek = LocalWeekNumbering.current.firstDayOfWeek,
                roomAvailability = roomAvailability,
                onAttendeesClick = navigation.goToAttendees,
                onLocationClick = navigation.goToLocationSearch,
                onTimeZoneClick = navigation.goToTimeZoneSearch,
                onCustomReminderClick = navigation.goToCustomReminder,
                onCustomRecurrenceClick = navigation.goToCustomRecurrence,
                onCalendarClick = navigation.goToCalendarPicker,
                onGenerateKMeetUrl = onGenerateKMeetUrl,
                contentPadding = contentPadding + Dimens.EventDetailScreensHorizontalPadding,
                modifier = Modifier.verticalScroll(scrollState),
            )
        }
    }
}

private fun isSubmitEnabled(uiState: EventCreationScreenState): Boolean {
    return uiState is EventCreationScreenState.Success && uiState.eventFormState.isValid()
}

private sealed interface EventCreationScreenState {
    data object Loading : EventCreationScreenState
    data object NoWritableCalendar : EventCreationScreenState
    data class Success(val eventFormState: EventFormState) : EventCreationScreenState
}

@Preview
@Composable
private fun EventCreationScreenPreview() {
    CalendarThemeForPreview {
        val state = remember {
            EventFormState.default(
                calendar = previewEventDetailCalendar,
                date = Clock.today(),
                timeZone = TimeZone.currentSystemDefault(),
                eventDuration = 1.hours,
                calendars = previewEventDetailCalendarGroups,
                recurrenceFormatter = { _, _ -> "Every day" },
            )
        }

        EventCreationScreen(
            uiState = EventCreationScreenState.Success(state),
            roomAvailability = { RoomAvailability.Available },
            onSubmit = {},
            goBack = {},
            onGenerateKMeetUrl = {},
            navigation = EventFormNavigation(
                goToAttendees = {},
                goToTimeZoneSearch = {},
                goToCustomReminder = {},
                goToCustomRecurrence = {},
                goToLocationSearch = {},
                goToCalendarPicker = {},
            ),
        )
    }
}

@Preview
@Composable
private fun PreviewEmptyWritableCalendar() {
    CalendarThemeForPreview {
        EventCreationScreen(
            uiState = EventCreationScreenState.NoWritableCalendar,
            roomAvailability = { RoomAvailability.Unknown },
            onSubmit = {},
            goBack = {},
            onGenerateKMeetUrl = {},
            navigation = EventFormNavigation(
                goToAttendees = {},
                goToTimeZoneSearch = {},
                goToCustomReminder = {},
                goToCustomRecurrence = {},
                goToLocationSearch = {},
                goToCalendarPicker = {},
            ),
        )
    }
}
