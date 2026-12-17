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

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.notification.NotificationHelper
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Where an intent opening [MainActivity] asks to go (from a notification or a home screen widget), kept until the user is
 * connected.
 */
@Serializable
sealed interface PendingDestination {

    /** The day calendar view on today, read in the settings time zone once navigating to it. */
    @Serializable
    data object Today : PendingDestination

    /** The planning calendar view on today, read in the settings time zone once navigating to it. */
    @Serializable
    data object Planning : PendingDestination

    /** The event creation on today, read in the settings time zone once navigating to it. */
    @Serializable
    data object EventCreation : PendingDestination

    @Serializable
    data class EventDetail(val occurrenceId: OccurrenceId) : PendingDestination

    fun toJson(): String = Json.encodeToString(serializer(), this)

    /** An intent opening [MainActivity] on this destination, each destination with its own data to keep PendingIntents apart. */
    fun toIntent(context: Context): Intent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        when (this@PendingDestination) {
            Today -> {
                data = "calendar://today".toUri()
                putExtra(EXTRA_DESTINATION, DESTINATION_TODAY)
            }
            Planning -> {
                data = "calendar://planning".toUri()
                putExtra(EXTRA_DESTINATION, DESTINATION_PLANNING)
            }
            EventCreation -> {
                data = "calendar://eventCreation".toUri()
                putExtra(EXTRA_DESTINATION, DESTINATION_EVENT_CREATION)
            }
            is EventDetail -> {
                val occurrenceIdJson = Json.encodeToString(OccurrenceId.serializer(), occurrenceId)
                data = "calendar://occurrence/${Uri.encode(occurrenceIdJson)}".toUri()
                putExtra(NotificationHelper.EXTRA_OCCURRENCE_ID_JSON, occurrenceIdJson)
            }
        }
    }

    companion object {
        private const val EXTRA_DESTINATION = "com.infomaniak.calendar.EXTRA_DESTINATION"
        private const val DESTINATION_TODAY = "today"
        private const val DESTINATION_PLANNING = "planning"
        private const val DESTINATION_EVENT_CREATION = "eventCreation"

        fun fromJson(json: String): PendingDestination? = runCatching { Json.decodeFromString(serializer(), json) }.getOrNull()

        /** The destination [intent] asks for, `null` if none or if it can't be read (the activity is exported). */
        fun fromIntent(intent: Intent): PendingDestination? {
            intent.getStringExtra(NotificationHelper.EXTRA_OCCURRENCE_ID_JSON)?.let { json ->
                return runCatching { EventDetail(Json.decodeFromString(OccurrenceId.serializer(), json)) }.getOrNull()
            }
            return when (intent.getStringExtra(EXTRA_DESTINATION)) {
                DESTINATION_TODAY -> Today
                DESTINATION_PLANNING -> Planning
                DESTINATION_EVENT_CREATION -> EventCreation
                else -> null
            }
        }
    }
}
