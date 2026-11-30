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

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.extensions.appGraph
import com.infomaniak.calendar.ui.navigation.PendingDestination
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** A fixed 2×2 home screen widget showing today's date and the next event to come. */
class NextEventWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = context.appGraph.nextEventRepository
        // Waiting for the first state avoids flashing the empty state while the events load.
        val initialState = withTimeoutOrNull(InitialStateTimeout) { repository.state.first() }

        provideContent {
            val state by repository.state.collectAsState(initialState)
            // Without a state yet, the app opens on its own last view.
            val today = state?.today
            fun open(destination: PendingDestination) = actionStartActivity(destination.toIntent(context))

            CalendarWidgetTheme {
                NextEventWidgetContent(
                    state = state,
                    onDayClick = today?.let { open(PendingDestination.Day(it)) } ?: actionStartActivity<MainActivity>(),
                    onCreateEventClick = today?.let { open(PendingDestination.EventCreation(it)) }
                        ?: actionStartActivity<MainActivity>(),
                    onEventClick = { event -> open(PendingDestination.EventDetail(event.occurrenceId)) },
                )
            }
        }
    }

    private companion object {
        val InitialStateTimeout = 15.seconds
    }
}
