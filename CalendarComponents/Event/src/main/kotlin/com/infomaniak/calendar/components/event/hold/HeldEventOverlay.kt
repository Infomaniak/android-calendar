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
package com.infomaniak.calendar.components.event.hold

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.event.EventItem
import com.infomaniak.calendar.components.event.EventQuickActionsMenuPopup
import com.infomaniak.calendar.components.event.VerticalSide
import com.infomaniak.calendar.components.foundation.models.EventStatus
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.components.foundation.models.SimpleEventSummaryUi
import com.infomaniak.calendar.components.foundation.preview.LocalEventColorsUiFactory
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Instant

private val HoldElevation = 8.dp
private val FingerClearance = 24.dp
private const val MENU_ANCHOR_ID = "menuAnchor"

/**
 * Draws the event [state] holds up above everything it covers, the neighbouring days included.
 *
 * The card unfolds from its place in its column to the width of its area, a margin off each side, written the
 * way the Planning writes an event. It opens just above the finger so the finger doesn't hide it, or just
 * below when there is no room above, and always fully inside the area, out of the [contentPadding]
 * where bars may be drawn over the overlay. Pulled or dragged, it is shifted after the finger, and once
 * dragged, it is drawn by the hold's own dragged card, where its [DraggedCardPlacement] puts it, until it is
 * back where it sat. On its way back, it slips under the [contentPadding] as its place in the grid does.
 *
 * The quick actions menu of the held event opens on the side of the finger the card unfolds on, above or below the
 * card, following it wherever it is drawn, then stays on that side of the card's place once the card is back in it.
 */
