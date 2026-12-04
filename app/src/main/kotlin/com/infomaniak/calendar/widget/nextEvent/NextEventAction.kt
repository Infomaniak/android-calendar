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

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.infomaniak.calendar.R
import com.infomaniak.calendar.components.resources.R as RComponents

/** A quick action on the widget's event, opening another app straight away. */
sealed interface NextEventAction {
    @get:DrawableRes
    val icon: Int

    @get:StringRes
    val label: Int

    fun intent(): Intent

    data class JoinMeet(val url: String) : NextEventAction {
        override val icon get() = R.drawable.ic_widget_kmeet
        override val label get() = RComponents.string.participateKMeetTitle

        // Browsable, like a link opened from a web page, its scheme lowercased as intent filters expect.
        override fun intent() = Intent(Intent.ACTION_VIEW, url.toUri().normalizeScheme()).addCategory(Intent.CATEGORY_BROWSABLE)
    }

    /** Searches the [query] in a maps app, like the event detail and the reminders do. */
    data class OpenMap(val query: String) : NextEventAction {
        override val icon get() = R.drawable.ic_widget_map_pin
        override val label get() = R.string.notificationActionOpenMap

        override fun intent() = Intent(Intent.ACTION_VIEW, "geo:0,0?q=${Uri.encode(query)}".toUri())
    }
}
