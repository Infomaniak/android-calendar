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
package com.infomaniak.calendar.ui.screen.eventDetail.calendarPicker

import androidx.lifecycle.ViewModel
import com.infomaniak.calendar.manager.CachedCalendarManager
import com.infomaniak.calendar.ui.model.UserCalendarsUi
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.StateFlow

@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class CalendarPickerViewModel(cachedCalendarManager: CachedCalendarManager) : ViewModel() {
    /** Every account's calendars, sectioned by organisation like in the drawer. */
    val usersCalendars: StateFlow<List<UserCalendarsUi>> = cachedCalendarManager.usersCalendars
}

/**
 * Keeps only the calendars whose url is in [calendarIds] (the ones the event can be put in), leaving out the sections and the
 * accounts left without any.
 */
internal fun List<UserCalendarsUi>.keepOnly(calendarIds: Set<String>): List<UserCalendarsUi> = mapNotNull { userCalendars ->
    val sections = userCalendars.sections.mapNotNull { section ->
        section.copy(calendars = section.calendars.filter { it.id.url in calendarIds }).takeIf { it.calendars.isNotEmpty() }
    }
    if (sections.isEmpty()) null else userCalendars.copy(sections = sections)
}
