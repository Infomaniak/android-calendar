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
package com.infomaniak.calendar.widget.date

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** A resizable home screen widget showing today's date, opening the day view on today. */
class DateWidget : GlanceAppWidget() {

    // Its texts are sized from the exact room the launcher gives it.
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val updater = context.appGraph.calendarWidgetsUpdater
        // Only the settings' time zone is awaited, not the events, and the automatic one is the fallback if it takes too long.
        val firstToday = withTimeoutOrNull(FirstTodayTimeout) { updater.today.filterNotNull().first() } ?: updater.automaticToday()
        provideContent {
            val today by remember { updater.today.map { it ?: firstToday } }.collectAsState(initial = firstToday)
            val formatting by updater.formatting.collectAsState()

            // Composed again when the language or the font settings change, as the content reads them from the context.
            key(formatting) {
                CalendarWidgetTheme {
                    // The app reads today itself when tapped, so a widget not redrawn yet since midnight can't open yesterday.
                    DateWidgetContent(
                        today = today,
                        onClick = actionStartActivity(PendingDestination.Today.toIntent(context)),
                    )
                }
            }
        }
    }

    private companion object {
        val FirstTodayTimeout = 3.seconds
    }
}
