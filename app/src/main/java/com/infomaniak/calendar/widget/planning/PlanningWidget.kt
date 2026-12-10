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
package com.infomaniak.calendar.widget.planning

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import com.infomaniak.calendar.extensions.appGraph
import com.infomaniak.calendar.ui.model.occurrenceId
import com.infomaniak.calendar.ui.navigation.PendingDestination
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** A resizable widget showing the events of today and the next 6 days. */
class PlanningWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val updater = context.appGraph.calendarWidgetsUpdater
        if (updater.state.value == null) {
            updater.requestRefresh()
            withTimeoutOrNull(InitialStateTimeout) { updater.state.filterNotNull().first() }
        }

        provideContent {
            val state by updater.state.collectAsState()
            val formatting by updater.formatting.collectAsState()
            fun open(destination: PendingDestination) = actionStartActivity(destination.toIntent(context))

            key(formatting) {
                CalendarWidgetTheme {
                    PlanningWidgetContent(
                        state = state,
                        onDayClick = open(PendingDestination.Planning),
                        onCreateEventClick = open(PendingDestination.EventCreation),
                        onEventClick = { event -> open(PendingDestination.EventDetail(event.occurrenceId)) },
                    )
                }
            }
        }
    }

    private companion object {
        val InitialStateTimeout = 15.seconds
    }
}
