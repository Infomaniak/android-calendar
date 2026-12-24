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
package com.infomaniak.calendar.ui.screen.eventDetail.locationSearch

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infomaniak.calendar.components.eventdetail.form.EventFormState
import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.calendar.components.foundation.models.RoomAvailability
import com.infomaniak.calendar.components.foundation.models.SearchableText
import com.infomaniak.calendar.manager.PlaceSearcher
import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.core.common.cancellable
import com.infomaniak.multiplatform_calendar.bookable_resources.domain.model.BookableResource
import com.infomaniak.multiplatform_calendar.bookable_resources.domain.model.BookableResourceUuid
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventEditData
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventTiming
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.managers.CalendarBookableResourcesManager
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.seconds

/**
 * The results of the event form's location search, shared through the form's ViewModelStore: the form loads the rooms as
 * soon as it opens, so they are usually ready once the location search opens.
 */
@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LocationSearchViewModel(
    private val calendarBookableResourcesManager: CalendarBookableResourcesManager,
    private val calendarManager: CalendarManager,
    private val placeSearcher: PlaceSearcher,
    timeZoneManager: TimeZoneManager,
) : ViewModel() {
    private val typedQuery = MutableStateFlow("")
    private val query = typedQuery.map { it.trim() }.distinctUntilChanged()
    private val availabilityRequest = MutableStateFlow<RoomAvailabilityRequest?>(null)
    private val pickedRoomId = MutableStateFlow<String?>(null)
    private var editedEvent: Pair<OccurrenceId, EventEditData?>? = null

    /** Null until known: the rooms are listed meanwhile with an unknown availability, then sorted once it is known. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val availability: Flow<Map<BookableResourceUuid, Boolean>?> = combine(availabilityRequest, timeZoneManager.timeZone, ::Pair).transformLatest { (request, timeZone) ->
        emit(null)
        if (request != null) emit(availabilityOf(request, timeZone))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rooms: StateFlow<List<LocationUi.Room>> = availabilityRequest
        .filterNotNull()
        .map { it.calendarId }
        .distinctUntilChanged()
        .flatMapLatest(calendarBookableResourcesManager::observeResources)
        .combine(availability) { resources, availability ->
            resources.map { it.toRoomUi(availability?.get(it.uuid)) }.sortedBy { it.availability?.rank }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The availability of the form's room, following the form's time once picked. */
    val pickedRoomAvailability: StateFlow<RoomAvailability> = combine(rooms, pickedRoomId) { rooms, roomId ->
        rooms.find { it.id == roomId }?.availability ?: RoomAvailability.Unknown
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), RoomAvailability.Unknown)

    private val searchableRooms: Flow<List<Pair<LocationUi.Room, SearchableText>>> = rooms.map { rooms ->
        rooms.map { it to SearchableText(it.name) }
    }

    /**
     * Every room while nothing is typed. Else the typed location, so it can be picked like a found place, the places found for
     * it and the rooms whose name matches it, all listed at once.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val results: StateFlow<List<LocationUi>> = combine(query, searchableRooms, ::Pair).mapLatest { (query, rooms) ->
        if (query.isEmpty()) return@mapLatest rooms.map { (room, _) -> room }

        (listOf(LocationUi.Place(query, address = null)) + placeSearcher.search(query)).distinct() + rooms.matching(query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    fun search(query: String) {
        typedQuery.value = query
    }

    /**
     * Loads the rooms bookable in [formState]'s calendar with their availability over its time, following it as long as it's
     * called. [editedOccurrenceId] makes the rooms available only when free on every occurrence of its event.
     */
    suspend fun followForm(formState: EventFormState, editedOccurrenceId: OccurrenceId?): Unit = coroutineScope {
        launch { dropRoomsLeftBehind(formState) }
        // A removed room keeps its availability while the form animates it out
        launch { snapshotFlow { (formState.location as? LocationUi.Room)?.id }.filterNotNull().collect(pickedRoomId) }
        snapshotFlow { formState.toRoomAvailabilityRequest(editedOccurrenceId) }.collect(availabilityRequest)
    }

    /**
     * Clears [formState]'s room when the calendar it switches to can't book it. Rooms are compared by id: two accounts can
     * each have a room of the same name. A switch cancels the check of the previous one, which could drop a room the
     * calendar switched back to can book.
     */
    private suspend fun dropRoomsLeftBehind(formState: EventFormState) {
        snapshotFlow { CalendarId(formState.calendar.id) }
            .drop(1) // The form's own calendar, only switching away from it can leave its room behind
            .collectLatest { calendarId ->
                val room = formState.location as? LocationUi.Room
                room ?: return@collectLatest

                val resources = calendarBookableResourcesManager.observeResources(calendarId).firstOrNull()
                resources ?: return@collectLatest

                if (resources.none { it.uuid.value == room.id }) formState.location = null
            }
    }

    private suspend fun availabilityOf(request: RoomAvailabilityRequest, timeZone: TimeZone): Map<BookableResourceUuid, Boolean> {
        return runCatching {
            val editedEvent = request.editedOccurrenceId?.let { editedEventOf(it) }
            val timing = editedEvent?.timing?.copy(bounds = request.bounds) ?: EventTiming(bounds = request.bounds)
            val availability = calendarBookableResourcesManager.availability(request.calendarId, timing, timeZone)
            if (editedEvent == null) availability else availability.ignoringBookingOf(editedEvent, request.bounds, timeZone)
        }.cancellable().getOrDefault(emptyMap())
    }

    /** Read once: only its stored timing and room are used, and reading an occurrence expands its whole series. */
    private suspend fun editedEventOf(occurrenceId: OccurrenceId): EventEditData? {
        editedEvent?.let { (id, event) -> if (id == occurrenceId) return event }
        return calendarManager.getEditData(occurrenceId).also { editedEvent = occurrenceId to it }
    }

    private fun BookableResource.toRoomUi(isAvailable: Boolean?) = LocationUi.Room(
        id = uuid.value,
        name = name,
        seats = capacity,
        floor = floor,
        address = location,
        availability = when (isAvailable) {
            true -> RoomAvailability.Available
            false -> RoomAvailability.Unavailable
            null -> RoomAvailability.Unknown
        },
    )

    private fun List<Pair<LocationUi.Room, SearchableText>>.matching(query: String): List<LocationUi.Room> {
        return mapNotNull { (room, name) -> room.takeIf { name.find(query) != null } }
    }

    private val RoomAvailability.rank
        get() = when (this) {
            RoomAvailability.Available -> 0
            RoomAvailability.Unavailable -> 1
            RoomAvailability.Unknown -> 2
        }
}
