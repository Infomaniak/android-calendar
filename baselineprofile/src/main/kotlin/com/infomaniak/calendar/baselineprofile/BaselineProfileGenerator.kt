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
package com.infomaniak.calendar.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

/**
 * Walks the app's critical user journeys to collect their Baseline Profile rules. Run with
 * `./gradlew :app:generateStandardReleaseBaselineProfile`.
 *
 * The startup journey must stay in the `includeInStartupProfile = true` test; every journey not part of
 * app startup must stay in a separate test so the Startup Profile stays minimal.
 */
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    /** Cold start from the launcher to the saved calendar view (splash, login check, first composed frame). */
    @Test
    fun startup() = baselineProfileRule.collect(
        packageName = APP_PACKAGE,
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
    }

    /** Stable month grid: open the Month view from the toolbar switcher. */
    @Test
    fun monthStable() = baselineProfileRule.collect(packageName = APP_PACKAGE) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
        openCalendarView(label = "Month")
    }

    /** Next and previous month paging through the month pager. */
    @Test
    fun monthNavigation() = baselineProfileRule.collect(packageName = APP_PACKAGE) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
        openCalendarView(label = "Month")
        swipeForwardAndBackward(times = 3)
    }

    /** Open a day from the month grid, scroll the day timeline, and come back to the month. */
    @Test
    fun openDayFromMonthAndReturn() = baselineProfileRule.collect(packageName = APP_PACKAGE) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
        openCalendarView(label = "Month")
        device.click(device.displayWidth / 2, device.displayHeight / 2)
        device.waitForIdle()
        scrollDownAndUp(times = 2)
        device.pressBack()
        device.waitForIdle()
    }

    /** The Planning list: open it, then scroll through events. */
    @Test
    fun planningScroll() = baselineProfileRule.collect(packageName = APP_PACKAGE) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
        openCalendarView(label = "Planning")
        scrollDownAndUp(times = 3)
    }
}
