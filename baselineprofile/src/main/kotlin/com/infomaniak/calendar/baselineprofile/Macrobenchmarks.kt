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

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.Rule
import org.junit.Test

/**
 * Macrobenchmarks measuring the journeys profiled by [BaselineProfileGenerator]. They run on the
 * `benchmarkRelease` variant (R8-minified, profileable, signed with the generated benchmark key), e.g.
 * `./gradlew :baselineprofile:connectedStandardBenchmarkReleaseAndroidTest`.
 */
class Macrobenchmarks {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    /** Cold start: startup timings and frame timings of the first frames. */
    @Test
    fun coldStart() = benchmarkRule.measureRepeated(
        packageName = APP_PACKAGE,
        metrics = listOf(StartupTimingMetric(), FrameTimingMetric()),
        compilationMode = CompilationMode.None(),
        iterations = 5,
        startupMode = StartupMode.COLD,
    ) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
    }

    /** Frame timings while paging through months in the Month view. */
    @Test
    fun monthNavigationFrames() = benchmarkRule.measureRepeated(
        packageName = APP_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.DEFAULT,
        iterations = 3,
        startupMode = StartupMode.WARM,
    ) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
        openCalendarView(label = "Month")
        swipeForwardAndBackward(times = 2)
    }

    /** Frame timings while scrolling the Planning list. */
    @Test
    fun planningScrollFrames() = benchmarkRule.measureRepeated(
        packageName = APP_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.DEFAULT,
        iterations = 3,
        startupMode = StartupMode.WARM,
    ) {
        pressHome()
        startActivityAndWait()
        waitOnCalendarReady()
        openCalendarView(label = "Planning")
        scrollDownAndUp(times = 2)
    }
}
