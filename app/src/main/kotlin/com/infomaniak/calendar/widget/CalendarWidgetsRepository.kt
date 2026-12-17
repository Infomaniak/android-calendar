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
package com.infomaniak.calendar.widget

import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.ui.screen.planning.groupByDay
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.calendar.utils.mapsQuery
import com.infomaniak.calendar.widget.nextEvent.LastKnownValue
import com.infomaniak.calendar.widget.nextEvent.NextEventColorsUi
import com.infomaniak.calendar.widget.nextEvent.NextEventFinder
import com.infomaniak.calendar.widget.nextEvent.NextEventUi
import com.infomaniak.calendar.widget.nextEvent.startingWithin
import com.infomaniak.calendar.widget.planning.PLANNING_WIDGET_DAYS
import com.infomaniak.calendar.widget.planning.PlanningWidgetDay
import com.infomaniak.calendar.widget.planning.planningNextRefresh
import com.infomaniak.calendar.widget.planning.planningWidgetDays
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventDaySlice
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import com.infomaniak.multiplatform_calendar.core.managers.CalendarManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Observes what the next event widget shows, in the settings time zone. */
@Inject
@SingleIn(AppScope::class)
class CalendarWidgetsRepository(
    accountUtils: AccountUtils,
    private val calendarManager: CalendarManager,
    timeZoneManager: TimeZoneManager,
) {
    // The shown event's, kept between observations: each refresh observes it anew, and may not read it in time.
    private val lastMeetUrl = LastKnownValue<OccurrenceId, String?>()

    /** Emits again whenever the events, the accounts or the time zone change, but not as the time moves on. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: Flow<CalendarWidgetsState> = combine(
        accountUtils.users.map { it.isNotEmpty() }.distinctUntilChanged(),
        timeZoneManager.timeZone,
    ) { isConnected, timeZone -> isConnected to timeZone }
        .flatMapLatest { (isConnected, timeZone) ->
            // Logged out, the calendar never emits: the widget shows its empty state.
            if (isConnected) {
                observeEvents(timeZone)
            } else {
                flowOf(stateOf(events = emptyList(), planning = emptyList(), now = Clock.System.now(), timeZone = timeZone))
            }
        }
        .distinctUntilChanged()

    /** Reads the state at this time. */
    suspend fun loadState(): CalendarWidgetsState = state.first()

    private fun observeEvents(timeZone: TimeZone): Flow<CalendarWidgetsState> {
        val today = Clock.System.now().toLocalDateTime(timeZone).date

        return combine(
            calendarManager.observeDaySlices(
                start = today.atStartOfDayIn(timeZone),
                end = today.plus(LOOK_AHEAD_DAYS + 1, DateTimeUnit.DAY).atStartOfDayIn(timeZone),
                timeZone = timeZone,
            ),
            calendarManager.observeCalendars(),
        ) { slicesByDay, sections ->
            slicesByDay to sections.flatMap { it.calendars }.filter { it.isDefaultCalendar }.map { it.id }.toSet()
        }.flatMapLatest { (slicesByDay, primaryCalendarIds) ->
            val events = slicesByDay.values.flatten().map(EventDaySlice::event)
            val now = Clock.System.now()
            val days = today..today.plus(PLANNING_WIDGET_DAYS - 1, DateTimeUnit.DAY)
            val planning = planningWidgetDays(slicesByDay.groupByDay(days, timeZone), today, now)
            observeMeetUrl(NextEventFinder.find(events, now, timeZone, primaryCalendarIds), timeZone).map { meetUrl ->
                stateOf(events, planning, now, timeZone, meetUrl, primaryCalendarIds)
            }
        }
    }

    private fun stateOf(
        events: List<EventSummary>,
        planning: List<PlanningWidgetDay>,
        now: Instant,
        timeZone: TimeZone,
        meetUrl: String? = null,
        primaryCalendarIds: Set<CalendarId> = emptySet(),
    ): CalendarWidgetsState {
        val today = now.toLocalDateTime(timeZone).date
        val nextEventRefresh = NextEventFinder.nextRefresh(
            events = events,
            now = now,
            timeZone = timeZone,
            primaryCalendarIds = primaryCalendarIds,
        )
        return CalendarWidgetsState(
            today = today,
            timeZone = timeZone,
            event = NextEventFinder.find(
                events = events,
                now = now,
                timeZone = timeZone,
                primaryCalendarIds = primaryCalendarIds,
            )?.toNextEventUi(timeZone, meetUrl),
            planning = planning,
            nextRefresh = planningNextRefresh(planning, today)?.let { minOf(it, nextEventRefresh) } ?: nextEventRefresh,
        )
    }

    /**
     * The shown [event]'s kMeet room, observed as a summary only tells if it has one, and its URL may change. Not read
     * within [MeetUrlTimeout], the event is first shown with the last URL observed for it, so a slow read never holds the
     * widget's refresh, and one ending after it still reaches the next refresh, which observes it anew.
     */
    private fun observeMeetUrl(event: EventSummary?, timeZone: TimeZone): Flow<String?> {
        if (event == null) return flowOf(null)

        val occurrenceId = event.occurrenceId
        if (!event.hasMeetRoom) {
            // Its room removed, a room added later must not start from the removed one's URL.
            lastMeetUrl.forget(occurrenceId)
            return flowOf(null)
        }

        val meetUrls = calendarManager.observeOccurrence(occurrenceId, timeZone).map { occurrence -> occurrence?.meetRoomUrl }
        return lastMeetUrl.recording(occurrenceId, meetUrls)
            .catch { exception ->
                SentryLog.e(TAG, "Failed to observe the next event's kMeet room", exception)
                emit(null)
            }
            .startingWithin(MeetUrlTimeout) { lastMeetUrl.of(occurrenceId) }
    }

    private fun EventSummary.toNextEventUi(timeZone: TimeZone, meetUrl: String?) = NextEventUi(
        occurrenceId = occurrenceId,
        title = title,
        // A location holds a place's name, then its address on the next lines.
        location = location?.lineSequence()?.firstOrNull()?.trim()?.ifEmpty { null },
        isAllDay = timing.isAllDay,
        start = timing.startIn(timeZone),
        end = timing.endIn(timeZone),
        duration = timing.endInstant(timeZone) - timing.startInstant(timeZone),
        colors = NextEventColorsUi(
            accentColor = colors.calendarSourceColor.argb,
            containerColor = colors.containerColor,
            onContainerLightColor = colors.onContainerColor.light,
            onContainerDarkColor = colors.onContainerColor.dark,
        ),
        meetUrl = meetUrl,
        mapsQuery = mapsQuery(),
    )

    companion object {
        private const val TAG = "CalendarWidgetsRepository"
        private const val LOOK_AHEAD_DAYS = 30
        // Well within the time the widget's updater gives the whole state, CalendarWidgetsUpdater's StateTimeout.
        private val MeetUrlTimeout = 2.seconds
    }
}
