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
package com.infomaniak.calendar.ui.screen.eventDetail.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.infomaniak.calendar.components.foundation.models.OrganizerSource
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.state.AttendeesSearchState
import com.infomaniak.calendar.manager.BackgroundEventComposer
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailUiState
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventScope
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventThisOrAllEventsScope
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.ParticipationReply
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch

@AssistedInject
class EventDetailViewModel(
    @Assisted private val savedStateHandle: SavedStateHandle,
    private val backgroundEventComposer: BackgroundEventComposer,
) : ViewModel() {
    private var isDeleteRequested = false

    private val _participationUpdateFailures = Channel<Unit>(Channel.CONFLATED)
    val participationUpdateFailures: ReceiveChannel<Unit> = _participationUpdateFailures

    /** `false` when the deletion was already requested: the request is ignored. */
    fun deleteEvent(occurrenceId: OccurrenceId, scope: RecurrentEventScope): Boolean {
        if (isDeleteRequested) return false
        isDeleteRequested = true

        backgroundEventComposer.deleteEvent(occurrenceId, scope)

        return true
    }

    fun updateParticipationStatus(
        occurrenceId: OccurrenceId,
        status: ParticipationStatus,
        scope: RecurrentEventThisOrAllEventsScope,
    ) {
        val reply = when (status) {
            ParticipationStatus.Accepted -> ParticipationReply.Accepted
            ParticipationStatus.Declined -> ParticipationReply.Declined
            ParticipationStatus.Tentative -> ParticipationReply.Tentative
            else -> return
        }
        
        viewModelScope.launch {
            if (!backgroundEventComposer.updateParticipationStatus(occurrenceId, scope, reply)) {
                _participationUpdateFailures.send(Unit)
            }
        }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(EventDetailViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): EventDetailViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): EventDetailViewModel
    }
}

private suspend fun StateFlow<EventDetailUiState>.synchronizeTo(attendeesSearchState: AttendeesSearchState<OrganizerSource.Static>) {
    filterIsInstance<EventDetailUiState.Displayable.Success>().collect { event ->
        attendeesSearchState.participants.clear()
        attendeesSearchState.participants.addAll(event.eventDetail.attendees.all)
        attendeesSearchState.organizerSource = OrganizerSource.Static(event.eventDetail.organizer)
    }
}