@Composable
fun HeldEventOverlay(
    state: EventHoldState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val hold = state.hold
    val cardShape = MaterialTheme.shapes.small
    // The card colours are translucent tints, so an opaque backing keeps the events below from showing through.
    val backingColor = MaterialTheme.colorScheme.surface
    val density = LocalDensity.current
    val margin = with(density) { EsdsTheme.spacing.md.toPx() }
    val clearance = with(density) { FingerClearance.toPx() }

    Layout(
        modifier = modifier
            .letPointersThrough()
            .onPlaced { state.overlayCoordinates = it }
            .drawWithContent {
                val returningFrom = state.returningFrom
                if (hold != null && returningFrom != null) {
                    // Only what the card was dropped over is let out of the area, less and less as it goes back.
                    val grid = visibleArea(hold.areaBounds, contentPadding, size.height)
                    // An all-day card, whose place is in the padding (its chip in the headers), goes back there, over the bars.
                    val visibleArea = if (hold.event.isAllDay && hold.startBounds.top < grid.top) grid.union(hold.startBounds) else grid
                    val clip = lerp(visibleArea.union(returningFrom), visibleArea, state.returnProgress.coerceIn(0f, 1f))
                    clipRect(clip.left, clip.top, clip.right, clip.bottom) { this@drawWithContent.drawContent() }
                } else {
                    drawContent()
                }
            },
        content = {
            if (hold != null) {
                val cardModifier = Modifier.graphicsLayer {
                    val elevation = when {
                        state.isDragging -> 1f
                        state.returningFrom != null -> 1f - state.returnProgress.coerceIn(0f, 1f)
                        else -> state.progress.coerceIn(0f, 1f)
                    }
                    shadowElevation = HoldElevation.toPx() * elevation
                    shape = cardShape
                }.background(backingColor, cardShape)

                val draggedCard = hold.draggedCard
                if ((state.isDragging || state.returningFrom != null) && draggedCard != null) {
                    draggedCard(cardModifier)
                } else {
                    EventItem(event = hold.event, onClick = null, modifier = cardModifier)
                }
            }
            state.quickActionsEvent?.let { event ->
                // Anchors the menu to a box laid out where the card is. Otherwise, the menu opens around the whole overlay.
                Box(Modifier.layoutId(MENU_ANCHOR_ID)) {
                    EventQuickActionsMenuPopup(
                        expanded = state.showsQuickActions,
                        onDismissRequest = state::closeQuickActions,
                        canEdit = event.canEdit,
                        onQuickActionClick = state::pickQuickAction,
                        side = { state.quickActionsSide },
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val card = hold?.let { measurables.firstOrNull { it.layoutId != MENU_ANCHOR_ID } }?.let { measurable ->
            val area = visibleArea(hold.areaBounds, contentPadding, constraints.maxHeight.toFloat())
            // A short area (landscape, large font) can't fit the whole card: it is clipped rather than pushed out of the area.
            val height = measurable.minIntrinsicHeight((area.width - 2 * margin).roundToInt().coerceAtLeast(0)).toFloat()
                .coerceAtMost(area.height - 2 * margin)
                .coerceAtLeast(0f)
            val side = unfoldSide(hold.fingerY, area, height, margin, clearance)
            // Puts the menu on the side the card unfolds on. Otherwise, the menu opens over the bars above the area
            // whenever the card unfolds below the finger for lack of room above it.
            state.quickActionsSide = side
            val unfolded = unfoldedBounds(hold.fingerY, side, area, height, margin, clearance)
            val returningFrom = state.returningFrom
            val bounds = if (returningFrom != null) {
                lerp(returningFrom, hold.startBounds, state.returnProgress)
            } else {
                val home = if (state.isDragging) hold.draggedBounds else hold.startBounds
                lerp(home, unfolded, state.progress).translate(state.dragOffset)
            }

            measurable.measureAt(bounds)
        }
        val menuAnchorBounds = card?.second ?: state.quickActionsAnchor
        val menuAnchor = measurables.firstOrNull { it.layoutId == MENU_ANCHOR_ID }?.measureAt(menuAnchorBounds)

        layout(constraints.maxWidth, constraints.maxHeight) {
            card?.let { placeAt(it) }
            menuAnchor?.let { placeAt(it) }
        }
    }
}

private fun Measurable.measureAt(bounds: Rect): Pair<Placeable, Rect> {
    return measure(Constraints.fixed(bounds.width.roundToInt().coerceAtLeast(0), bounds.height.roundToInt().coerceAtLeast(0))) to bounds
}

private fun Placeable.PlacementScope.placeAt(measured: Pair<Placeable, Rect>) {
    val (placeable, bounds) = measured
    placeable.place(bounds.left.roundToInt(), bounds.top.roundToInt())
}

private fun Rect.union(other: Rect) = Rect(
    left = min(left, other.left),
    top = min(top, other.top),
    right = max(right, other.right),
    bottom = max(bottom, other.bottom),
)

/** The part of the [areaBounds] out of the [contentPadding] of an overlay this [height]. */
private fun Density.visibleArea(areaBounds: Rect, contentPadding: PaddingValues, height: Float): Rect = areaBounds.copy(
    top = max(areaBounds.top, contentPadding.calculateTopPadding().toPx()),
    bottom = min(areaBounds.bottom, height - contentPadding.calculateBottomPadding().toPx()),
)

/** Above [fingerY] when a card this [height] fits there, [clearance] off the finger and [margin] inside the [area], below otherwise. */
private fun unfoldSide(fingerY: Float, area: Rect, height: Float, margin: Float, clearance: Float): VerticalSide {
    return if (fingerY - clearance - height >= area.top + margin) VerticalSide.Above else VerticalSide.Below
}

/** Across the [area], [clearance] off [fingerY] on its [side], kept [margin] inside the area on every side. */
private fun unfoldedBounds(fingerY: Float, side: VerticalSide, area: Rect, height: Float, margin: Float, clearance: Float): Rect {
    val top = when (side) {
        VerticalSide.Above -> fingerY - clearance - height
        VerticalSide.Below -> fingerY + clearance
    }
        .coerceAtMost(area.bottom - margin - height)
        .coerceAtLeast(area.top + margin)

    return Rect(left = area.left + margin, top = top, right = area.right - margin, bottom = top + height)
}

@Preview
@Composable
private fun UnfoldingPreview() {
    HeldEventOverlayPreview(progress = 0.5f)
}

@Preview
@Composable
private fun UnfoldedPreview() {
    HeldEventOverlayPreview(progress = 1f)
}

@Composable
private fun HeldEventOverlayPreview(progress: Float) {
    val density = LocalDensity.current
    val event = SimpleEventSummaryUi(
        id = "preview",
        title = "Weekly sync with the whole team",
        location = "Meeting room 3",
        status = EventStatus.Confirmed,
        start = Instant.parse("2025-01-01T10:00:00Z"),
        end = Instant.parse("2025-01-01T11:00:00Z"),
        isAllDay = false,
        colors = LocalEventColorsUiFactory.current.create(0xFF0098FF.toInt()),
        hasAttendees = true,
        myStatus = ParticipationStatus.Accepted,
        hasRoom = true,
    )
    // A compressed card in the middle one of three day columns, next to a 48dp hour gutter.
    val hold = with(density) {
        EventHold(
            event = event,
            key = event,
            startBounds = Rect(left = 152.dp.toPx(), top = 200.dp.toPx(), right = 248.dp.toPx(), bottom = 260.dp.toPx()),
            areaBounds = Rect(left = 48.dp.toPx(), top = 0f, right = 360.dp.toPx(), bottom = 480.dp.toPx()),
            fingerY = 230.dp.toPx(),
        )
    }
    val scope = rememberCoroutineScope()
    val state = remember(scope) { EventHoldState(scope, hold, progress) }

    MaterialTheme {
        Surface(Modifier.size(width = 360.dp, height = 480.dp)) {
            HeldEventOverlay(state, Modifier.fillMaxSize())
        }
    }
}
