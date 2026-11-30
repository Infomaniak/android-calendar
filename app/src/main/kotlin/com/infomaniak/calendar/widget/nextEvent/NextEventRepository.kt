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
package com.infomaniak.calendar.widget.nextEvent

import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventDaySlice
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/** Observes what the next event widget shows, in the settings time zone. */
@Inject
@SingleIn(AppScope::class)
class NextEventRepository(
    accountUtils: AccountUtils,
    private val calendarManager: CalendarManager,
    timeZoneManager: TimeZoneManager,
) {
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshRequests = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val freshState: Flow<NextEventWidgetState> = combine(
        accountUtils.users.map { it.isNotEmpty() }.distinctUntilChanged(),
        timeZoneManager.timeZone,
        refreshRequests,
    ) { isConnected, timeZone, _ -> isConnected to timeZone }
        .flatMapLatest { (isConnected, timeZone) ->
            // Logged out, the calendar never emits: the widget shows its empty state.
            if (isConnected) observeEvents(timeZone) else flowOf(stateOf(events = emptyList(), timeZone))
        }
        .distinctUntilChanged()

    /** Emits again whenever the events, the accounts or the time zone change, and on [refresh]. */
    val state: Flow<NextEventWidgetState> = freshState.shareIn(
        scope = repositoryScope,
        started = SharingStarted.WhileSubscribed(stopTimeout = 5.seconds, replayExpiration = 0.seconds),
        replay = 1,
    )

    /** Reads the state again, as the time it depends on moved on, e.g. once an event ends or the day changes. */
    fun refresh() = refreshRequests.update { it + 1 }

    /** Reads the state at this time, without waiting for [state] to share it. */
    suspend fun loadState(): NextEventWidgetState = freshState.first()

    private fun observeEvents(timeZone: TimeZone): Flow<NextEventWidgetState> {
        val today = Clock.System.now().toLocalDateTime(timeZone).date

        return calendarManager.observeDaySlices(
            start = today.atStartOfDayIn(timeZone),
            end = today.plus(LOOK_AHEAD_DAYS + 1, DateTimeUnit.DAY).atStartOfDayIn(timeZone),
            timeZone = timeZone,
        ).map { slicesByDay -> stateOf(slicesByDay.values.flatten().map(EventDaySlice::event), timeZone) }
    }

    private fun stateOf(events: List<EventSummary>, timeZone: TimeZone): NextEventWidgetState {
        val now = Clock.System.now()
        val today = now.toLocalDateTime(timeZone).date
        val nextDay = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone)
        val nextChange = NextEventFinder.nextChange(events, now, timeZone)

        return NextEventWidgetState(
            today = today,
            event = NextEventFinder.find(events, now, timeZone)?.toNextEventUi(timeZone),
            nextRefresh = if (nextChange == null) nextDay else minOf(nextChange, nextDay),
        )
    }

    private fun EventSummary.toNextEventUi(timeZone: TimeZone) = NextEventUi(
        occurrenceId = occurrenceId,
        title = title,
        // A location holds a place's name, then its address on the next lines.
        location = location?.lineSequence()?.firstOrNull()?.trim()?.ifEmpty { null },
        isAllDay = timing.isAllDay,
        start = timing.startIn(timeZone),
        end = timing.endIn(timeZone),
        colors = NextEventColorsUi(
            accentColor = colors.calendarSourceColor.argb,
            containerColor = colors.containerColor,
            onContainerLightColor = colors.onContainerColor.light,
            onContainerDarkColor = colors.onContainerColor.dark,
        ),
    )

    companion object {
        private const val LOOK_AHEAD_DAYS = 30
    }
}
