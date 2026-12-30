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
package com.infomaniak.calendar.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.ui.screen.eventDetail.creation.EventCreationMode
import com.infomaniak.calendar.ui.screen.eventDetail.model.EditAttendeesConfig
import com.infomaniak.core.privacymanagement.tracker.Tracker
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import kotlinx.serialization.Serializable

@Serializable
sealed interface NavDestination : NavKey {
    sealed interface Onboarding : NavDestination {
        @Serializable
        data class Login(val onlyLogin: Boolean = false) : Onboarding

        @Serializable
        data object Permissions : Onboarding
    }

    /**
     * @param storageKey Stable identifier used to store the last selected calendar view in a data value. Must never change even
     * if the destination is renamed.
     */
    @Serializable
    sealed class CalendarView(val storageKey: String) : NavDestination {

        @Serializable
        data object Planning : CalendarView("planning")

        @Serializable
        data object Day : CalendarView("day")

        @Serializable
        data object ThreeDays : CalendarView("threeDays")

        @Serializable
        data object Week : CalendarView("week")

        @Serializable
        data object Month : CalendarView("month")

        companion object {
            val Default: CalendarView = Day

            private val byStorageKey by lazy {
                listOf(Planning, Day, ThreeDays, Week, Month).associateBy { it.storageKey }
            }

            /** Falls back to [Default] for unknown keys, so a removed or renamed view can never break the app launch. */
            fun fromStorageKey(storageKey: String): CalendarView = byStorageKey[storageKey] ?: Default
        }
    }

    sealed interface Accounts : NavDestination {
        @Serializable
        data object List : Accounts

        @Serializable
        data class Actions(val userId: Int) : Accounts
    }

    sealed interface Settings : NavDestination {
        @Serializable
        data object Main : Settings

        @Serializable
        data object Theme : Settings

        @Serializable
        data object FirstDayOfWeek : Settings

        @Serializable
        data object DefaultEventDuration : Settings

        @Serializable
        data object TimeZone : Settings

        /** The accounts to pick one from to edit its default reminders, or the default reminders of the only account. */
        @Serializable
        data object DefaultReminders : Settings

        @Serializable
        data class DefaultRemindersAccount(val userId: Int) : Settings

        @Serializable
        data object DataManagement : Settings

        @Serializable
        data class DataManagementTracker(val tracker: Tracker) : Settings
    }

    @Serializable
    data class EventDetail(val occurrenceId: OccurrenceId) : NavDestination

    @Serializable
    data class AttendeeSearch(val parent: EventForm) : NavDestination

    /**
     * A custom default reminder, starting as a [type] one, added through the ViewModelStore of the [parent] default reminders
     * page.
     */
    @Serializable
    data class DefaultCustomReminder(
        val parent: Settings,
        val userId: Int,
        val isAllDay: Boolean,
        val type: EventDetailUi.Reminder.Type,
    ) : NavDestination

    /** A destination holding an event form, whose state is shared with its child destinations through its ViewModelStore. */
    @Serializable
    sealed interface EventForm : NavDestination {
        @Serializable
        data class EventEdit(val occurrenceId: OccurrenceId) : EventForm

        @Serializable
        data class EventCreation(val mode: EventCreationMode) : EventForm

        @Serializable
        data class EditableAttendeeSearch(val parent: NavDestination, val config: EditAttendeesConfig) : EventForm

        @Serializable
        data class EventTimeZone(val parent: NavDestination, val isStart: Boolean) : EventForm

        @Serializable
        data class EventCustomReminder(val parent: NavDestination, val type: EventDetailUi.Reminder.Type) : EventForm

        @Serializable
        data class EventCustomRecurrence(val parent: NavDestination) : EventForm

        @Serializable
        data class EventCalendarPicker(val parent: NavDestination) : EventForm

        @Serializable
        data class EventLocationSearch(val occurrenceId: OccurrenceId? = null, val parent: NavDestination) : EventForm
    }
}
