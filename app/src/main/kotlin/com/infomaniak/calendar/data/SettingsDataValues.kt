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
package com.infomaniak.calendar.data

import android.content.Context
import com.infomaniak.calendar.model.settings.SettingThemeOption
import com.infomaniak.calendar.model.settings.SettingTimeZone
import com.infomaniak.core.datavalue.DataValue
import com.infomaniak.core.datavalue.DataValues
import com.infomaniak.core.privacymanagement.tracker.Tracker
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.datetime.toKotlinDayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Duration.Companion.hours

@SingleIn(AppScope::class)
class SettingsDataValues @Inject constructor(appContext: Context) : DataValues(appContext, name = "settingsData") {
    val theme = dataValue(key = "theme", defaultValue = SettingThemeOption.System)
    val defaultEventDuration = dataValue(key = "defaultEventDuration", defaultValue = 1.hours)
    val firstDayOfWeek = dataValue(
        key = "firstDayOfWeek",
        defaultValue = WeekFields.of(Locale.getDefault()).firstDayOfWeek.toKotlinDayOfWeek(),
    )
    val showWeekNumbers = dataValue(key = "showWeekNumbers", defaultValue = false)
    val timeZone = dataValue<SettingTimeZone>(key = "timeZone", defaultValue = SettingTimeZone.Automatic)

    private val isSentryAuthorized = dataValue(key = "isSentryAuthorized", defaultValue = true)
    private val isMatomoAuthorized = dataValue(key = "isMatomoAuthorized", defaultValue = true)

    fun isTrackingAuthorized(tracker: Tracker): DataValue<Boolean> = when (tracker) {
        Tracker.Sentry -> isSentryAuthorized
        Tracker.Matomo -> isMatomoAuthorized
    }
}
