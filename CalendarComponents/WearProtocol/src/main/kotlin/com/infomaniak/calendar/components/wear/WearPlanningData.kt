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
package com.infomaniak.calendar.components.wear

import kotlinx.serialization.Serializable

/**
 * Wire contract between the phone and the watch, shared by `:app` (serializer side) and `:wear`
 * (deserializer side). Pure data: no KMP types, no UI types, so the watch can consume it without
 * the multiplatform-calendar library.
 *
 * The planning stream is kept compact on purpose (DataItems are capped around 100 KB): it carries
 * what a planning row needs to render, nothing more. Richer per-event data (description, location,
 * attendees…) is fetched on demand over the message channel, see [WearEventDetail].
 *
 * Dates are ISO-8601 local calendar dates (`2026-12-03`); times are epoch milliseconds. All colors
 * are ARGB ints.
 */
@Serializable
data class WearPlanningData(
    /** When the phone produced this snapshot, so the watch can display its staleness. */
    val generatedAtEpochMs: Long,
    val weeks: List<WearWeek>,
)

/** One ISO week of the planning, holding its days in chronological order. */
@Serializable
data class WearWeek(
    /** ISO-8601 date of the week's first day; identifies the week. */
    val firstDay: String,
    val lastDay: String,
    val weekNumber: Int,
    val days: List<WearDay>,
)

/** One day of the planning with its real events; the watch derives empty states itself. */
@Serializable
data class WearDay(
    val date: String,
    val events: List<WearEvent>,
)

/**
 * One event occurrence as shown in a planning row. Bounds are the day-clamped display bounds of
 * that day's slice (a multi-day event yields one [WearEvent] per covered day).
 *
 * [occurrenceId] is opaque to the watch: it is the JSON serialization of the phone's `OccurrenceId`
 * (a sealed polymorphic type). The watch only ever echoes it back inside a detail request.
 */
@Serializable
data class WearEvent(
    val occurrenceId: String,
    /** Identifies the occurrence within a specific day (an event spanning days yields several). */
    val dayOccurrenceId: String,
    val title: String,
    /** One of [WearEventStatus] values. */
    val status: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val isAllDay: Boolean,
    /** Whether the event has attendees at all; the wire carries no attendee list. */
    val hasAttendees: Boolean = false,
    /** The phone user's own answer, one of [WearParticipationStatus] values; `null` when not an attendee. */
    val myStatus: String? = null,
    val colors: WearEventColors,
)

/** Event status, mirroring the UI model used on the phone. */
object WearEventStatus {
    const val CONFIRMED = "Confirmed"
    const val TENTATIVE = "Tentative"
    const val CANCELLED = "Cancelled"
}

/** Same color set as the phone's `EventColorsUi` so the watch can render events identically. */
@Serializable
data class WearEventColors(
    val calendarSourceColor: Int,
    val sourceColor: Int,
    val containerColor: Int,
    val onContainerLightColor: Int,
    val onContainerDarkColor: Int,
    val containerVariantColor: Int,
    val onContainerVariantLightColor: Int,
    val onContainerVariantDarkColor: Int,
)
