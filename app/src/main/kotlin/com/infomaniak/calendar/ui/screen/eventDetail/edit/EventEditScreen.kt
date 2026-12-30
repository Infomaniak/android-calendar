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
package com.infomaniak.calendar.ui.screen.eventDetail.edit

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.infomaniak.calendar.components.eventdetail.form.EventForm
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.models.EventDetailRecurrence
import com.infomaniak.calendar.components.eventdetail.models.EventDraft
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendar
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailCalendarGroups
import com.infomaniak.calendar.components.foundation.models.RoomAvailability
import com.infomaniak.calendar.ui.component.topAppBar.SubmitTopAppBar
import com.infomaniak.calendar.ui.modifier.LocalSharedTransitionScope
import com.infomaniak.calendar.ui.navigation.LocalSharedViewModelStoreOwner
import com.infomaniak.calendar.ui.navigation.state.LocalSharedSnackbarHostState
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailSharedDataViewModel
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailUiState
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormNavigation
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormViewModel
import com.infomaniak.calendar.ui.screen.eventDetail.locationSearch.LocationSearchViewModel
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventScope
import com.infomaniak.calendar.ui.state.LocalWeekNumbering
import com.infomaniak.calendar.ui.theme.CalendarTheme
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.calendar.utils.withoutUiState
import com.infomaniak.core.common.utils.today
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import com.infomaniak.core.common.R as RCore

@Composable
fun EventEditScreen(
    occurrenceId: OccurrenceId,
    goBack: () -> Unit,
    goBackToCalendarView: () -> Unit,
    navigation: EventFormNavigation,
    modifier: Modifier = Modifier,
    viewModel: EventEditViewModel = viewModel(),
    eventDetailSharedDataViewModel: EventDetailSharedDataViewModel = viewModel(LocalSharedViewModelStoreOwner.current),
    eventFormViewModel: EventFormViewModel = viewModel(),
    locationSearchViewModel: LocationSearchViewModel = viewModel(),
) {
    val eventDetailUiState = eventDetailSharedDataViewModel.eventDetailUi.collectAsStateWithLifecycle().value
    val roomAvailability by locationSearchViewModel.pickedRoomAvailability.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        val event =
            eventDetailSharedDataViewModel.eventDetailUi.filterIsInstance<EventDetailUiState.Displayable.Success>().first()
        eventFormViewModel.initEdition(event.eventDetail)
    }

    val formState = eventFormViewModel.formState

    LaunchedEffect(formState) {
        formState?.let { locationSearchViewModel.followForm(it, editedOccurrenceId = occurrenceId) }
    }

    val initialDraft = eventFormViewModel.initialDraft
    val uiState = if (eventDetailUiState is EventDetailUiState.Displayable.Success
        && formState != null
        && initialDraft != null
    ) {
        EventEditScreenState.Success(
            eventFormState = formState,
            initialDraft = initialDraft,
            isRecurring = eventDetailUiState.eventDetail.isRecurring,
            isRecurrenceEqualWhenUpdated = when (val recurrence = eventDetailUiState.eventDetail.recurrence) {
                is EventDetailRecurrence.Recurrence -> recurrence.isRecurrenceEqualWhenUpdated
                EventDetailRecurrence.Single -> { _ -> true }
            },
        )
    } else {
        EventEditScreenState.Loading
    }

    LaunchedEffect(occurrenceId) {
        eventDetailSharedDataViewModel.setOccurrenceId(occurrenceId)
    }

    LaunchedEffect(Unit) {
        for (request in eventDetailSharedDataViewModel.goBackRequests) goBackToCalendarView()
    }

    val snackbarHostState = LocalSharedSnackbarHostState.current
    val errorText = stringResource(RCore.string.anErrorHasOccurred)

    LaunchedEffect(Unit) {
        for (error in eventFormViewModel.kMeetGenerationError) snackbarHostState?.showSnackbar(errorText)
    }

    EventEditScreen(
        uiState = uiState,
        roomAvailability = { roomAvailability },
        goBack = goBack,
        navigation = navigation,
        modifier = modifier,
        onSubmit = { scope, notifyAttendees ->
            val eventDraft = eventFormViewModel.formState?.toEventDraft() ?: return@EventEditScreen
            if (viewModel.submitEvent(occurrenceId, scope, notifyAttendees, eventDraft)) goBack()
        },
        onGenerateKMeetUrl = { eventFormViewModel.generateKMeetUrl() },
        sharedTransitionScope = LocalSharedTransitionScope.current,
        animatedVisibilityScope = LocalNavAnimatedContentScope.current,
    )
}

