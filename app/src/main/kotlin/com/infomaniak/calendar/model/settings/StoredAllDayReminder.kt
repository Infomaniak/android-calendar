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
package com.infomaniak.calendar.model.settings

import com.infomaniak.calendar.components.eventdetail.models.EventDetailUi
import com.infomaniak.calendar.components.eventdetail.models.ReminderTime
import kotlinx.serialization.Serializable
import kotlin.time.Duration.Companion.minutes

/**
 * A default reminder of all-day events, stored on the device.
 *
 * TEMPORARY: KMP default reminders do not distinguish all-day events yet, so all-day ones are stored locally. Move them to KMP
 * once it exposes them.
 *
 * @param id Kept as the reminder's [EventDetailUi.Reminder.uiId], so it stays the same reminder on screen.
 * @param offsetMinutes From the start of the event's day, negative before it.
 */
@Serializable
data class StoredAllDayReminder(val id: String, val isEmail: Boolean, val offsetMinutes: Long)

fun StoredAllDayReminder.toReminder(): EventDetailUi.Reminder = EventDetailUi.Reminder(
    type = if (isEmail) EventDetailUi.Reminder.Type.Email else EventDetailUi.Reminder.Type.Push,
    time = ReminderTime.Offset(offsetMinutes.minutes),
    uiId = id,
)

/** `null` for a reminder at a fixed time, which can't be a default one. */
fun EventDetailUi.Reminder.toStoredAllDayReminder(): StoredAllDayReminder? {
    val offset = (time as? ReminderTime.Offset)?.duration ?: return null
    return StoredAllDayReminder(id = uiId, isEmail = type == EventDetailUi.Reminder.Type.Email, offsetMinutes = offset.inWholeMinutes)
}
