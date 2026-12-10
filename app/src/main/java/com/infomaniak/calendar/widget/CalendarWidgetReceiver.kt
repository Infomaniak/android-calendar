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
package com.infomaniak.calendar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.infomaniak.calendar.extensions.appGraph

/**
 * Provides a widget to the launcher, reporting widgets added or updated (`onUpdate`, `onEnabled`) and the last one removed
 * (`onDisabled`) to the [CalendarWidgetsUpdater].
 */
abstract class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {

    final override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        context.appGraph.calendarWidgetsUpdater.onWidgetsChanged()
    }

    final override fun onEnabled(context: Context) {
        super.onEnabled(context)
        context.appGraph.calendarWidgetsUpdater.onWidgetsChanged()
    }

    final override fun onDisabled(context: Context) {
        super.onDisabled(context)
        context.appGraph.calendarWidgetsUpdater.onLastWidgetRemoved()
    }
}
