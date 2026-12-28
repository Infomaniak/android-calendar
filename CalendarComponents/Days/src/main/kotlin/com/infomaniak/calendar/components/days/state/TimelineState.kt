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
package com.infomaniak.calendar.components.days.state

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.model.HOURS_PER_DAY
import com.infomaniak.calendar.components.days.model.MINUTES_PER_HOUR
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt

/** The hour a day opens on: early enough to have the morning in view, late enough to skip the night. */
private const val INITIAL_VISIBLE_HOUR = 8

/**
 * The timeline opens on [INITIAL_VISIBLE_HOUR], unless [scrollState] was restored to a position the
 * user had already scrolled to.
 *
 * [initialHourHeight] is read once, when the state is built, and is deliberately not a key of the
 * remember: the state owns its height from then on, so a pinch in progress survives a recomposition
 * rather than being reset to the height the caller first asked for.
 */
@Composable
fun rememberDayTimelineState(
    onHourHeightSaveRequest: suspend (Dp) -> Unit,
    initialHourHeight: Dp = TimelineDefaults.HourHeight,
    scrollState: ScrollState = rememberScrollState(),
): TimelineState {
    val state = remember(scrollState) { TimelineState(initialHourHeight, scrollState) }
    val density = LocalDensity.current

    LaunchedEffect(state) {
        if (scrollState.value != 0) return@LaunchedEffect

        // Scrolling before the timeline has been measured would be clamped to a scroll range of zero.
        snapshotFlow { scrollState.maxValue }.first { it > 0 }
        // A request to show the current time, made while the timeline was being opened, wins over the opening hour.
        if (state.hasScrollRequest) return@LaunchedEffect
        state.scrollToMinuteOfDay(INITIAL_VISIBLE_HOUR * MINUTES_PER_HOUR, density)
    }

    // A new scroll range is the timeline reporting the height a zoom asked it for, which is the
    // first moment the zoom's own scroll can be honoured in full.
    LaunchedEffect(state, density) {
        snapshotFlow { scrollState.maxValue }.collect { state.reanchorAfterZoom(density) }
    }

    SaveHourHeight(state, onHourHeightChanged = onHourHeightSaveRequest)

    return state
}

/** Centres the time [TimelineState.requestCenterOn] asks for once [pagerState] has settled on the page of its date. */
@Composable
internal fun CenterOnRequestedTime(state: TimelineState, pagerState: PagerState, pageOf: (LocalDate) -> Int) {
    val currentPageOf by rememberUpdatedState(pageOf)
    val density = LocalDensity.current

    LaunchedEffect(state, pagerState, density) {
        snapshotFlow {
            state.requestedCenter?.takeIf { !pagerState.isScrollInProgress && pagerState.settledPage == currentPageOf(it.date) }
        }
            .filterNotNull()
            .collect { state.centerOnRequestedTime(density) }
    }
}

/**
 * Stores the zoom level the user leaves the day view on.
 *
 * A pinch changes the height on every frame, so the height is stored once the gesture ends: one
 * write per pinch, and nothing left waiting on a timer that leaving the screen would cancel.
 */
@Composable
private fun SaveHourHeight(timelineState: TimelineState, onHourHeightChanged: suspend (Dp) -> Unit) {
    LaunchedEffect(timelineState) {
        snapshotFlow { timelineState.isPinching }
            .dropWhile { isPinching -> !isPinching }
            .filterNot { isPinching -> isPinching }
            .collect { onHourHeightChanged(timelineState.hourHeight) }
    }
}

/**
 * Vertical geometry of the days views: how tall an hour is, where the timeline is scrolled, and the
 * translation between a minute of the day and a vertical offset.
 *
 * A single instance is shared by every page of the day pager, so swiping to another day keeps the
 * same zoom level and the same scroll position.
 */
@Stable
class TimelineState(initialHourHeight: Dp, val scrollState: ScrollState) {

    private var clampedHourHeight by mutableStateOf(initialHourHeight.coerceToAllowedRange())

    var isPinching: Boolean by mutableStateOf(false)
        internal set

    /** The anchor of the zoom that is still waiting for the timeline to be measured at its new height. */
    private var heldAnchor: PinchAnchor? = null

    /** Where the grid sits in the scrolled content, set by the timeline's scroll modifier. */
    internal var padding: TimelinePadding = TimelinePadding()

    internal var hasScrollRequest: Boolean = false
        private set

    /** The time to centre once the pager showing the timeline has settled on its date, set by [requestCenterOn]. */
    internal var requestedCenter: TimeOnDate? by mutableStateOf(null)
        private set