@Composable
private fun EventEditScreen(
    uiState: EventEditScreenState,
    roomAvailability: () -> RoomAvailability,
    goBack: () -> Unit,
    navigation: EventFormNavigation,
    onSubmit: (scope: RecurrentEventScope, notifyAttendees: Boolean) -> Unit,
    onGenerateKMeetUrl: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val scrollState = rememberScrollState()
    val isSubmitEnabled by remember(uiState) { derivedStateOf { isSubmitEnabled(uiState) } }

    Scaffold(
        topBar = {
            SubmitTopAppBar(
                goBack = goBack,
                onSubmit = onSubmit,
                isSubmitEnabled = { isSubmitEnabled },
                isRecurring = (uiState as? EventEditScreenState.Success)?.isRecurring ?: false,
                hasExistingRecurrenceChanged = {
                    if (uiState !is EventEditScreenState.Success) return@SubmitTopAppBar false
                    !uiState.isRecurrenceEqualWhenUpdated(uiState.eventFormState.toEventDraft())
                },
                hasAttendees = {
                    if (uiState !is EventEditScreenState.Success) return@SubmitTopAppBar false
                    uiState.initialDraft.attendees.isNotEmpty() || uiState.eventFormState.attendees.isNotEmpty()
                },
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
        modifier = modifier,
    ) { contentPadding ->
        when (uiState) {
            // Coming from the detail screen, the shared flow is already warm, so this is only hit when entering edit directly or
            // recreating the activity, but it still will be loaded from disk which is fast enough.
            EventEditScreenState.Loading -> Unit
            is EventEditScreenState.Success -> {
                EventForm(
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
                    modifier = Modifier.verticalScroll(scrollState),
                    contentPadding = contentPadding + Dimens.EventDetailScreensHorizontalPadding,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }
        }
    }
}

private fun isSubmitEnabled(uiState: EventEditScreenState): Boolean {
    return uiState is EventEditScreenState.Success
            && uiState.eventFormState.isValid()
            && uiState.eventFormState.toEventDraft().withoutUiState() != uiState.initialDraft.withoutUiState()
}

private sealed interface EventEditScreenState {
    object Loading : EventEditScreenState
    data class Success(
        val eventFormState: EventFormState,
        val initialDraft: EventDraft,
        val isRecurring: Boolean,
        val isRecurrenceEqualWhenUpdated: (EventDraft) -> Boolean = { true },
    ) : EventEditScreenState
}

@Preview
@Composable
private fun Preview() {
    CalendarTheme {
        Surface {
            val formState = remember {
                EventFormState.default(
                    calendar = previewEventDetailCalendar,
                    date = Clock.today(),
                    timeZone = TimeZone.currentSystemDefault(),
                    eventDuration = 1.hours,
                    calendars = previewEventDetailCalendarGroups,
                    recurrenceFormatter = { _, _ -> "Every day" },
                ).apply { titleTextState.setTextAndPlaceCursorAtEnd("Meeting on how to find funny preview titles") }
            }

            EventEditScreen(
                uiState = EventEditScreenState.Success(formState, initialDraft = formState.toEventDraft(), isRecurring = false),
                roomAvailability = { RoomAvailability.Available },
                goBack = {},
                navigation = EventFormNavigation(
                    goToAttendees = {},
                    goToTimeZoneSearch = {},
                    goToCustomReminder = {},
                    goToCustomRecurrence = {},
                    goToLocationSearch = {},
                    goToCalendarPicker = {},
                ),
                onSubmit = { _, _ -> },
                onGenerateKMeetUrl = {},
            )
        }
    }
}
