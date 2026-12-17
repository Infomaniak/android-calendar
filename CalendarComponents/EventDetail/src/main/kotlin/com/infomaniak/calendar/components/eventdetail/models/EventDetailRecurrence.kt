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
package com.infomaniak.calendar.components.eventdetail.models

import androidx.compose.runtime.Immutable

@Immutable
sealed interface EventDetailRecurrence {
    @Immutable
    data object Single : EventDetailRecurrence

    /**
     * [recurrenceUi] is the recurrence the edit form starts with, `null` when the form can't show it.
     * [isRecurrenceEqualWhenUpdated] tells whether saving a draft keeps the recurrence, because a single occurrence can't carry a changed one.
     */
    @Immutable
    data class Recurrence(
        val getText: suspend () -> String?,
        val isRecurrenceEqualWhenUpdated: (EventDraft) -> Boolean,
        val recurrenceUi: EventRecurrenceUi? = null,
    ) : EventDetailRecurrence
}