    var hourHeight: Dp
        get() = clampedHourHeight
        set(value) {
            clampedHourHeight = value.coerceToAllowedRange()
        }

    val timelineHeight: Dp get() = hourHeight * HOURS_PER_DAY

    fun verticalOffsetOf(minuteOfDay: Int): Dp = verticalOffsetOf(minuteOfDay.toFloat())

    internal fun verticalOffsetOf(minuteOfDay: Float): Dp = hourHeight * (minuteOfDay / MINUTES_PER_HOUR)

    /**
     * Turns the centroid Y coordinate expressed in the whole content's coordinate system into a centroid Y coordinate expressed
     * in the timeline's viewport coordinate system.
     *
     * Also computes how many hours the centroid is from the start of the day, which is used to keep that hour under the fingers
     * while zooming. This way we know where exactly the timeline was centered on before we start applying the zoom which will
     * offset this center.
     */
    internal fun anchorAt(contentY: Float, density: Density): PinchAnchor = PinchAnchor(
        hourOfDay = contentY / with(density) { hourHeight.toPx() },
        viewportY = contentY - scrollState.value,
    )

    internal fun zoomAround(anchor: PinchAnchor, zoom: Float, density: Density) {
        hourHeight *= zoom
        heldAnchor = anchor

        holdAnchor(anchor, density)
    }

    /**
     * Puts the anchored hour back under the fingers once the timeline has been measured at its new
     * height.
     *
     * Zooming only asks for that measure, so the scroll range is still the previous, shorter one
     * while the pinch is being handled: near the end of the day a scroll towards it is clipped to
     * that range, and what was clipped off would never be asked for again.
     */
    internal fun reanchorAfterZoom(density: Density) {
        val anchor = heldAnchor ?: return
        heldAnchor = null

        holdAnchor(anchor, density)
    }

    private fun holdAnchor(anchor: PinchAnchor, density: Density) {
        val newContentY = anchor.hourOfDay * with(density) { hourHeight.toPx() }
        val newViewportY = newContentY - scrollState.value

        scrollState.dispatchRawDelta(newViewportY - anchor.viewportY)
    }

    suspend fun scrollToMinuteOfDay(minuteOfDay: Int, density: Density) {
        val target = verticalOffsetOf(minuteOfDay) - hourHeight

        scrollState.scrollTo(with(density) { target.roundToPx() }.coerceAtLeast(0))
    }

    /**
     * Asks the timeline to centre [minuteOfDay] in the part of the viewport left clear by the host's overlays, as far as
     * the day's ends allow, once the pager showing it has settled on the page of [date].
     */
    fun requestCenterOn(date: LocalDate, minuteOfDay: Int) {
        hasScrollRequest = true
        requestedCenter = TimeOnDate(date, minuteOfDay)
    }

    internal suspend fun centerOnRequestedTime(density: Density) {
        val minuteOfDay = requestedCenter?.minuteOfDay ?: return
        requestedCenter = null

        snapshotFlow { scrollState.viewportSize }.first { it > 0 }
        // Lets the settled page's header, part of the padding, be measured and applied.
        withFrameNanos {}

        val target = with(density) {
            val lineY = (padding.gridTop + verticalOffsetOf(minuteOfDay)).toPx()
            val visibleHeight = scrollState.viewportSize - (padding.visibleTop + padding.visibleBottom).toPx()
            lineY - padding.visibleTop.toPx() - visibleHeight / 2
        }

        try {
            scrollState.animateScrollTo(target.roundToInt().coerceIn(0, scrollState.maxValue))
        } catch (e: CancellationException) {
            // A user gesture interrupting the scroll is no reason to stop handling the next requests.
            currentCoroutineContext().ensureActive()
        }
    }

    private fun Dp.coerceToAllowedRange(): Dp {
        return coerceIn(TimelineDefaults.MinHourHeight, TimelineDefaults.MaxHourHeight)
    }
}

/**
 * @param viewportY Y coordinate of the pinch gesture centroid but only inside the timeline's viewport instead of the whole
 * timeline's content that would include content outside the screen.
 */
@Immutable
internal data class PinchAnchor(val hourOfDay: Float, val viewportY: Float)

@Immutable
internal data class TimeOnDate(val date: LocalDate, val minuteOfDay: Int)

/**
 * @param gridTop Distance from the top of the scrolled content to the first hour line.
 * @param visibleTop Height of the viewport's top covered by the host's overlays.
 * @param visibleBottom Height of the viewport's bottom covered by the host's overlays.
 */
@Immutable
internal data class TimelinePadding(val gridTop: Dp = 0.dp, val visibleTop: Dp = 0.dp, val visibleBottom: Dp = 0.dp)
