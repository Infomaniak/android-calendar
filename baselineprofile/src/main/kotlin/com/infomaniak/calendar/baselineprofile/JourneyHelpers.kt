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

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

const val APP_PACKAGE = "com.infomaniak.calendar"

/**
 * The calendar is usable once the floating toolbar shows the Today button: the splash is gone and the
 * saved calendar view has composed its first frame.
 */
fun MacrobenchmarkScope.waitOnCalendarReady(timeoutMs: Long = 20_000L) {
    device.wait(Until.hasObject(By.desc("Today")), timeoutMs)
    device.waitForIdle()
}

/**
 * Opens the calendar view switcher (the toolbar button described as `Current view: … Tap to change view.`)
 * and picks the view whose menu label is [label] (`Planning`, `Day`, `3 days`, `Week`, `Month` on an
 * English device).
 */
fun MacrobenchmarkScope.openCalendarView(label: String) {
    val switcher = device.findObject(By.descContains("Tap to change view"))
        ?: device.findObject(By.descContains("Current view"))
        ?: return
    switcher.click()
    device.wait(Until.hasObject(By.text(label)), 5_000L)
    device.findObject(By.text(label))?.click()
    device.waitForIdle()
}

/** Swipes [times] to the next page (leftwards) then back to the previous page (rightwards), [times] each. */
fun MacrobenchmarkScope.swipeForwardAndBackward(times: Int = 3) {
    val width = device.displayWidth.toFloat()
    val height = device.displayHeight.toFloat()
    val y = height * 0.5f
    repeat(times) {
        device.swipe(width * 0.75f, y, width * 0.25f, y, 40)
        device.waitForIdle()
    }
    repeat(times) {
        device.swipe(width * 0.25f, y, width * 0.75f, y, 40)
        device.waitForIdle()
    }
}

/** Scrolls down then up, [times] each. */
fun MacrobenchmarkScope.scrollDownAndUp(times: Int = 3) {
    val width = device.displayWidth.toFloat()
    val height = device.displayHeight.toFloat()
    val x = width * 0.5f
    repeat(times) {
        device.swipe(x, height * 0.7f, x, height * 0.3f, 40)
        device.waitForIdle()
    }
    repeat(times) {
        device.swipe(x, height * 0.3f, x, height * 0.7f, 40)
        device.waitForIdle()
    }
}
