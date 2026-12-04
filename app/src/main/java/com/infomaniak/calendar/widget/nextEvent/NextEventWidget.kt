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
import androidx.compose.runtime.key
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import com.infomaniak.calendar.extensions.appGraph
import com.infomaniak.calendar.ui.navigation.PendingDestination
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * From the declared minimum size of 2 × 2 cells (110 dp) up to this height, the widget gets a compact layout, whose
 * smaller margins fit 3 lines below the event's title at 110 dp. From this height, the regular one fits 4 of them.
 */
internal val NextEventWidgetRegularHeight = 170.dp

/** From the declared minimum size of 2 × 2 cells (110 dp) up to this width, the widget's header has a short weekday. */
internal val NextEventWidgetWideWidth = 180.dp

/** A fixed 2×2 home screen widget showing today's date and the next event to come. */
class NextEventWidget : GlanceAppWidget() {

    // Not resizable, but its cells differ between launchers: the smallest ones get a compact layout.
    override val sizeMode = SizeMode.Responsive(
        setOf(110.dp, NextEventWidgetWideWidth).flatMap { width ->
            setOf(110.dp, NextEventWidgetRegularHeight).map { height -> DpSize(width, height) }
        }.toSet(),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val updater = context.appGraph.nextEventWidgetUpdater
        // Waiting for the first state avoids flashing the empty state while the events load.
        if (updater.state.value == null) {
            updater.requestRefresh()
            withTimeoutOrNull(InitialStateTimeout) { updater.state.filterNotNull().first() }
        }

        provideContent {
            val state by updater.state.collectAsState()
            val formatting by updater.formatting.collectAsState()
            // The app reads today itself when tapped, so a widget not redrawn yet since midnight can't open yesterday.
            fun open(destination: PendingDestination) = actionStartActivity(destination.toIntent(context))

            // Composed again when the texts' language or time format changes, as the content reads them from the context.
            key(formatting) {
                CalendarWidgetTheme {
                    NextEventWidgetContent(
                        state = state,
                        onDayClick = open(PendingDestination.Today),
                        onCreateEventClick = open(PendingDestination.EventCreation),
                        onEventClick = { event -> open(PendingDestination.EventDetail(event.occurrenceId)) },
                        // Opened straight from the widget, and only offered when an app can, as the launcher fails silently.
                        onActionClick = { action ->
                            val intent = action.intent()
                            if (intent.resolveActivity(context.packageManager) == null) null else actionStartActivity(intent)
                        },
                    )
                }
            }
        }
    }

    private companion object {
        val InitialStateTimeout = 15.seconds
    }
}
