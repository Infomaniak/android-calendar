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
package com.infomaniak.calendar.ui.screen.eventDetail.form

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.eventdetail.form.KMeetUrlCheck
import com.infomaniak.calendar.components.eventdetail.form.Saver
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.EventDraft
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.ui.screen.eventDetail.EventCreationCalendarsUseCase
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailUiState
import com.infomaniak.calendar.ui.screen.eventDetail.EventLoader
import com.infomaniak.calendar.ui.screen.eventDetail.creation.EventCreationMode
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.managers.CalendarBookableResourcesManager
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Holds the [EventFormState] of an event form, shared with the screens it opens through its ViewModelStore.
 *
 * The form is saved as a whole in the [SavedStateHandle], so the screens it opens find it even when restored alone. The form's
 * screen initializes it: a restored form wins over the loaded one, and the calendars it can be put in are observed, never saved.
 */
@OptIn(SavedStateHandleSaveableApi::class)
@AssistedInject
class EventFormViewModel(
    @Assisted private val savedStateHandle: SavedStateHandle,
    private val eventCreationCalendarsUseCase: EventCreationCalendarsUseCase,
    private val eventLoader: EventLoader,
    private val settingsDataValues: SettingsDataValues,
    private val timeZoneManager: TimeZoneManager,
    private val calendarManager: CalendarManager,
    private val calendarBookableResourcesManager: CalendarBookableResourcesManager,
) : ViewModel() {
    /** The form once loaded, for the screens it opens. */
    var formState: EventFormState? by savedStateHandle.saveable(FORM_KEY, stateSaver = NullableFormSaver) { mutableStateOf(null) }
        private set

    var initialDraft: EventDraft? by savedStateHandle.saveable(INITIAL_DRAFT_KEY) { mutableStateOf<EventDraft?>(null) }
        private set

    val firstDayOfWeek = settingsDataValues.firstDayOfWeek.flow

    private var isInitialized = false

    private var generateKMeetJob: Job? = null
    private val _kMeetGenerationError = Channel<Unit>(Channel.CONFLATED)
    val kMeetGenerationError: ReceiveChannel<Unit> = _kMeetGenerationError

    init {
        viewModelScope.launch { checkKMeetUrls() }
    }

    /** Checks each kMeet URL typed in the form, in its chosen calendar, as the form can't be saved before. */
    private suspend fun checkKMeetUrls() {
        snapshotFlow { formState?.let { it to it.kMeetUrlToCheck } }.collectLatest { pair ->
            val (formState, check) = pair ?: return@collectLatest
            if (check == null) return@collectLatest
            formState.setKMeetUrlValidity(check, isValid = isValidMeetRoomUrl(check))
        }
    }

    /** Failures don't flag the URL as invalid, so they never block saving. */
    private suspend fun isValidMeetRoomUrl(check: KMeetUrlCheck): Boolean = runCatching {
        calendarManager.isValidMeetRoomUrl(CalendarId(check.calendarId), check.url)
    }.getOrElse {
        if (it is CancellationException) throw it
        SentryLog.e(TAG, "Failed to validate a kMeet room URL", it)
        true
    }

    fun initCreation(mode: EventCreationMode) {
        if (isInitialized) return
        isInitialized = true

        viewModelScope.launch {
            if (formState != null) return@launch
            formState = initFormState(mode)
        }
    }

    private suspend fun initFormState(mode: EventCreationMode): EventFormState {
        val creationCalendars = eventCreationCalendarsUseCase.creationCalendars.filterNotNull().first()
        val timeZone = timeZoneManager.timeZone.first()

        suspend fun emptyForm(mode: EventCreationMode): EventFormState = FormInitializer.emptyForm(
            date = mode.date,
            timeZone = timeZone,
            eventDuration = settingsDataValues.defaultEventDuration.flow.first(),
            creationCalendars = creationCalendars,
        )

        suspend fun duplicateForm(
            eventState: EventDetailUiState.Displayable.Success,
        ): EventFormState = FormInitializer.duplicateForm(
            date = mode.date,
            eventState = eventState,
            defaultEventDuration = settingsDataValues.defaultEventDuration.flow.first(),
            creationCalendars = creationCalendars,
            defaultTimeZone = timeZone,
            getBookableResources = { calendarId ->
                calendarBookableResourcesManager.observeResources(CalendarId(calendarId)).firstOrNull()
            },
        )

        suspend fun EventDetailUiState.createDuplicateForm(): EventFormState = when (this) {
            is EventDetailUiState.Displayable.Success -> duplicateForm(this)
            EventDetailUiState.Displayable.Loading, // Impossible
            EventDetailUiState.Unavailable -> emptyForm(mode)
        }

        return when (mode) {
            is EventCreationMode.Empty -> emptyForm(mode)
            is EventCreationMode.TimeRange -> FormInitializer.timeRangeForm(mode.start, mode.end, timeZone, creationCalendars)
            is EventCreationMode.Duplicate -> {
                val eventState = eventLoader
                    .eventDetailUi(eventLoader.eventAndCalendar(mode.occurrenceId))
                    .first { it !is EventDetailUiState.Displayable.Loading }

                eventState.createDuplicateForm()
            }
        }
    }

    /** @param event The edited event, already loaded by the event detail, kept up to date here afterward. */
    fun initEdition(event: EventDetailUi) {
        if (isInitialized) return
        isInitialized = true

        viewModelScope.launch {
            if (formState != null && initialDraft != null) return@launch
            val loadedForm = FormInitializer.editForm(
                event = event,
                defaultTimeZone = timeZoneManager.timeZone.first(),
                defaultEventDuration = settingsDataValues.defaultEventDuration.flow.first(),
            )
            if (initialDraft == null) initialDraft = loadedForm.toEventDraft()
            if (formState == null) formState = loadedForm
        }
    }

    fun generateKMeetUrl() {
        val formState = formState ?: return
        if (generateKMeetJob?.isActive == true) return

        formState.beginKMeetUrlGeneration()
        generateKMeetJob = viewModelScope.launch {
            runCatching {
                calendarManager.generateMeetRoom(CalendarId(formState.calendar.id))
            }.onSuccess { room ->
                formState.setKMeetUrl(room.url)
            }.onFailure {
                formState.restoreKMeetUrlAfterGeneration()
                if (it is CancellationException) throw it
                SentryLog.e(TAG, "generateKMeetUrl() failed", it)
                _kMeetGenerationError.trySend(Unit)
            }
        }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(EventFormViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): EventFormViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): EventFormViewModel
    }

    companion object {
        private const val FORM_KEY = "form"
        private const val INITIAL_DRAFT_KEY = "initialDraft"
        private const val TAG = "EventFormViewModel"

        private val formSaver = EventFormState.Saver(FormInitializer.recurrenceFormatter)
        private val NullableFormSaver = Saver<EventFormState?, Any>(
            save = { formState -> formState?.let { with(formSaver) { save(it) } } },
            restore = formSaver::restore,
        )
    }
}
